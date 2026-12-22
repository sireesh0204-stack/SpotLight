package com.portfolio.spotlight.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.SystemClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.portfolio.spotlight.model.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository private constructor(private val context: Context) {

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    @Volatile
    private var cachedApps: List<AppItem> = emptyList()

    @Volatile
    private var lastLoadedAtMs: Long = 0L

    fun getCachedApps(): List<AppItem> = cachedApps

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
        if (!forceRefresh && current.isNotEmpty() && (now - lastLoadedAtMs) < CACHE_TTL_MS) {
            return current
        }
        return withContext(Dispatchers.Default) {
            val usageScores = if (hasUsageAccess()) readUsageScores() else emptyMap()
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val items = mutableListOf<AppItem>()

            if (launcherApps != null) {
                val activities = launcherApps.getActivityList(null, Process.myUserHandle())
                for (info in activities) {
                    val pkg = info.applicationInfo.packageName
                    val act = info.name
                    val key = "$pkg/$act"
                    val icon = iconCache.getOrPut(key) {
                        drawableToImageBitmap(info.getBadgedIcon(0))
                    }
                    items += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.label.toString(),
                        usageScore = usageScores[pkg] ?: 0L,
                        icon = icon,
                    )
                }
            } else {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = context.packageManager.queryIntentActivities(intent, 0)
                for (info in resolved) {
                    val pkg = info.activityInfo.packageName
                    val act = info.activityInfo.name
                    val key = "$pkg/$act"
                    val icon = iconCache.getOrPut(key) {
                        drawableToImageBitmap(info.loadIcon(context.packageManager))
                    }
                    items += AppItem(
                        packageName = pkg,
                        activityName = act,
                        label = info.loadLabel(context.packageManager).toString(),
                        usageScore = usageScores[pkg] ?: 0L,
                        icon = icon,
                    )
                }
            }

            val deduped = items.distinctBy { it.stableKey }.sortedBy { it.label.lowercase() }
            cachedApps = deduped
            lastLoadedAtMs = SystemClock.elapsedRealtime()
            deduped
        }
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
        private const val CACHE_TTL_MS = 60_000L

        @Volatile
        private var instance: AppRepository? = null

        fun getInstance(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }
    }
}
