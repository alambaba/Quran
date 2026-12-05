package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
  val autoScrollEnabled by viewModel.autoScrollEnabled.collectAsStateWithLifecycle()
  val offScreenPlayEnabled by viewModel.offScreenPlayEnabled.collectAsStateWithLifecycle()
  val useElevenLabsForSindhi by viewModel.useElevenLabsForSindhi.collectAsStateWithLifecycle()
  val selectedElevenLabsVoiceId by viewModel.selectedElevenLabsVoiceId.collectAsStateWithLifecycle()
  val selectedElevenLabsModel by viewModel.selectedElevenLabsModel.collectAsStateWithLifecycle()
  val elevenLabsVoices by viewModel.elevenLabsVoices.collectAsStateWithLifecycle()
  val isTestingVoice by viewModel.isTestingVoice.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val isQuranHubExpanded by viewModel.isQuranHubExpanded.collectAsStateWithLifecycle()
  val isTranslationSheetOpen by viewModel.isTranslationSheetOpen.collectAsStateWithLifecycle()
  val readerFontSizeSp by viewModel.readerFontSizeSp.collectAsStateWithLifecycle()
  val ayahsState by viewModel.ayahsState.collectAsStateWithLifecycle()
  val downloads by viewModel.downloads.collectAsStateWithLifecycle()
  val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
  val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
  val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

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

  val favoritesList = (favoritesState as? UiState.Success)?.data.orEmpty()

  NavHost(
    navController = navController,
    startDestination = ROUTE_DASHBOARD,
  ) {
    composable(ROUTE_DASHBOARD) {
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
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = "قرآن پاڪ تلاوت",
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (!userEmail.isNullOrBlank()) {
                      Text(
                        text = userEmail,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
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
                    modifier = Modifier.testTag("sign_out_button"),
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.Logout,
                      contentDescription = "لاگ آئوٽ",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          },
          bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
              BottomAudioPlayerBar(
                playback = playbackState,
                onTogglePlayPause = viewModel::togglePlayPause,
                onStop = viewModel::stopPlayback,
                onSpeedSlow = viewModel::stepSpeedSlower,
                onSpeedFast = viewModel::stepSpeedFaster,
                onSeekTo = viewModel::seekTo,
                onToggleExpand = { viewModel.setPlayerExpanded(!playbackState.isExpanded) },
                onClose = viewModel::closePlayer,
                onOpenFullScreenReader = {
                  navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                },
              )

              if (!isExpandedScreen) {
                QuranBottomHubBar(
                  activeTab = activeTab,
                  isHubExpanded = isQuranHubExpanded,
                  selectedLanguage = selectedLanguage,
                  onSelectTab = viewModel::setActiveTab,
                  onToggleHub = viewModel::toggleQuranHub,
                  onHubPlay = { viewModel.playCurrentSelection() },
                  onHubSearch = { viewModel.setActiveTab(HomeTab.SEARCH) },
                  onHubTranslation = { viewModel.openTranslationSheet(true) },
                )
              }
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
                NavigationRailItem(
                  selected = isQuranHubExpanded,
                  onClick = viewModel::toggleQuranHub,
                  icon = { Icon(Icons.Rounded.MenuBook, contentDescription = "قرآن") },
                  label = { Text("قرآن") },
                )
              }
            }

            Box(
              modifier = Modifier.weight(1f).fillMaxHeight(),
              contentAlignment = Alignment.TopCenter,
            ) {
              Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                when (activeTab) {
                  HomeTab.DISCOVER ->
                    DiscoverTabContent(
                      reciters = reciters,
                      selectedReciter = selectedReciter,
                      selectedSurah = selectedSurah,
                      selectedLanguage = selectedLanguage,
                      audioMode = audioMode,
                      offScreenPlayEnabled = offScreenPlayEnabled,
                      useElevenLabsForSindhi = useElevenLabsForSindhi,
                      activeElevenLabsVoiceLabel = activeVoiceLabel,
                      favorites = favoritesList,
                      downloads = downloads,
                      downloadStates = downloadStates,
                      onSelectReciter = viewModel::selectReciter,
                      onSelectSurah = viewModel::selectSurah,
                      onSelectLanguage = viewModel::selectLanguage,
                      onSelectAudioMode = viewModel::selectAudioMode,
                      onToggleOffScreenPlay = viewModel::setOffScreenPlayEnabled,
                      onOpenVoiceSettings = { isVoiceSheetOpen = true },
                      onPlaySelection = { reciter, surah, lang ->
                        viewModel.playSpecific(reciter, surah, lang)
                      },
                      onOpenFullScreenReader = { surah ->
                        viewModel.selectSurah(surah)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onToggleFavorite = { reciter, surah, lang ->
                        viewModel.toggleFavorite(reciter, surah, lang)
                      },
                      onDownloadOffline = { reciter, surah, lang ->
                        viewModel.downloadOffline(reciter, surah, lang)
                      },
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
                      },
                      onOpenFullScreenReader = { surah ->
                        viewModel.selectSurah(surah)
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
                      favoritesState = favoritesState,
                      onPlayFavorite = viewModel::playFavorite,
                      onOpenFullScreenSurah = { surah ->
                        viewModel.selectSurah(surah)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onRemoveFavorite = viewModel::removeFavorite,
                    )

                  HomeTab.DOWNLOADS ->
                    DownloadsTabContent(
                      downloads = downloads,
                      onPlayOffline = viewModel::playOfflineEntity,
                      onOpenFullScreenSurah = { surah ->
                        viewModel.selectSurah(surah)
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

      if (isTranslationSheetOpen) {
        TranslationPickerSheet(
          selectedLanguage = selectedLanguage,
          audioMode = audioMode,
          onSelectLanguage = viewModel::selectLanguage,
          onSelectAudioMode = viewModel::selectAudioMode,
          onOpenVoiceSettings = { isVoiceSheetOpen = true },
          onPlayNow = { viewModel.playCurrentSelection() },
          onOpenFullScreen = {
            navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
          },
          onDismiss = { viewModel.openTranslationSheet(false) },
        )
      }
    }

    composable(ROUTE_FULLSCREEN_READER) {
      FullScreenSurahReaderScreen(
        surah = selectedSurah,
        ayahsState = ayahsState,
        selectedLanguage = selectedLanguage,
        audioMode = audioMode,
        displayMode = readerDisplayMode,
        autoScrollEnabled = autoScrollEnabled,
        offScreenPlayEnabled = offScreenPlayEnabled,
        useElevenLabsForSindhi = useElevenLabsForSindhi,
        activeElevenLabsVoiceLabel = activeVoiceLabel,
        fontSizeSp = readerFontSizeSp,
        playback = playbackState,
        onBack = { navController.popBackStack() },
        onSelectLanguage = viewModel::selectLanguage,
        onSelectAudioMode = viewModel::selectAudioMode,
        onSelectDisplayMode = viewModel::selectReaderDisplayMode,
        onToggleAutoScroll = viewModel::setAutoScrollEnabled,
        onToggleOffScreenPlay = viewModel::setOffScreenPlayEnabled,
        onOpenVoiceSettings = { isVoiceSheetOpen = true },
        onIncreaseFont = viewModel::increaseFontSize,
        onDecreaseFont = viewModel::decreaseFontSize,
        onSetFontSize = viewModel::setFontSize,
        onPlayCurrent = { viewModel.playCurrentSelection() },
        onPlayFromAyah = viewModel::playFromAyah,
        onPausePlayback = viewModel::pausePlayback,
        onResumePlayback = viewModel::resumePlayback,
        onTogglePlayPause = viewModel::togglePlayPause,
        onStopPlayback = viewModel::stopPlayback,
        onSpeedSlow = viewModel::stepSpeedSlower,
        onSpeedFast = viewModel::stepSpeedFaster,
        onRetryLoad = { viewModel.loadSurahAyahs(selectedSurah.number) },
      )
    }
  }

  if (isVoiceSheetOpen) {
    ElevenLabsVoiceSheet(
      useElevenLabsForSindhi = useElevenLabsForSindhi,
      hasApiKeyConfigured = viewModel.hasElevenLabsApiKey,
      selectedVoiceId = selectedElevenLabsVoiceId,
      selectedModel = selectedElevenLabsModel,
      voices = elevenLabsVoices,
      isTestingVoice = isTestingVoice,
      onToggleUseElevenLabs = viewModel::setUseElevenLabsForSindhi,
      onSelectVoice = viewModel::selectElevenLabsVoice,
      onSelectModel = viewModel::selectElevenLabsModel,
      onAddCustomVoice = viewModel::addCustomElevenLabsVoice,
      onDeleteCustomVoice = viewModel::deleteCustomElevenLabsVoice,
      onTestVoice = viewModel::testElevenLabsVoice,
      onDismiss = { isVoiceSheetOpen = false },
    )
  }
}
