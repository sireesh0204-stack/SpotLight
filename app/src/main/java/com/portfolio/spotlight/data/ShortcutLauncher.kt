package com.portfolio.spotlight.data

import android.app.SearchManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Process
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognizerIntent
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.ClipboardKind
import com.portfolio.spotlight.model.ClipboardSuggestion
import com.portfolio.spotlight.model.HardwareActionType
import com.portfolio.spotlight.model.SearchProvider
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ShortcutLauncher {

    internal const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
    internal const val GOOGLE_LENS_PACKAGE = "com.google.ar.lens"

    private val urlWithSchemeRegex = Regex(
        """^https?://[a-zA-Z0-9-]+(\.[a-zA-Z0-9-]+)+(:[0-9]{1,5})?(/[^\s]*)?$""",
        RegexOption.IGNORE_CASE,
    )
    private val bareDomainRegex = Regex(
        """^(?:www\.)?[a-zA-Z0-9-]{1,63}(?:\.[a-zA-Z0-9-]{1,63})*\.[a-zA-Z]{2,16}(?:/[^\s]*)?$""",
        RegexOption.IGNORE_CASE,
    )
    private val phoneRegex = Regex("""^\+?[\d\s\-()]{7,20}$""")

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
            return startSafe(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse(provider.baseUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, clean)
            setPackage(provider.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (shareIntent.resolveActivity(context.packageManager) != null && startSafe(context, shareIntent)) {
            return true
        }

        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val url = String.format(provider.webUrlTemplate, encoded)
        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchWebSearch(context: Context, provider: SearchProvider, query: String): Boolean {
        val clean = query.trim()
        val pm = context.packageManager
        if (clean.isEmpty()) {
            if (provider == SearchProvider.GOOGLE) {
                val mainSearch = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setClassName(GOOGLE_APP_PACKAGE, "$GOOGLE_APP_PACKAGE.SearchActivity")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (mainSearch.resolveActivity(pm) != null && startSafe(context, mainSearch)) {
                    return true
                }
                val globalSearch = Intent("android.search.action.GLOBAL_SEARCH").apply {
                    setPackage(GOOGLE_APP_PACKAGE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (globalSearch.resolveActivity(pm) != null && startSafe(context, globalSearch)) {
                    return true
                }
                pm.getLaunchIntentForPackage(GOOGLE_APP_PACKAGE)?.let {
                    if (startSafe(context, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
                }
                return startSafe(
                    context,
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }

            provider.packageName?.let { pkg ->
                pm.getLaunchIntentForPackage(pkg)?.let {
                    if (startSafe(context, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
                }
            }
            val homeUrl = provider.webUrlTemplate.substringBefore("?").ifBlank { "https://www.google.com/" }
            return startSafe(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse(homeUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        val encoded = URLEncoder.encode(clean, StandardCharsets.UTF_8.name())
        val url = String.format(provider.webUrlTemplate, encoded)
        if (provider == SearchProvider.GOOGLE) {
            val targetedWebSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                setPackage(GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (targetedWebSearch.resolveActivity(pm) != null && startSafe(context, targetedWebSearch)) {
                return true
            }
            val targetedSearch = Intent(Intent.ACTION_SEARCH).apply {
                setPackage(GOOGLE_APP_PACKAGE)
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (targetedSearch.resolveActivity(pm) != null && startSafe(context, targetedSearch)) {
                return true
            }
            val untargetedWebSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startSafe(context, untargetedWebSearch)) return true
            return startSafe(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            provider.packageName?.let { setPackage(it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, viewIntent)) return true

        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchStandaloneLensApp(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(GOOGLE_LENS_PACKAGE) ?: return false
        return startSafe(context, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchGoogleLens(context: Context): Boolean {
        if (launchStandaloneLensApp(context)) return true
        val pm = context.packageManager
        val lensUri = Uri.parse("googleapp://lens?lens_data=KAw")
        val targetedLens = Intent(Intent.ACTION_VIEW, lensUri).apply {
            setPackage(GOOGLE_APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targetedLens.resolveActivity(pm) != null && startSafe(context, targetedLens)) {
            return true
        }
        val untargetedLens = Intent(Intent.ACTION_VIEW, lensUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (untargetedLens.resolveActivity(pm) != null && startSafe(context, untargetedLens)) {
            return true
        }
        return startSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun launchVoiceSearch(context: Context): Boolean {
        val targetedVoiceSearch = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            setPackage(GOOGLE_APP_PACKAGE)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targetedVoiceSearch.resolveActivity(context.packageManager) != null && startSafe(context, targetedVoiceSearch)) {
            return true
        }
        val voiceSearch = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, voiceSearch)) return true
        val voiceAction = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, voiceAction)) return true
        return launchWebSearch(context, SearchProvider.GOOGLE, "")
    }

    fun launchSongSearch(context: Context): Boolean {
        val targetedMusicSearch = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").apply {
            setPackage(GOOGLE_APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (targetedMusicSearch.resolveActivity(context.packageManager) != null && startSafe(context, targetedMusicSearch)) {
            return true
        }
        val musicSearch = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, musicSearch)) return true
        return startSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=hum+to+search")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun findTorchCameraId(context: Context): String? {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun toggleFlashlight(context: Context, currentlyOn: Boolean): Boolean {
        val target = !currentlyOn
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return currentlyOn
        return try {
            val backCameraId = findTorchCameraId(context)
            if (backCameraId != null) {
                cameraManager.setTorchMode(backCameraId, target)
                target
            } else {
                currentlyOn
            }
        } catch (_: Throwable) {
            currentlyOn
        }
    }

    fun openHardwareSetting(context: Context, type: HardwareActionType) {
        val primary = when (type) {
            HardwareActionType.FLASHLIGHT -> return
            HardwareActionType.WIFI -> Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            HardwareActionType.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            HardwareActionType.HOTSPOT -> Intent("android.settings.TETHER_SETTINGS")
            HardwareActionType.DND -> Intent("android.settings.ZEN_MODE_SETTINGS")
            HardwareActionType.BRIGHTNESS -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            HardwareActionType.BATTERY -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
            HardwareActionType.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            HardwareActionType.SETTINGS -> Intent(Settings.ACTION_SETTINGS)
            HardwareActionType.STORAGE -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            HardwareActionType.DEVELOPER -> Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            HardwareActionType.AIRPLANE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            HardwareActionType.LOCATION -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            HardwareActionType.NFC -> Intent(Settings.ACTION_NFC_SETTINGS)
            HardwareActionType.APPS -> Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (!startSafe(context, primary)) {
            val fallback = when (type) {
                HardwareActionType.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
                HardwareActionType.HOTSPOT -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
                HardwareActionType.DND -> Intent(Settings.ACTION_SOUND_SETTINGS)
                HardwareActionType.DEVELOPER -> Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)
                HardwareActionType.APPS -> Intent(Settings.ACTION_APPLICATION_SETTINGS)
                else -> Intent(Settings.ACTION_SETTINGS)
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!startSafe(context, fallback)) {
                startSafe(context, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun startTimer(context: Context, seconds: Int, message: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "SpotLight Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, intent)) return true
        if (startSafe(context, Intent(AlarmClock.ACTION_SHOW_TIMERS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
        return openClockApp(context)
    }

    fun setAlarm(context: Context, hour: Int, minute: Int, message: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "SpotLight Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, intent)) return true
        if (startSafe(context, Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
        return openClockApp(context)
    }

    fun openClockApp(context: Context): Boolean {
        if (startSafe(context, Intent(AlarmClock.ACTION_SHOW_TIMERS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            return true
        }
        val clockPackages = listOf(
            "com.android.deskclock",
            "com.google.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.oneplus.deskclock",
            "com.coloros.alarmclock",
        )
        for (pkg in clockPackages) {
            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                if (startSafe(context, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
            }
        }
        return false
    }

    fun openNotesApp(context: Context): Boolean {
        val notePackages = listOf(
            "com.google.android.keep",
            "md.obsidian",
            "com.miui.notes",
            "com.samsung.android.app.notes",
        )
        for (pkg in notePackages) {
            context.packageManager.getLaunchIntentForPackage(pkg)?.let {
                if (startSafe(context, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) return true
            }
        }
        val appNotesIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory("android.intent.category.APP_NOTES")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(context, appNotesIntent)
    }

    fun dialNumber(context: Context, number: String): Boolean {
        val cleaned = number.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return false
        return startSafe(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openWhatsApp(context: Context, number: String): Boolean {
        val digits = number.filter { it.isDigit() }
        if (digits.isEmpty()) return false
        val url = "https://wa.me/$digits"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, intent)) return true
        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun sendSms(context: Context, number: String): Boolean {
        val cleaned = number.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return false
        return startSafe(context, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun saveQuickNote(context: Context, text: String): Boolean {
        val notePackages = listOf("com.google.android.keep", "md.obsidian", "com.miui.notes")
        for (pkg in notePackages) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null && startSafe(context, intent)) {
                return true
            }
        }
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            },
            "Save note",
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(context, chooser)
    }

    fun openUrl(context: Context, url: String): Boolean {
        val normalized = if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
            url
        } else {
            "https://$url"
        }
        return startSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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

    fun readClipboardSuggestion(context: Context): ClipboardSuggestion? {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            if (!clipboard.hasPrimaryClip()) return null
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                ?: return null
            classifyClipboardText(text)
        } catch (_: Throwable) {
            null
        }
    }

    internal fun classifyClipboardText(text: String): ClipboardSuggestion? {
        if (text.length < 3 || text.length > 240) return null
        val snippet = text.replace('\n', ' ').let {
            if (it.length > 36) it.take(36) + "…" else it
        }
        val kind = when {
            isLikelyUrl(text) -> ClipboardKind.URL
            phoneRegex.matches(text) && text.count { it.isDigit() } >= 7 -> ClipboardKind.PHONE
            else -> return null
        }
        return ClipboardSuggestion(rawText = text, displaySnippet = snippet, kind = kind)
    }

    internal fun isLikelyUrl(text: String): Boolean {
        if (text.any { it.isWhitespace() }) return false
        if (urlWithSchemeRegex.matches(text)) return true
        if (!bareDomainRegex.matches(text)) return false
        // Guard against version strings like "v0.1.7" or decimals like "12.34"
        val host = text.substringBefore('/')
        val tld = host.substringAfterLast('.')
        return tld.length >= 2 && tld.all { it.isLetter() }
    }

    fun readLocalIpv4Address(): String? {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList() ?: return null
            var fallback: String? = null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val addrs = iface.inetAddresses?.toList() ?: continue
                for (addr in addrs) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        val name = iface.name.orEmpty().lowercase()
                        if (name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("en")) {
                            return ip
                        }
                        if (fallback == null) fallback = ip
                    }
                }
            }
            fallback
        } catch (_: Throwable) {
            null
        }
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
