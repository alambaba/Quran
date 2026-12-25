package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Quick "fix pronunciation" dialog shown while a Sindhi translation is being spoken.
 * The user edits the text the way it should be spelled for the voice, then saves and hears it again.
 */
@Composable
fun PronunciationFixDialog(
  ayahNumber: Int,
  originalText: String,
  onSaveAndPlay: (String) -> Unit,
  onResetAndPlay: () -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(ayahNumber, originalText) { mutableStateOf(originalText) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("آيت $ayahNumber: اُچار درست ڪريو", fontSize = 18.sp) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "غلط پڙهيل لفظ کي اهڙي طرح لکو جيئن آواز صحيح پڙهي. ساڳيا لفظ سڄي قرآن ۾ پاڻمرادو درست ٿيندا.",
          fontSize = 13.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          textStyle = TextStyle(textDirection = TextDirection.Rtl, fontSize = 20.sp, lineHeight = 32.sp),
          minLines = 3,
          modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp).testTag("pronunciation_fix_text"),
        )
        OutlinedButton(
          onClick = onResetAndPlay,
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp).testTag("pronunciation_fix_reset"),
        ) {
          Text("اصل ڏانهن موٽايو ۽ ٻُڌو")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSaveAndPlay(text) },
        modifier = Modifier.testTag("pronunciation_fix_save"),
      ) {
        Text("محفوظ ڪريو ۽ ٻُڌو")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("بند ڪريو") } },
  )
}
