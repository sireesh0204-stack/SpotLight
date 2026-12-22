package com.portfolio.spotlight.data

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.provider.Settings
import android.speech.RecognizerIntent
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.SearchProvider
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ShortcutLauncher {

    fun launchApp(context: Context, app: AppItem): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps != null) {
            return try {
                val component = android.content.ComponentName(app.packageName, app.activityName)
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                true
            } catch (_: Throwable) {
                launchPackageFallback(context, app.packageName)
            }
        }
        return launchPackageFallback(context, app.packageName)
    }

    private fun launchPackageFallback(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(context, intent)
    }

    fun launchAi(context: Context, provider: AiProvider, query: String): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) {
            val appIntent = context.packageManager.getLaunchIntentForPackage(provider.packageName)
            if (appIntent != null && startSafe(context, appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
                return true
            }
            val url = String.format(provider.webUrlTemplate, "")
            return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        // Try native share handoff to selected AI app first (Gemini, ChatGPT, Claude, Perplexity)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, clean)
            setPackage(provider.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (shareIntent.resolveActivity(context.packageManager) != null && startSafe(context, shareIntent)) {
            return true
        }

        // Web URL handoff fallback with query pre-filled
        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val url = String.format(provider.webUrlTemplate, encoded)
        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchWebSearch(context: Context, provider: SearchProvider, query: String): Boolean {
        val clean = query.trim()
        if (provider == SearchProvider.GOOGLE && clean.isNotEmpty()) {
            val webSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startSafe(context, webSearch)) return true
        }

        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val url = String.format(provider.webUrlTemplate, encoded)
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            provider.packageName?.let { setPackage(it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, viewIntent)) return true

        // Browser-agnostic fallback
        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchGoogleLens(context: Context): Boolean {
        val lensPackage = "com.google.ar.lens"
        context.packageManager.getLaunchIntentForPackage(lensPackage)?.let {
            if (startSafe(context, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
        }
        val lensUri = Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, lensUri)) return true
        return startSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun launchSongSearch(context: Context): Boolean {
        val musicSearch = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, musicSearch)) return true
        val voiceSearch = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, voiceSearch)) return true
        return startSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=hum+to+search")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openFile(context: Context, uri: Uri, mimeType: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return startSafe(context, intent)
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String): Boolean {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(share, "Share").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(context, chooser)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafe(context, intent)
    }

    fun openDefaultAssistantSettings(context: Context) {
        val intent = Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafe(context, intent)) {
            startSafe(
                context,
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun openAllFilesAccessSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafe(context, intent)) {
            startSafe(context, Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun startSafe(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: Throwable) {
        false
    }
}
