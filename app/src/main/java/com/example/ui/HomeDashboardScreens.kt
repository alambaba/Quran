package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SurahCatalog
import com.example.data.local.DownloadedSurahEntity
import com.example.model.AudioTranslationMode
import com.example.model.DownloadState
import com.example.model.FavoriteRecitation
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverTabContent(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  offScreenPlayEnabled: Boolean,
  useElevenLabsForSindhi: Boolean,
  activeElevenLabsVoiceLabel: String,
  favorites: List<FavoriteRecitation>,
  downloads: List<DownloadedSurahEntity>,
  downloadStates: Map<String, DownloadState>,
  onSelectReciter: (Reciter) -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  onSelectLanguage: (TranslationLanguage) -> Unit,
  onSelectAudioMode: (AudioTranslationMode) -> Unit,
  onToggleOffScreenPlay: (Boolean) -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onPlaySelection: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
  onOpenFullScreenReader: (SurahInfo) -> Unit,
  onToggleFavorite: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
  onDownloadOffline: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
) {
  val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
  val downloadedMap = remember(downloads) { downloads.associateBy { it.compositeKey } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Active Selection Hero Card
    item(key = "hero_card") {
      val currentFavKey =
        "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${selectedSurah.number}_${selectedLanguage.code}"
      val isCurrentFav = currentFavKey in favoriteIds
      val currentDlKey = "${selectedReciter.id}_${selectedSurah.number}_${selectedLanguage.code}"
      val isCurrentDownloaded = downloadedMap.containsKey(currentDlKey)
      val currentDlState = downloadStates[currentDlKey]

      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_mushaf_hero_1796262422868),
              contentDescription = "قرآن تلاوت بينر",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color.Black.copy(alpha = 0.15f),
                        Color(0xFF14452F).copy(alpha = 0.88f),
                      )
                    )
                  )
                  .padding(16.dp),
              contentAlignment = Alignment.BottomStart,
            ) {
              Column {
                Text(
                  text = selectedSurah.nameArabic,
                  fontFamily = AmiriFontFamily,
                  style = MaterialTheme.typography.headlineMedium,
                  color = Color.White,
                )
                Text(
                  text = "${selectedReciter.name} • ${selectedLanguage.sindhiLabel}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color(0xFFF6E9C9),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (currentDlState is DownloadState.Downloading) {
              LinearProgressIndicator(
                progress = { currentDlState.progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.secondary,
              )
            }

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { onPlaySelection(selectedReciter, selectedSurah, selectedLanguage) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("dashboard_play_button"),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "پلي")
                Spacer(Modifier.width(6.dp))
                Text("تلاوت هلايو", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
              }

              FilledTonalButton(
                onClick = { onOpenFullScreenReader(selectedSurah) },
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("fullscreen_reader_button"),
              ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = "پوري اسڪرين")
                Spacer(Modifier.width(6.dp))
                Text("پوري اسڪرين تي پڙهو", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
              }

              FilledTonalButton(
                onClick = { onToggleFavorite(selectedReciter, selectedSurah, selectedLanguage) },
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("dashboard_favorite_button"),
              ) {
                Icon(
                  imageVector =
                    if (isCurrentFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                  contentDescription = "پسنديده",
                  tint =
                    if (isCurrentFav) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isCurrentFav) "محفوظ" else "پسنديده", fontSize = 15.sp)
              }

              FilledTonalButton(
                onClick = { onDownloadOffline(selectedReciter, selectedSurah, selectedLanguage) },
                shape = RoundedCornerShape(14.dp),
                modifier =
                  Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("dashboard_download_button"),
              ) {
                Icon(
                  imageVector =
                    if (isCurrentDownloaded) Icons.Rounded.CheckCircle
                    else Icons.Rounded.DownloadForOffline,
                  contentDescription = "آف لائن ڊائون لوڊ",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isCurrentDownloaded) "آف لائن تيار" else "ڊائون لوڊ", fontSize = 15.sp)
              }
            }
          }
        }
      }
    }

    // Translation Mode Selector Card (With or Without Translation: Sindhi / Urdu)
    item(key = "translation_mode_card") {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Translate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = "تلاوت ۽ ترجمي جو موڊ (سنڌي / اردو)",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            TranslationLanguage.entries.forEach { lang ->
              val selected = lang == selectedLanguage
              FilterChip(
                selected = selected,
                onClick = { onSelectLanguage(lang) },
                label = {
                  Text(
                    text = lang.sindhiLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 14.sp,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.testTag("lang_chip_${lang.code}"),
              )
            }
          }

          Text(
            text = "آڊيو ترجمو (عربي تلاوت کان پوءِ سنڌي يا اردو آڊيو)",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.secondary,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AudioTranslationMode.entries.forEach { mode ->
              FilterChip(
                selected = mode == audioMode,
                onClick = { onSelectAudioMode(mode) },
                label = {
                  Text(
                    text = mode.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 14.sp,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                  ),
                modifier = Modifier.testTag("audio_mode_chip_${mode.code}"),
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = { onToggleOffScreenPlay(!offScreenPlayEnabled) },
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("dashboard_off_screen_play_button"),
            ) {
              Icon(
                imageVector =
                  if (offScreenPlayEnabled) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
                contentDescription = null,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (offScreenPlayEnabled) "اسڪرين آف پلي (چالو)" else "اسڪرين آن پلي",
                fontSize = 14.sp,
              )
            }

            FilledTonalButton(
              onClick = onOpenVoiceSettings,
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("dashboard_elevenlabs_voice_button"),
            ) {
              Icon(imageVector = Icons.Rounded.RecordVoiceOver, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text(
                text =
                  if (useElevenLabsForSindhi) {
                    "ElevenLabs: $activeElevenLabsVoiceLabel"
                  } else {
                    "سنڌي ElevenLabs آواز ID"
                  },
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Famous Qaris Section
    item(key = "famous_qaris_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "مشهور قاري حضرات",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "${reciters.size} قاري",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "famous_qaris_row") {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
      ) {
        items(reciters.take(16), key = { it.id }) { reciter ->
          val isSelected = reciter.id == selectedReciter.id
          Card(
            onClick = { onSelectReciter(reciter) },
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface,
              ),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
              ),
            modifier = Modifier.width(210.dp),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(36.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = reciter.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = reciter.riwayat,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              FilledTonalButton(
                onClick = { onPlaySelection(reciter, selectedSurah, selectedLanguage) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("تلاوت هلايو", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }
    }

    // Surahs Directory Header
    item(key = "surahs_header") {
      Text(
        text = "قرآن پاڪ جون سورتون (${selectedReciter.name})",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    items(SurahCatalog.allSurahs, key = { it.number }) { surah ->
      val favId =
        "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${surah.number}_${selectedLanguage.code}"
      val dlKey = "${selectedReciter.id}_${surah.number}_${selectedLanguage.code}"
      SurahActionRowCard(
        surah = surah,
        isSelected = surah.number == selectedSurah.number,
        isFavorite = favId in favoriteIds,
        isDownloaded = downloadedMap.containsKey(dlKey),
        downloadState = downloadStates[dlKey],
        onSelect = { onSelectSurah(surah) },
        onPlay = { onPlaySelection(selectedReciter, surah, selectedLanguage) },
        onReadFullScreen = {
          onSelectSurah(surah)
          onOpenFullScreenReader(surah)
        },
        onToggleFavorite = { onToggleFavorite(selectedReciter, surah, selectedLanguage) },
        onDownload = { onDownloadOffline(selectedReciter, surah, selectedLanguage) },
      )
    }
  }
}

@Composable
fun SearchTabContent(
  searchQuery: String,
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  favorites: List<FavoriteRecitation>,
  downloads: List<DownloadedSurahEntity>,
  downloadStates: Map<String, DownloadState>,
  onSearchQueryChange: (String) -> Unit,
  onSelectReciter: (Reciter) -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  onPlaySelection: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
  onOpenFullScreenReader: (SurahInfo) -> Unit,
  onToggleFavorite: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
  onDownloadOffline: (Reciter, SurahInfo, TranslationLanguage) -> Unit,
) {
  var filterScope by remember { mutableStateOf("ALL") }
  val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }
  val downloadedMap = remember(downloads) { downloads.associateBy { it.compositeKey } }

  val normalizedQuery = searchQuery.trim().lowercase(Locale.ROOT)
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
  val filteredSurahs =
    remember(normalizedQuery) {
      if (normalizedQuery.isBlank()) SurahCatalog.allSurahs
      else {
        SurahCatalog.allSurahs.filter {
          it.nameArabic.contains(normalizedQuery) ||
            it.englishName.lowercase(Locale.ROOT).contains(normalizedQuery) ||
            it.number.toString() == normalizedQuery
        }
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "search_bar") {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("مشهور قاري يا سورة جو نالو لکو...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "ڳولا") },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Rounded.Clear, contentDescription = "صاف ڪريو")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("search_input"),
      )
    }

    item(key = "search_filters") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ALL" to "سڀ", "QARI" to "قاري", "SURAH" to "سورتون").forEach { (key, label) ->
          FilterChip(
            selected = filterScope == key,
            onClick = { filterScope = key },
            label = { Text(label) },
          )
        }
      }
    }

    if (filterScope == "ALL" || filterScope == "QARI") {
      item(key = "qari_results_title") {
        Text(
          text = "قاري (${filteredReciters.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      if (filteredReciters.isEmpty()) {
        item(key = "empty_qaris") {
          EmptyStateCard(
            icon = Icons.Rounded.Person,
            title = "ڪو قاري نه مليو",
            subtitle = "مھرباني ڪري ٻيو نالو لکي ڳوليو.",
          )
        }
      } else {
        items(filteredReciters.take(40), key = { "search_qari_${it.id}" }) { reciter ->
          val isSelected = reciter.id == selectedReciter.id
          Card(
            onClick = { onSelectReciter(reciter) },
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface
              ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = reciter.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = reciter.riwayat,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                onClick = { onPlaySelection(reciter, selectedSurah, selectedLanguage) },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "پلي")
                Spacer(Modifier.width(4.dp))
                Text("پلي")
              }
            }
          }
        }
      }
    }

    if (filterScope == "ALL" || filterScope == "SURAH") {
      item(key = "surah_results_title") {
        Text(
          text = "سورتون (${filteredSurahs.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      if (filteredSurahs.isEmpty()) {
        item(key = "empty_surahs") {
          EmptyStateCard(
            icon = Icons.Rounded.MenuBook,
            title = "ڪا سورة نه ملي",
            subtitle = "سورة جو عربي نالو يا نمبر (1 کان 114) لکو.",
          )
        }
      } else {
        items(filteredSurahs, key = { "search_surah_${it.number}" }) { surah ->
          val favId =
            "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${surah.number}_${selectedLanguage.code}"
          val dlKey = "${selectedReciter.id}_${surah.number}_${selectedLanguage.code}"
          SurahActionRowCard(
            surah = surah,
            isSelected = surah.number == selectedSurah.number,
            isFavorite = favId in favoriteIds,
            isDownloaded = downloadedMap.containsKey(dlKey),
            downloadState = downloadStates[dlKey],
            onSelect = { onSelectSurah(surah) },
            onPlay = { onPlaySelection(selectedReciter, surah, selectedLanguage) },
            onReadFullScreen = {
              onSelectSurah(surah)
              onOpenFullScreenReader(surah)
            },
            onToggleFavorite = { onToggleFavorite(selectedReciter, surah, selectedLanguage) },
            onDownload = { onDownloadOffline(selectedReciter, surah, selectedLanguage) },
          )
        }
      }
    }
  }
}

@Composable
fun FavoritesTabContent(
  favoritesState: UiState<List<FavoriteRecitation>>,
  onPlayFavorite: (FavoriteRecitation) -> Unit,
  onOpenFullScreenSurah: (SurahInfo) -> Unit,
  onRemoveFavorite: (String) -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
    when (favoritesState) {
      UiState.Loading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      is UiState.Error -> {
        EmptyStateCard(
          icon = Icons.Rounded.Favorite,
          title = "لوڊ ڪرڻ ۾ مسئلو",
          subtitle = favoritesState.message,
        )
      }
      is UiState.Success -> {
        if (favoritesState.data.isEmpty()) {
          EmptyStateCard(
            icon = Icons.Outlined.FavoriteBorder,
            title = "اڃا ڪا پسنديده تلاوت محفوظ ناهي",
            subtitle = "ڪنهن به قاري يا سورة تي دل (♥) وارو بٽڻ دٻائي ڪلائوڊ ۾ محفوظ ڪريو.",
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(favoritesState.data, key = { it.id }) { fav ->
              val lang = TranslationLanguage.fromCode(fav.translationLanguage)
              val surah = SurahCatalog.findSurah(fav.surahNumber.toInt())
              Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      text = fav.surahName,
                      fontFamily = AmiriFontFamily,
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "${fav.reciterName} • ${lang.sindhiLabel}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onOpenFullScreenSurah(surah) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "پوري اسڪرين تي پڙهو",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(
                      onClick = { onPlayFavorite(fav) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "پلي",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                    IconButton(
                      onClick = { onRemoveFavorite(fav.id) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "هٽايو",
                        tint = MaterialTheme.colorScheme.error,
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
  }
}

@Composable
fun DownloadsTabContent(
  downloads: List<DownloadedSurahEntity>,
  onPlayOffline: (DownloadedSurahEntity) -> Unit,
  onOpenFullScreenSurah: (SurahInfo) -> Unit,
  onDeleteDownload: (DownloadedSurahEntity) -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
    if (downloads.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Rounded.DownloadForOffline,
        title = "اڃا ڪا آف لائن تلاوت موجود ناهي",
        subtitle = "انٽرنيٽ کانسواءِ ٻڌڻ لاءِ ڪنهن به سورة جو ڊائون لوڊ (⬇) بٽڻ دٻايو.",
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(downloads, key = { it.compositeKey }) { item ->
          val surah = SurahCatalog.findSurah(item.surahNumber)
          val sizeMb = String.format(Locale.US, "%.1f MB", item.fileSizeBytes / (1024f * 1024f))
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = item.surahName,
                  fontFamily = AmiriFontFamily,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "${item.reciterName} • $sizeMb",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { onOpenFullScreenSurah(surah) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "پوري اسڪرين",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(
                  onClick = { onPlayOffline(item) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "آف لائن هلايو",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(
                  onClick = { onDeleteDownload(item) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "ختم ڪريو",
                    tint = MaterialTheme.colorScheme.error,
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TranslationPickerSheet(
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  onSelectLanguage: (TranslationLanguage) -> Unit,
  onSelectAudioMode: (AudioTranslationMode) -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onPlayNow: () -> Unit,
  onOpenFullScreen: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "ترجمي سان تلاوت (سنڌي / اردو آڊيو)",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "عربي تلاوت کان پوءِ سنڌي يا اردو آڊيو ترجمو هلايو، يا لکت جي ٻولي چونڊيو.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TranslationLanguage.entries.forEach { lang ->
          FilterChip(
            selected = lang == selectedLanguage,
            onClick = { onSelectLanguage(lang) },
            label = { Text(lang.sindhiLabel) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
          )
        }
      }

      Text(
        text = "آڊيو جو طريقو",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AudioTranslationMode.entries.forEach { mode ->
          FilterChip(
            selected = mode == audioMode,
            onClick = { onSelectAudioMode(mode) },
            label = { Text(mode.sindhiLabel) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
              ),
          )
        }
      }

      FilledTonalButton(
        onClick = {
          onDismiss()
          onOpenVoiceSettings()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
      ) {
        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("سنڌي ElevenLabs / ڪلون آواز ID سيٽ ڪريو", fontSize = 15.sp)
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            onPlayNow()
            onDismiss()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("تلاوت هلايو")
        }
        FilledTonalButton(
          onClick = {
            onOpenFullScreen()
            onDismiss()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Fullscreen, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("پوري اسڪرين")
        }
      }
    }
  }
}

@Composable
private fun SurahActionRowCard(
  surah: SurahInfo,
  isSelected: Boolean,
  isFavorite: Boolean,
  isDownloaded: Boolean,
  downloadState: DownloadState?,
  onSelect: () -> Unit,
  onPlay: () -> Unit,
  onReadFullScreen: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDownload: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surface
      ),
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color =
          if (isSelected) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${surah.number}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Column {
            Text(
              text = surah.nameArabic,
              fontFamily = AmiriFontFamily,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${surah.revelationPlaceSindhi} • ${surah.ayahCount} آيتون",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              imageVector =
                if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "پسنديده",
              tint =
                if (isFavorite) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = onDownload,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              imageVector =
                if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.DownloadForOffline,
              contentDescription = "آف لائن ڊائون لوڊ",
              tint =
                if (isDownloaded) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = onReadFullScreen,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Fullscreen,
              contentDescription = "پوري اسڪرين تي پڙهو",
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          IconButton(
            onClick = onPlay,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = "پلي",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (downloadState is DownloadState.Downloading) {
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { downloadState.progress },
          modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}

@Composable
private fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
