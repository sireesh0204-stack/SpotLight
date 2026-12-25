package com.portfolio.spotlight.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileMediaRepository private constructor(private val context: Context) {

    private data class CachedQuery<T>(
        val items: List<T>,
        val cachedAtMs: Long,
    )

    private data class TimestampedMedia(
        val item: MediaItem,
        val dateAddedSec: Long,
    )

    private val maxThumbCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L)
        .toInt()
        .coerceIn(8 * 1024, 48 * 1024)

    private val thumbnailCache = object : LruCache<String, Bitmap>(maxThumbCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val fileQueryCache = LruCache<String, CachedQuery<FileItem>>(QUERY_CACHE_ENTRIES)
    private val mediaQueryCache = LruCache<String, CachedQuery<MediaItem>>(QUERY_CACHE_ENTRIES)

    fun trimMemory(aggressive: Boolean) {
        if (aggressive) {
            thumbnailCache.evictAll()
            fileQueryCache.evictAll()
            mediaQueryCache.evictAll()
        } else {
            thumbnailCache.trimToSize(maxThumbCacheKb / 2)
        }
    }

    fun invalidateQueryCaches() {
        fileQueryCache.evictAll()
        mediaQueryCache.evictAll()
    }

    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    fun hasMediaPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val images = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_IMAGES,
                ) == PackageManager.PERMISSION_GRANTED
                val video = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VIDEO,
                ) == PackageManager.PERMISSION_GRANTED
                val partial = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
                images || video || partial
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val images = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_IMAGES,
                ) == PackageManager.PERMISSION_GRANTED
                val video = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VIDEO,
                ) == PackageManager.PERMISSION_GRANTED
                images || video
            }

            else -> {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    suspend fun searchFiles(rawQuery: String, limit: Int = 20): List<FileItem> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.isEmpty()) return@withContext emptyList()

            val cacheKey = "${query.lowercase(Locale.US)}:$limit"
            val now = SystemClock.elapsedRealtime()
            fileQueryCache.get(cacheKey)?.let { cached ->
                if ((now - cached.cachedAtMs) < QUERY_CACHE_TTL_MS) {
                    return@withContext cached.items
                }
            }

            val results = mutableListOf<FileItem>()
            val seenPaths = HashSet<String>()
            val seenIds = HashSet<Long>()

            // 1. MediaStore.Files query (safe and fast)
            try {
                val uri = MediaStore.Files.getContentUri("external")
                val projection = arrayOf(
                    MediaStore.Files.FileColumns._ID,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.MIME_TYPE,
                    MediaStore.Files.FileColumns.RELATIVE_PATH,
                )
                val escaped = escapeSqlLike(query)
                val selection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\' AND " +
                    "${MediaStore.Files.FileColumns.SIZE} > 0"
                val args = arrayOf("%$escaped%")
                val sort = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

                context.contentResolver.query(uri, projection, selection, args, sort)?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                    val pathCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)

                    while (cursor.moveToNext() && results.size < limit) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: continue
                        val size = cursor.getLong(sizeCol)
                        val mime = cursor.getString(mimeCol) ?: "*/*"
                        val relPath = if (pathCol >= 0) cursor.getString(pathCol) ?: "" else ""
                        val normalizedRel = relPath.trim('/')
                        val folder = normalizedRel.substringAfterLast('/').ifBlank { "Storage" }
                        val ext = name.substringAfterLast('.', "").uppercase(Locale.US)
                        val dedupeKey = normalizeDedupeKey(normalizedRel, name)
                        if (seenPaths.add(dedupeKey) && seenIds.add(id)) {
                            results += FileItem(
                                id = id,
                                displayName = name,
                                sizeText = formatBytes(size),
                                folderName = folder,
                                extension = ext,
                                mimeType = mime,
                                uri = ContentUris.withAppendedId(uri, id),
                            )
                        }
                    }
                }
            } catch (_: SecurityException) {
                // Handled gracefully by permission CTA in UI
            } catch (_: Throwable) {
            }

            // 2. Depth-limited external storage scan when All Files Access is granted
            if (hasAllFilesAccess() && results.size < limit) {
                val root = Environment.getExternalStorageDirectory()
                val rootPrefix = root.absolutePath.trimEnd(File.separatorChar) + File.separatorChar
                val lowerQuery = query.lowercase(Locale.US)
                scanDirectory(
                    dir = root,
                    rootPrefix = rootPrefix,
                    lowerQuery = lowerQuery,
                    depth = 0,
                    maxDepth = 4,
                    limit = limit,
                    results = results,
                    seenPaths = seenPaths,
                    seenIds = seenIds,
                )
            }

            val finalResults = results.take(limit)
            fileQueryCache.put(cacheKey, CachedQuery(finalResults, SystemClock.elapsedRealtime()))
            finalResults
        }

    suspend fun searchMedia(rawQuery: String, limit: Int = 16): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val query = rawQuery.trim()
            if (query.isEmpty()) return@withContext emptyList()

            val cacheKey = "${query.lowercase(Locale.US)}:$limit"
            val now = SystemClock.elapsedRealtime()
            mediaQueryCache.get(cacheKey)?.let { cached ->
                if ((now - cached.cachedAtMs) < QUERY_CACHE_TTL_MS) {
                    return@withContext cached.items
                }
            }

            val combined = ArrayList<TimestampedMedia>(limit * 2)
            val dateFmt = SimpleDateFormat("MMM", Locale.US)

            fun queryCollection(uri: Uri, isVideo: Boolean) {
                val projection = buildList {
                    add(MediaStore.MediaColumns._ID)
                    add(MediaStore.MediaColumns.DISPLAY_NAME)
                    add(MediaStore.MediaColumns.MIME_TYPE)
                    add(MediaStore.MediaColumns.DATE_ADDED)
                    add(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                    if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
                }.toTypedArray()

                val escaped = escapeSqlLike(query)
                val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\' OR " +
                    "${MediaStore.MediaColumns.BUCKET_DISPLAY_NAME} LIKE ? ESCAPE '\\'"
                val args = arrayOf("%$escaped%", "%$escaped%")
                val sort = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

                var count = 0
                try {
                    context.contentResolver.query(uri, projection, selection, args, sort)?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                        val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                        val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                        val durCol = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

                        while (cursor.moveToNext() && count < limit) {
                            val id = cursor.getLong(idCol)
                            val name = cursor.getString(nameCol) ?: continue
                            val mime = cursor.getString(mimeCol) ?: if (isVideo) "video/*" else "image/*"
                            val dateSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                            val bucket = if (bucketCol >= 0) cursor.getString(bucketCol) ?: "" else ""
                            val month = if (dateSec > 0L) dateFmt.format(Date(dateSec * 1000L)) else ""
                            val tag = listOf(bucket, month).filter { it.isNotBlank() }.joinToString(" · ")
                            val duration = if (isVideo && durCol >= 0) formatDuration(cursor.getLong(durCol)) else null

                            combined += TimestampedMedia(
                                item = MediaItem(
                                    id = id,
                                    displayName = name,
                                    isVideo = isVideo,
                                    durationText = duration,
                                    subtitleTag = tag.ifBlank { if (isVideo) "Video" else "Photo" },
                                    mimeType = mime,
                                    uri = ContentUris.withAppendedId(uri, id),
                                ),
                                dateAddedSec = dateSec,
                            )
                            count++
                        }
                    }
                } catch (_: SecurityException) {
                } catch (_: Throwable) {
                }
            }

            queryCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, isVideo = false)
            queryCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, isVideo = true)

            val finalResults = combined
                .sortedByDescending { it.dateAddedSec }
                .take(limit)
                .map { it.item }
            mediaQueryCache.put(cacheKey, CachedQuery(finalResults, SystemClock.elapsedRealtime()))
            finalResults
        }

    suspend fun loadThumbnail(uri: Uri, sizePx: Int = 360): Bitmap? {
        val key = "$uri@$sizePx"
        thumbnailCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            thumbnailCache.get(key)?.let { return@withContext it }
            val signal = CancellationSignal()
            val handle = currentCoroutineContext().job.invokeOnCompletion { cause ->
                if (cause != null) signal.cancel()
            }
            try {
                context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), signal).also { bmp ->
                    thumbnailCache.put(key, bmp)
                }
            } catch (_: Throwable) {
                null
            } finally {
                handle.dispose()
            }
        }
    }

    private fun scanDirectory(
        dir: File,
        rootPrefix: String,
        lowerQuery: String,
        depth: Int,
        maxDepth: Int,
        limit: Int,
        results: MutableList<FileItem>,
        seenPaths: MutableSet<String>,
        seenIds: MutableSet<Long>,
    ) {
        if (depth > maxDepth || results.size >= limit) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (results.size >= limit) return
            if (child.name.startsWith('.')) continue
            if (child.isDirectory) {
                if (child.name.equals("Android", ignoreCase = true) && depth == 0) continue
                scanDirectory(child, rootPrefix, lowerQuery, depth + 1, maxDepth, limit, results, seenPaths, seenIds)
            } else if (child.isFile && child.name.lowercase(Locale.US).contains(lowerQuery)) {
                val absPath = child.absolutePath
                val relDir = child.parentFile?.absolutePath
                    ?.removePrefix(rootPrefix)
                    ?.replace(File.separatorChar, '/')
                    ?.trim('/')
                    .orEmpty()
                val dedupeKey = normalizeDedupeKey(relDir, child.name)
                if (!seenPaths.add(dedupeKey)) continue

                var syntheticId = stableNegativeId(absPath)
                while (!seenIds.add(syntheticId)) {
                    syntheticId--
                }

                val contentUri = try {
                    FileProvider.getUriForFile(context, "${context.packageName}.files", child)
                } catch (_: Throwable) {
                    continue
                }
                val ext = child.extension.uppercase(Locale.US)
                results += FileItem(
                    id = syntheticId,
                    displayName = child.name,
                    sizeText = formatBytes(child.length()),
                    folderName = child.parentFile?.name ?: "Storage",
                    extension = ext,
                    mimeType = guessMime(child.extension),
                    uri = contentUri,
                )
            }
        }
    }

    private fun escapeSqlLike(raw: String): String =
        raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "${DecimalFormat("#,##0").format(kb)} KB"
        val mb = kb / 1024.0
        if (mb < 1024) return "${DecimalFormat("#,##0.0").format(mb)} MB"
        val gb = mb / 1024.0
        return "${DecimalFormat("#,##0.0").format(gb)} GB"
    }

    private fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    private fun guessMime(ext: String): String = when (ext.lowercase(Locale.US)) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "mp4", "mkv", "mov" -> "video/*"
        "mp3", "wav", "m4a" -> "audio/*"
        "xlsx", "xls", "csv" -> "application/vnd.ms-excel"
        "doc", "docx" -> "application/msword"
        "txt", "md" -> "text/plain"
        "apk" -> "application/vnd.android.package-archive"
        else -> "*/*"
    }

    companion object {
        private const val QUERY_CACHE_ENTRIES = 32
        private const val QUERY_CACHE_TTL_MS = 2L * 60L * 1000L

        internal fun normalizeDedupeKey(relativeFolder: String, fileName: String): String {
            val cleanFolder = relativeFolder.replace('\\', '/').trim('/').lowercase(Locale.US)
            val cleanName = fileName.trim().lowercase(Locale.US)
            return if (cleanFolder.isEmpty()) cleanName else "$cleanFolder/$cleanName"
        }

        internal fun stableNegativeId(path: String): Long {
            var hash = -3750763034362895579L // FNV-1a 64-bit offset basis
            for (i in path.indices) {
                hash = hash xor path[i].code.toLong()
                hash *= 1099511628211L
            }
            return -(hash and Long.MAX_VALUE) - 1L
        }

        @Volatile
        private var instance: FileMediaRepository? = null

        fun getInstance(context: Context): FileMediaRepository =
            instance ?: synchronized(this) {
                instance ?: FileMediaRepository(context.applicationContext).also { instance = it }
            }
    }
}
