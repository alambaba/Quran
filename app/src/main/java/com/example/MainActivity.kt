package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.QuranRepository
import com.example.player.QuranPlaybackController
import com.example.ui.QuranAppNavigation
import com.example.ui.theme.GoldenAppFrame
import com.example.ui.theme.QuranTilawatTheme
import com.example.viewmodel.QuranViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    com.example.ui.theme.ReaderFontPrefs.loadCustom(applicationContext)
    com.example.ui.MediaQuiet.stop(applicationContext)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      QuranTilawatTheme(forceRtl = true) {
        GoldenAppFrame {
          AppRootContent()
        }
      }
    }
  }
}

@Composable
private fun AppRootContent() {
  val quranViewModel: QuranViewModel =
    viewModel(
      key = "local_mode",
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val repo = QuranRepository(app)
            QuranViewModel(
              currentUserId = "local_mode",
              quranRepository = repo,
              playbackController = QuranPlaybackController(app, repo),
            )
          }
        },
    )
  QuranAppNavigation(
    viewModel = quranViewModel,
    userEmail = null,
    onSignedOut = {},
  )
}
