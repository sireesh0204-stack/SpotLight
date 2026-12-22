package com.portfolio.spotlight.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.portfolio.spotlight.data.AppRepository
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.data.SettingsRepository
import com.portfolio.spotlight.domain.AppSearchEngine
import com.portfolio.spotlight.domain.SmartAnswerEngine
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.MediaItem
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.model.SpotLightSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SpotLightUiState(
    val query: String = "",
    val activeScope: SearchScope = SearchScope.APPS,
    val isIslandExpanded: Boolean = false,
    val showSettings: Boolean = false,
    val showHomeAppPicker: Boolean = false,
    val settings: SpotLightSettings = SpotLightSettings(),
    val allApps: List<AppItem> = emptyList(),
    val offHomeApps: List<AppItem> = emptyList(),
    val matchedApps: List<AppItem> = emptyList(),
    val matchedFiles: List<FileItem> = emptyList(),
    val matchedMedia: List<MediaItem> = emptyList(),
    val isLoadingLazyScope: Boolean = false,
    val smartAnswer: SmartAnswer? = null,
    val tipSplitDivisor: Int = 2,
    val currencySwapped: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasAllFilesAccess: Boolean = false,
    val hasMediaPermission: Boolean = false,
    val copiedToast: String? = null,
)

class SpotLightViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val appRepo = AppRepository(application)
    val fileMediaRepo = FileMediaRepository(application)

    private val selfPackage = application.packageName
    private var refreshJob: Job? = null
    private var lazySearchJob: Job? = null
    private var toastJob: Job? = null

    private val _uiState = MutableStateFlow(
        SpotLightUiState(
            settings = settingsRepo.settings.value,
            hasUsageAccess = appRepo.hasUsageAccess(),
            hasAllFilesAccess = fileMediaRepo.hasAllFilesAccess(),
            hasMediaPermission = fileMediaRepo.hasMediaPermission(),
        )
    )
    val uiState: StateFlow<SpotLightUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { next ->
                _uiState.update { current ->
                    val validScope = when (current.activeScope) {
                        SearchScope.FILES -> if (next.filesEnabled) SearchScope.FILES else SearchScope.APPS
                        SearchScope.MEDIA -> if (next.mediaEnabled) SearchScope.MEDIA else SearchScope.APPS
                        SearchScope.APPS -> SearchScope.APPS
                    }
                    val offHome = AppSearchEngine.offHomeFrequentApps(
                        apps = current.allApps,
                        homePackages = next.homeScreenPackages,
                        selfPackage = selfPackage,
                        limit = 8,
                    )
                    current.copy(
                        settings = next,
                        activeScope = validScope,
                        offHomeApps = offHome,
                    )
                }
            }
        }
        refreshAppsAndPermissions()
    }

    fun refreshAppsAndPermissions() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val loaded = appRepo.loadApps()
            val usageOk = appRepo.hasUsageAccess()
            val filesOk = fileMediaRepo.hasAllFilesAccess()
            val mediaOk = fileMediaRepo.hasMediaPermission()

            _uiState.update { current ->
                val offHome = AppSearchEngine.offHomeFrequentApps(
                    apps = loaded,
                    homePackages = current.settings.homeScreenPackages,
                    selfPackage = selfPackage,
                    limit = 8,
                )
                val matched = AppSearchEngine.searchApps(loaded, current.query, limit = 8)
                current.copy(
                    allApps = loaded,
                    offHomeApps = offHome,
                    matchedApps = matched,
                    hasUsageAccess = usageOk,
                    hasAllFilesAccess = filesOk,
                    hasMediaPermission = mediaOk,
                )
            }
        }
    }

    fun resetForNewLaunch() {
        lazySearchJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                activeScope = SearchScope.APPS,
                isIslandExpanded = false,
                showSettings = false,
                showHomeAppPicker = false,
                matchedApps = emptyList(),
                matchedFiles = emptyList(),
                matchedMedia = emptyList(),
                isLoadingLazyScope = false,
                smartAnswer = null,
                currencySwapped = false,
            )
        }
        refreshAppsAndPermissions()
    }

    fun onQueryChange(newQuery: String) {
        lazySearchJob?.cancel()
        _uiState.update { current ->
            val matched = AppSearchEngine.searchApps(current.allApps, newQuery, limit = 8)
            val swapped = if (newQuery.isBlank()) false else current.currencySwapped
            val smart = SmartAnswerEngine.evaluate(
                rawQuery = newQuery,
                tipSplitDivisor = current.tipSplitDivisor,
                currencySwapped = swapped,
            )
            // Typing resets to Apps-only zero-latency search; Files/Media load strictly on tap
            current.copy(
                query = newQuery,
                activeScope = SearchScope.APPS,
                matchedApps = matched,
                matchedFiles = emptyList(),
                matchedMedia = emptyList(),
                isLoadingLazyScope = false,
                smartAnswer = smart,
                currencySwapped = swapped,
            )
        }
    }

    fun selectScope(scope: SearchScope) {
        val current = _uiState.value
        if (scope == SearchScope.FILES && !current.settings.filesEnabled) return
        if (scope == SearchScope.MEDIA && !current.settings.mediaEnabled) return

        lazySearchJob?.cancel()
        if (scope == SearchScope.APPS) {
            _uiState.update { it.copy(activeScope = SearchScope.APPS, isLoadingLazyScope = false) }
            return
        }

        val query = current.query.trim()
        _uiState.update {
            it.copy(
                activeScope = scope,
                isIslandExpanded = true,
                isLoadingLazyScope = query.isNotEmpty(),
            )
        }

        if (query.isEmpty()) return

        lazySearchJob = viewModelScope.launch {
            if (scope == SearchScope.FILES) {
                val files = fileMediaRepo.searchFiles(query)
                _uiState.update {
                    it.copy(matchedFiles = files, isLoadingLazyScope = false)
                }
            } else {
                val media = fileMediaRepo.searchMedia(query)
                _uiState.update {
                    it.copy(matchedMedia = media, isLoadingLazyScope = false)
                }
            }
        }
    }

    fun toggleIslandExpanded() {
        _uiState.update { it.copy(isIslandExpanded = !it.isIslandExpanded) }
    }

    fun setShowSettings(show: Boolean) {
        _uiState.update {
            it.copy(
                showSettings = show,
                showHomeAppPicker = if (!show) false else it.showHomeAppPicker,
            )
        }
    }

    fun setShowHomeAppPicker(show: Boolean) {
        _uiState.update { it.copy(showHomeAppPicker = show) }
    }

    fun setTipSplitDivisor(divisor: Int) {
        _uiState.update { current ->
            val smart = SmartAnswerEngine.evaluate(
                rawQuery = current.query,
                tipSplitDivisor = divisor,
                currencySwapped = current.currencySwapped,
            )
            current.copy(tipSplitDivisor = divisor, smartAnswer = smart)
        }
    }

    fun toggleCurrencySwap() {
        _uiState.update { current ->
            val nextSwap = !current.currencySwapped
            val smart = SmartAnswerEngine.evaluate(
                rawQuery = current.query,
                tipSplitDivisor = current.tipSplitDivisor,
                currencySwapped = nextSwap,
            )
            current.copy(currencySwapped = nextSwap, smartAnswer = smart)
        }
    }

    fun notifyCopied(label: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(copiedToast = "Copied $label") }
        toastJob = viewModelScope.launch {
            delay(1600)
            _uiState.update { it.copy(copiedToast = null) }
        }
    }

    // Settings mutations
    fun setFinish(finish: GlassFinish) = settingsRepo.update { it.copy(finish = finish) }
    fun setLayoutStyle(style: LayoutStyle) = settingsRepo.update { it.copy(layoutStyle = style) }
    fun setFilesEnabled(enabled: Boolean) = settingsRepo.update { it.copy(filesEnabled = enabled) }
    fun setMediaEnabled(enabled: Boolean) = settingsRepo.update { it.copy(mediaEnabled = enabled) }
    fun setAiProvider(provider: AiProvider) = settingsRepo.update { it.copy(aiProvider = provider) }
    fun setSearchProvider(provider: SearchProvider) = settingsRepo.update { it.copy(searchProvider = provider) }
    fun setShowLensShortcut(show: Boolean) = settingsRepo.update { it.copy(showLensShortcut = show) }
    fun setShowSongShortcut(show: Boolean) = settingsRepo.update { it.copy(showSongShortcut = show) }
    fun setShowOffHomeFrequent(show: Boolean) = settingsRepo.update { it.copy(showOffHomeFrequent = show) }

    fun toggleHomeExcludedPackage(packageName: String) {
        settingsRepo.update { current ->
            val next = current.homeScreenPackages.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            current.copy(homeScreenPackages = next)
        }
    }
}
