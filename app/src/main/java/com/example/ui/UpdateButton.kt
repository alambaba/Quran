package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val LATEST_RELEASE = "https://api.github.com/repos/alambaba/Quran/releases/latest"

/** Returns the APK link if a newer build is published, or null if this one is current. */
private fun findNewerApk(): String? {
  val connection = URL(LATEST_RELEASE).openConnection() as HttpURLConnection
  connection.connectTimeout = 10_000
  connection.readTimeout = 10_000
  try {
    val release = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
    // Release tags are "build-<versionCode>", set by the GitHub workflow.
    val latest = release.getString("tag_name").removePrefix("build-").toIntOrNull() ?: return null
    if (latest <= BuildConfig.VERSION_CODE) return null
    val assets = release.getJSONArray("assets")
    return (0 until assets.length())
      .map { assets.getJSONObject(it).getString("browser_download_url") }
      .firstOrNull { it.endsWith(".apk") }
  } finally {
    connection.disconnect()
  }
}

@Composable
fun UpdateButton(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var checking by remember { mutableStateOf(false) }

  fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

  FilledTonalButton(
    enabled = !checking,
    modifier = modifier.fillMaxWidth(),
    onClick = {
      checking = true
      scope.launch {
        val result = withContext(Dispatchers.IO) { runCatching { findNewerApk() } }
        checking = false
        result
          .onSuccess { url ->
            if (url == null) toast("You have the latest version")
            else
              runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                .onFailure { toast("No browser found to download the update") }
          }
          .onFailure { toast("Could not check for update. Try again later.") }
      }
    },
  ) {
    Text(if (checking) "Checking..." else "Check for update (v${BuildConfig.VERSION_CODE})")
  }
}
