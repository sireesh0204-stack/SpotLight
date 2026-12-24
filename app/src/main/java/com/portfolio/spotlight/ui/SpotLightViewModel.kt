package com.portfolio.spotlight.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.portfolio.spotlight.data.AppRepository
import com.portfolio.spotlight.data.ContactRepository
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.data.FxRateRepository
import com.portfolio.spotlight.data.QuickNoteRepository
import com.portfolio.spotlight.data.SettingsRepository
import com.portfolio.spotlight.data.ShortcutLauncher
import com.portfolio.spotlight.domain.AppSearchEngine
import com.portfolio.spotlight.domain.SmartAnswerEngine
import com.portfolio.spotlight.model.AiProvider
import com.portfolio.spotlight.model.AppItem
import com.portfolio.spotlight.model.ClipboardSuggestion
import com.portfolio.spotlight.model.ContactItem
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.GlassFinish
import com.portfolio.spotlight.model.LayoutStyle
import com.portfolio.spotlight.model.MediaItem
import com.portfolio.spotlight.model.QuickNoteItem
import com.portfolio.spotlight.model.SearchProvider
import com.portfolio.spotlight.model.SearchScope
import com.portfolio.spotlight.model.SmartAnswer
import com.portfolio.spotlight.model.SpotLightSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SpotLightUiState(
    val query: String = "",
    val activeScope: SearchScope = SearchScope.APPS,
    val isIslandExpanded: Boolean = false,
    val showSettings: Boolean = false,
    val settings: SpotLightSettings = SpotLightSettings(),
    val allApps: List<AppItem> = emptyList(),
    val matchedApps: List<AppItem> = emptyList(),
    val matchedFiles: List<FileItem> = emptyList(),
    val matchedMedia: List<MediaItem> = emptyList(),
    val matchedContacts: List<ContactItem> = emptyList(),
    val savedNotes: List<QuickNoteItem> = emptyList(),
    val isLoadingLazyScope: Boolean = false,
    val smartAnswer: SmartAnswer? = null,
    val clipboardSuggestion: ClipboardSuggestion? = null,
    val tipSplitDivisor: Int = 2,
    val currencySwapped: Boolean = false,
    val torchEnabled: Boolean = false,
    val fxRatesLive: Boolean = false,
    val hasAllFilesAccess: Boolean = false,
    val hasMediaPermission: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val copiedToast: String? = null,
)

class SpotLightViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val appRepo = AppRepository.getInstance(application)
    private val fxRepo = FxRateRepository(application)
    private val contactRepo = ContactRepository.getInstance(application)
    private val quickNoteRepo = QuickNoteRepository(application)
    val fileMediaRepo = FileMediaRepository.getInstance(application)

    private var refreshJob: Job? = null
    private var lazySearchJob: Job? = null
    private var contactSearchJob: Job? = null
    private var autoLaunchJob: Job? = null
    private var toastJob: Job? = null

    private val _autoLaunchEvents = MutableSharedFlow<AppItem>(extraBufferCapacity = 1)
    val autoLaunchEvents: SharedFlow<AppItem> = _autoLaunchEvents.asSharedFlow()

    private var fxRates: Map<String, Double>
    private var fxLive: Boolean

    private val _uiState: MutableStateFlow<SpotLightUiState>
    val uiState: StateFlow<SpotLightUiState>

    init {
        val (cachedRates, cachedLive) = fxRepo.getCachedRates()
        fxRates = cachedRates
        fxLive = cachedLive

        val initialSettings = settingsRepo.settings.value
        val cachedApps = appRepo.getCachedApps()

        _uiState = MutableStateFlow(
            SpotLightUiState(
                settings = initialSettings,
                allApps = cachedApps,
                savedNotes = quickNoteRepo.notes.value,
                fxRatesLive = cachedLive,
                hasAllFilesAccess = fileMediaRepo.hasAllFilesAccess(),
                hasMediaPermission = fileMediaRepo.hasMediaPermission(),
                hasContactsPermission = contactRepo.hasContactsPermission(),
                hasOverlayPermission = ShortcutLauncher.canDrawOverlays(application),
            )
        )
        uiState = _uiState.asStateFlow()

        viewModelScope.launch {
            appRepo.appsFlow.collect { loaded ->
                if (loaded.isEmpty()) return@collect
                _uiState.update { current ->
                    if (loaded === current.allApps) return@update current
                    val matched = if (current.query.isBlank()) {
                        emptyList()
                    } else {
                        AppSearchEngine.searchApps(loaded, current.query, limit = 8)
                    }
                    current.copy(
                        allApps = loaded,
                        matchedApps = matched,
                    )
                }
            }
        }

        viewModelScope.launch {
            settingsRepo.settings.collect { next ->
                _uiState.update { current ->
                    val validScope = when (current.activeScope) {
                        SearchScope.FILES -> if (next.filesEnabled) SearchScope.FILES else SearchScope.APPS
                        SearchScope.MEDIA -> if (next.mediaEnabled) SearchScope.MEDIA else SearchScope.APPS
                        SearchScope.APPS -> SearchScope.APPS
                    }
                    current.copy(
                        settings = next,
                        activeScope = validScope,
                        matchedContacts = if (next.contactsEnabled) current.matchedContacts else emptyList(),
                        clipboardSuggestion = if (next.clipboardSuggestionsEnabled) current.clipboardSuggestion else null,
                    )
                }
            }
        }

        viewModelScope.launch {
            quickNoteRepo.notes.collect { notes ->
                _uiState.update { it.copy(savedNotes = notes) }
            }
        }

        // Background FX sync (non-blocking, silently keeps cached/ref rates on offline)
        viewModelScope.launch {
            fxRepo.refreshIfStale()?.let { (updated, isLive) ->
                fxRates = updated
                fxLive = isLive
                _uiState.update { current ->
                    val refreshedAnswer = evaluateSmart(current.query, current.tipSplitDivisor, current.currencySwapped, current.torchEnabled)
                    current.copy(fxRatesLive = isLive, smartAnswer = refreshedAnswer)
                }
            }
        }

        refreshAppsAndPermissions(forceReloadApps = false)
    }

    fun refreshAppsAndPermissions(forceReloadApps: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val loaded = appRepo.loadApps(forceRefresh = forceReloadApps)
            val (filesOk, mediaOk, contactsOk, overlayOk) = withContext(Dispatchers.Default) {
                Quadruple(
                    fileMediaRepo.hasAllFilesAccess(),
                    fileMediaRepo.hasMediaPermission(),
                    contactRepo.hasContactsPermission(),
                    ShortcutLauncher.canDrawOverlays(getApplication()),
                )
            }
            if (contactsOk && !contactRepo.hasCachedContacts()) {
                launch(Dispatchers.IO) { contactRepo.warmUp() }
            }

            _uiState.update { current ->
                val appsUnchanged = loaded === current.allApps
                val permsUnchanged = filesOk == current.hasAllFilesAccess &&
                    mediaOk == current.hasMediaPermission &&
                    contactsOk == current.hasContactsPermission &&
                    overlayOk == current.hasOverlayPermission
                if (appsUnchanged && permsUnchanged) {
                    return@update current
                }
                val matched = if (appsUnchanged) {
                    current.matchedApps
                } else {
                    AppSearchEngine.searchApps(loaded, current.query, limit = 8)
                }
                current.copy(
                    allApps = loaded,
                    matchedApps = matched,
                    hasAllFilesAccess = filesOk,
                    hasMediaPermission = mediaOk,
                    hasContactsPermission = contactsOk,
                    hasOverlayPermission = overlayOk,
                )
            }
        }
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun resetForNewLaunch() {
        lazySearchJob?.cancel()
        contactSearchJob?.cancel()
        autoLaunchJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                activeScope = SearchScope.APPS,
                isIslandExpanded = false,
                showSettings = false,
                matchedApps = emptyList(),
                matchedFiles = emptyList(),
                matchedMedia = emptyList(),
                matchedContacts = emptyList(),
                isLoadingLazyScope = false,
                smartAnswer = null,
                currencySwapped = false,
            )
        }
    }

    fun onQueryChange(newQuery: String) {
        val previousQuery = _uiState.value.query
        val isTypingForward = newQuery.length >= previousQuery.length
        lazySearchJob?.cancel()
        contactSearchJob?.cancel()
        autoLaunchJob?.cancel()

        val snapshot = _uiState.value
        val trimmed = newQuery.trim()
        val searchResult = AppSearchEngine.searchAppsWithAutoCandidate(snapshot.allApps, newQuery, limit = 8)
        val contactsEligible = trimmed.length >= 2 && snapshot.settings.contactsEnabled && snapshot.hasContactsPermission
        val cachedContactHits = if (contactsEligible && contactRepo.hasCachedContacts()) {
            contactRepo.searchCachedContacts(trimmed, limit = 3)
        } else {
            emptyList()
        }

        _uiState.update { current ->
            val swapped = if (newQuery.isBlank()) false else current.currencySwapped
            val smart = evaluateSmart(newQuery, current.tipSplitDivisor, swapped, current.torchEnabled)
            current.copy(
                query = newQuery,
                activeScope = SearchScope.APPS,
                matchedApps = searchResult.matches,
                matchedFiles = emptyList(),
                matchedMedia = emptyList(),
                matchedContacts = if (contactsEligible) cachedContactHits else emptyList(),
                isLoadingLazyScope = false,
                smartAnswer = smart,
                currencySwapped = swapped,
            )
        }

        val current = _uiState.value
        if (contactsEligible && !contactRepo.hasCachedContacts()) {
            contactSearchJob = viewModelScope.launch {
                val contacts = contactRepo.searchContacts(trimmed, limit = 3)
                if (_uiState.value.query.trim() == trimmed) {
                    _uiState.update { it.copy(matchedContacts = contacts) }
                }
            }
        }

        if (isTypingForward &&
            current.settings.autoOpenSingleApp &&
            current.activeScope == SearchScope.APPS &&
            !current.showSettings &&
            current.smartAnswer == null &&
            !newQuery.endsWith(' ')
        ) {
            val candidate = searchResult.autoLaunchCandidate
            if (candidate != null) {
                autoLaunchJob = viewModelScope.launch {
                    delay(150L)
                    val latest = _uiState.value
                    if (latest.query == newQuery &&
                        latest.settings.autoOpenSingleApp &&
                        latest.activeScope == SearchScope.APPS &&
                        !latest.showSettings &&
                        latest.smartAnswer == null &&
                        latest.matchedContacts.isEmpty() &&
                        latest.matchedApps.size == 1 &&
                        latest.matchedApps.first().stableKey == candidate.stableKey
                    ) {
                        _autoLaunchEvents.tryEmit(candidate)
                    }
                }
            }
        }
    }

    fun selectScope(scope: SearchScope) {
        val current = _uiState.value
        if (scope == SearchScope.FILES && !current.settings.filesEnabled) return
        if (scope == SearchScope.MEDIA && !current.settings.mediaEnabled) return

        lazySearchJob?.cancel()
        autoLaunchJob?.cancel()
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
        if (show) autoLaunchJob?.cancel()
        _uiState.update { it.copy(showSettings = show) }
    }

    fun setTipSplitDivisor(divisor: Int) {
        _uiState.update { current ->
            val smart = evaluateSmart(current.query, divisor, current.currencySwapped, current.torchEnabled)
            current.copy(tipSplitDivisor = divisor, smartAnswer = smart)
        }
    }

    fun toggleCurrencySwap() {
        _uiState.update { current ->
            val nextSwap = !current.currencySwapped
            val smart = evaluateSmart(current.query, current.tipSplitDivisor, nextSwap, current.torchEnabled)
            current.copy(currencySwapped = nextSwap, smartAnswer = smart)
        }
    }

    fun setTorchEnabled(enabled: Boolean) {
        _uiState.update { current ->
            val smart = evaluateSmart(current.query, current.tipSplitDivisor, current.currencySwapped, enabled)
            current.copy(torchEnabled = enabled, smartAnswer = smart)
        }
    }

    fun updateClipboard(suggestion: ClipboardSuggestion?) {
        if (!_uiState.value.settings.clipboardSuggestionsEnabled) {
            _uiState.update { it.copy(clipboardSuggestion = null) }
            return
        }
        _uiState.update { it.copy(clipboardSuggestion = suggestion) }
    }

    fun dismissClipboard() {
        _uiState.update { it.copy(clipboardSuggestion = null) }
    }

    fun saveLocalQuickNote(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        quickNoteRepo.addNote(clean)
        onQueryChange("notes")
        showToast("Saved note")
    }

    fun deleteLocalQuickNote(id: String) {
        quickNoteRepo.deleteNote(id)
    }

    fun notifyCopied(label: String) {
        showToast("Copied $label")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(copiedToast = message) }
        toastJob = viewModelScope.launch {
            delay(1600)
            _uiState.update { it.copy(copiedToast = null) }
        }
    }

    private fun evaluateSmart(
        query: String,
        tipSplitDivisor: Int,
        currencySwapped: Boolean,
        torchEnabled: Boolean,
    ): SmartAnswer? = SmartAnswerEngine.evaluate(
        rawQuery = query,
        tipSplitDivisor = tipSplitDivisor,
        currencySwapped = currencySwapped,
        rates = fxRates,
        ratesLive = fxLive,
        torchEnabled = torchEnabled,
    )

    // Settings mutations
    fun setFinish(finish: GlassFinish) = settingsRepo.update { it.copy(finish = finish) }
    fun setLayoutStyle(style: LayoutStyle) = settingsRepo.update { it.copy(layoutStyle = style) }
    fun setFilesEnabled(enabled: Boolean) = settingsRepo.update { it.copy(filesEnabled = enabled) }
    fun setMediaEnabled(enabled: Boolean) = settingsRepo.update { it.copy(mediaEnabled = enabled) }
    fun setContactsEnabled(enabled: Boolean) = settingsRepo.update { it.copy(contactsEnabled = enabled) }
    fun setClipboardSuggestionsEnabled(enabled: Boolean) {
        settingsRepo.update { it.copy(clipboardSuggestionsEnabled = enabled) }
        if (!enabled) {
            _uiState.update { it.copy(clipboardSuggestion = null) }
        }
    }
    fun setAutoOpenSingleApp(enabled: Boolean) {
        settingsRepo.update { it.copy(autoOpenSingleApp = enabled) }
        if (!enabled) autoLaunchJob?.cancel()
    }
    fun setAiProvider(provider: AiProvider) = settingsRepo.update { it.copy(aiProvider = provider) }
    fun setSearchProvider(provider: SearchProvider) = settingsRepo.update { it.copy(searchProvider = provider) }
    fun setShowLensShortcut(show: Boolean) = settingsRepo.update { it.copy(showLensShortcut = show) }
    fun setShowSongShortcut(show: Boolean) = settingsRepo.update { it.copy(showSongShortcut = show) }
}
