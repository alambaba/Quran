package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FavoritesRepository
import com.example.data.QuranRepository
import com.example.player.QuranPlaybackController
import com.example.ui.AuthScreen
import com.example.ui.QuranAppNavigation
import com.example.ui.attemptAutoSignIn
import com.example.ui.theme.GoldenAppFrame
import com.example.ui.theme.QuranTilawatTheme
import com.example.viewmodel.QuranViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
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
  val context = LocalContext.current
  val isFirebaseReady =
    remember(context) {
      FirebaseApp.getApps(context).isNotEmpty() ||
        runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
    }

  if (!isFirebaseReady) {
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
                favoritesRepository = null,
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
    return
  }

  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    key(uid) {
      val quranViewModel: QuranViewModel =
        viewModel(
          key = uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                  }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = QuranRepository(app)
                QuranViewModel(
                  currentUserId = uid,
                  quranRepository = repo,
                  favoritesRepository = FavoritesRepository(db),
                  playbackController = QuranPlaybackController(app, repo),
                )
              }
            },
        )
      QuranAppNavigation(
        viewModel = quranViewModel,
        userEmail = user.email,
        onSignedOut = { currentUser = null },
      )
    }
  }
}
