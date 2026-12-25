package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.unit.sp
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
  val wordByWordEnabled by viewModel.wordByWordEnabled.collectAsStateWithLifecycle()
  val autoFitFontEnabled by viewModel.autoFitFontEnabled.collectAsStateWithLifecycle()
  val reverbMode by viewModel.reverbMode.collectAsStateWithLifecycle()
  val harakatEnabled by viewModel.harakatEnabled.collectAsStateWithLifecycle()
  val harakatProgress by viewModel.harakatProgress.collectAsStateWithLifecycle()
  val sindhiSpeechMode by viewModel.sindhiSpeechMode.collectAsStateWithLifecycle()
  val sindhiSpeechOverrides by viewModel.sindhiSpeechOverrides.collectAsStateWithLifecycle()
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
  val favoriteAyahSlideItems by viewModel.favoriteAyahSlideItems.collectAsStateWithLifecycle()

  // Request POST_NOTIFICATIONS once on Android 13+ when playback starts so media service notification stays visible
  var hasPromptedNotificationPermission by remember { mutableStateOf(false) }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }
  LaunchedEffect(playbackState.isPlaying) {
    if (
      playbackState.isPlaying &&
        !hasPromptedNotificationPermission &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
      hasPromptedNotificationPermission = true
      val granted =
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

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
  var pronunciationFixAyah by remember { mutableStateOf<Int?>(null) }
  var isMoreOptionsSheetOpen by remember { mutableStateOf(false) }
  var isAddLocalQariSheetOpen by remember { mutableStateOf(false) }
  var isPickDuasAndAyahsSheetOpen by remember { mutableStateOf(false) }

  val activeVoiceLabel =
    remember(elevenLabsVoices, selectedElevenLabsVoiceId) {
      elevenLabsVoices.firstOrNull { it.voiceId == selectedElevenLabsVoiceId }?.name
        ?: selectedElevenLabsVoiceId.take(8)
    }

  val currentReaderAyah by viewModel.currentReaderAyah.collectAsStateWithLifecycle()
  val savedResume = resumeBookmark
  val activeAyahForHome =
    if (playbackState.isPlaying && playbackState.surah?.number == selectedSurah.number && playbackState.currentAyahNumber != null) {
      playbackState.currentAyahNumber ?: 1
    } else if (pendingTargetAyah != null) {
      (pendingTargetAyah ?: 1).coerceIn(1, selectedSurah.ayahCount)
    } else if (navController.currentDestination?.route == ROUTE_FULLSCREEN_READER) {
      currentReaderAyah.coerceIn(1, selectedSurah.ayahCount)
    } else if (playbackState.isVisible && playbackState.surah?.number == selectedSurah.number && playbackState.currentAyahNumber != null) {
      playbackState.currentAyahNumber ?: 1
    } else if (savedResume != null && savedResume.surahNumber.toInt() == selectedSurah.number) {
      savedResume.ayahNumber.toInt().coerceIn(1, selectedSurah.ayahCount)
    } else {
      1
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
  val bookmarksList = (bookmarksState as? UiState.Success)?.data.orEmpty()
  val isCurrentSurahFavorite =
    remember(favoritesList, selectedReciter.id, selectedSurah.number, selectedLanguage.code) {
      val favKey =
        "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${selectedSurah.number}_${selectedLanguage.code}"
      favoritesList.any { it.id == favKey }
    }

  val currentDlKey = "${selectedReciter.id}_${selectedSurah.number}_${selectedLanguage.code}"
  val isCurrentSurahDownloaded =
    remember(downloads, currentDlKey) {
      downloads.any { it.compositeKey == currentDlKey }
    }
  val currentSurahDownloadState = downloadStates[currentDlKey]

  fun openFullScreenReaderForPlay(ayahNumber: Int? = null) {
    val isLivePlayingThisSurah =
      playbackState.isVisible &&
        !playbackState.isStopped &&
        playbackState.surah?.number == selectedSurah.number &&
        playbackState.currentAyahNumber != null
    if (ayahNumber != null && !isLivePlayingThisSurah) {
      viewModel.setPendingTargetAyah(ayahNumber)
    } else if (isLivePlayingThisSurah) {
      viewModel.consumePendingTargetAyah()
    }
    viewModel.ensureSelectedSurahLoaded()
    viewModel.setWordByWordEnabled(false)
    viewModel.setImmersiveFullScreen(false)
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
            if (activeTab != HomeTab.DISCOVER) {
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    IconButton(
                      onClick = { viewModel.setActiveTab(HomeTab.DISCOVER) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "واپسي",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    Text(
                      text = activeTab.titleSindhi,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  if (!isExpandedScreen) {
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
            }
          },
          bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
              if (activeTab == HomeTab.DISCOVER) {
                FavoriteSurahsAndDuasBar(
                  favoriteAyahs = favoriteAyahSlideItems,
                  playback = playbackState,
                  onPlayDua = viewModel::playQuranDua,
                  onPlayAyah = viewModel::playFavoriteQuickAyah,
                  onLoopDua = viewModel::loopQuranDua,
                  onLoopAyah = viewModel::loopFavoriteQuickAyah,
                  onOpenPickDuasAndAyahs = { isPickDuasAndAyahsSheetOpen = true },
                )
              }

              SimpleMainFooterBar(
                isPlaying =
                  playbackState.isPlaying &&
                    playbackState.surah?.number == selectedSurah.number &&
                    playbackState.reciter?.id == selectedReciter.id,
                isFullScreenActive = false,
                onPlayPause = {
                  val sameContext =
                    playbackState.isVisible &&
                      !playbackState.isStopped &&
                      playbackState.surah?.number == selectedSurah.number &&
                      playbackState.reciter?.id == selectedReciter.id &&
                      playbackState.audioMode == audioMode &&
                      pendingTargetAyah == null &&
                      playbackState.currentAyahNumber == activeAyahForHome
                  if (playbackState.isPlaying && sameContext) {
                    viewModel.pausePlayback()
                  } else if (sameContext) {
                    viewModel.resumePlayback()
                  } else {
                    viewModel.playFromAyah(activeAyahForHome)
                  }
                },
                onStop = viewModel::stopPlayback,
                onReverse = viewModel::reversePlayback,
                onForward = viewModel::forwardPlayback,
                onToggleScreenSize = { openFullScreenReaderForPlay(activeAyahForHome) },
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
                      isAudioMuted = isAudioMuted,
                      playback = playbackState,
                      activeAyahPreview = activeAyahForHome,
                      onSelectReciter = viewModel::selectReciter,
                      onSelectSurah = { surah ->
                        if (surah.number != selectedSurah.number) {
                          viewModel.setPendingTargetAyah(null)
                          viewModel.selectSurah(surah)
                        }
                      },
                      onSelectSurahAndAyah = { surah, ayahNum ->
                        val wasPlaying = playbackState.isPlaying
                        if (surah.number != selectedSurah.number) {
                          viewModel.setPendingTargetAyah(ayahNum)
                          viewModel.selectSurah(surah)
                        } else if (wasPlaying) {
                          viewModel.playFromAyah(ayahNum)
                        } else {
                          viewModel.setPendingTargetAyah(ayahNum)
                        }
                      },
                      onOpenSurahAndAyahReader = { surah, ayahNum ->
                        if (surah.number != selectedSurah.number) {
                          viewModel.selectSurah(surah)
                        }
                        openFullScreenReaderForPlay(ayahNum)
                      },
                      onCombinedModeClick = viewModel::setAudioAndTextCombinedMode,
                      onToggleAudioMute = viewModel::toggleAudioMute,
                      onOpenAddLocalQari = { isAddLocalQariSheetOpen = true },
                      onDeleteLocalQari = viewModel::deleteLocalQari,
                      onOpenOpenQuranFullScreen = { ayahNum -> openFullScreenReaderForPlay(ayahNum) },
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
                        viewModel.setWordByWordEnabled(false)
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
                      playback = playbackState,
                      onToggleCurrentFavorite = { viewModel.toggleFavorite() },
                      onLoopCurrentFavorite = { viewModel.loopCurrentFavoriteSurah() },
                      onResumeBookmark = { bookmark, startAudio ->
                        viewModel.resumeFromBookmark(bookmark, startAudio = startAudio)
                        viewModel.setWordByWordEnabled(false)
                        viewModel.setImmersiveFullScreen(startAudio)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      onLoopBookmarkAyah = { bookmark ->
                        viewModel.loopBookmarkAyah(bookmark)
                      },
                      onRemoveBookmark = viewModel::removeBookmark,
                      onPlayFavorite = { fav ->
                        viewModel.playFavorite(fav)
                        openFullScreenReaderForPlay()
                      },
                      onLoopFavorite = { fav ->
                        viewModel.loopFavorite(fav)
                      },
                      onOpenFullScreenSurah = { surah ->
                        viewModel.selectSurah(surah)
                        viewModel.setWordByWordEnabled(false)
                        viewModel.setImmersiveFullScreen(false)
                        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
                      },
                      downloads = downloads,
                      downloadStates = downloadStates,
                      onDownloadFavorite = viewModel::downloadFavorite,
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
                        viewModel.setWordByWordEnabled(false)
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

    composable(
      route = ROUTE_FULLSCREEN_READER,
      enterTransition = {
        fadeIn(tween(380, easing = FastOutSlowInEasing)) +
          scaleIn(initialScale = 0.92f, animationSpec = tween(420, easing = FastOutSlowInEasing))
      },
      exitTransition = {
        fadeOut(tween(260)) +
          scaleOut(targetScale = 0.95f, animationSpec = tween(260))
      },
      popEnterTransition = { fadeIn(tween(260)) },
      popExitTransition = {
        fadeOut(tween(280)) +
          scaleOut(targetScale = 0.93f, animationSpec = tween(280))
      },
    ) {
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
        isAudioMuted = isAudioMuted,
        fontSizeSp = readerFontSizeSp,
        playback = playbackState,
        bookmarks = bookmarksList,
        isFavoriteSurah = isCurrentSurahFavorite,
        isSurahDownloaded = isCurrentSurahDownloaded,
        downloadState = currentSurahDownloadState,
        resumeBookmark = resumeBookmark,
        pendingTargetAyah = pendingTargetAyah,
        onSetPendingTargetAyah = viewModel::setPendingTargetAyah,
        onConsumePendingTargetAyah = viewModel::consumePendingTargetAyah,
        onToggleBookmark = { ayah -> viewModel.toggleAyahBookmark(selectedSurah, ayah) },
        onToggleFavoriteSelection = { viewModel.toggleFavorite() },
        onDownloadSurah = { viewModel.downloadOffline(selectedReciter, selectedSurah, selectedLanguage) },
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
        onNavigateHome = {
          viewModel.setImmersiveFullScreen(false)
          viewModel.setActiveTab(HomeTab.DISCOVER)
          navController.popBackStack(ROUTE_DASHBOARD, inclusive = false)
        },
        onToggleAudioMute = viewModel::toggleAudioMute,
        onSelectQuickLanguage = viewModel::switchQuickLanguage,
        onCombinedModeClick = viewModel::setAudioAndTextCombinedMode,
        onSelectSurah = viewModel::selectSurah,
        onOpenArabicQariPicker = { isArabicQariSheetOpen = true },
        onOpenVoiceSettings = { isVoiceSheetOpen = true },
        onOpenElevenLabsMore = { isMoreOptionsSheetOpen = true },
        onAskGeminiAboutAyah = { ayah ->
          viewModel.setGeminiTargetAyah(ayah)
          isGeminiSheetOpen = true
        },
        onFixPronunciation = { pronunciationFixAyah = it },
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
      onSelectFont = viewModel::setFontChoice,
      reverbMode = reverbMode,
      harakatEnabled = harakatEnabled,
      onSetHarakatEnabled = viewModel::setHarakatEnabled,
      harakatProgress = harakatProgress,
      onGenerateHarakat = viewModel::generateHarakatForCurrentSurah,
      sindhiSpeechMode = sindhiSpeechMode,
      onSetSindhiSpeechMode = viewModel::setSindhiSpeechMode,
      sindhiSpeechOverrides = sindhiSpeechOverrides,
      onSetSindhiSpeechOverrides = viewModel::setSindhiSpeechOverrides,
      onSetReverbMode = viewModel::setReverbMode,
      onIncreaseFont = viewModel::increaseFontSize,
      onDecreaseFont = viewModel::decreaseFontSize,
      onSetFontSize = viewModel::setFontSize,
      onSetFullScreenActive = { full ->
        viewModel.setImmersiveFullScreen(full)
        if (full && navController.currentDestination?.route != ROUTE_FULLSCREEN_READER) {
          viewModel.setWordByWordEnabled(false)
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
        viewModel.ensureSelectedSurahLoaded()
        viewModel.setWordByWordEnabled(false)
        navController.navigate(ROUTE_FULLSCREEN_READER) { launchSingleTop = true }
      },
      onDismiss = { viewModel.openTranslationSheet(false) },
    )
  }

  if (isArabicQariSheetOpen) {
    ArabicQariPickerSheet(
      reciters = reciters,
      selectedReciter = selectedReciter,
      selectedSurah = selectedSurah,
      selectedLanguage = selectedLanguage,
      favorites = favoritesList,
      downloads = downloads,
      downloadStates = downloadStates,
      onSelectReciter = viewModel::selectReciter,
      onPlayReciter = { reciter ->
        viewModel.playSpecific(
          reciter = reciter,
          surah = selectedSurah,
          language = selectedLanguage,
          startAyahNumber = activeAyahForHome,
        )
      },
      onToggleFavoriteReciter = { reciter ->
        viewModel.toggleFavorite(
          reciter = reciter,
          surah = selectedSurah,
          language = selectedLanguage,
        )
      },
      onDownloadReciter = { reciter ->
        viewModel.downloadOffline(
          reciter = reciter,
          surah = selectedSurah,
          language = selectedLanguage,
        )
      },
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
      userEmail = userEmail,
      useElevenLabsForSindhi = useElevenLabsForSindhi,
      activeVoiceLabel = activeVoiceLabel,
      onOpenElevenLabsSettings = { isVoiceSheetOpen = true },
      onOpenFullOptionsSheet = { viewModel.openTranslationSheet(true) },
      onOpenArabicQariPicker = { isArabicQariSheetOpen = true },
      onOpenGeminiAssistant = {
        val inFullScreen = navController.currentDestination?.route == ROUTE_FULLSCREEN_READER
        val activeAyahItem =
          if (inFullScreen) {
            (ayahsState as? UiState.Success)?.data?.firstOrNull { it.numberInSurah == activeAyahForHome }
          } else {
            null
          }
        viewModel.setGeminiTargetAyah(activeAyahItem)
        isGeminiSheetOpen = true
      },
      onNavigateTab = { tab ->
        if (navController.currentDestination?.route == ROUTE_FULLSCREEN_READER) {
          navController.popBackStack()
        }
        viewModel.setActiveTab(tab)
      },
      onSignOut = {
        viewModel.closePlayer()
        signOutUser(
          credentialManager = credentialManager,
          scope = scope,
          onSignOutComplete = onSignedOut,
        )
      },
      onDismiss = { isMoreOptionsSheetOpen = false },
    )
  }

  pronunciationFixAyah?.let { fixAyah ->
    val original = remember(fixAyah, selectedSurah.number) { viewModel.currentSindhiSpokenText(fixAyah) }
    PronunciationFixDialog(
      ayahNumber = fixAyah,
      originalText = original,
      onSaveAndPlay = { edited ->
        viewModel.saveSindhiPronunciationFix(fixAyah, original, edited)
        pronunciationFixAyah = null
      },
      onResetAndPlay = {
        viewModel.resetSindhiPronunciationFix(fixAyah)
        pronunciationFixAyah = null
      },
      onDismiss = { pronunciationFixAyah = null },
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

  if (isAddLocalQariSheetOpen) {
    AddLocalQariSheet(
      initialSurah = selectedSurah,
      initialAyahNumber = activeAyahForHome,
      onCreateTempFile = viewModel::createTempLocalQariRecordingFile,
      onImportAudioUri = viewModel::importLocalQariAudioFromUri,
      onSaveLocalQari = viewModel::saveLocalQariRecording,
      onDismiss = { isAddLocalQariSheetOpen = false },
    )
  }

  if (isPickDuasAndAyahsSheetOpen) {
    PickDuasAndSpecialAyahsSheet(
      favoriteAyahs = favoriteAyahSlideItems,
      initialSurah = selectedSurah,
      initialAyahNumber = activeAyahForHome,
      onToggleFavoriteAyah = viewModel::togglePinnedFavoriteAyah,
      onDismiss = { isPickDuasAndAyahsSheetOpen = false },
    )
  }
}
