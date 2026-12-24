package com.portfolio.spotlight.data

import android.content.Context
import android.content.SharedPreferences
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SpotLightSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<SpotLightSettings> = _settings.asStateFlow()

    private fun readSettings(): SpotLightSettings {
        val migrationVersion = prefs.getInt(KEY_THEME_MIGRATION, 0)
        val storedFinish = prefs.getString(KEY_FINISH, null)
        val resolvedFinish = if (migrationVersion < CURRENT_THEME_MIGRATION) {
            val migrated = if (storedFinish == null || storedFinish == GlassFinish.AURORA.id) {
                GlassFinish.ESPRESSO
            } else {
                GlassFinish.fromId(storedFinish)
            }
            prefs.edit()
                .putString(KEY_FINISH, migrated.id)
                .putInt(KEY_THEME_MIGRATION, CURRENT_THEME_MIGRATION)
                .apply()
            migrated
        } else {
            GlassFinish.fromId(storedFinish)
        }

        return SpotLightSettings(
            finish = resolvedFinish,
            layoutStyle = LayoutStyle.fromId(prefs.getString(KEY_LAYOUT, LayoutStyle.TITANIUM_ISLAND.id)),
            filesEnabled = prefs.getBoolean(KEY_FILES_ENABLED, true),
            mediaEnabled = prefs.getBoolean(KEY_MEDIA_ENABLED, true),
            contactsEnabled = prefs.getBoolean(KEY_CONTACTS_ENABLED, true),
            clipboardSuggestionsEnabled = prefs.getBoolean(KEY_CLIPBOARD_SUGGESTIONS_ENABLED, false),
            autoOpenSingleApp = prefs.getBoolean(KEY_AUTO_OPEN_SINGLE_APP, true),
            aiProvider = AiProvider.fromId(prefs.getString(KEY_AI_PROVIDER, AiProvider.GEMINI.id)),
            searchProvider = SearchProvider.fromId(prefs.getString(KEY_SEARCH_PROVIDER, SearchProvider.GOOGLE.id)),
            showLensShortcut = prefs.getBoolean(KEY_SHOW_LENS, true),
            showSongShortcut = prefs.getBoolean(KEY_SHOW_SONG, true),
            showOffHomeFrequent = prefs.getBoolean(KEY_SHOW_OFF_HOME, true),
            homeScreenPackages = prefs.getStringSet(KEY_HOME_PACKAGES, emptySet())?.toSet() ?: emptySet(),
        )
    }

    fun update(transform: (SpotLightSettings) -> SpotLightSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_FINISH, next.finish.id)
            .putString(KEY_LAYOUT, next.layoutStyle.id)
            .putBoolean(KEY_FILES_ENABLED, next.filesEnabled)
            .putBoolean(KEY_MEDIA_ENABLED, next.mediaEnabled)
            .putBoolean(KEY_CONTACTS_ENABLED, next.contactsEnabled)
            .putBoolean(KEY_CLIPBOARD_SUGGESTIONS_ENABLED, next.clipboardSuggestionsEnabled)
            .putBoolean(KEY_AUTO_OPEN_SINGLE_APP, next.autoOpenSingleApp)
            .putString(KEY_AI_PROVIDER, next.aiProvider.id)
            .putString(KEY_SEARCH_PROVIDER, next.searchProvider.id)
            .putBoolean(KEY_SHOW_LENS, next.showLensShortcut)
            .putBoolean(KEY_SHOW_SONG, next.showSongShortcut)
            .putBoolean(KEY_SHOW_OFF_HOME, next.showOffHomeFrequent)
            .putStringSet(KEY_HOME_PACKAGES, next.homeScreenPackages)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "spotlight_settings"
        private const val KEY_THEME_MIGRATION = "theme_migration_version"
        private const val CURRENT_THEME_MIGRATION = 1
        private const val KEY_FINISH = "glass_finish"
        private const val KEY_LAYOUT = "layout_style"
        private const val KEY_FILES_ENABLED = "files_enabled"
        private const val KEY_MEDIA_ENABLED = "media_enabled"
        private const val KEY_CONTACTS_ENABLED = "contacts_enabled"
        private const val KEY_CLIPBOARD_SUGGESTIONS_ENABLED = "clipboard_suggestions_enabled"
        private const val KEY_AUTO_OPEN_SINGLE_APP = "auto_open_single_app"
        private const val KEY_AI_PROVIDER = "ai_provider"
        private const val KEY_SEARCH_PROVIDER = "search_provider"
        private const val KEY_SHOW_LENS = "show_lens"
        private const val KEY_SHOW_SONG = "show_song"
        private const val KEY_SHOW_OFF_HOME = "show_off_home"
        private const val KEY_HOME_PACKAGES = "home_packages"
    }
}
