package com.portfolio.spotlight.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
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
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val iconFillRunning = AtomicBoolean(false)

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

    fun warmUp(scope: CoroutineScope = bgScope) {
        scope.launch(Dispatchers.Default) {
            loadApps(forceRefresh = false)
        }
    }

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun loadApps(forceRefresh: Boolean = false): List<AppItem> {
        val now = SystemClock.elapsedRealtime()
        val current = cachedApps
        if (!forceRefresh && current.isNotEmpty() && lastLoadedAtMs > 0L && (now - lastLoadedAtMs) < CACHE_TTL_MS) {
            return current
        }

        return withContext(Dispatchers.Default) {
            val usageScores = if (hasUsageAccess()) readUsageScores() else emptyMap()
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

            // Phase 1: Metadata-first (instant, uses already-cached icons only)
            val launcherEntries = ArrayList<Pair<String, LauncherActivityInfo>>()
            val resolveEntries = ArrayList<Pair<String, ResolveInfo>>()
            val rawItems = ArrayList<AppItem>()

            if (launcherApps != null) {
                val activities = launcherApps.getActivityList(null, Process.myUserHandle())
                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    val act = info.name
                    val key = "$pkg/$act"
                    launcherEntries += key to info
                    rawItems += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.label.toString(),
                        usageScore = usageScores[pkg] ?: 0L,
                        icon = iconCache[key],
                    )
                }
            } else {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = context.packageManager.queryIntentActivities(intent, 0)
                for (info in resolved) {
                    val pkg = info.activityInfo.packageName
                    val act = info.activityInfo.name
                    val key = "$pkg/$act"
                    resolveEntries += key to info
                    rawItems += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.loadLabel(context.packageManager).toString(),
                        usageScore = usageScores[pkg] ?: 0L,
                        icon = iconCache[key],
                    )
                }
            }

            val phase1 = rawItems.distinctBy { it.stableKey }.sortedBy { it.searchLabel }
            cachedApps = phase1
            lastLoadedAtMs = SystemClock.elapsedRealtime()
            _appsFlow.value = phase1

            // Phase 2: Decode missing icons asynchronously (top 16 by usage first)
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
        baseList: List<AppItem>,
        launcherEntries: List<Pair<String, LauncherActivityInfo>>,
        resolveEntries: List<Pair<String, ResolveInfo>>,
    ) {
        val launcherMap = if (launcherEntries.isNotEmpty()) launcherEntries.toMap() else null
        val resolveMap = if (resolveEntries.isNotEmpty()) resolveEntries.toMap() else null

        val missingKeys = baseList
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

        fun publishUpdated() {
            val refreshed = baseList.map { item ->
                val cachedIcon = iconCache[item.stableKey]
                if (item.icon == null && cachedIcon != null) item.copy(icon = cachedIcon) else item
            }
            cachedApps = refreshed
            _appsFlow.value = refreshed
        }

        val topBatch = missingKeys.take(TOP_ICON_BATCH)
        var topDecoded = false
        for (key in topBatch) {
            if (decodeKey(key)) topDecoded = true
        }
        if (topDecoded) publishUpdated()

        var restDecoded = false
        for (i in topBatch.size until missingKeys.size) {
            if (decodeKey(missingKeys[i])) restDecoded = true
        }
        if (restDecoded) publishUpdated()
    }

    private fun readUsageScores(): Map<String, Long> {
        val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyMap()
        val end = System.currentTimeMillis()
        val start = end - (30L * 24L * 60L * 60L * 1000L)
        return try {
            usageManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                ?.groupBy { it.packageName }
                ?.mapValues { (_, stats) -> stats.sumOf { it.totalTimeInForeground } }
                ?: emptyMap()
        } catch (_: SecurityException) {
            emptyMap()
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap.asImageBitmap()
        }
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    companion object {
        private const val CACHE_TTL_MS = 10L * 60L * 1000L
        private const val TOP_ICON_BATCH = 16

        @Volatile
        private var instance: AppRepository? = null

        fun getInstance(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }
    }
}
