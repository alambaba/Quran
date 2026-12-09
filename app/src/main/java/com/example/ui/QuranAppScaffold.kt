package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.UiState
import com.example.viewmodel.HomeTab
import com.example.viewmodel.QuranViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_FULLSCREEN_READER = "fullscreen_reader"

private tailrec fun Context.unwrapActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.unwrapActivity()
    else -> null
  }

@Composable
fun QuranAppNavigation(
  viewModel: QuranViewModel,
  userEmail: String?,
  onSignedOut: () -> Unit,
) {
  val navController = rememberNavController()
  val context = LocalContext.current
  val view = LocalView.current
  val activity = remember(context) { context.unwrapActivity() }
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val reciters by viewModel.reciters.collectAsStateWithLifecycle()
  val selectedReciter by viewModel.selectedReciter.collectAsStateWithLifecycle()
  val selectedSurah by viewModel.selectedSurah.collectAsStateWithLifecycle()
  val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
  val audioMode by viewModel.audioMode.collectAsStateWithLifecycle()
  val readerDisplayMode by viewModel.readerDisplayMode.collectAsStateWithLifecycle()
  val wordByWordEnabled by viewModel.wordByWordEnabled.collectAsStateWithLifecycle()
  val autoFitFontEnabled by viewModel.autoFitFontEnabled.collectAsStateWithLifecycle()
  val isImmersiveFullScreen by viewModel.isImmersiveFullScreen.collectAsStateWithLifecycle()
  val autoPhaseFullScreenEnabled by viewModel.autoPhaseFullScreenEnabled.collectAsStateWithLifecycle()
  val autoScrollEnabled by viewModel.autoScrollEnabled.collectAsStateWithLifecycle()
  val offScreenPlayEnabled by viewModel.offScreenPlayEnabled.collectAsStateWithLifecycle()
  val isAudioMuted by viewModel.isAudioMuted.collectAsStateWithLifecycle()
  val useElevenLabsForSindhi by viewModel.useElevenLabsForSindhi.collectAsStateWithLifecycle()
  val selectedElevenLabsVoiceId by viewModel.selectedElevenLabsVoiceId.collectAsStateWithLifecycle()
  val selectedElevenLabsModel by viewModel.selectedElevenLabsModel.collectAsStateWithLifecycle()
  val elevenLabsVoices by viewModel.elevenLabsVoices.collectAsStateWithLifecycle()
  val isTestingVoice by viewModel.isTestingVoice.collectAsStateWithLifecycle()
  val voiceTestFeedback by viewModel.voiceTestFeedback.collectAsStateWithLifecycle()
  val hasElevenLabsApiKey by viewModel.hasElevenLabsApiKeyState.collectAsStateWithLifecycle()
  val maskedUserElevenLabsApiKey by viewModel.maskedUserElevenLabsApiKey.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val isTranslationSheetOpen by viewModel.isTranslationSheetOpen.collectAsStateWithLifecycle()
  val readerFontSizeSp by viewModel.readerFontSizeSp.collectAsStateWithLifecycle()
  val ayahsState by viewModel.ayahsState.collectAsStateWithLifecycle()
  val downloads by viewModel.downloads.collectAsStateWithLifecycle()
  val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
  val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
  val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
  val resumeBookmark by viewModel.resumeBookmark.collectAsStateWithLifecycle()
  val pendingTargetAyah by viewModel.pendingTargetAyah.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val geminiMessages by viewModel.geminiMessages.collectAsStateWithLifecycle()
  val geminiState by viewModel.geminiState.collectAsStateWithLifecycle()
  val geminiTargetAyah by viewModel.geminiTargetAyah.collectAsStateWithLifecycle()

  // On-Screen Play keeps screen awake while playing; Off-Screen Play lets screen turn off automatically
  DisposableEffect(offScreenPlayEnabled, playbackState.isPlaying, view, activity) {
    val shouldKeepAwake = !offScreenPlayEnabled && playbackState.isPlaying
    view.keepScreenOn = shouldKeepAwake
    val window = activity?.window
    if (shouldKeepAwake) {
      window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    } else {
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    onDispose {
      view.keepScreenOn = false
      window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
  }

  var isVoiceSheetOpen by remember { mutableStateOf(false) }
  var isArabicQariSheetOpen by remember { mutableStateOf(false) }
  var isGeminiSheetOpen by remember { mutableStateOf(false) }
  var isMoreOptionsSheetOpen by remember { mutableStateOf(false) }
  var homeVisibleAyahNumber by remember(selectedSurah.number) { mutableIntStateOf(1) }
  var localToastMessage by remember { mutableStateOf<String?>(null) }

  val activeVoiceLabel =
    remember(elevenLabsVoices, selectedElevenLabsVoiceId) {
      elevenLabsVoices.firstOrNull { it.voiceId == selectedElevenLabsVoiceId }?.name
        ?: selectedElevenLabsVoiceId.take(8)
    }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }
  LaunchedEffect(localToastMessage) {
    val msg = localToastMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      localToastMessage = null
    }
  }

  val favoritesList = (favoritesState as? UiState.Success)?.data.orEmpty()
  val bookmarksList = (bookmarksState as? UiState.Success)?.data.orEmpty()
  val isCurrentSurahFavorite =
    remember(favoritesList, selectedReciter.id, selectedSurah.number, selectedLanguage.code) {
      val favKey =
        "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${selectedSurah.number}_${selectedLanguage.code}"
      favoritesList.any { it.id == favKey }
    }

  fun openFullScreenReaderForPlay(ayahNumber: Int? = null) {
    if (ayahNumber != null) {
      viewModel.setPendingTargetAyah(ayahNumber)
    }
    viewModel.setImmersiveFullScreen(true)
    if (navController.currentDestination?.route != ROUTE_FULLSCREEN_READER) {
      navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
    }
  }

  NavHost(
    navController = navController,
    startDestination = ROUTE_DASHBOARD,
  ) {
    composable(ROUTE_DASHBOARD) {
      BackHandler(enabled = activeTab != HomeTab.DISCOVER) {
        viewModel.setActiveTab(HomeTab.DISCOVER)
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpandedScreen = maxWidth >= 840.dp

        Scaffold(
          modifier = Modifier.fillMaxSize(),
          containerColor = MaterialTheme.colorScheme.background,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          topBar = {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              shadowElevation = 2.dp,
              modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            ) {
              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    if (activeTab != HomeTab.DISCOVER) {
                      IconButton(
                        onClick = { viewModel.setActiveTab(HomeTab.DISCOVER) },
                        modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                          contentDescription = "واپسي",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    } else {
                      Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                      )
                    }
                    Column {
                      Text(
                        text = "قرآن پاڪ تلاوت",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = stringResource(R.string.developer_credits),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("developer_credits_header"),
                      )
                    }
                  }

                  if (userEmail != null) {
                    IconButton(
                      onClick = {
                        viewModel.closePlayer()
                        signOutUser(
                          credentialManager = credentialManager,
                          scope = scope,
                          onSignOutComplete = onSignedOut,
                        )
                      },
                      modifier =
                        Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                          .testTag("sign_out_button"),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "لاگ آئوٽ",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }

                // Show Navigation tabs only when user opened Search / Favorites / Downloads from the More sheet
                if (!isExpandedScreen && activeTab != HomeTab.DISCOVER) {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    listOf(
                      HomeTab.DISCOVER to Icons.Rounded.Home,
                      HomeTab.SEARCH to Icons.Rounded.Search,
                      HomeTab.FAVORITES to Icons.Rounded.Favorite,
                      HomeTab.DOWNLOADS to Icons.Rounded.DownloadForOffline,
                    ).forEach { (tab, icon) ->
                      val isSelected = activeTab == tab
                      Surface(
                        onClick = { viewModel.setActiveTab(tab) },
                        shape = RoundedCornerShape(12.dp),
                        color =
                          if (isSelected) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        contentColor =
                          if (isSelected) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSurface,
                        border =
                          if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                          else null,
                        modifier =
                          Modifier.weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("top_tab_${tab.name.lowercase()}"),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.Center,
                        ) {
                          Icon(
                            imageVector = icon,
                            contentDescription = tab.titleSindhi,
                            modifier = Modifier.size(17.dp),
                          )
                          Spacer(Modifier.width(4.dp))
                          Text(
                            text = tab.titleSindhi,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          },
          bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
              BottomAudioPlayerBar(
                playback = playbackState,
                onTogglePlayPause = {
                  if (playbackState.isPlaying) {
                    viewModel.pausePlayback()
                  } else if (playbackState.isVisible && !playbackState.isStopped) {
                    viewModel.resumePlayback()
                  } else {
                    viewModel.playFromAyah(homeVisibleAyahNumber)
                  }
                },
                onStop = viewModel::stopPlayback,
                onSpeedSlow = viewModel::stepSpeedSlower,
                onSpeedFast = viewModel::stepSpeedFaster,
                onSeekTo = viewModel::seekTo,
                onToggleExpand = { viewModel.setPlayerExpanded(!playbackState.isExpanded) },
                onClose = viewModel::closePlayer,
                onOpenFullScreenReader = { openFullScreenReaderForPlay(homeVisibleAyahNumber) },
              )

              SimpleMainFooterBar(
                isPlaying = playbackState.isPlaying,
                isFullScreenActive = false,
                onPlayPause = {
                  if (playbackState.isPlaying) {
                    viewModel.pausePlayback()
                  } else if (playbackState.isVisible && !playbackState.isStopped &&
                    playbackState.surah?.number == selectedSurah.number
                  ) {
                    viewModel.resumePlayback()
                  } else {
                    viewModel.playFromAyah(homeVisibleAyahNumber)
                  }
                },
                onStop = viewModel::stopPlayback,
                onReverse = viewModel::reversePlayback,
                onForward = viewModel::forwardPlayback,
                onToggleScreenSize = { openFullScreenReaderForPlay(homeVisibleAyahNumber) },
                onOpenOptions = { viewModel.openTranslationSheet(true) },
                onOpenElevenLabsMore = { isMoreOptionsSheetOpen = true },
              )
            }
          },
        ) { innerPadding ->
          Row(
            modifier =
              Modifier.fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
          ) {
            if (isExpandedScreen) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxHeight(),
              ) {
                listOf(
                  HomeTab.DISCOVER to Icons.Rounded.Home,
                  HomeTab.SEARCH to Icons.Rounded.Search,
                  HomeTab.FAVORITES to Icons.Rounded.Favorite,
                  HomeTab.DOWNLOADS to Icons.Rounded.DownloadForOffline,
                ).forEach { (tab, icon) ->
                  NavigationRailItem(
                    selected = activeTab == tab,
                    onClick = { viewModel.setActiveTab(tab) },
                    icon = { Icon(icon, contentDescription = tab.titleSindhi) },
                    label = { Text(tab.titleSindhi) },
                  )
                }
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              contentAlignment = Alignment.TopCenter,
            ) {
              Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                when (activeTab) {
                  HomeTab.DISCOVER ->
                    OpenQuranFirstPageContent(
                      reciters = reciters,
                      selectedReciter = selectedReciter,
                      selectedSurah = selectedSurah,
                      selectedLanguage = selectedLanguage,
                      audioMode = audioMode,
                      displayMode = readerDisplayMode,
                      wordByWordEnabled = wordByWordEnabled,
                      autoFitFontEnabled = autoFitFontEnabled,
                      autoPhaseFullScreenEnabled = autoPhaseFullScreenEnabled,
                      isAudioMuted = isAudioMuted,
                      fontSizeSp = readerFontSizeSp,
                      ayahsState = ayahsState,
                      playback = playbackState,
                      bookmarks = bookmarksList,
                      favorites = favoritesList,
                      pendingTargetAyah = pendingTargetAyah,
                      onConsumePendingTargetAyah = viewModel::consumePendingTargetAyah,
                      onSelectReciter = viewModel::selectReciter,
                      onSelectSurah = viewModel::selectSurah,
                      onCombinedModeClick = viewModel::setAudioAndTextCombinedMode,
                      onToggleAudioMute = viewModel::toggleAudioMute,
                      onToggleAyahBookmark = { ayah -> viewModel.toggleAyahBookmark(selectedSurah, ayah) },
                      onToggleFavoriteSelection = { viewModel.toggleFavorite() },
                      onOpenFullScreenAtAyah = { ayahNum -> openFullScreenReaderForPlay(ayahNum) },
                      onPlayFromAyah = viewModel::playFromAyah,
                      onPausePlayback = viewModel::pausePlayback,
                      onResumePlayback = viewModel::resumePlayback,
                      onAskGeminiAboutAyah = { ayah ->
                        viewModel.setGeminiTargetAyah(ayah)
                        isGeminiSheetOpen = true
                      },
                      onUpdateReadingPosition = { ayah ->
                        viewModel.updateReadingPosition(
                          surah = selectedSurah,
                          ayahNumber = ayah.numberInSurah,
                          ayahSnippet = ayah.arabicText.take(200),
                        )
                      },
                      onRetryLoad = { viewModel.loadSurahAyahs(selectedSurah.number) },
                      onShowStatusMessage = { msg -> localToastMessage = msg },
                      onVisibleAyahChanged = { ayahNum -> homeVisibleAyahNumber = ayahNum },
                    )

                  HomeTab.SEARCH ->
                    SearchTabContent(
                      searchQuery = searchQuery,
                      reciters = reciters,
                      selectedReciter = selectedReciter,
                      selectedSurah = selectedSurah,
                      selectedLanguage = selectedLanguage,
                      favorites = favoritesList,
                      downloads = downloads,
                      downloadStates = downloadStates,
                      onSearchQueryChange = viewModel::setSearchQuery,
                      onSelectReciter = viewModel::selectReciter,
                      onSelectSurah = viewModel::selectSurah,
                      onPlaySelection = { reciter, surah, lang ->
                        viewModel.playSpecific(reciter, surah, lang)
                        openFullScreenReaderForPlay()
                      },
                      onOpenFullScreenReader = { surah ->
                        viewModel.selectSurah(surah)
                        viewModel.setImmersiveFullScreen(false)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onToggleFavorite = { reciter, surah, lang ->
                        viewModel.toggleFavorite(reciter, surah, lang)
                      },
                      onDownloadOffline = { reciter, surah, lang ->
                        viewModel.downloadOffline(reciter, surah, lang)
                      },
                    )

                  HomeTab.FAVORITES ->
                    FavoritesTabContent(
                      bookmarksState = bookmarksState,
                      favoritesState = favoritesState,
                      selectedReciter = selectedReciter,
                      selectedSurah = selectedSurah,
                      selectedLanguage = selectedLanguage,
                      onToggleCurrentFavorite = { viewModel.toggleFavorite() },
                      onResumeBookmark = { bookmark, startAudio ->
                        viewModel.resumeFromBookmark(bookmark, startAudio = startAudio)
                        viewModel.setImmersiveFullScreen(startAudio)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onRemoveBookmark = viewModel::removeBookmark,
                      onPlayFavorite = { fav ->
                        viewModel.playFavorite(fav)
                        openFullScreenReaderForPlay()
                      },
                      onOpenFullScreenSurah = { surah ->
                        viewModel.selectSurah(surah)
                        viewModel.setImmersiveFullScreen(false)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onRemoveFavorite = viewModel::removeFavorite,
                    )

                  HomeTab.DOWNLOADS ->
                    DownloadsTabContent(
                      downloads = downloads,
                      onPlayOffline = { entity ->
                        viewModel.playOfflineEntity(entity)
                        openFullScreenReaderForPlay()
                      },
                      onOpenFullScreenSurah = { surah ->
                        viewModel.selectSurah(surah)
                        viewModel.setImmersiveFullScreen(false)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onDeleteDownload = viewModel::deleteOfflineDownload,
                    )
                }
              }
            }
          }
        }
      }
    }

    composable(ROUTE_FULLSCREEN_READER) {
      FullScreenSurahReaderScreen(
        surah = selectedSurah,
        selectedReciter = selectedReciter,
        ayahsState = ayahsState,
        selectedLanguage = selectedLanguage,
        audioMode = audioMode,
        displayMode = readerDisplayMode,
        wordByWordEnabled = wordByWordEnabled,
        autoFitFontEnabled = autoFitFontEnabled,
        isImmersiveFullScreen = isImmersiveFullScreen,
        autoPhaseFullScreenEnabled = autoPhaseFullScreenEnabled,
        autoScrollEnabled = autoScrollEnabled,
        offScreenPlayEnabled = offScreenPlayEnabled,
        fontSizeSp = readerFontSizeSp,
        playback = playbackState,
        bookmarks = bookmarksList,
        isFavoriteSurah = isCurrentSurahFavorite,
        resumeBookmark = resumeBookmark,
        pendingTargetAyah = pendingTargetAyah,
        onSetPendingTargetAyah = viewModel::setPendingTargetAyah,
        onConsumePendingTargetAyah = viewModel::consumePendingTargetAyah,
        onToggleBookmark = { ayah -> viewModel.toggleAyahBookmark(selectedSurah, ayah) },
        onToggleFavoriteSelection = { viewModel.toggleFavorite() },
        onSaveResumePositionNow = { ayah ->
          viewModel.saveResumePositionNow(
            surah = selectedSurah,
            ayahNumber = ayah.numberInSurah,
            ayahSnippet = ayah.arabicText.take(200),
            showConfirmation = false,
          )
        },
        onUpdateReadingPosition = { ayah ->
          viewModel.updateReadingPosition(
            surah = selectedSurah,
            ayahNumber = ayah.numberInSurah,
            ayahSnippet = ayah.arabicText.take(200),
          )
        },
        onBack = { navController.popBackStack() },
        onSelectSurah = viewModel::selectSurah,
        onOpenArabicQariPicker = { isArabicQariSheetOpen = true },
        onOpenVoiceSettings = { isVoiceSheetOpen = true },
        onOpenElevenLabsMore = { isMoreOptionsSheetOpen = true },
        onAskGeminiAboutAyah = { ayah ->
          viewModel.setGeminiTargetAyah(ayah)
          isGeminiSheetOpen = true
        },
        onSetWordByWordEnabled = viewModel::setWordByWordEnabled,
        onSetAutoFitFontEnabled = viewModel::setAutoFitFontEnabled,
        onSetImmersiveFullScreen = viewModel::setImmersiveFullScreen,
        onSetAutoPhaseFullScreen = viewModel::setAutoPhaseFullScreenEnabled,
        onOpenOptions = { viewModel.openTranslationSheet(true) },
        onIncreaseFont = viewModel::increaseFontSize,
        onDecreaseFont = viewModel::decreaseFontSize,
        onPlayFromAyah = viewModel::playFromAyah,
        onPausePlayback = viewModel::pausePlayback,
        onResumePlayback = viewModel::resumePlayback,
        onTogglePlayPause = viewModel::togglePlayPause,
        onTogglePlayPauseAndReportStarted = viewModel::togglePlayPauseAndReportStarted,
        onStopPlayback = viewModel::stopPlayback,
        onReversePlayback = viewModel::reversePlayback,
        onForwardPlayback = viewModel::forwardPlayback,
        onRetryLoad = { viewModel.loadSurahAyahs(selectedSurah.number) },
      )
    }
  }

  if (isTranslationSheetOpen) {
    SimpleOptionsSheet(
      selectedSurah = selectedSurah,
      selectedReciter = selectedReciter,
      selectedLanguage = selectedLanguage,
      audioMode = audioMode,
      displayMode = readerDisplayMode,
      wordByWordEnabled = wordByWordEnabled,
      autoFitFontEnabled = autoFitFontEnabled,
      fontSizeSp = readerFontSizeSp,
      isFullScreenActive = isImmersiveFullScreen,
      autoPhaseFullScreenEnabled = autoPhaseFullScreenEnabled,
      offScreenPlayEnabled = offScreenPlayEnabled,
      useElevenLabsForSindhi = useElevenLabsForSindhi,
      activeVoiceLabel = activeVoiceLabel,
      onSelectSurah = viewModel::selectSurah,
      onOpenArabicQariPicker = { isArabicQariSheetOpen = true },
      onSelectScreenTextMode = viewModel::selectScreenTextMode,
      onSelectAudioMode = viewModel::selectAudioMode,
      onSetWordByWordEnabled = viewModel::setWordByWordEnabled,
      onSetAutoFitFontEnabled = viewModel::setAutoFitFontEnabled,
      onIncreaseFont = viewModel::increaseFontSize,
      onDecreaseFont = viewModel::decreaseFontSize,
      onSetFontSize = viewModel::setFontSize,
      onSetFullScreenActive = { full ->
        viewModel.setImmersiveFullScreen(full)
        if (full && navController.currentDestination?.route != ROUTE_FULLSCREEN_READER) {
          viewModel.openTranslationSheet(false)
          navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
        }
      },
      onSetAutoPhaseFullScreen = viewModel::setAutoPhaseFullScreenEnabled,
      onToggleOffScreenPlay = viewModel::setOffScreenPlayEnabled,
      onOpenVoiceSettings = { isVoiceSheetOpen = true },
      onOpenGeminiAssistant = {
        viewModel.setGeminiTargetAyah(null)
        isGeminiSheetOpen = true
      },
      onPlayNow = {
        if (!playbackState.isPlaying) {
          viewModel.togglePlayPauseAndReportStarted()
        }
        openFullScreenReaderForPlay()
      },
      onOpenReader = {
        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
      },
      onDismiss = { viewModel.openTranslationSheet(false) },
    )
  }

  if (isArabicQariSheetOpen) {
    ArabicQariPickerSheet(
      reciters = reciters,
      selectedReciter = selectedReciter,
      onSelectReciter = viewModel::selectReciter,
      onPlayReciter = { reciter -> viewModel.playSpecific(reciter, selectedSurah, selectedLanguage) },
      onDismiss = { isArabicQariSheetOpen = false },
    )
  }

  if (isVoiceSheetOpen) {
    ElevenLabsVoiceSheet(
      useElevenLabsForSindhi = useElevenLabsForSindhi,
      hasApiKeyConfigured = hasElevenLabsApiKey,
      hasBundledApiKey = viewModel.hasBundledElevenLabsApiKey,
      maskedUserApiKey = maskedUserElevenLabsApiKey,
      selectedVoiceId = selectedElevenLabsVoiceId,
      selectedModel = selectedElevenLabsModel,
      voices = elevenLabsVoices,
      isTestingVoice = isTestingVoice,
      voiceTestFeedback = voiceTestFeedback,
      onClearVoiceTestFeedback = viewModel::clearVoiceTestFeedback,
      onSaveApiKey = viewModel::saveUserElevenLabsApiKey,
      onClearApiKey = viewModel::clearUserElevenLabsApiKey,
      onToggleUseElevenLabs = viewModel::setUseElevenLabsForSindhi,
      onSelectVoice = viewModel::selectElevenLabsVoice,
      onSelectModel = viewModel::selectElevenLabsModel,
      onAddCustomVoice = viewModel::addCustomElevenLabsVoice,
      onDeleteCustomVoice = viewModel::deleteCustomElevenLabsVoice,
      onTestVoice = viewModel::testElevenLabsVoice,
      onDismiss = {
        viewModel.clearVoiceTestFeedback()
        isVoiceSheetOpen = false
      },
    )
  }

  if (isMoreOptionsSheetOpen) {
    MoreOptionsAndElevenLabsSheet(
      useElevenLabsForSindhi = useElevenLabsForSindhi,
      activeVoiceLabel = activeVoiceLabel,
      onOpenElevenLabsSettings = { isVoiceSheetOpen = true },
      onOpenFullOptionsSheet = { viewModel.openTranslationSheet(true) },
      onOpenArabicQariPicker = { isArabicQariSheetOpen = true },
      onOpenGeminiAssistant = {
        viewModel.setGeminiTargetAyah(null)
        isGeminiSheetOpen = true
      },
      onNavigateTab = { tab ->
        if (navController.currentDestination?.route == ROUTE_FULLSCREEN_READER) {
          navController.popBackStack()
        }
        viewModel.setActiveTab(tab)
      },
      onDismiss = { isMoreOptionsSheetOpen = false },
    )
  }

  if (isGeminiSheetOpen) {
    GeminiQuranAssistantSheet(
      surah = selectedSurah,
      targetAyah = geminiTargetAyah,
      selectedLanguage = selectedLanguage,
      messages = geminiMessages,
      geminiState = geminiState,
      onAskQuestion = { question, label ->
        viewModel.askGemini(question = question, ayah = geminiTargetAyah, displayLabel = label)
      },
      onClearConversation = viewModel::clearGeminiConversation,
      onDismiss = { isGeminiSheetOpen = false },
    )
  }
}
