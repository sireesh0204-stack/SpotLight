package com.portfolio.spotlight.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.portfolio.spotlight.model.AppItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

class AppRepository private constructor(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val launchHistory = LaunchHistoryRepository.getInstance(context)
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val iconFillRunning = AtomicBoolean(false)
    private val listLock = Any()

    private val _appsFlow = MutableStateFlow<List<AppItem>>(emptyList())
    val appsFlow: StateFlow<List<AppItem>> = _appsFlow.asStateFlow()

    @Volatile
    private var cachedApps: List<AppItem> = emptyList()

    @Volatile
    private var lastLoadedAtMs: Long = 0L

    fun getCachedApps(): List<AppItem> = cachedApps

    fun invalidateAppList() {
        lastLoadedAtMs = 0L
    }

    fun invalidatePackage(packageName: String?) {
        if (!packageName.isNullOrBlank()) {
            val prefix = "$packageName/"
            val keysToRemove = iconCache.keys.filter { it.startsWith(prefix) }
            for (k in keysToRemove) {
                iconCache.remove(k)
            }
        } else {
            iconCache.clear()
        }
        lastLoadedAtMs = 0L
    }

    fun applyLaunchHistory(frecencyMap: Map<String, Long>) {
        synchronized(listLock) {
            val current = cachedApps
            if (current.isEmpty()) return
            var changed = false
            val updated = current.map { item ->
                val nextScore = frecencyMap[item.stableKey] ?: 0L
                if (item.usageScore != nextScore) {
                    changed = true
                    item.copy(usageScore = nextScore)
                } else {
                    item
                }
            }
            if (changed) {
                cachedApps = updated
                _appsFlow.value = updated
            }
        }
    }

    fun warmUp(scope: CoroutineScope = bgScope) {
        scope.launch(Dispatchers.Default) {
            loadApps(forceRefresh = false)
        }
    }

    suspend fun loadApps(forceRefresh: Boolean = false): List<AppItem> {
        val now = SystemClock.elapsedRealtime()
        val current = cachedApps
        if (!forceRefresh && current.isNotEmpty() && lastLoadedAtMs > 0L && (now - lastLoadedAtMs) < CACHE_TTL_MS) {
            return current
        }

        return withContext(Dispatchers.Default) {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val selfPackage = context.packageName
            val frecencyMap = launchHistory.frecencyMap()

            // Phase 1: Metadata-first (instant, uses already-cached icons only)
            val launcherEntries = ArrayList<Pair<String, LauncherActivityInfo>>()
            val resolveEntries = ArrayList<Pair<String, ResolveInfo>>()
            val rawItems = ArrayList<AppItem>()

            if (launcherApps != null) {
                val activities = launcherApps.getActivityList(null, Process.myUserHandle())
                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    if (pkg == selfPackage) continue
                    val act = info.name
                    val key = "$pkg/$act"
                    launcherEntries += key to info
                    rawItems += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.label.toString(),
                        usageScore = frecencyMap[key] ?: 0L,
                        icon = iconCache[key],
                    )
                }
            } else {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = context.packageManager.queryIntentActivities(intent, 0)
                for (info in resolved) {
                    val pkg = info.activityInfo.packageName
                    if (pkg == selfPackage) continue
                    val act = info.activityInfo.name
                    val key = "$pkg/$act"
                    resolveEntries += key to info
                    rawItems += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.loadLabel(context.packageManager).toString(),
                        usageScore = frecencyMap[key] ?: 0L,
                        icon = iconCache[key],
                    )
                }
            }

            val phase1 = rawItems.distinctBy { it.stableKey }.sortedBy { it.searchLabel }
            val validKeys = phase1.mapTo(HashSet(phase1.size)) { it.stableKey }

            // Evict leaked icons for uninstalled packages
            val staleIconKeys = iconCache.keys.filter { it !in validKeys }
            for (stale in staleIconKeys) {
                iconCache.remove(stale)
            }
            launchHistory.pruneMissing(validKeys)

            synchronized(listLock) {
                cachedApps = phase1
                lastLoadedAtMs = SystemClock.elapsedRealtime()
                _appsFlow.value = phase1
            }

            // Phase 2: Decode missing icons asynchronously (top 16 by local frecency first)
            val hasMissingIcons = phase1.any { it.icon == null }
            if (hasMissingIcons && iconFillRunning.compareAndSet(false, true)) {
                bgScope.launch {
                    try {
                        fillMissingIcons(phase1, launcherEntries, resolveEntries)
                    } finally {
                        iconFillRunning.set(false)
                    }
                }
            }

            phase1
        }
    }

    private fun fillMissingIcons(
        snapshot: List<AppItem>,
        launcherEntries: List<Pair<String, LauncherActivityInfo>>,
        resolveEntries: List<Pair<String, ResolveInfo>>,
    ) {
        val launcherMap = if (launcherEntries.isNotEmpty()) launcherEntries.toMap() else null
        val resolveMap = if (resolveEntries.isNotEmpty()) resolveEntries.toMap() else null

        val missingKeys = snapshot
            .filter { it.icon == null }
            .sortedWith(compareByDescending<AppItem> { it.usageScore }.thenBy { it.searchLabel })
            .map { it.stableKey }

        if (missingKeys.isEmpty()) return

        fun decodeKey(key: String): Boolean {
            if (iconCache.containsKey(key)) return false
            val bmp = try {
                when {
                    launcherMap != null -> launcherMap[key]?.let { drawableToImageBitmap(it.getBadgedIcon(0)) }
                    resolveMap != null -> resolveMap[key]?.let { drawableToImageBitmap(it.loadIcon(context.packageManager)) }
                    else -> null
                }
            } catch (_: Throwable) {
                null
            } ?: return false
            iconCache[key] = bmp
            return true
        }

        fun publishMergedIntoLatest() {
            synchronized(listLock) {
                val latest = cachedApps
                if (latest.isEmpty()) return
                var changed = false
                val refreshed = latest.map { item ->
                    val cachedIcon = iconCache[item.stableKey]
                    if (item.icon == null && cachedIcon != null) {
                        changed = true
                        item.copy(icon = cachedIcon)
                    } else {
                        item
                    }
                }
                if (changed) {
                    cachedApps = refreshed
                    _appsFlow.value = refreshed
                }
            }
        }

        val topBatch = missingKeys.take(TOP_ICON_BATCH)
        var topDecoded = false
        for (key in topBatch) {
            if (decodeKey(key)) topDecoded = true
        }
        if (topDecoded) publishMergedIntoLatest()

        var restDecoded = false
        for (i in topBatch.size until missingKeys.size) {
            if (decodeKey(missingKeys[i])) restDecoded = true
        }
        if (restDecoded) publishMergedIntoLatest()
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= MAX_ICON_PX && bmp.height <= MAX_ICON_PX) {
                return bmp.asImageBitmap()
            }
            val scaled = Bitmap.createScaledBitmap(bmp, MAX_ICON_PX, MAX_ICON_PX, true)
            return scaled.asImageBitmap()
        }
        val bitmap = Bitmap.createBitmap(MAX_ICON_PX, MAX_ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    companion object {
        private const val CACHE_TTL_MS = 10L * 60L * 1000L
        private const val TOP_ICON_BATCH = 16
        private const val MAX_ICON_PX = 144

        @Volatile
        private var instance: AppRepository? = null

        fun getInstance(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }
    }
}
