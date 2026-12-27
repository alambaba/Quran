package com.example.viewmodel
import com.example.data.SindhiDiacriticHelper
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import com.example.ai.GeminiChatMessage
import com.example.ai.GeminiUiState
import com.example.ai.QuranAiAssistant
import com.example.data.MissingElevenLabsKeyException
import com.example.data.QuranRepository
import com.example.data.SurahCatalog
import com.example.data.local.DownloadedSurahEntity
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.DownloadState
import com.example.model.ElevenLabsDefaults
import com.example.model.ElevenLabsModelOption
import com.example.model.ElevenLabsVoice
import com.example.model.FavoriteAyahQuickItem
import com.example.model.FavoriteRecitation
import com.example.model.PlaybackUiState
import com.example.model.QuranDuaItem
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
import com.example.model.Reciter
import com.example.model.ReciterAudioSegment
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.player.QuranPlaybackController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeTab(val titleSindhi: String) {
    DISCOVER("تلاوت"),
    SEARCH("ڳولا"),
    FAVORITES("پسنديده"),
    DOWNLOADS("آف لائن"),
}

class QuranViewModel(
    private val currentUserId: String,
    private val quranRepository: QuranRepository,
    private val playbackController: QuranPlaybackController,
) : ViewModel() {

    private val _reciters =
        MutableStateFlow(SurahCatalog.famousFallbackReciters)
    val reciters: StateFlow<List<Reciter>> = _reciters.asStateFlow()

    private val _selectedReciter =
        MutableStateFlow(
            quranRepository.getLastReciterId()?.let { savedId ->
                _reciters.value.firstOrNull { it.id == savedId }
            } ?: _reciters.value.first()
        )
    val selectedReciter: StateFlow<Reciter> = _selectedReciter.asStateFlow()

    private val _selectedSurah =
        MutableStateFlow(
            SurahCatalog.findSurah(quranRepository.getLastSurahNumber() ?: 1)
        )
    val selectedSurah: StateFlow<SurahInfo> = _selectedSurah.asStateFlow()

    private val _selectedLanguage =
        MutableStateFlow(quranRepository.getPreferredLanguage())
    val selectedLanguage: StateFlow<TranslationLanguage> =
        _selectedLanguage.asStateFlow()

    private val _audioMode =
        MutableStateFlow(quranRepository.getAudioMode())
    val audioMode: StateFlow<AudioTranslationMode> = _audioMode.asStateFlow()

    private val _readerDisplayMode =
        MutableStateFlow(quranRepository.getReaderDisplayMode())
    val readerDisplayMode: StateFlow<ReaderDisplayMode> =
        _readerDisplayMode.asStateFlow()

    private val _wordByWordEnabled =
        MutableStateFlow(false)
    val wordByWordEnabled: StateFlow<Boolean> = _wordByWordEnabled.asStateFlow()

    private val _autoFitFontEnabled =
        MutableStateFlow(quranRepository.isAutoFitFontEnabled())
    val autoFitFontEnabled: StateFlow<Boolean> =
        _autoFitFontEnabled.asStateFlow()

    private val _isImmersiveFullScreen = MutableStateFlow(false)
    val isImmersiveFullScreen: StateFlow<Boolean> =
        _isImmersiveFullScreen.asStateFlow()

    private val _autoPhaseFullScreenEnabled =
        MutableStateFlow(quranRepository.isAutoPhaseFullScreenEnabled())
    val autoPhaseFullScreenEnabled: StateFlow<Boolean> =
        _autoPhaseFullScreenEnabled.asStateFlow()

    private val _autoScrollEnabled = MutableStateFlow(true)
    val autoScrollEnabled: StateFlow<Boolean> =
        _autoScrollEnabled.asStateFlow()

    private val _offScreenPlayEnabled =
        MutableStateFlow(quranRepository.isOffScreenPlayEnabled())
    val offScreenPlayEnabled: StateFlow<Boolean> =
        _offScreenPlayEnabled.asStateFlow()

    private val _isAudioMuted =
        MutableStateFlow(quranRepository.isAudioMuted())
    val isAudioMuted: StateFlow<Boolean> =
        _isAudioMuted.asStateFlow()

    private val _useElevenLabsForSindhi =
        MutableStateFlow(quranRepository.isUseElevenLabsForSindhi())
    val useElevenLabsForSindhi: StateFlow<Boolean> =
        _useElevenLabsForSindhi.asStateFlow()

    private val _selectedElevenLabsVoiceId =
        MutableStateFlow(quranRepository.getSelectedElevenLabsVoiceId())
    val selectedElevenLabsVoiceId: StateFlow<String> =
        _selectedElevenLabsVoiceId.asStateFlow()

    private val _selectedElevenLabsModel =
        MutableStateFlow(
            ElevenLabsModelOption.fromId(
                quranRepository.getSelectedElevenLabsModelId()
            )
        )
    val selectedElevenLabsModel: StateFlow<ElevenLabsModelOption> =
        _selectedElevenLabsModel.asStateFlow()

    private val _elevenLabsVoices =
        MutableStateFlow(
            (quranRepository.getCustomElevenLabsVoices() + ElevenLabsDefaults.builtInVoices)
                .distinctBy { it.voiceId }
        )
    val elevenLabsVoices: StateFlow<List<ElevenLabsVoice>> =
        _elevenLabsVoices.asStateFlow()

    private val quranAiAssistant = QuranAiAssistant(quranRepository.appContext)
    private val _geminiMessages = MutableStateFlow<List<GeminiChatMessage>>(emptyList())
    val geminiMessages: StateFlow<List<GeminiChatMessage>> = _geminiMessages.asStateFlow()

    private val _geminiState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val geminiState: StateFlow<GeminiUiState> = _geminiState.asStateFlow()

    private val _geminiTargetAyah = MutableStateFlow<AyahItem?>(null)
    val geminiTargetAyah: StateFlow<AyahItem?> = _geminiTargetAyah.asStateFlow()

    private var geminiJob: Job? = null

    private val _isTestingVoice = MutableStateFlow(false)
    val isTestingVoice: StateFlow<Boolean> = _isTestingVoice.asStateFlow()

    private val _voiceTestFeedback = MutableStateFlow<Pair<Boolean, String>?>(null)
    val voiceTestFeedback: StateFlow<Pair<Boolean, String>?> = _voiceTestFeedback.asStateFlow()

    private val _hasElevenLabsApiKey =
        MutableStateFlow(quranRepository.hasElevenLabsApiKey())
    val hasElevenLabsApiKeyState: StateFlow<Boolean> =
        _hasElevenLabsApiKey.asStateFlow()

    private val _maskedUserElevenLabsApiKey =
        MutableStateFlow(quranRepository.getMaskedUserElevenLabsApiKey())
    val maskedUserElevenLabsApiKey: StateFlow<String> =
        _maskedUserElevenLabsApiKey.asStateFlow()

    val hasBundledElevenLabsApiKey: Boolean
        get() = quranRepository.hasBundledElevenLabsApiKey()

    val hasElevenLabsApiKey: Boolean
        get() = quranRepository.hasElevenLabsApiKey()

    private val _useUrduAudioTrack = MutableStateFlow(false)
    val useUrduAudioTrack: StateFlow<Boolean> =
        _useUrduAudioTrack.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTab = MutableStateFlow(HomeTab.DISCOVER)
    val activeTab: StateFlow<HomeTab> = _activeTab.asStateFlow()

    private val _isQuranHubExpanded = MutableStateFlow(false)
    val isQuranHubExpanded: StateFlow<Boolean> =
        _isQuranHubExpanded.asStateFlow()

    private val _isTranslationSheetOpen = MutableStateFlow(false)
    val isTranslationSheetOpen: StateFlow<Boolean> =
        _isTranslationSheetOpen.asStateFlow()

    private val _readerFontSizeSp = MutableStateFlow(quranRepository.getReaderFontSizeSp())
    val readerFontSizeSp: StateFlow<Int> = _readerFontSizeSp.asStateFlow()

    private val _ayahsState =
        MutableStateFlow<UiState<List<AyahItem>>>(UiState.Loading)
    val ayahsState: StateFlow<UiState<List<AyahItem>>> =
        _ayahsState.asStateFlow()

    private val _downloadStates =
        MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadState>> =
        _downloadStates.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val downloads: StateFlow<List<DownloadedSurahEntity>> =
        quranRepository
            .observeDownloadedSurahs()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    private val _pendingTargetAyah = MutableStateFlow<Int?>(null)
    val pendingTargetAyah: StateFlow<Int?> =
        _pendingTargetAyah.asStateFlow()

    private val _currentReaderAyah = MutableStateFlow(1)
    val currentReaderAyah: StateFlow<Int> = _currentReaderAyah.asStateFlow()

    private var debouncedResumeSaveJob: Job? = null
    private var lastSavedResumeKey: String? = null
    private var hasManualSurahSelectionThisSession: Boolean = false
    private var hasManualReciterSelectionThisSession: Boolean = false
    private var loadingSurahNumber: Int? = null
    private var loadSurahJob: Job? = null
    private var playSpecificJob: Job? = null
    private var wordEnrichmentJob: Job? = null
    private var autoCacheAudioJob: Job? = null

    val bookmarksState: StateFlow<UiState<List<RecitationBookmark>>> =
        quranRepository
            .observeLocalBookmarks()
            .map<List<RecitationBookmark>, UiState<List<RecitationBookmark>>> { localList ->
                UiState.Success(
                    localList.sortedByDescending {
                        it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                    }
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val resumeBookmark: StateFlow<RecitationBookmark?> =
        bookmarksState
            .map { state ->
                val list = (state as? UiState.Success)?.data.orEmpty()

                list.firstOrNull {
                    it.id == RecitationBookmark.RESUME_DOC_ID ||
                        it.bookmarkType == RecitationBookmark.TYPE_RESUME
                } ?: list.firstOrNull()
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null,
            )

    val favoritesState: StateFlow<UiState<List<FavoriteRecitation>>> =
        quranRepository
            .observeLocalFavorites()
            .map<List<FavoriteRecitation>, UiState<List<FavoriteRecitation>>> { localList ->
                UiState.Success(
                    localList.sortedByDescending { it.createdAt?.seconds ?: 0L }
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val favoriteQuickSurahs: StateFlow<List<SurahInfo>> =
        combine(
            quranRepository.observePinnedFavoriteSurahs(),
            favoritesState,
        ) { pinnedNums, favUi ->
            val favNums =
                (favUi as? UiState.Success)?.data
                    ?.mapNotNull { it.surahNumber.toInt().takeIf { n -> n in 1..114 } }
                    .orEmpty()
            (pinnedNums + favNums)
                .distinct()
                .map { SurahCatalog.findSurah(it) }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = listOf(1, 18, 36, 55, 67, 112).map { SurahCatalog.findSurah(it) },
            )

    private val resolvedAyahSnippets =
        MutableStateFlow<Map<Pair<Int, Int>, FavoriteAyahQuickItem>>(emptyMap())

    val favoriteAyahSlideItems: StateFlow<List<FavoriteAyahQuickItem>> =
        combine(
            quranRepository.observeLocalFavoriteAyahItems(),
            bookmarksState,
            resolvedAyahSnippets,
        ) { pinnedItems, bookmarksUi, resolvedMap ->
            val savedBookmarks =
                (bookmarksUi as? UiState.Success)?.data.orEmpty()
                    .filter {
                        it.bookmarkType != RecitationBookmark.TYPE_RESUME &&
                            it.id != RecitationBookmark.RESUME_DOC_ID
                    }

            val bookmarkMap =
                savedBookmarks.associateBy {
                    val sNum = it.surahNumber.toInt().coerceIn(1, 114)
                    val maxAyah = SurahCatalog.findSurah(sNum).ayahCount
                    val aNum = it.ayahNumber.toInt().coerceIn(1, maxAyah)
                    sNum to aNum
                }

            val pinnedMap = pinnedItems.associateBy { it.surahNumber to it.ayahNumber }
            val orderedKeys = (pinnedItems.map { it.surahNumber to it.ayahNumber } + bookmarkMap.keys).distinct()
            orderedKeys.map { key ->
                val (sNum, aNum) = key
                val surah = SurahCatalog.findSurah(sNum)
                val bookmark = bookmarkMap[key]
                val pinned = pinnedMap[key]
                val resolved = resolvedMap[key]
                val starter = quranRepository.starterFavoriteAyahPreset(sNum, aNum)
                FavoriteAyahQuickItem(
                    surahNumber = sNum,
                    ayahNumber = aNum,
                    arabicSnippet =
                        resolved?.arabicSnippet
                            ?: pinned?.arabicSnippet?.takeIf { it.isNotBlank() }
                            ?: starter?.arabicSnippet
                            ?: bookmark?.ayahSnippet?.takeIf { it.isNotBlank() }
                            ?: "${surah.nameArabic} • آيت $aNum",
                    sindhiSnippet = resolved?.sindhiSnippet ?: pinned?.sindhiSnippet ?: starter?.sindhiSnippet,
                    urduSnippet = resolved?.urduSnippet ?: pinned?.urduSnippet ?: starter?.urduSnippet,
                    englishSnippet = resolved?.englishSnippet ?: pinned?.englishSnippet ?: starter?.englishSnippet,
                    isFromBookmark = bookmark != null,
                )
            }
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue =
                    listOf(2 to 255, 1 to 1, 2 to 286, 55 to 13, 94 to 5, 112 to 1).map { (s, a) ->
                        quranRepository.starterFavoriteAyahPreset(s, a)
                            ?: FavoriteAyahQuickItem(
                                surahNumber = s,
                                ayahNumber = a,
                                arabicSnippet = "${SurahCatalog.findSurah(s).nameArabic} • آيت $a",
                            )
                    },
            )

    init {
        SindhiDiacriticHelper.SpeechSettings.mode = quranRepository.getSindhiSpeechMode()
        SindhiDiacriticHelper.SpeechSettings.overrides =
            SindhiDiacriticHelper.SpeechSettings.parseOverrides(quranRepository.getSindhiSpeechOverrides())
        com.example.ui.theme.FontScript.entries.forEach { script ->
            val def = when (script) {
                com.example.ui.theme.FontScript.ARABIC -> com.example.ui.theme.AppFontChoice.AMIRI
                com.example.ui.theme.FontScript.URDU -> com.example.ui.theme.AppFontChoice.NASTALIQ
                com.example.ui.theme.FontScript.SINDHI -> com.example.ui.theme.AppFontChoice.NASKH
                com.example.ui.theme.FontScript.ENGLISH -> com.example.ui.theme.AppFontChoice.SYSTEM
            }
            com.example.ui.theme.ReaderFontPrefs.set(
                script,
                com.example.ui.theme.AppFontChoice.fromKey(
                    quranRepository.getFontChoiceKey(script.name),
                    def,
                ),
            )
        }
        playbackController.connect()
        loadReciters()
        loadSurahAyahs(_selectedSurah.value.number)
        observePlaybackPositionForBookmark()
        observeAndResolveFavoriteAyahSnippets()
    }

    private fun observeAndResolveFavoriteAyahSnippets() {
        viewModelScope.launch {
            val attemptedKeys = mutableSetOf<Pair<Int, Int>>()
            val inFlightKeys = mutableSetOf<Pair<Int, Int>>()
            favoriteAyahSlideItems.collect { items ->
                items.forEach { item ->
                    val key = item.surahNumber to item.ayahNumber
                    val alreadyHasTranslations =
                        resolvedAyahSnippets.value.containsKey(key) ||
                            (!item.sindhiSnippet.isNullOrBlank() &&
                                !item.urduSnippet.isNullOrBlank() &&
                                !item.englishSnippet.isNullOrBlank())
                    if (!alreadyHasTranslations && key !in attemptedKeys && inFlightKeys.add(key)) {
                        launch {
                            try {
                                val resolved =
                                    quranRepository.resolveFavoriteAyahSnippet(
                                        item.surahNumber,
                                        item.ayahNumber,
                                    )
                                if (resolved != null) {
                                    resolvedAyahSnippets.update { current ->
                                        current + (key to resolved)
                                    }
                                }
                            } finally {
                                inFlightKeys.remove(key)
                                attemptedKeys.add(key)
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observePlaybackPositionForBookmark() {

        viewModelScope.launch {
            playbackState
                .map { state ->
                    val s = state.surah
                    val ayahNum = state.currentAyahNumber

                    if (state.isVisible && s != null &&
                        ayahNum != null && ayahNum >= 1
                    ) {
                        Triple(
                            s,
                            ayahNum,
                            state.reciter ?: _selectedReciter.value
                        )
                    } else {
                        null
                    }
                }
                .distinctUntilChanged()
                .debounce(1500L)
                .collect { entry ->
                    if (entry != null) {
                        val (surah, ayahNum, reciter) = entry
                        val snippet = findAyahSnippet(surah.number, ayahNum)

                        saveResumeBookmarkInternal(
                            surah = surah,
                            ayahNumber = ayahNum,
                            ayahSnippet = snippet,
                            reciter = reciter,
                            language = _selectedLanguage.value,
                        )
                    }
                }
        }
    }

    private fun loadReciters() {
        viewModelScope.launch {
            val list = quranRepository.fetchReciters()
            _reciters.value = list
            if (!hasManualReciterSelectionThisSession) {
                val targetId = quranRepository.getLastReciterId() ?: _selectedReciter.value.id
                val match = list.firstOrNull { it.id == targetId }
                if (match != null) {
                    _selectedReciter.value = match
                }
            }
        }
    }

    fun createTempLocalQariRecordingFile(): File =
        quranRepository.createTempLocalQariRecordingFile()

    suspend fun importLocalQariAudioFromUri(uri: Uri): Result<File> =
        quranRepository.importAudioUriToTempFile(uri)

    fun saveLocalQariRecording(
        qariName: String,
        countryOrCity: String,
        surahNumber: Int,
        ayahNumber: Int?,
        audioFile: File,
        onCompleted: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result =
                quranRepository.saveLocalQariRecording(
                    qariName = qariName,
                    countryOrCity = countryOrCity,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    sourceAudioFile = audioFile,
                )
            result
                .onSuccess { savedReciter ->
                    val locals = quranRepository.getLocalCustomReciters()
                    val remoteOrCurated =
                        _reciters.value.filterNot { it.isLocalCustom || it.id.startsWith("local_qari_") }
                    _reciters.value = locals + remoteOrCurated
                    _selectedReciter.value = savedReciter
                    hasManualReciterSelectionThisSession = true
                    _statusMessage.value = "مقامي قاري \"${savedReciter.name}\" محفوظ ٿي ويو"
                    onCompleted(true)
                }
                .onFailure { err ->
                    _statusMessage.value =
                        err.localizedMessage ?: "مقامي قاري محفوظ نه ٿي سگهيو"
                    onCompleted(false)
                }
        }
    }

    fun deleteLocalQari(reciter: Reciter) {
        if (!reciter.isLocalCustom && !reciter.id.startsWith("local_qari_")) return
        viewModelScope.launch {
            quranRepository.deleteLocalQari(reciter.id)
            val updated = _reciters.value.filterNot { it.id == reciter.id }
            _reciters.value = updated
            if (_selectedReciter.value.id == reciter.id) {
                val fallback = updated.firstOrNull() ?: SurahCatalog.famousFallbackReciters.first()
                _selectedReciter.value = fallback
            }
            _statusMessage.value = "مقامي قاري \"${reciter.name}\" هٽايو ويو"
        }
    }

    fun loadSurahAyahs(surahNumber: Int) {
        loadSurahJob?.cancel()
        wordEnrichmentJob?.cancel()
        loadingSurahNumber = surahNumber
        if (_selectedSurah.value.number == surahNumber) {
            _ayahsState.value = UiState.Loading
        }
        val expectedCount = SurahCatalog.findSurah(surahNumber).ayahCount
        val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surahNumber, 1)
        loadSurahJob = viewModelScope.launch {
            if (_selectedSurah.value.number == surahNumber) {
                _ayahsState.value = UiState.Loading
            }

            val result = quranRepository.fetchSurahAyahs(surahNumber)

            result
                .onSuccess { ayahs ->
                    val isValidSurahPayload =
                        ayahs.size == expectedCount &&
                            ayahs.firstOrNull()?.globalNumber == expectedFirstGlobal
                    if (_selectedSurah.value.number == surahNumber) {
                        if (isValidSurahPayload) {
                            _ayahsState.value = UiState.Success(quranRepository.applyStoredHarakat(surahNumber, ayahs))
                        } else {
                            _ayahsState.value =
                                UiState.Error("سورة جا آيت مڪمل نه مليا، مهرباني ڪري ٻيهر ڪوشش ڪريو")
                        }
                    }
                    val curPlayback = playbackState.value
                    if (isValidSurahPayload && curPlayback.isVisible && curPlayback.surah?.number == surahNumber) {
                        playbackController.updateSurahAyahsMetadata(surahNumber, ayahs)
                    }
                    if (_selectedSurah.value.number == surahNumber && isValidSurahPayload) {
                        launchWordEnrichmentForSurah(surahNumber, ayahs)
                    }
                }
                .onFailure { err ->
                    if (_selectedSurah.value.number == surahNumber) {
                        _ayahsState.value =
                            UiState.Error(
                                err.localizedMessage
                                    ?: "سورة لوڊ نه ٿي سگهي، نيٽورڪ چيڪ ڪريو"
                            )
                    }
                }
            if (loadingSurahNumber == surahNumber) {
                loadingSurahNumber = null
            }
        }
    }

    fun ensureSelectedSurahLoaded() {
        val surah = _selectedSurah.value
        val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surah.number, 1)
        val loaded = (_ayahsState.value as? UiState.Success)?.data
        if (loaded != null &&
            loaded.size == surah.ayahCount &&
            loaded.firstOrNull()?.globalNumber == expectedFirstGlobal
        ) {
            return
        }
        if (loadingSurahNumber != surah.number || loadSurahJob?.isActive != true) {
            loadSurahAyahs(surah.number)
        }
    }

    private fun launchWordEnrichmentForSurah(
        surahNumber: Int,
        ayahs: List<AyahItem>,
    ) {
        if (ayahs.isEmpty()) return
        wordEnrichmentJob?.cancel()
        wordEnrichmentJob = viewModelScope.launch {
            if (!quranRepository.surahHasRemoteWbwCached(surahNumber)) {
                val withRemoteWords =
                    quranRepository.enrichSurahWordsFromQuranCom(surahNumber, ayahs)
                if (withRemoteWords != null && _selectedSurah.value.number == surahNumber) {
                    _ayahsState.value = UiState.Success(quranRepository.applyStoredHarakat(surahNumber, withRemoteWords))
                }
            }
        }
    }

    fun setActiveTab(tab: HomeTab) {
        _activeTab.value = tab
        _isQuranHubExpanded.value = false
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleQuranHub() {
        _isQuranHubExpanded.update { !it }
    }

    fun collapseQuranHub() {
        _isQuranHubExpanded.value = false
    }

    fun openTranslationSheet(open: Boolean) {
        _isTranslationSheetOpen.value = open
        if (open) _isQuranHubExpanded.value = false
    }

    fun selectReciter(reciter: Reciter) {
        hasManualReciterSelectionThisSession = true
        _selectedReciter.value = reciter
        persistPreferences()

        val current = playbackState.value
        val inFlightSwitch = playSpecificJob?.isActive == true && current.reciter?.id != reciter.id
        if ((current.isVisible && current.reciter?.id != reciter.id) || inFlightSwitch) {
            val activeSurah = current.surah ?: _selectedSurah.value
            val targetAyah =
                (_pendingTargetAyah.value ?: current.currentAyahNumber ?: _currentReaderAyah.value)
                    .coerceIn(1, activeSurah.ayahCount)
            if (current.isPlaying || current.isBuffering || inFlightSwitch) {
                playSpecific(
                    reciter = reciter,
                    surah = activeSurah,
                    language = _selectedLanguage.value,
                    startAyahNumber = targetAyah,
                )
            } else {
                playSpecificJob?.cancel()
                playbackController.updateReciterWhenIdle(reciter)
            }
        }
    }

    fun selectSurah(surah: SurahInfo) {
        hasManualSurahSelectionThisSession = true
        _wordByWordEnabled.value = false
        val currentPlayback = playbackState.value
        val isSwitchingPlaybackSurah = currentPlayback.surah?.number != surah.number
        _selectedSurah.value = surah
        val targetAyah =
            (_pendingTargetAyah.value ?: 1).coerceIn(1, surah.ayahCount)
        _currentReaderAyah.value = targetAyah
        loadSurahAyahs(surah.number)
        persistPreferences()

        if (isSwitchingPlaybackSurah) {
            if (currentPlayback.isPlaying) {
                playSpecific(
                    reciter = _selectedReciter.value,
                    surah = surah,
                    language = _selectedLanguage.value,
                    startAyahNumber = targetAyah,
                )
            } else if (currentPlayback.isVisible && !currentPlayback.isStopped) {
                playSpecificJob?.cancel()
                playbackController.stopPlayback()
            }
        }
    }

    fun selectLanguage(language: TranslationLanguage) {
        _selectedLanguage.value = language

        when (language) {
            TranslationLanguage.NONE -> {
                _useUrduAudioTrack.value = false
                _audioMode.value = AudioTranslationMode.ARABIC_ONLY
            }

            TranslationLanguage.SINDHI -> {
                _useUrduAudioTrack.value = false
                if (_audioMode.value != AudioTranslationMode.SINDHI_ONLY) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_SINDHI
                }
            }

            TranslationLanguage.URDU -> {
                _useUrduAudioTrack.value = true
                if (_audioMode.value != AudioTranslationMode.URDU_ONLY) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_URDU
                }
            }

            TranslationLanguage.ENGLISH -> {
                _useUrduAudioTrack.value = false
                if (_audioMode.value != AudioTranslationMode.ENGLISH_ONLY) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_ENGLISH
                }
            }
        }

        quranRepository.setAudioMode(_audioMode.value)
        persistPreferences()

        val currentPlayback = playbackState.value
        if (currentPlayback.isVisible && (currentPlayback.isPlaying || currentPlayback.isBuffering)) {
            val resumeAyah = currentPlayback.currentAyahNumber ?: _currentReaderAyah.value
            playSpecific(
                reciter = _selectedReciter.value,
                surah = _selectedSurah.value,
                language = language,
                startAyahNumber = resumeAyah,
            )
        }
    }

    fun selectAudioMode(mode: AudioTranslationMode) {
        _audioMode.value = mode
        quranRepository.setAudioMode(mode)

        when (mode) {
            AudioTranslationMode.ARABIC_ONLY -> {
                _useUrduAudioTrack.value = false
            }

            AudioTranslationMode.ARABIC_THEN_SINDHI,
            AudioTranslationMode.SINDHI_ONLY -> {
                _useUrduAudioTrack.value = false
                _selectedLanguage.value = TranslationLanguage.SINDHI
            }

            AudioTranslationMode.ARABIC_THEN_URDU,
            AudioTranslationMode.URDU_ONLY -> {
                _useUrduAudioTrack.value = true
                _selectedLanguage.value = TranslationLanguage.URDU
            }

            AudioTranslationMode.ARABIC_THEN_ENGLISH,
            AudioTranslationMode.ENGLISH_ONLY -> {
                _useUrduAudioTrack.value = false
                _selectedLanguage.value = TranslationLanguage.ENGLISH
            }
        }

        persistPreferences()

        val currentPlayback = playbackState.value

        if (currentPlayback.isVisible && currentPlayback.isPlaying) {
            val resumeAyah = currentPlayback.currentAyahNumber ?: 1

            playSpecific(
                reciter = _selectedReciter.value,
                surah = _selectedSurah.value,
                language = _selectedLanguage.value,
                startAyahNumber = resumeAyah,
            )
        }
    }

    fun selectReaderDisplayMode(mode: ReaderDisplayMode) {
        _readerDisplayMode.value = mode
        quranRepository.setReaderDisplayMode(mode)

        if (mode == ReaderDisplayMode.TRANSLATION_ONLY &&
            _selectedLanguage.value == TranslationLanguage.NONE
        ) {
            _selectedLanguage.value = TranslationLanguage.SINDHI
            persistPreferences()
        }
    }

    fun switchQuickLanguage(language: TranslationLanguage) {
        val nextDisplay =
            when (language) {
                TranslationLanguage.NONE -> ReaderDisplayMode.ARABIC_ONLY
                else ->
                    if (_readerDisplayMode.value == ReaderDisplayMode.TRANSLATION_ONLY) {
                        ReaderDisplayMode.TRANSLATION_ONLY
                    } else {
                        ReaderDisplayMode.BOTH
                    }
            }
        val nextAudio =
            when (language) {
                TranslationLanguage.NONE -> AudioTranslationMode.ARABIC_ONLY
                TranslationLanguage.SINDHI ->
                    if (nextDisplay == ReaderDisplayMode.TRANSLATION_ONLY &&
                        _audioMode.value == AudioTranslationMode.SINDHI_ONLY
                    ) {
                        AudioTranslationMode.SINDHI_ONLY
                    } else {
                        AudioTranslationMode.ARABIC_THEN_SINDHI
                    }
                TranslationLanguage.URDU ->
                    if (nextDisplay == ReaderDisplayMode.TRANSLATION_ONLY &&
                        _audioMode.value == AudioTranslationMode.URDU_ONLY
                    ) {
                        AudioTranslationMode.URDU_ONLY
                    } else {
                        AudioTranslationMode.ARABIC_THEN_URDU
                    }
                TranslationLanguage.ENGLISH ->
                    if (nextDisplay == ReaderDisplayMode.TRANSLATION_ONLY &&
                        _audioMode.value == AudioTranslationMode.ENGLISH_ONLY
                    ) {
                        AudioTranslationMode.ENGLISH_ONLY
                    } else {
                        AudioTranslationMode.ARABIC_THEN_ENGLISH
                    }
            }
        setAudioAndTextCombinedMode(
            displayMode = nextDisplay,
            language = language,
            audioMode = nextAudio,
        )
    }

    fun setAudioAndTextCombinedMode(
        displayMode: ReaderDisplayMode,
        language: TranslationLanguage,
        audioMode: AudioTranslationMode,
    ) {
        _readerDisplayMode.value = displayMode
        quranRepository.setReaderDisplayMode(displayMode)
        _selectedLanguage.value = language
        _audioMode.value = audioMode
        _useUrduAudioTrack.value =
            audioMode == AudioTranslationMode.ARABIC_THEN_URDU ||
                audioMode == AudioTranslationMode.URDU_ONLY
        quranRepository.setAudioMode(audioMode)
        persistPreferences()

        val currentPlayback = playbackState.value
        if (currentPlayback.isVisible && currentPlayback.isPlaying) {
            val resumeAyah = currentPlayback.currentAyahNumber ?: _currentReaderAyah.value
            playSpecific(
                reciter = _selectedReciter.value,
                surah = _selectedSurah.value,
                language = language,
                startAyahNumber = resumeAyah,
            )
        }
    }

    fun setAudioMuted(muted: Boolean) {
        _isAudioMuted.value = muted
        if (muted) {
            playbackController.setMuted(true)
            _statusMessage.value = "اسپيڪر آف: هاڻي توهان بغير آواز جي سڪون سان پڙهي سگهو ٿا"
            return
        }
        val current = playbackState.value
        val desiredAyah =
            (_pendingTargetAyah.value ?: _currentReaderAyah.value)
                .coerceIn(1, _selectedSurah.value.ayahCount)
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == _selectedSurah.value.number &&
                current.reciter?.id == _selectedReciter.value.id &&
                current.audioMode == _audioMode.value &&
                (_pendingTargetAyah.value == null || current.currentAyahNumber == desiredAyah)

        val resumedExisting = playbackController.setMuted(false, resumeIfAvailable = sameContext)
        if (!resumedExisting) {
            playFromAyah(desiredAyah)
        }
        _statusMessage.value = "اسپيڪر آن: آواز چالو ڪيو ويو"
    }

    fun toggleAudioMute() {
        setAudioMuted(!_isAudioMuted.value)
    }

    fun selectScreenTextMode(
        displayMode: ReaderDisplayMode,
        language: TranslationLanguage?
    ) {
        _readerDisplayMode.value = displayMode
        quranRepository.setReaderDisplayMode(displayMode)

        if (language != null) {
            _selectedLanguage.value = language
            // Choosing a language changes both the text and the audio
            if (language != TranslationLanguage.NONE) {
                syncAudioModeToLanguage(language)
            }
        }

        persistPreferences()

        val currentPlayback = playbackState.value
        if (language != null && currentPlayback.isVisible && currentPlayback.isPlaying) {
            playSpecific(
                reciter = _selectedReciter.value,
                surah = _selectedSurah.value,
                language = _selectedLanguage.value,
                startAyahNumber = currentPlayback.currentAyahNumber ?: _currentReaderAyah.value,
            )
        }
    }

    private fun syncAudioModeToLanguage(language: TranslationLanguage) {
        val isTranslationOnly =
            _audioMode.value == AudioTranslationMode.SINDHI_ONLY ||
                _audioMode.value == AudioTranslationMode.URDU_ONLY ||
                _audioMode.value == AudioTranslationMode.ENGLISH_ONLY
        val nextMode =
            when (language) {
                TranslationLanguage.URDU ->
                    if (isTranslationOnly) AudioTranslationMode.URDU_ONLY
                    else AudioTranslationMode.ARABIC_THEN_URDU
                TranslationLanguage.ENGLISH ->
                    if (isTranslationOnly) AudioTranslationMode.ENGLISH_ONLY
                    else AudioTranslationMode.ARABIC_THEN_ENGLISH
                TranslationLanguage.SINDHI,
                TranslationLanguage.NONE ->
                    if (isTranslationOnly) AudioTranslationMode.SINDHI_ONLY
                    else AudioTranslationMode.ARABIC_THEN_SINDHI
            }
        _audioMode.value = nextMode
        _useUrduAudioTrack.value = language == TranslationLanguage.URDU
        quranRepository.setAudioMode(nextMode)
    }

    fun setWordByWordEnabled(enabled: Boolean) {
        _wordByWordEnabled.value = enabled
        quranRepository.setWordByWordEnabled(enabled)
        if (enabled) {
            val currentAyahs = (_ayahsState.value as? UiState.Success)?.data
            if (!currentAyahs.isNullOrEmpty() && wordEnrichmentJob?.isActive != true) {
                launchWordEnrichmentForSurah(_selectedSurah.value.number, currentAyahs)
            }
        }
    }

    fun setFontChoice(
        script: com.example.ui.theme.FontScript,
        choice: com.example.ui.theme.AppFontChoice,
    ) {
        com.example.ui.theme.ReaderFontPrefs.set(script, choice)
        quranRepository.setFontChoiceKey(script.name, choice.key)
    }

    private val _sindhiSpeechMode = MutableStateFlow(quranRepository.getSindhiSpeechMode())
    val sindhiSpeechMode: StateFlow<Int> = _sindhiSpeechMode.asStateFlow()
    private val _sindhiSpeechOverrides = MutableStateFlow(quranRepository.getSindhiSpeechOverrides())
    val sindhiSpeechOverrides: StateFlow<String> = _sindhiSpeechOverrides.asStateFlow()

    fun setSindhiSpeechMode(mode: Int) {
        _sindhiSpeechMode.value = mode
        SindhiDiacriticHelper.SpeechSettings.mode = mode
        quranRepository.setSindhiSpeechMode(mode)
    }

    fun setSindhiSpeechOverrides(raw: String) {
        _sindhiSpeechOverrides.value = raw
        SindhiDiacriticHelper.SpeechSettings.overrides = SindhiDiacriticHelper.SpeechSettings.parseOverrides(raw)
        quranRepository.setSindhiSpeechOverrides(raw)
    }

    private val downloadSemaphore = Semaphore(2)

    private val _harakatEnabled = MutableStateFlow(quranRepository.isSindhiHarakatEnabled())
    val harakatEnabled: StateFlow<Boolean> = _harakatEnabled.asStateFlow()
    private val _harakatProgress = MutableStateFlow<String?>(null)
    val harakatProgress: StateFlow<String?> = _harakatProgress.asStateFlow()
    private var harakatJob: Job? = null

    fun setHarakatEnabled(enabled: Boolean) {
        _harakatEnabled.value = enabled
        quranRepository.setSindhiHarakatEnabled(enabled)
        loadSurahAyahs(_selectedSurah.value.number)
    }

    private val harakatRegex = Regex("[\u064B-\u0652\u0670]")
    private fun stripForCompare(s: String) =
        harakatRegex.replace(s, "").replace("\u200c", "").replace(Regex("\\s+"), " ").trim()

    /** Adds i'rab to the Sindhi translation of the whole current surah and stores it on the phone. */
    fun generateHarakatForCurrentSurah() {
        if (harakatJob?.isActive == true) return
        val surah = _selectedSurah.value
        val ayahs = (_ayahsState.value as? UiState.Success)?.data ?: return
        harakatJob =
            viewModelScope.launch {
                val stored = quranRepository.loadSindhiHarakat(surah.number).toMutableMap()
                // Always start from the raw translation text (stored i'rab is kept only for verified ayahs).
                val todo = ayahs.filter { it.numberInSurah !in stored && !it.sindhiText.isNullOrBlank() }
                if (todo.isEmpty()) {
                    _harakatProgress.value = "هن سورة ۾ اعراب اڳ ۾ ئي لڳل آهن"
                    return@launch
                }
                var done = 0
                var failed = 0
                try {
                    for (batch in todo.chunked(8)) {
                        _harakatProgress.value = "اعراب لڳي رهيا آهن… $done/${todo.size}"
                        val result = quranAiAssistant.addSindhiHarakat(batch.map { it.sindhiText.orEmpty() })
                        batch.forEachIndexed { i, ayah ->
                            val candidate = result.getOrNull(i)
                            // Accept only if the words are exactly unchanged (only i'rab added).
                            if (candidate != null &&
                                stripForCompare(candidate) == stripForCompare(ayah.sindhiText.orEmpty())
                            ) {
                                stored[ayah.numberInSurah] = candidate
                            } else {
                                failed++
                            }
                        }
                        done += batch.size
                        quranRepository.saveSindhiHarakat(surah.number, stored)
                        if (_selectedSurah.value.number == surah.number) {
                            _ayahsState.update { st ->
                                if (st is UiState.Success) {
                                    UiState.Success(quranRepository.applyStoredHarakat(surah.number, st.data))
                                } else st
                            }
                        }
                    }
                    _harakatProgress.value =
                        if (failed == 0) "اعراب مڪمل ٿي ويا" else "مڪمل ٿيو، $failed آيتن ۾ اعراب نه لڳي سگهيا"
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _harakatProgress.value = quranAiAssistant.describeFailure(e)
                }
            }
    }

    private val _reverbMode = MutableStateFlow(quranRepository.getReverbMode())
    val reverbMode: StateFlow<Int> = _reverbMode.asStateFlow()

    fun setReverbMode(mode: Int) {
        _reverbMode.value = mode
        com.example.player.ReverbSettings.mode = mode
        quranRepository.setReverbMode(mode)
    }

    fun setAutoFitFontEnabled(enabled: Boolean) {
        _autoFitFontEnabled.value = enabled
        quranRepository.setAutoFitFontEnabled(enabled)
    }

    fun setImmersiveFullScreen(enabled: Boolean) {
        _isImmersiveFullScreen.value = enabled
    }

    fun setAutoPhaseFullScreenEnabled(enabled: Boolean) {
        _autoPhaseFullScreenEnabled.value = enabled
        quranRepository.setAutoPhaseFullScreenEnabled(enabled)
        _statusMessage.value =
            if (enabled) {
                "آٽو فُل اسڪرين فعال: عربي تلاوت تي عربي ۽ ترجمي تي ان ٻوليءَ جي فُل اسڪرين"
            } else {
                "آٽو عربي/ترجمو فُل اسڪرين بند ڪيو ويو"
            }
    }

    fun setAutoScrollEnabled(enabled: Boolean) {
        _autoScrollEnabled.value = enabled
    }

    fun setOffScreenPlayEnabled(enabled: Boolean) {
        _offScreenPlayEnabled.value = enabled
        quranRepository.setOffScreenPlayEnabled(enabled)

        _statusMessage.value =
            if (enabled) {
                "اسڪرين آف پلي فعال: اسڪرين پاڻمرادو بند ٿي ويندي پر تلاوت جاري رهندي"
            } else {
                "اسڪرين آن پلي فعال: تلاوت دوران اسڪرين روشن رهندي"
            }
    }

    private fun ensureTranslationAudioModeForCurrentLanguage() {
        val lang = _selectedLanguage.value
        val current = _audioMode.value
        when (lang) {
            TranslationLanguage.URDU -> {
                if (current != AudioTranslationMode.URDU_ONLY &&
                    current != AudioTranslationMode.ARABIC_THEN_URDU
                ) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_URDU
                }
                _useUrduAudioTrack.value = true
            }
            TranslationLanguage.ENGLISH -> {
                if (current != AudioTranslationMode.ENGLISH_ONLY &&
                    current != AudioTranslationMode.ARABIC_THEN_ENGLISH
                ) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_ENGLISH
                }
                _useUrduAudioTrack.value = false
            }
            TranslationLanguage.SINDHI,
            TranslationLanguage.NONE -> {
                if (current != AudioTranslationMode.SINDHI_ONLY &&
                    current != AudioTranslationMode.ARABIC_THEN_SINDHI
                ) {
                    _audioMode.value = AudioTranslationMode.ARABIC_THEN_SINDHI
                }
                _selectedLanguage.value = TranslationLanguage.SINDHI
                _useUrduAudioTrack.value = false
            }
        }
        quranRepository.setAudioMode(_audioMode.value)
    }

    fun setUseElevenLabsForSindhi(enabled: Boolean) {
        if (enabled && _selectedElevenLabsVoiceId.value.isBlank()) {
            val firstCustom = _elevenLabsVoices.value.firstOrNull()?.voiceId.orEmpty()
            if (firstCustom.isBlank()) {
                _useElevenLabsForSindhi.value = false
                quranRepository.setUseElevenLabsForSindhi(false)
                val msg = "پهرين پنهنجو ElevenLabs Voice ID شامل ڪريو"
                _statusMessage.value = msg
                _voiceTestFeedback.value = false to msg
                return
            }
            _selectedElevenLabsVoiceId.value = firstCustom
            quranRepository.setSelectedElevenLabsVoiceId(firstCustom)
        }

        _useElevenLabsForSindhi.value = enabled
        quranRepository.setUseElevenLabsForSindhi(enabled)

        if (enabled) {
            ensureTranslationAudioModeForCurrentLanguage()
        }

        restartPlaybackIfActive()
    }

    fun selectElevenLabsVoice(voiceId: String) {
        val cleanId = voiceId.trim()
        if (cleanId.isEmpty()) return

        _selectedElevenLabsVoiceId.value = cleanId
        quranRepository.setSelectedElevenLabsVoiceId(cleanId)

        if (!_useElevenLabsForSindhi.value) {
            _useElevenLabsForSindhi.value = true
            quranRepository.setUseElevenLabsForSindhi(true)
        }

        ensureTranslationAudioModeForCurrentLanguage()
        restartPlaybackIfActive()
    }

    fun selectElevenLabsModel(model: ElevenLabsModelOption) {
        _selectedElevenLabsModel.value = model
        quranRepository.setSelectedElevenLabsModelId(model.modelId)
        restartPlaybackIfActive()
    }

    fun addCustomElevenLabsVoice(name: String, voiceId: String) {
        val cleanId = voiceId.trim()

        if (cleanId.isEmpty()) {
            _statusMessage.value =
                "مهرباني ڪري صحيح ElevenLabs Voice ID لکو"
            return
        }

        val cleanName =
            name.trim().ifEmpty { "منهنجو ڪلون آواز (${cleanId.take(6)})" }

        val newVoice =
            ElevenLabsVoice(
                voiceId = cleanId,
                name = cleanName,
                isCustom = true
            )

        val updatedCustom =
            listOf(newVoice) +
                quranRepository.getCustomElevenLabsVoices()
                    .filterNot { it.voiceId == cleanId }

        quranRepository.saveCustomElevenLabsVoices(updatedCustom)

        _elevenLabsVoices.value =
            (updatedCustom + ElevenLabsDefaults.builtInVoices).distinctBy { it.voiceId }

        _selectedElevenLabsVoiceId.value = cleanId
        quranRepository.setSelectedElevenLabsVoiceId(cleanId)

        _useElevenLabsForSindhi.value = true
        quranRepository.setUseElevenLabsForSindhi(true)

        ensureTranslationAudioModeForCurrentLanguage()

        _statusMessage.value =
            "توهان جو ڪلون آواز \"$cleanName\" سنڌي، اردو ۽ English لاءِ محفوظ ٿي ويو"

        restartPlaybackIfActive()
    }

    fun deleteCustomElevenLabsVoice(voiceId: String) {
        val updatedCustom =
            quranRepository.getCustomElevenLabsVoices()
                .filterNot { it.voiceId == voiceId }

        quranRepository.saveCustomElevenLabsVoices(updatedCustom)

        _elevenLabsVoices.value =
            (updatedCustom + ElevenLabsDefaults.builtInVoices).distinctBy { it.voiceId }

        if (_selectedElevenLabsVoiceId.value == voiceId) {
            val fallback =
                updatedCustom.firstOrNull()?.voiceId
                    ?: if (quranRepository.hasElevenLabsApiKey()) {
                        ElevenLabsDefaults.builtInVoices.firstOrNull()?.voiceId.orEmpty()
                    } else {
                        ""
                    }

            _selectedElevenLabsVoiceId.value = fallback
            quranRepository.setSelectedElevenLabsVoiceId(fallback)
            if (fallback.isEmpty()) {
                _useElevenLabsForSindhi.value = false
                quranRepository.setUseElevenLabsForSindhi(false)
            }
        }

        _statusMessage.value = "ڪلون آواز هٽايو ويو"
    }

    fun saveUserElevenLabsApiKey(apiKey: String) {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            val msg = "مهرباني ڪري صحيح ElevenLabs API Key لکو"
            _statusMessage.value = msg
            _voiceTestFeedback.value = false to msg
            return
        }
        quranRepository.setUserElevenLabsApiKey(clean)
        _hasElevenLabsApiKey.value = quranRepository.hasElevenLabsApiKey()
        _maskedUserElevenLabsApiKey.value = quranRepository.getMaskedUserElevenLabsApiKey()
        val msg = "ElevenLabs API Key فون تي محفوظ ٿي وئي — هاڻي آواز ٽيسٽ ڪري سگهو ٿا"
        _statusMessage.value = msg
        _voiceTestFeedback.value = true to msg
    }

    fun clearUserElevenLabsApiKey() {
        quranRepository.clearUserElevenLabsApiKey()
        _hasElevenLabsApiKey.value = quranRepository.hasElevenLabsApiKey()
        _maskedUserElevenLabsApiKey.value = ""
        val msg = "فون تي محفوظ API Key هٽائي وئي"
        _statusMessage.value = msg
        _voiceTestFeedback.value = null
    }

    fun clearVoiceTestFeedback() {
        _voiceTestFeedback.value = null
    }

    fun testElevenLabsVoice(
        voiceId: String = _selectedElevenLabsVoiceId.value
    ) {
        val cleanId = voiceId.trim()

        if (cleanId.isEmpty()) {
            val msg = "پهرين پنهنجو ElevenLabs Voice ID لکو"
            _statusMessage.value = msg
            _voiceTestFeedback.value = false to msg
            return
        }

        if (_isTestingVoice.value) return

        viewModelScope.launch {
            _isTestingVoice.value = true
            _voiceTestFeedback.value = null

            val voiceLabel =
                _elevenLabsVoices.value
                    .firstOrNull { it.voiceId == cleanId }?.name
                    ?: cleanId

            val testLang = _selectedLanguage.value
            val sampleText =
                when (testLang) {
                    TranslationLanguage.URDU ->
                        "شروع اللہ کے نام سے جو بڑا مہربان نہایت رحم والا ہے۔"
                    TranslationLanguage.ENGLISH ->
                        "In the name of Allah, the Entirely Merciful, the Especially Merciful."
                    TranslationLanguage.SINDHI,
                    TranslationLanguage.NONE ->
                        "شروع الله جي نالي سان جيڪو نهايت مهربان وڏو رحم ڪرڻ وارو آهي."
                }

            val result =
                quranRepository.synthesizeSindhiElevenLabsAudio(
                    cacheKey = "preview_${testLang.code}",
                    text = sampleText,
                    voiceId = cleanId,
                    modelId = _selectedElevenLabsModel.value.modelId,
                    forceRefresh = false,
                )

            _isTestingVoice.value = false

            result
                .onSuccess { file ->
                    playbackController.playSampleAudioFile(
                        file = file,
                        title = "ڪلون آواز ٽيسٽ (${testLang.sindhiLabel})",
                        subtitle = "ElevenLabs: $voiceLabel",
                    )

                    val msg = "ElevenLabs ڪلون آواز ($voiceLabel) تيار ۽ هلي رهيو آهي"
                    _statusMessage.value = msg
                    _voiceTestFeedback.value = true to msg
                }
                .onFailure { err ->
                    val msg =
                        if (err is MissingElevenLabsKeyException) {
                            "ElevenLabs API Key موجود ناهي — مٿي پنهنجي ElevenLabs API Key شامل ڪريو"
                        } else {
                            err.localizedMessage
                                ?: "ElevenLabs آواز ٽيسٽ ناڪام ٿيو"
                        }
                    _statusMessage.value = msg
                    _voiceTestFeedback.value = false to msg
                }
        }
    }

    private fun restartPlaybackIfActive() {
        val currentPlayback = playbackState.value

        if (currentPlayback.isVisible && currentPlayback.isPlaying) {
            val resumeAyah =
                currentPlayback.currentAyahNumber ?: 1

            playSpecific(
                reciter = _selectedReciter.value,
                surah = _selectedSurah.value,
                language = _selectedLanguage.value,
                startAyahNumber = resumeAyah,
            )
        }
    }

    fun setUseUrduAudioTrack(enabled: Boolean) {
        _useUrduAudioTrack.value = enabled

        if (enabled) {
            _audioMode.value =
                AudioTranslationMode.ARABIC_THEN_URDU
            _selectedLanguage.value = TranslationLanguage.URDU
        } else if (
            _audioMode.value == AudioTranslationMode.ARABIC_THEN_URDU ||
            _audioMode.value == AudioTranslationMode.URDU_ONLY
        ) {
            _audioMode.value = AudioTranslationMode.ARABIC_ONLY
        }
        quranRepository.setAudioMode(_audioMode.value)
    }

    fun increaseFontSize() {
        val next =
            (_readerFontSizeSp.value + 2).coerceAtMost(48)

        _readerFontSizeSp.value = next
        persistPreferences()
    }

    fun decreaseFontSize() {
        val next =
            (_readerFontSizeSp.value - 2).coerceAtLeast(20)

        _readerFontSizeSp.value = next
        persistPreferences()
    }

    fun setFontSize(sp: Int) {
        _readerFontSizeSp.value = sp.coerceIn(20, 48)
        persistPreferences()
    }

    private fun persistPreferences() {
        quranRepository.setReaderFontSizeSp(_readerFontSizeSp.value)
        quranRepository.setPreferredLanguage(_selectedLanguage.value)
        quranRepository.setLastReciterId(_selectedReciter.value.id)
        quranRepository.setLastSurahNumber(_selectedSurah.value.number)
    }

    fun playCurrentSelection(startAyahNumber: Int = 1) {
        playSpecific(
            reciter = _selectedReciter.value,
            surah = _selectedSurah.value,
            language = _selectedLanguage.value,
            startAyahNumber = startAyahNumber,
        )
    }

    /** Text that is (or would be) sent to the Sindhi voice for this ayah of the current surah. */
    fun currentSindhiSpokenText(ayahNumber: Int): String {
        val surahNo = _selectedSurah.value.number
        quranRepository.getSindhiAyahSpeechOverride(surahNo, ayahNumber)?.let { return it }
        val ayah = (_ayahsState.value as? UiState.Success)?.data?.firstOrNull { it.numberInSurah == ayahNumber }
        val raw = ayah?.sindhiText?.trim().orEmpty()
        return SindhiDiacriticHelper.enrichSindhiWithDiacritics(
            SindhiDiacriticHelper.enrichSindhiWithDiacritics(raw),
            forSpeech = true,
        )
    }

    /**
     * Saves a hand correction. Word-for-word changes are also added to the global
     * "wrong=right" list, so the same word is fixed everywhere in the Quran.
     * Then the ayah is played again so the user can check it immediately.
     */
    fun saveSindhiPronunciationFix(ayahNumber: Int, original: String, edited: String) {
        val surahNo = _selectedSurah.value.number
        val cleaned = edited.trim()
        if (cleaned.isEmpty() || cleaned == original.trim()) {
            playFromAyah(ayahNumber)
            return
        }
        val a = original.trim().split(Regex("\\s+"))
        val b = cleaned.split(Regex("\\s+"))
        if (a.size == b.size) {
            val newPairs = a.indices.filter { a[it] != b[it] }.map { a[it] to b[it] }
            if (newPairs.isNotEmpty()) {
                val lines = _sindhiSpeechOverrides.value.lines().filter { it.isNotBlank() }.toMutableList()
                newPairs.forEach { (w, r) ->
                    val stripped = w.trim('،', ',', '.', '۔')
                    val fixed = r.trim('،', ',', '.', '۔')
                    if (stripped.isNotEmpty() && fixed.isNotEmpty() && lines.none { it.startsWith("$stripped=") }) {
                        lines.add("$stripped=$fixed")
                    }
                }
                setSindhiSpeechOverrides(lines.joinToString("\n"))
            }
        }
        // Always keep the exact corrected text for this ayah too.
        quranRepository.setSindhiAyahSpeechOverride(surahNo, ayahNumber, cleaned)
        playFromAyah(ayahNumber)
    }

    fun resetSindhiPronunciationFix(ayahNumber: Int) {
        quranRepository.setSindhiAyahSpeechOverride(_selectedSurah.value.number, ayahNumber, null)
        playFromAyah(ayahNumber)
    }

    fun playFromAyah(ayahNumber: Int) {
        val clampedAyah = ayahNumber.coerceIn(1, _selectedSurah.value.ayahCount)
        _pendingTargetAyah.value = null
        _currentReaderAyah.value = clampedAyah
        val current = playbackState.value

        if (_isAudioMuted.value) {
            _isAudioMuted.value = false
        }
        if (
            current.isVisible &&
            !current.isStopped &&
            current.surah?.number == _selectedSurah.value.number &&
            current.reciter?.id == _selectedReciter.value.id &&
            current.audioMode == _audioMode.value
        ) {
            playbackController.jumpToAyah(clampedAyah)
        } else {
            playCurrentSelection(startAyahNumber = clampedAyah)
        }
    }

    fun pausePlayback() {
        flushActivePlaybackResumePosition()
        playbackController.pausePlayback()
    }

    fun resumePlayback() {
        if (_isAudioMuted.value) {
            _isAudioMuted.value = false
        }
        playbackController.resumePlayback()
    }

    fun playSpecific(
        reciter: Reciter,
        surah: SurahInfo,
        language: TranslationLanguage = _selectedLanguage.value,
        startAyahNumber: Int = 1,
        singleAyahOnly: Boolean = false,
        loopEnabled: Boolean = false,
    ) {
        if (_isAudioMuted.value) {
            _isAudioMuted.value = false
        }
        _selectedReciter.value = reciter

        val clampedStart = startAyahNumber.coerceIn(1, surah.ayahCount)
        if (!singleAyahOnly) {
            _pendingTargetAyah.value = null
            _currentReaderAyah.value = clampedStart
            if (_selectedSurah.value.number != surah.number) {
                _selectedSurah.value = surah
                loadSurahAyahs(surah.number)
            } else {
                ensureSelectedSurahLoaded()
            }
        } else {
            _currentReaderAyah.value = clampedStart
            if (_selectedSurah.value.number != surah.number) {
                loadSurahJob?.cancel()
                loadingSurahNumber = null
                _selectedSurah.value = surah
                _ayahsState.value = UiState.Loading
            }
        }

        _selectedLanguage.value = language
        _isQuranHubExpanded.value = false

        val activeAudioMode = _audioMode.value
        val selectedVoiceId = _selectedElevenLabsVoiceId.value
        val preferCustomClonedVoice =
            selectedVoiceId.isNotBlank() &&
                quranRepository.getCustomElevenLabsVoices().any { it.voiceId == selectedVoiceId }
        val selectedVoiceName =
            _elevenLabsVoices.value
                .firstOrNull { it.voiceId == selectedVoiceId }?.name
                ?: selectedVoiceId
        val selectedModelId = _selectedElevenLabsModel.value.modelId

        playSpecificJob?.cancel()
        playbackController.prepareSwitchTransition(
            reciter = reciter,
            surah = surah,
            startAyahNumber = clampedStart,
            audioMode = activeAudioMode,
            translationLanguage = language,
        )
        playSpecificJob = viewModelScope.launch {
            if (singleAyahOnly) {
                val singleAyah =
                    quranRepository.fetchSingleAyah(surah.number, clampedStart).getOrNull()
                        ?: AyahItem(
                            numberInSurah = clampedStart,
                            globalNumber = SurahCatalog.globalAyahNumber(surah.number, clampedStart),
                            arabicText = "",
                            sindhiText = null,
                            urduText = null,
                        )
                val singleSegment =
                    if (
                        activeAudioMode != AudioTranslationMode.URDU_ONLY &&
                        activeAudioMode != AudioTranslationMode.SINDHI_ONLY &&
                        activeAudioMode != AudioTranslationMode.ENGLISH_ONLY
                    ) {
                        quranRepository.resolveSingleAyahAudioSegment(
                            surahNumber = surah.number,
                            ayahNumber = singleAyah.numberInSurah,
                            globalNumber = singleAyah.globalNumber,
                            reciter = reciter,
                        )
                    } else {
                        null
                    }
                val singleSegments =
                    if (singleSegment != null) mapOf(singleAyah.numberInSurah to singleSegment)
                    else emptyMap()
                val localSinglePath =
                    quranRepository.getLocalAudioPathIfDownloaded(reciter.id, surah.number, language)

                playbackController.playRecitation(
                    reciter = reciter,
                    surah = surah,
                    translationLanguage = language,
                    audioMode = activeAudioMode,
                    ayahs = listOf(singleAyah),
                    arabicAyahSegments = singleSegments,
                    localAudioPath = localSinglePath,
                    startAyahNumber = clampedStart,
                    useElevenLabsForSindhi = _useElevenLabsForSindhi.value,
                    elevenLabsVoiceId = selectedVoiceId,
                    elevenLabsVoiceName = selectedVoiceName,
                    elevenLabsModelId = selectedModelId,
                    preferCustomClonedVoice = preferCustomClonedVoice,
                    loopEnabled = loopEnabled,
                )

                if (singleSegment != null && !singleSegment.isClipped && singleSegment.url.isNotBlank()) {
                    autoCacheAudioJob?.cancel()
                    autoCacheAudioJob =
                        viewModelScope.launch {
                            quranRepository.precacheSingleAyahAudio(
                                reciter = reciter,
                                surahNumber = surah.number,
                                ayahNumber = singleAyah.numberInSurah,
                                audioUrl = singleSegment.url,
                            )
                        }
                }
                ensureSelectedSurahLoaded()
                persistPreferences()
                return@launch
            }

            val localPathDeferred = async {
                quranRepository.getLocalAudioPathIfDownloaded(
                    reciter.id,
                    surah.number,
                    language,
                )
            }

            val cachedReadyAyahs =
                (_ayahsState.value as? UiState.Success)?.data
                    ?.takeIf { _selectedSurah.value.number == surah.number && it.size == surah.ayahCount }

            val localPath = localPathDeferred.await()

            if (cachedReadyAyahs == null && localPath == null) {
                // Fast-start: play the requested starting Ayah immediately without waiting for the whole Surah!
                val quickAyah =
                    quranRepository.fetchSingleAyah(surah.number, clampedStart).getOrNull()
                if (quickAyah != null) {
                    val quickSegment =
                        if (
                            activeAudioMode != AudioTranslationMode.URDU_ONLY &&
                            activeAudioMode != AudioTranslationMode.SINDHI_ONLY &&
                            activeAudioMode != AudioTranslationMode.ENGLISH_ONLY
                        ) {
                            quranRepository.resolveSingleAyahAudioSegment(
                                surahNumber = surah.number,
                                ayahNumber = quickAyah.numberInSurah,
                                globalNumber = quickAyah.globalNumber,
                                reciter = reciter,
                            )
                        } else {
                            null
                        }
                    val quickSegments =
                        if (quickSegment != null) mapOf(quickAyah.numberInSurah to quickSegment)
                        else emptyMap()

                    if (quickSegments.isNotEmpty() ||
                        activeAudioMode == AudioTranslationMode.URDU_ONLY ||
                        activeAudioMode == AudioTranslationMode.SINDHI_ONLY ||
                        activeAudioMode == AudioTranslationMode.ENGLISH_ONLY
                    ) {
                        playbackController.playRecitation(
                            reciter = reciter,
                            surah = surah,
                            translationLanguage = language,
                            audioMode = activeAudioMode,
                            ayahs = listOf(quickAyah),
                            arabicAyahSegments = quickSegments,
                            localAudioPath = null,
                            startAyahNumber = clampedStart,
                            useElevenLabsForSindhi = _useElevenLabsForSindhi.value,
                            elevenLabsVoiceId = selectedVoiceId,
                            elevenLabsVoiceName = selectedVoiceName,
                            elevenLabsModelId = selectedModelId,
                            preferCustomClonedVoice = preferCustomClonedVoice,
                            loopEnabled = loopEnabled,
                        )
                    }
                }
            }

            // Obtain full Surah ayahs (joining in-flight loadSurahJob instead of duplicating network calls)
            if (loadingSurahNumber == surah.number && loadSurahJob?.isActive == true) {
                loadSurahJob?.join()
            }
            val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surah.number, 1)
            val ayahs =
                (_ayahsState.value as? UiState.Success)?.data
                    ?.takeIf {
                        _selectedSurah.value.number == surah.number &&
                            it.size == surah.ayahCount &&
                            it.firstOrNull()?.globalNumber == expectedFirstGlobal
                    }
                    ?: quranRepository.fetchSurahAyahs(surah.number)
                        .getOrNull().orEmpty()
            if (
                _selectedSurah.value.number == surah.number &&
                _ayahsState.value !is UiState.Success &&
                ayahs.size == surah.ayahCount &&
                ayahs.firstOrNull()?.globalNumber == expectedFirstGlobal
            ) {
                _ayahsState.value = UiState.Success(quranRepository.applyStoredHarakat(surah.number, ayahs))
            }

            val arabicAyahSegments: Map<Int, ReciterAudioSegment> =
                if (
                    ayahs.isNotEmpty() &&
                    activeAudioMode != AudioTranslationMode.URDU_ONLY &&
                    activeAudioMode != AudioTranslationMode.SINDHI_ONLY &&
                    activeAudioMode != AudioTranslationMode.ENGLISH_ONLY
                ) {
                    quranRepository.fetchReciterAyahAudioSegments(
                        surahNumber = surah.number,
                        reciter = reciter,
                        ayahs = ayahs,
                        localAudioPath = localPath,
                    )
                } else {
                    emptyMap()
                }

            val curPlayback = playbackState.value
            val alreadyStartedQuickAyah =
                cachedReadyAyahs == null &&
                    localPath == null &&
                    curPlayback.isVisible &&
                    !curPlayback.isStopped &&
                    curPlayback.surah?.number == surah.number &&
                    curPlayback.reciter?.id == reciter.id &&
                    curPlayback.audioMode == activeAudioMode

            if (alreadyStartedQuickAyah && ayahs.isNotEmpty()) {
                playbackController.upgradeSingleAyahQueueToFullSurah(
                    reciter = reciter,
                    surah = surah,
                    audioMode = activeAudioMode,
                    fullAyahs = ayahs,
                    arabicAyahSegments = arabicAyahSegments,
                )
                playbackController.setLoopEnabled(loopEnabled)
            } else {
                playbackController.playRecitation(
                    reciter = reciter,
                    surah = surah,
                    translationLanguage = language,
                    audioMode = activeAudioMode,
                    ayahs = ayahs,
                    arabicAyahSegments = arabicAyahSegments,
                    localAudioPath = localPath,
                    startAyahNumber = clampedStart,
                    useElevenLabsForSindhi = _useElevenLabsForSindhi.value,
                    elevenLabsVoiceId = selectedVoiceId,
                    elevenLabsVoiceName = selectedVoiceName,
                    elevenLabsModelId = selectedModelId,
                    preferCustomClonedVoice = preferCustomClonedVoice,
                    loopEnabled = loopEnabled,
                )
            }

            // Automatically save/cache played Surah text & audio to mobile on first play for instant repeat opens
            autoCacheAudioJob?.cancel()
            autoCacheAudioJob =
                viewModelScope.launch {
                    runCatching {
                        quranRepository.precachePlayedSurahAudio(
                            reciter = reciter,
                            surah = surah,
                            ayahs = ayahs,
                            arabicAyahSegments = arabicAyahSegments,
                            startAyahNumber = clampedStart,
                        )
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.w(TAG, "Background audio pre-cache failed safely", err)
                    }
                }

            persistPreferences()
        }
    }

    fun playOfflineEntity(entity: DownloadedSurahEntity) {
        if (_isAudioMuted.value) {
            _isAudioMuted.value = false
        }
        val reciter =
            _reciters.value.firstOrNull {
                it.id == entity.reciterId
            } ?: Reciter(
                id = entity.reciterId,
                name = entity.reciterName,
                riwayat = "آف لائن محفوظ",
                serverUrl = "",
            )

        val surah = SurahCatalog.findSurah(entity.surahNumber)
        val downloadedLang = TranslationLanguage.fromCode(entity.translationLanguage)
        val effectiveLang =
            if (downloadedLang != TranslationLanguage.NONE) downloadedLang
            else _selectedLanguage.value

        _pendingTargetAyah.value = null
        _currentReaderAyah.value = 1
        _selectedReciter.value = reciter
        _selectedSurah.value = surah
        _selectedLanguage.value = effectiveLang
        if (_audioMode.value != AudioTranslationMode.ARABIC_ONLY && effectiveLang != TranslationLanguage.NONE) {
            syncAudioModeToLanguage(effectiveLang)
        }
        val activeAudioMode = _audioMode.value

        val selectedVoiceId = _selectedElevenLabsVoiceId.value
        val preferCustomClonedVoice =
            selectedVoiceId.isNotBlank() &&
                quranRepository.getCustomElevenLabsVoices().any { it.voiceId == selectedVoiceId }
        val selectedVoiceName =
            _elevenLabsVoices.value
                .firstOrNull { it.voiceId == selectedVoiceId }?.name
                ?: selectedVoiceId
        val selectedModelId = _selectedElevenLabsModel.value.modelId

        loadSurahAyahs(surah.number)
        playSpecificJob?.cancel()
        playbackController.prepareSwitchTransition(
            reciter = reciter,
            surah = surah,
            startAyahNumber = 1,
            audioMode = activeAudioMode,
            translationLanguage = effectiveLang,
        )
        playSpecificJob = viewModelScope.launch {
            val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surah.number, 1)
            val cachedAyahs =
                (_ayahsState.value as? UiState.Success)?.data
                    ?.takeIf {
                        _selectedSurah.value.number == surah.number &&
                            it.size == surah.ayahCount &&
                            it.firstOrNull()?.globalNumber == expectedFirstGlobal
                    }
                    ?: quranRepository.fetchSurahAyahs(surah.number).getOrNull().orEmpty()

            val arabicSegments =
                if (
                    cachedAyahs.isNotEmpty() &&
                    activeAudioMode != AudioTranslationMode.URDU_ONLY &&
                    activeAudioMode != AudioTranslationMode.SINDHI_ONLY &&
                    activeAudioMode != AudioTranslationMode.ENGLISH_ONLY
                ) {
                    quranRepository.fetchReciterAyahAudioSegments(
                        surahNumber = surah.number,
                        reciter = reciter,
                        ayahs = cachedAyahs,
                        localAudioPath = entity.localAudioPath,
                    )
                } else {
                    emptyMap()
                }

            playbackController.playRecitation(
                reciter = reciter,
                surah = surah,
                translationLanguage = effectiveLang,
                audioMode = activeAudioMode,
                ayahs = cachedAyahs,
                arabicAyahSegments = arabicSegments,
                localAudioPath = entity.localAudioPath,
                startAyahNumber = 1,
                useElevenLabsForSindhi = _useElevenLabsForSindhi.value,
                elevenLabsVoiceId = selectedVoiceId,
                elevenLabsVoiceName = selectedVoiceName,
                elevenLabsModelId = selectedModelId,
                preferCustomClonedVoice = preferCustomClonedVoice,
            )
            persistPreferences()
        }
    }

    fun playFavorite(fav: FavoriteRecitation) {
        val surahNum =
            fav.surahNumber.toInt().coerceIn(1, 114)

        val reciter =
            _reciters.value.firstOrNull {
                it.id == fav.reciterId ||
                    it.name == fav.reciterName
            } ?: Reciter(
                id = fav.reciterId,
                name = fav.reciterName,
                riwayat = "حفص عن عاصم",
                serverUrl =
                    fav.audioUrl.substringBeforeLast("/") + "/",
            )

        val surah = SurahCatalog.findSurah(surahNum)
        val lang =
            TranslationLanguage.fromCode(fav.translationLanguage)

        playSpecific(reciter, surah, lang)
    }

    fun loopFavorite(fav: FavoriteRecitation) {
        val surahNum = fav.surahNumber.toInt().coerceIn(1, 114)
        val reciter =
            _reciters.value.firstOrNull {
                it.id == fav.reciterId ||
                    it.name == fav.reciterName
            } ?: Reciter(
                id = fav.reciterId,
                name = fav.reciterName,
                riwayat = "حفص عن عاصم",
                serverUrl = fav.audioUrl.substringBeforeLast("/") + "/",
            )
        val surah = SurahCatalog.findSurah(surahNum)
        val lang = TranslationLanguage.fromCode(fav.translationLanguage)
        val current = playbackState.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.reciter?.id == reciter.id &&
                current.translationLanguage == lang
        if (sameContext && current.isPlaying) {
            playbackController.setLoopEnabled(!current.isLooping)
        } else {
            playSpecific(
                reciter = reciter,
                surah = surah,
                language = lang,
                startAyahNumber = 1,
                singleAyahOnly = false,
                loopEnabled = true,
            )
        }
    }

    fun downloadFavorite(fav: FavoriteRecitation) {
        val surahNum = fav.surahNumber.toInt().coerceIn(1, 114)
        val reciter =
            _reciters.value.firstOrNull {
                it.id == fav.reciterId ||
                    it.name == fav.reciterName
            } ?: Reciter(
                id = fav.reciterId,
                name = fav.reciterName,
                riwayat = "حفص عن عاصم",
                serverUrl = fav.audioUrl.substringBeforeLast("/") + "/",
            )
        val surah = SurahCatalog.findSurah(surahNum)
        val lang = TranslationLanguage.fromCode(fav.translationLanguage)
        downloadOffline(reciter, surah, lang)
    }

    fun loopBookmarkAyah(bookmark: RecitationBookmark) {
        val surahNum = bookmark.surahNumber.toInt().coerceIn(1, 114)
        val surah = SurahCatalog.findSurah(surahNum)
        val ayahNum = bookmark.ayahNumber.toInt().coerceIn(1, surah.ayahCount)
        val reciter =
            if (hasManualReciterSelectionThisSession) {
                _selectedReciter.value
            } else {
                _reciters.value.firstOrNull {
                    it.id == bookmark.reciterId ||
                        it.name == bookmark.reciterName
                } ?: _selectedReciter.value
            }
        val lang = TranslationLanguage.fromCode(bookmark.translationLanguage)
        val current = playbackState.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.currentAyahNumber == ayahNum &&
                current.reciter?.id == reciter.id
        if (sameContext && current.isPlaying) {
            playbackController.setLoopEnabled(!current.isLooping)
        } else {
            hasManualSurahSelectionThisSession = false
            _selectedReciter.value = reciter
            _selectedLanguage.value = lang
            _pendingTargetAyah.value = ayahNum
            _currentReaderAyah.value = ayahNum
            playSpecific(
                reciter = reciter,
                surah = surah,
                language = lang,
                startAyahNumber = ayahNum,
                singleAyahOnly = true,
                loopEnabled = true,
            )
        }
    }

    fun togglePlayPause() {
        togglePlayPauseAndReportStarted()
    }

    fun togglePlayPauseAndReportStarted(): Boolean {
        val current = playbackState.value
        val desiredReciter = _selectedReciter.value
        val desiredSurah = _selectedSurah.value
        val desiredAyah =
            (_pendingTargetAyah.value ?: _currentReaderAyah.value)
                .coerceIn(1, desiredSurah.ayahCount)
        val sameContext =
            current.surah?.number == desiredSurah.number &&
                current.reciter?.id == desiredReciter.id &&
                current.audioMode == _audioMode.value

        if (current.isPlaying && sameContext) {
            flushActivePlaybackResumePosition()
            playbackController.togglePlayPause()
            return false
        }
        if (current.isVisible && !current.isStopped && sameContext &&
            _pendingTargetAyah.value == null &&
            current.currentAyahNumber == desiredAyah
        ) {
            if (_isAudioMuted.value) {
                _isAudioMuted.value = false
            }
            playbackController.resumePlayback()
            return true
        }
        if (current.isVisible && current.isStopped && sameContext) {
            playSpecific(
                reciter = desiredReciter,
                surah = desiredSurah,
                language = _selectedLanguage.value,
                startAyahNumber = desiredAyah,
            )
            return true
        }
        val bm = resumeBookmark.value ?: quranRepository.getLocalResumeBookmark()
        if (!hasManualSurahSelectionThisSession &&
            !hasManualReciterSelectionThisSession &&
            _pendingTargetAyah.value == null &&
            bm != null
        ) {
            resumeFromBookmark(bm, startAudio = true)
        } else {
            playCurrentSelection(startAyahNumber = desiredAyah)
        }
        return true
    }

    fun stopPlayback() {
        autoCacheAudioJob?.cancel()
        flushActivePlaybackResumePosition()
        playbackController.stopPlayback()
    }

    fun forwardPlayback() {
        val current = playbackState.value
        val selected = _selectedSurah.value

        if (current.isVisible && !current.isStopped && current.surah?.number == selected.number) {
            playbackController.forwardOrNext()
        } else if (current.isVisible && current.isStopped && current.surah?.number == selected.number) {
            val nextAyah = ((current.currentAyahNumber ?: 1) + 1).coerceIn(1, selected.ayahCount)
            playSpecific(
                reciter = current.reciter ?: _selectedReciter.value,
                surah = selected,
                language = current.translationLanguage,
                startAyahNumber = nextAyah,
            )
        } else {
            val bm = resumeBookmark.value ?: quranRepository.getLocalResumeBookmark()
            val baseAyah =
                _pendingTargetAyah.value
                    ?: _currentReaderAyah.value.takeIf { it > 1 }
                    ?: bm?.takeIf { it.surahNumber.toInt() == selected.number }?.ayahNumber?.toInt()
                    ?: 1
            val targetAyah = (baseAyah + 1).coerceIn(1, selected.ayahCount)
            playCurrentSelection(startAyahNumber = targetAyah)
        }
    }

    fun reversePlayback() {
        val current = playbackState.value
        val selected = _selectedSurah.value

        if (current.isVisible && !current.isStopped && current.surah?.number == selected.number) {
            playbackController.reverseOrPrevious()
        } else if (current.isVisible && current.isStopped && current.surah?.number == selected.number) {
            val prevAyah = ((current.currentAyahNumber ?: 2) - 1).coerceIn(1, selected.ayahCount)
            playSpecific(
                reciter = current.reciter ?: _selectedReciter.value,
                surah = selected,
                language = current.translationLanguage,
                startAyahNumber = prevAyah,
            )
        } else {
            val bm = resumeBookmark.value ?: quranRepository.getLocalResumeBookmark()
            val baseAyah =
                _pendingTargetAyah.value
                    ?: _currentReaderAyah.value.takeIf { it > 1 }
                    ?: bm?.takeIf { it.surahNumber.toInt() == selected.number }?.ayahNumber?.toInt()
                    ?: 2
            val targetAyah = (baseAyah - 1).coerceAtLeast(1)
            playCurrentSelection(startAyahNumber = targetAyah)
        }
    }

    fun stepSpeedSlower() =
        playbackController.stepSpeedSlower()

    fun stepSpeedFaster() =
        playbackController.stepSpeedFaster()

    fun seekTo(ms: Long) =
        playbackController.seekTo(ms)

    fun setPlayerExpanded(expanded: Boolean) =
        playbackController.setExpanded(expanded)

    fun closePlayer() {
        autoCacheAudioJob?.cancel()
        flushActivePlaybackResumePosition()
        playbackController.closePlayer()
    }

    fun setPendingTargetAyah(ayahNumber: Int?) {
        _pendingTargetAyah.value = ayahNumber
        if (ayahNumber != null) {
            _currentReaderAyah.value = ayahNumber.coerceIn(1, _selectedSurah.value.ayahCount)
        }
    }

    fun consumePendingTargetAyah() {
        _pendingTargetAyah.value = null
    }

    fun updateReadingPosition(
        surah: SurahInfo,
        ayahNumber: Int,
        ayahSnippet: String
    ) {
        if (surah.number == _selectedSurah.value.number) {
            _currentReaderAyah.value = ayahNumber.coerceIn(1, surah.ayahCount)
        }
        debouncedResumeSaveJob?.cancel()

        debouncedResumeSaveJob =
            viewModelScope.launch {
                delay(1200L)

                saveResumeBookmarkInternal(
                    surah = surah,
                    ayahNumber = ayahNumber,
                    ayahSnippet = ayahSnippet,
                    reciter = _selectedReciter.value,
                    language = _selectedLanguage.value,
                )
            }
    }

    fun saveResumePositionNow(
        surah: SurahInfo,
        ayahNumber: Int,
        ayahSnippet: String,
        showConfirmation: Boolean = true,
    ) {
        debouncedResumeSaveJob?.cancel()

        viewModelScope.launch {
            val result =
                saveResumeBookmarkInternal(
                    surah = surah,
                    ayahNumber = ayahNumber,
                    ayahSnippet = ayahSnippet,
                    reciter = _selectedReciter.value,
                    language = _selectedLanguage.value,
                )

            if (showConfirmation) {
                result
                    .onSuccess {
                        _statusMessage.value =
                            "تلاوت جي جاءِ (${surah.nameArabic} : آيت $ayahNumber) فون ميموري ۾ محفوظ ٿي وئي"
                    }
                    .onFailure {
                        _statusMessage.value =
                            "تلاوت جي جاءِ (${surah.nameArabic} : آيت $ayahNumber) فون ۾ محفوظ ٿي وئي"
                    }
            }
        }
    }

    fun toggleAyahBookmark(
        surah: SurahInfo,
        ayah: AyahItem
    ) {
        val snippet = ayah.arabicText.take(200)
        val reciter = _selectedReciter.value
        val language = _selectedLanguage.value
        val docId = quranRepository.ayahBookmarkDocId(surah.number, ayah.numberInSurah)
        val currentlySaved =
            ((bookmarksState.value as? UiState.Success)?.data.orEmpty())
                .any { it.id == docId }
        val targetBookmarked = !currentlySaved

        _statusMessage.value =
            if (targetBookmarked) {
                "آيت ${ayah.numberInSurah} فون ميموري ۾ نشاني طور محفوظ ٿي وئي"
            } else {
                "آيت ${ayah.numberInSurah} جي نشاني هٽائي وئي"
            }

        viewModelScope.launch {
            quranRepository.setLocalAyahBookmarkState(
                surah = surah,
                ayahNumber = ayah.numberInSurah,
                ayahSnippet = snippet,
                reciter = reciter,
                language = language,
                isBookmarked = targetBookmarked,
            )

            if (targetBookmarked) {
                saveResumeBookmarkInternal(
                    surah = surah,
                    ayahNumber = ayah.numberInSurah,
                    ayahSnippet = snippet,
                    reciter = reciter,
                    language = language,
                )
            }
        }
    }

    fun removeBookmark(bookmarkId: String) {
        _statusMessage.value = "نشاني ختم ڪئي وئي"

        viewModelScope.launch {
            quranRepository.removeLocalBookmark(bookmarkId)
        }
    }

    fun resumeFromBookmark(
        bookmark: RecitationBookmark,
        startAudio: Boolean
    ) {
        val surahNum =
            bookmark.surahNumber.toInt().coerceIn(1, 114)

        val ayahNum =
            bookmark.ayahNumber.toInt().coerceAtLeast(1)

        val surah = SurahCatalog.findSurah(surahNum)

        val reciter =
            if (hasManualReciterSelectionThisSession) {
                _selectedReciter.value
            } else {
                _reciters.value.firstOrNull {
                    it.id == bookmark.reciterId ||
                        it.name == bookmark.reciterName
                } ?: _selectedReciter.value
            }

        val lang =
            TranslationLanguage.fromCode(bookmark.translationLanguage)

        _selectedReciter.value = reciter
        _selectedLanguage.value = lang
        _pendingTargetAyah.value = ayahNum
        _currentReaderAyah.value = ayahNum
        hasManualSurahSelectionThisSession = false

        if (_selectedSurah.value.number != surah.number) {
            _selectedSurah.value = surah
            loadSurahAyahs(surah.number)
        }

        if (startAudio) {
            playSpecific(
                reciter = reciter,
                surah = surah,
                language = lang,
                startAyahNumber = ayahNum,
            )
        }
    }

    private fun flushActivePlaybackResumePosition() {
        val current = playbackState.value
        val surah = current.surah ?: return
        val ayahNum = current.currentAyahNumber ?: return
        val reciter = current.reciter ?: _selectedReciter.value
        val snippet = findAyahSnippet(surah.number, ayahNum)

        viewModelScope.launch {
            saveResumeBookmarkInternal(
                surah = surah,
                ayahNumber = ayahNum,
                ayahSnippet = snippet,
                reciter = reciter,
                language = _selectedLanguage.value,
            )
        }
    }

    private suspend fun saveResumeBookmarkInternal(
        surah: SurahInfo,
        ayahNumber: Int,
        ayahSnippet: String,
        reciter: Reciter,
        language: TranslationLanguage,
    ): Result<Unit> {
        val key =
            "${surah.number}_${ayahNumber}_${reciter.id}_${language.code}"

        if (key == lastSavedResumeKey) {
            return Result.success(Unit)
        }

        quranRepository.saveLocalResumeBookmark(
            surah = surah,
            ayahNumber = ayahNumber,
            ayahSnippet = ayahSnippet,
            reciter = reciter,
            language = language,
        )

        lastSavedResumeKey = key
        return Result.success(Unit)
    }

    private fun findAyahSnippet(
        surahNumber: Int,
        ayahNumber: Int
    ): String {
        val ayahs =
            (_ayahsState.value as? UiState.Success)?.data.orEmpty()

        if (_selectedSurah.value.number == surahNumber) {
            ayahs.firstOrNull {
                it.numberInSurah == ayahNumber
            }?.arabicText?.let {
                return it.take(200)
            }
        }

        return "${SurahCatalog.findSurah(surahNumber).nameArabic} • آيت $ayahNumber"
    }

    fun togglePinnedFavoriteSurah(surah: SurahInfo) {
        viewModelScope.launch {
            val added = quranRepository.togglePinnedFavoriteSurah(surah.number)
            _statusMessage.value =
                if (added) {
                    "${surah.nameArabic} پسنديده سورتن ۾ شامل ٿي وئي"
                } else {
                    "${surah.nameArabic} پسنديده سورتن مان هٽائي وئي"
                }
        }
    }

    fun togglePinnedFavoriteAyah(
        surahNumber: Int,
        ayahNumber: Int,
    ) {
        val surah = SurahCatalog.findSurah(surahNumber)
        val cleanAyah = ayahNumber.coerceIn(1, surah.ayahCount)
        viewModelScope.launch {
            val added = quranRepository.togglePinnedFavoriteAyah(surah.number, cleanAyah)
            _statusMessage.value =
                if (added) {
                    "${surah.nameArabic} آيت $cleanAyah پسنديده آيات ۾ شامل ٿي وئي"
                } else {
                    "${surah.nameArabic} آيت $cleanAyah پسنديده آيات مان هٽائي وئي"
                }
        }
    }

    fun playFavoriteQuickAyah(item: FavoriteAyahQuickItem) {
        val surah = SurahCatalog.findSurah(item.surahNumber)
        val cleanAyah = item.ayahNumber.coerceIn(1, surah.ayahCount)
        val current = playbackState.value
        val activeReciter = _selectedReciter.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.currentAyahNumber == cleanAyah &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            pausePlayback()
        } else if (sameContext) {
            resumePlayback()
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = cleanAyah
            _currentReaderAyah.value = cleanAyah
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = cleanAyah,
                singleAyahOnly = true,
            )
        }
    }

    fun loopFavoriteQuickAyah(item: FavoriteAyahQuickItem) {
        val surah = SurahCatalog.findSurah(item.surahNumber)
        val cleanAyah = item.ayahNumber.coerceIn(1, surah.ayahCount)
        val current = playbackState.value
        val activeReciter = _selectedReciter.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.currentAyahNumber == cleanAyah &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            playbackController.setLoopEnabled(!current.isLooping)
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = cleanAyah
            _currentReaderAyah.value = cleanAyah
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = cleanAyah,
                singleAyahOnly = true,
                loopEnabled = true,
            )
        }
    }

    fun playQuranDua(dua: QuranDuaItem) {
        val surah = SurahCatalog.findSurah(dua.surahNumber)
        val cleanAyah = dua.ayahNumber.coerceIn(1, surah.ayahCount)
        val current = playbackState.value
        val activeReciter = _selectedReciter.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.currentAyahNumber == cleanAyah &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            pausePlayback()
        } else if (sameContext) {
            resumePlayback()
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = cleanAyah
            _currentReaderAyah.value = cleanAyah
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = cleanAyah,
                singleAyahOnly = true,
            )
        }
    }

    fun loopQuranDua(dua: QuranDuaItem) {
        val surah = SurahCatalog.findSurah(dua.surahNumber)
        val cleanAyah = dua.ayahNumber.coerceIn(1, surah.ayahCount)
        val current = playbackState.value
        val activeReciter = _selectedReciter.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.currentAyahNumber == cleanAyah &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            playbackController.setLoopEnabled(!current.isLooping)
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = cleanAyah
            _currentReaderAyah.value = cleanAyah
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = cleanAyah,
                singleAyahOnly = true,
                loopEnabled = true,
            )
        }
    }

    fun playFavoriteQuickSurah(surah: SurahInfo) {
        val current = playbackState.value
        val activeReciter = _selectedReciter.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            pausePlayback()
        } else if (sameContext) {
            resumePlayback()
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = null
            _selectedSurah.value = surah
            _currentReaderAyah.value = 1
            loadSurahAyahs(surah.number)
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = 1,
            )
        }
    }

    fun loopCurrentFavoriteSurah() {
        val surah = _selectedSurah.value
        val activeReciter = _selectedReciter.value
        val current = playbackState.value
        val sameContext =
            current.isVisible &&
                !current.isStopped &&
                current.surah?.number == surah.number &&
                current.reciter?.id == activeReciter.id &&
                current.audioMode == _audioMode.value
        if (current.isPlaying && sameContext) {
            playbackController.setLoopEnabled(!current.isLooping)
        } else {
            hasManualSurahSelectionThisSession = true
            _pendingTargetAyah.value = null
            _currentReaderAyah.value = 1
            playSpecific(
                reciter = activeReciter,
                surah = surah,
                language = _selectedLanguage.value,
                startAyahNumber = 1,
                singleAyahOnly = false,
                loopEnabled = true,
            )
        }
    }

    fun toggleFavorite(
        reciter: Reciter = _selectedReciter.value,
        surah: SurahInfo = _selectedSurah.value,
        language: TranslationLanguage = _selectedLanguage.value,
    ) {
        val docId = quranRepository.favoriteDocId(reciter.id, surah.number, language)
        val currentlyFav =
            ((favoritesState.value as? UiState.Success)?.data.orEmpty())
                .any { it.id == docId }
        val targetFav = !currentlyFav

        _statusMessage.value =
            if (targetFav) {
                "پسنديده تلاوت فون ميموري ۾ محفوظ ٿي وئي"
            } else {
                "پسنديده مان هٽائي وئي"
            }

        viewModelScope.launch {
            quranRepository.setLocalFavoriteState(
                reciter = reciter,
                surah = surah,
                language = language,
                isFavorite = targetFav,
            )
            if (targetFav) {
                quranRepository.setPinnedFavoriteSurah(surah.number, true)
            }
        }
    }

    fun removeFavorite(favoriteId: String) {
        _statusMessage.value = "پسنديده مان هٽائي وئي"

        viewModelScope.launch {
            quranRepository.removeLocalFavorite(favoriteId)
        }
    }

    fun downloadOffline(
        reciter: Reciter = _selectedReciter.value,
        surah: SurahInfo = _selectedSurah.value,
        language: TranslationLanguage = _selectedLanguage.value,
    ) {
        val key =
            quranRepository.downloadKey(
                reciter.id,
                surah.number,
                language
            )

        if (_downloadStates.value[key] is DownloadState.Downloading) {
            return
        }

        _downloadStates.update {
            it + (key to DownloadState.Downloading(0.02f))
        }
        viewModelScope.launch {
            val result =
                downloadSemaphore.withPermit {
                    quranRepository.downloadSurahOffline(
                        reciter,
                        surah,
                        language
                    ) { progress ->
                        _downloadStates.update {
                            it + (key to DownloadState.Downloading(progress.coerceAtLeast(0.05f)))
                        }
                    }
                }

            result
                .onSuccess { entity ->
                    _downloadStates.update {
                        it + (
                            key to DownloadState.Downloaded(
                                entity.localAudioPath,
                                entity.fileSizeBytes
                            )
                        )
                    }

                    _statusMessage.value =
                        "${surah.nameArabic} آف لائن ڊائون لوڊ مڪمل"
                }
                .onFailure { err ->
                    val msg =
                        err.localizedMessage ?: "ڊائون لوڊ ناڪام ٿيو"

                    _downloadStates.update {
                        it + (key to DownloadState.Failed(msg))
                    }

                    _statusMessage.value = msg
                }
        }
    }

    fun deleteOfflineDownload(entity: DownloadedSurahEntity) {
        viewModelScope.launch {
            quranRepository.deleteOfflineDownload(entity)

            _downloadStates.update {
                it - entity.compositeKey
            }

            _statusMessage.value = "آف لائن فائل ختم ڪئي وئي"
        }
    }

    fun setGeminiTargetAyah(ayah: AyahItem?) {
        _geminiTargetAyah.value = ayah
    }

    fun askGemini(
        question: String,
        ayah: AyahItem? = _geminiTargetAyah.value,
        displayLabel: String = question,
    ) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return

        _geminiTargetAyah.value = ayah
        geminiJob?.cancel()

        val historySnapshot = _geminiMessages.value
        val userEntry =
            GeminiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                isUser = true,
                text = displayLabel.trim(),
            )
        _geminiMessages.value = historySnapshot + userEntry
        _geminiState.value = GeminiUiState.Loading

        val prompt =
            quranAiAssistant.buildAyahPrompt(
                surah = _selectedSurah.value,
                ayah = ayah,
                language = _selectedLanguage.value,
                question = cleanQuestion,
            )

        geminiJob =
            viewModelScope.launch {
                try {
                    val reply =
                        quranAiAssistant.streamChatTurn(
                            history = historySnapshot,
                            userPrompt = prompt,
                            onDelta = { partial ->
                                _geminiState.value = GeminiUiState.Streaming(partial)
                            },
                        )

                    if (reply.isNotBlank()) {
                        val aiEntry =
                            GeminiChatMessage(
                                id = "m_${System.currentTimeMillis()}",
                                isUser = false,
                                text = reply,
                            )
                        _geminiMessages.update { it + aiEntry }
                        _geminiState.value = GeminiUiState.Success(reply)
                    } else {
                        _geminiState.value =
                            GeminiUiState.Error("Gemini پاران جواب خالي آيو، مهرباني ڪري ٻيهر ڪوشش ڪريو")
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Gemini timed out after fallback attempt", e)
                    _geminiState.value =
                        GeminiUiState.Error("جواب ملڻ ۾ وقت وڌي ويو، مهرباني ڪري ٻيهر ڪوشش ڪريو")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini generation failed", e)
                    val friendlyMsg = quranAiAssistant.describeFailure(e)
                    _geminiState.value = GeminiUiState.Error(friendlyMsg)
                }
            }
    }

    fun clearGeminiConversation() {
        geminiJob?.cancel()
        _geminiMessages.value = emptyList()
        _geminiState.value = GeminiUiState.Idle
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        autoCacheAudioJob?.cancel()
        wordEnrichmentJob?.cancel()
        playSpecificJob?.cancel()
        loadSurahJob?.cancel()
        debouncedResumeSaveJob?.cancel()
        geminiJob?.cancel()
        playbackController.release()
    }

    private companion object {
        const val TAG = "QuranViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
