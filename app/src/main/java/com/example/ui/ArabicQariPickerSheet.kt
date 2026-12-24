package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.unit.sp
import com.example.model.DownloadState
import com.example.data.local.DownloadedSurahEntity
import com.example.model.FavoriteRecitation
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArabicQariPickerSheet(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo? = null,
  selectedLanguage: TranslationLanguage = TranslationLanguage.SINDHI,
  favorites: List<FavoriteRecitation> = emptyList(),
  downloads: List<DownloadedSurahEntity> = emptyList(),
  downloadStates: Map<String, DownloadState> = emptyMap(),
  onSelectReciter: (Reciter) -> Unit,
  onPlayReciter: (Reciter) -> Unit,
  onToggleFavoriteReciter: ((Reciter) -> Unit)? = null,
  onDownloadReciter: ((Reciter) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  var picked by remember { mutableStateOf(setOf<String>()) }
  val normalizedQuery = query.trim().lowercase(Locale.ROOT)

  val filteredReciters =
    remember(reciters, normalizedQuery) {
      if (normalizedQuery.isBlank()) reciters
      else {
        reciters.filter {
          it.name.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            it.riwayat.lowercase(Locale.ROOT).contains(normalizedQuery)
        }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.RecordVoiceOver,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
          Text(
            text = "عربي قاري آواز (${reciters.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "چونڊيل قاري: ${selectedReciter.name}",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = selectedReciter.riwayat,
              fontSize = 13.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("قاري جو نالو لکي ڳوليو...", fontSize = 15.sp) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "ڳولا") },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Rounded.Clear, contentDescription = "صاف ڪريو")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.background,
            unfocusedContainerColor = MaterialTheme.colorScheme.background,
          ),
        modifier = Modifier.fillMaxWidth().testTag("qari_picker_search_input"),
      )

      if (onDownloadReciter != null && selectedSurah != null) {
        if (picked.isEmpty()) {
          Text(
            text = "ڊائون لوڊ لاءِ ڪيترائي قاري چونڊيو (☑)، پوءِ هڪ ئي بٽڻ سان ڊائون لوڊ ڪريو.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Button(
            onClick = {
              picked.forEach { id -> reciters.firstOrNull { it.id == id }?.let(onDownloadReciter) }
              picked = emptySet()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("qari_download_selected"),
          ) {
            Text("چونڊيل ${picked.size} قارين کي ڊائون لوڊ ڪريو", fontSize = 16.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredReciters, key = { it.id }) { reciter ->
          val isSelected = reciter.id == selectedReciter.id
          Card(
            onClick = {
              onSelectReciter(reciter)
              onDismiss()
            },
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                  else MaterialTheme.colorScheme.background,
              ),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
              ),
            modifier = Modifier.fillMaxWidth().testTag("qari_option_${reciter.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector =
                    if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = reciter.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = reciter.riwayat,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Spacer(Modifier.width(4.dp))

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                if (onToggleFavoriteReciter != null && selectedSurah != null) {
                  val safeReciterId = reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
                  val favDocId = "${safeReciterId}_${selectedSurah.number}_${selectedLanguage.code}"
                  val isFav = favorites.any { it.id == favDocId }
                  IconButton(
                    onClick = { onToggleFavoriteReciter(reciter) },
                    modifier = Modifier.size(48.dp).testTag("qari_fav_${reciter.id}"),
                  ) {
                    Icon(
                      imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                      contentDescription = if (isFav) "پسنديده مان هٽايو" else "پسنديده لڳايو",
                      tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }

                if (onDownloadReciter != null && selectedSurah != null) {
                  Checkbox(
                    checked = reciter.id in picked,
                    onCheckedChange = { checked ->
                      picked = if (checked) picked + reciter.id else picked - reciter.id
                    },
                    modifier = Modifier.testTag("qari_pick_${reciter.id}"),
                  )
                }

                if (onDownloadReciter != null && selectedSurah != null) {
                  val dlKey = "${reciter.id}_${selectedSurah.number}_${selectedLanguage.code}"
                  val isDl = downloads.any { it.compositeKey == dlKey }
                  val dlState = downloadStates[dlKey]
                  IconButton(
                    onClick = { onDownloadReciter(reciter) },
                    modifier = Modifier.size(48.dp).testTag("qari_download_${reciter.id}"),
                  ) {
                    if (dlState is DownloadState.Downloading) {
                      CircularProgressIndicator(
                        progress = { dlState.progress },
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    } else {
                      Icon(
                        imageVector = if (isDl) Icons.Rounded.CheckCircle else Icons.Rounded.DownloadForOffline,
                        contentDescription = if (isDl) "آف لائن تيار آهي" else "آف لائن ڊائون لوڊ ڪريو",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }

                FilledTonalIconButton(
                  onClick = {
                    onPlayReciter(reciter)
                    onDismiss()
                  },
                  modifier =
                    Modifier.size(48.dp)
                      .testTag("qari_play_${reciter.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "تلاوت هلايو",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
