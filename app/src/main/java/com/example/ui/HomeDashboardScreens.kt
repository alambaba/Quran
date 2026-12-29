package com.example.ui

import com.example.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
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
import com.example.model.PlaybackUiState
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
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
  displayMode: ReaderDisplayMode,
  wordByWordEnabled: Boolean,
  useElevenLabsForSindhi: Boolean,
  activeElevenLabsVoiceLabel: String,
  favorites: List<FavoriteRecitation>,
  downloads: List<DownloadedSurahEntity>,
  downloadStates: Map<String, DownloadState>,
  resumeBookmark: RecitationBookmark?,
  onResumeBookmark: (RecitationBookmark, Boolean) -> Unit,
  onSelectReciter: (Reciter) -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  onOpenArabicQariPicker: () -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onOpenOptions: () -> Unit,
  onOpenGeminiAssistant: () -> Unit,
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
    item(key = "surah_horizontal_slide") {
      SurahHorizontalSlideCarousel(
        selectedSurah = selectedSurah,
        onSelectSurah = onSelectSurah,
      )
    }

    if (resumeBookmark != null) {
      item(key = "resume_recitation_card") {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            ),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth().testTag("resume_bookmark_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  imageVector = Icons.Rounded.Bookmark,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                  text = "جتان ڇڏيو هو — تلاوت جاري رکو",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = "آيت ${resumeBookmark.ayahNumber}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Text(
              text = "${resumeBookmark.surahName} • ${resumeBookmark.reciterName}",
              style = MaterialTheme.typography.titleMedium,
              fontFamily = AmiriFontFamily,
              color = MaterialTheme.colorScheme.onSurface,
            )

            if (resumeBookmark.ayahSnippet.isNotBlank()) {
              Text(
                text = resumeBookmark.ayahSnippet,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { onResumeBookmark(resumeBookmark, true) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier =
                  Modifier.weight(1f)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                    .testTag("resume_bookmark_play_button"),
              ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "تلاوت جاري رکو", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "تلاوت جاري رکو",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              FilledTonalButton(
                onClick = { onResumeBookmark(resumeBookmark, false) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier =
                  Modifier.weight(1f)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                    .testTag("resume_bookmark_read_button"),
              ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = "آيت تي وڃو", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "آيت تي وڃو",
                  fontSize = 14.sp,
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

            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onPlaySelection(selectedReciter, selectedSurah, selectedLanguage) },
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                      .testTag("dashboard_play_button"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = "پلي", modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "تلاوت هلايو",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                FilledTonalButton(
                  onClick = { onOpenFullScreenReader(selectedSurah) },
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                      .testTag("fullscreen_reader_button"),
                ) {
                  Icon(Icons.Rounded.Fullscreen, contentDescription = "پوري اسڪرين", modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "پوري اسڪرين",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FilledTonalButton(
                  onClick = { onToggleFavorite(selectedReciter, selectedSurah, selectedLanguage) },
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                      .testTag("dashboard_favorite_button"),
                ) {
                  Icon(
                    imageVector =
                      if (isCurrentFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "پسنديده",
                    tint =
                      if (isCurrentFav) MaterialTheme.colorScheme.error
                      else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = if (isCurrentFav) "محفوظ" else "پسنديده",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                FilledTonalButton(
                  onClick = { onDownloadOffline(selectedReciter, selectedSurah, selectedLanguage) },
                  shape = RoundedCornerShape(14.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                  modifier =
                    Modifier.weight(1f)
                      .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
                      .testTag("dashboard_download_button"),
                ) {
                  Icon(
                    imageVector =
                      if (isCurrentDownloaded) Icons.Rounded.CheckCircle
                      else Icons.Rounded.DownloadForOffline,
                    contentDescription = "آف لائن ڊائون لوڊ",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = if (isCurrentDownloaded) "آف لائن تيار" else "ڊائون لوڊ",
                    fontSize = 14.sp,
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

    // Clean High-Contrast Mode Summary Card (All detailed modes live in Footer "آپشن")
    item(key = "simple_mode_summary_card") {
      val screenSummary =
        when (displayMode) {
          ReaderDisplayMode.ARABIC_ONLY -> "صرف عربي"
          ReaderDisplayMode.TRANSLATION_ONLY ->
            when (selectedLanguage) {
              TranslationLanguage.URDU -> "صرف اردو"
              TranslationLanguage.ENGLISH -> "صرف English"
              TranslationLanguage.SINDHI,
              TranslationLanguage.NONE -> "صرف سنڌي"
            }
          ReaderDisplayMode.BOTH ->
            when (selectedLanguage) {
              TranslationLanguage.URDU -> "عربي + اردو"
              TranslationLanguage.ENGLISH -> "عربي + English"
              TranslationLanguage.SINDHI,
              TranslationLanguage.NONE -> "عربي + سنڌي"
            }
        }
      val styleSummary = if (wordByWordEnabled) "لفظ بہ لفظ ملائڻ" else "سادو ترجمو"

      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "اسڪرين: $screenSummary • $styleSummary",
                style = MaterialTheme.typography.titleMedium,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "آڊيو: ${audioMode.shortLabel}",
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = onOpenArabicQariPicker,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.weight(1f)
                  .defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
                  .testTag("dashboard_arabic_qari_button"),
            ) {
              Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = "عربي قاري آواز",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            FilledTonalButton(
              onClick = onOpenVoiceSettings,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.weight(1f)
                  .defaultMinSize(minWidth = 48.dp, minHeight = 54.dp)
                  .testTag("dashboard_elevenlabs_voice_button"),
            ) {
              Icon(
                Icons.Rounded.RecordVoiceOver,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text =
                  if (useElevenLabsForSindhi) "ID: $activeElevenLabsVoiceLabel"
                  else "ElevenLabs ID",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Button(
            onClick = onOpenOptions,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                .testTag("dashboard_open_options_button"),
          ) {
            Icon(Icons.Rounded.Tune, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = "سڀ آپشن تبديل ڪريو (زبان، آڊيو، سائيز)",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
            )
          }

          if (BuildConfig.AI_ENABLED) {
            FilledTonalButton(
              onClick = onOpenGeminiAssistant,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                  .testTag("dashboard_open_gemini_button"),
            ) {
              Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                text = "Gemini AI قرآن تفسير ۽ سوال جواب",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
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
  bookmarksState: UiState<List<RecitationBookmark>>,
  favoritesState: UiState<List<FavoriteRecitation>>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  playback: PlaybackUiState = PlaybackUiState(),
  downloads: List<DownloadedSurahEntity> = emptyList(),
  downloadStates: Map<String, DownloadState> = emptyMap(),
  onToggleCurrentFavorite: () -> Unit,
  onLoopCurrentFavorite: () -> Unit = {},
  onResumeBookmark: (RecitationBookmark, Boolean) -> Unit,
  onLoopBookmarkAyah: (RecitationBookmark) -> Unit = {},
  onRemoveBookmark: (String) -> Unit,
  onPlayFavorite: (FavoriteRecitation) -> Unit,
  onLoopFavorite: (FavoriteRecitation) -> Unit = {},
  onOpenFullScreenSurah: (SurahInfo) -> Unit,
  onDownloadFavorite: ((FavoriteRecitation) -> Unit)? = null,
  onRemoveFavorite: (String) -> Unit,
) {
  val currentFavId =
    remember(selectedReciter.id, selectedSurah.number, selectedLanguage.code) {
      "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${selectedSurah.number}_${selectedLanguage.code}"
    }
  val isCurrentFavorite =
    ((favoritesState as? UiState.Success)?.data.orEmpty()).any { it.id == currentFavId }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "quick_favorite_card") {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
          ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = selectedSurah.nameArabic,
              fontFamily = AmiriFontFamily,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${selectedReciter.name} • ${selectedLanguage.sindhiLabel}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val isLoopingCurrentSurah =
            playback.isPlaying &&
              playback.isLooping &&
              playback.surah?.number == selectedSurah.number &&
              playback.reciter?.id == selectedReciter.id
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            IconButton(
              onClick = onLoopCurrentFavorite,
              modifier =
                Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .clip(CircleShape)
                  .background(
                    if (isLoopingCurrentSurah) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.surface
                  )
                  .testTag("favorites_tab_quick_loop_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = if (isLoopingCurrentSurah) "لوپ بند ڪريو" else "سورة بار بار لوپ ڪريو",
                tint =
                  if (isLoopingCurrentSurah) MaterialTheme.colorScheme.onSecondary
                  else MaterialTheme.colorScheme.primary,
              )
            }
            Button(
              onClick = onToggleCurrentFavorite,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (isCurrentFavorite) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primary,
                  contentColor =
                    if (isCurrentFavorite) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onPrimary,
                ),
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.defaultMinSize(minHeight = 48.dp)
                  .testTag("favorites_tab_quick_toggle_button"),
            ) {
              Icon(
                imageVector =
                  if (isCurrentFavorite) Icons.Rounded.Favorite
                  else Icons.Outlined.FavoriteBorder,
                contentDescription =
                  if (isCurrentFavorite) "پسنديده مان هٽايو" else "پسنديده لڳايو",
                tint =
                  if (isCurrentFavorite) MaterialTheme.colorScheme.error
                  else MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isCurrentFavorite) "محفوظ آهي" else "پسنديده لڳايو",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    item(key = "bookmarks_section_header") {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Bookmark,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = "محفوظ نشانيون • فون ميموري (Bookmarks)",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    when (bookmarksState) {
      UiState.Loading -> {
        item(key = "bookmarks_loading") {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
      }
      is UiState.Error -> {
        item(key = "bookmarks_error") {
          EmptyStateCard(
            icon = Icons.Rounded.Bookmark,
            title = "نشانيون لوڊ ڪرڻ ۾ مسئلو",
            subtitle = bookmarksState.message,
          )
        }
      }
      is UiState.Success -> {
        if (bookmarksState.data.isEmpty()) {
          item(key = "bookmarks_empty") {
            EmptyStateCard(
              icon = Icons.Rounded.Bookmark,
              title = "اڃا ڪا آيت نشاني محفوظ ناهي",
              subtitle = "پڙهڻ دوران ڪنهن به آيت تي نشاني (🔖) بٽڻ دٻائي جتان ڇڏيو هجي اتان محفوظ ڪريو.",
            )
          }
        } else {
          items(bookmarksState.data, key = { "bookmark_${it.id}" }) { bookmark ->
            val isResume =
              bookmark.bookmarkType == RecitationBookmark.TYPE_RESUME ||
                bookmark.id == RecitationBookmark.RESUME_DOC_ID
            val lang = TranslationLanguage.fromCode(bookmark.translationLanguage)
            val isLoopingBookmark =
              playback.isPlaying &&
                playback.isLooping &&
                playback.surah?.number == bookmark.surahNumber.toInt() &&
                playback.currentAyahNumber == bookmark.ayahNumber.toInt()
            Card(
              shape = RoundedCornerShape(20.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (isResume) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface,
                ),
              border =
                BorderStroke(
                  width = if (isResume || isLoopingBookmark) 1.5.dp else 1.dp,
                  color =
                    when {
                      isLoopingBookmark -> MaterialTheme.colorScheme.primary
                      isResume -> MaterialTheme.colorScheme.secondary
                      else -> MaterialTheme.colorScheme.outline
                    },
                ),
              modifier = Modifier.fillMaxWidth().testTag("bookmark_item_${bookmark.id}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Surface(
                      color =
                        if (isResume) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = if (isResume) "آخري جاءِ" else "محفوظ آيت",
                        style = MaterialTheme.typography.labelMedium,
                        color =
                          if (isResume) MaterialTheme.colorScheme.onSecondary
                          else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    Text(
                      text = "آيت ${bookmark.ayahNumber}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Text(
                    text = bookmark.surahName,
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "${bookmark.reciterName} • ${lang.sindhiLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (bookmark.ayahSnippet.isNotBlank()) {
                    Text(
                      text = bookmark.ayahSnippet,
                      fontFamily = AmiriFontFamily,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                ) {
                  IconButton(
                    onClick = { onResumeBookmark(bookmark, false) },
                    modifier =
                      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("bookmark_open_${bookmark.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Fullscreen,
                      contentDescription = "آيت تي وڃو",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(
                    onClick = { onResumeBookmark(bookmark, true) },
                    modifier =
                      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("bookmark_play_${bookmark.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = "تلاوت جاري رکو",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(
                    onClick = { onLoopBookmarkAyah(bookmark) },
                    modifier =
                      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(
                          if (isLoopingBookmark) MaterialTheme.colorScheme.primaryContainer
                          else Color.Transparent
                        )
                        .testTag("bookmark_loop_${bookmark.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.RepeatOne,
                      contentDescription =
                        if (isLoopingBookmark) "لوپ بند ڪريو" else "آيت بار بار لوپ ڪريو",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(
                    onClick = { onRemoveBookmark(bookmark.id) },
                    modifier =
                      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("bookmark_delete_${bookmark.id}"),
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

    item(key = "favorites_section_header") {
      Row(
        modifier = Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Favorite,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "پسنديده تلاوتون • فون ميموري (Favorites)",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    when (favoritesState) {
      UiState.Loading -> {
        item(key = "favorites_loading") {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          }
        }
      }
      is UiState.Error -> {
        item(key = "favorites_error") {
          EmptyStateCard(
            icon = Icons.Rounded.Favorite,
            title = "لوڊ ڪرڻ ۾ مسئلو",
            subtitle = favoritesState.message,
          )
        }
      }
      is UiState.Success -> {
        if (favoritesState.data.isEmpty()) {
          item(key = "favorites_empty") {
            EmptyStateCard(
              icon = Icons.Outlined.FavoriteBorder,
              title = "اڃا ڪا پسنديده تلاوت محفوظ ناهي",
              subtitle = "مٿي \"پسنديده لڳايو\" بٽڻ يا ڪنهن به سورة تي دل (♥) وارو بٽڻ دٻائي محفوظ ڪريو.",
            )
          }
        } else {
          items(favoritesState.data, key = { "fav_${it.id}" }) { fav ->
            val lang = TranslationLanguage.fromCode(fav.translationLanguage)
            val surah = SurahCatalog.findSurah(fav.surahNumber.toInt())
            val isLoopingFavSurah =
              playback.isPlaying &&
                playback.isLooping &&
                playback.surah?.number == surah.number &&
                playback.reciter?.id == fav.reciterId
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border =
                BorderStroke(
                  width = if (isLoopingFavSurah) 1.5.dp else 1.dp,
                  color =
                    if (isLoopingFavSurah) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                ),
              modifier = Modifier.fillMaxWidth().testTag("favorite_surah_card_${fav.id}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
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
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                ) {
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
                    onClick = { onLoopFavorite(fav) },
                    modifier =
                      Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(
                          if (isLoopingFavSurah) MaterialTheme.colorScheme.primaryContainer
                          else Color.Transparent
                        )
                        .testTag("favorite_surah_loop_${fav.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Repeat,
                      contentDescription =
                        if (isLoopingFavSurah) "لوپ بند ڪريو" else "سورة بار بار لوپ ڪريو",
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  if (onDownloadFavorite != null) {
                    val dlKey = "${fav.reciterId}_${fav.surahNumber}_${fav.translationLanguage}"
                    val isDownloaded = downloads.any { it.compositeKey == dlKey }
                    val dlState = downloadStates[dlKey]
                    IconButton(
                      onClick = { onDownloadFavorite(fav) },
                      modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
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
                          imageVector =
                            if (isDownloaded) Icons.Rounded.CheckCircle
                            else Icons.Rounded.DownloadForOffline,
                          contentDescription =
                            if (isDownloaded) "آف لائن تيار آهي" else "آف لائن ڊائون لوڊ ڪريو",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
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

@Composable
private fun SurahHorizontalSlideCarousel(
  selectedSurah: SurahInfo,
  onSelectSurah: (SurahInfo) -> Unit,
) {
  val surahs = SurahCatalog.allSurahs
  val rowState = rememberLazyListState()
  var showFullSearch by remember { mutableStateOf(false) }

  LaunchedEffect(selectedSurah.number) {
    val targetIdx = (selectedSurah.number - 1).coerceIn(0, surahs.lastIndex)
    rowState.animateScrollToItem(targetIdx)
  }

  Column(
    modifier = Modifier.fillMaxWidth().testTag("surah_horizontal_slide_section"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "پڙهڻ لاءِ سورة چونڊيو • کاٻي ساڄي سلائيڊ",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        onClick = { showFullSearch = true },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier =
          Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .testTag("surah_slide_search_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "سورة ڳوليو",
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${selectedSurah.number}/114",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    LazyRow(
      state = rowState,
      flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth().testTag("surah_horizontal_slide_row"),
    ) {
      itemsIndexed(surahs, key = { _, item -> item.number }) { _, surah ->
        val isSelected = surah.number == selectedSurah.number
        Card(
          onClick = { onSelectSurah(surah) },
          shape = RoundedCornerShape(18.dp),
          border =
            if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
            else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
          modifier =
            Modifier.width(216.dp)
              .height(104.dp)
              .testTag("surah_slide_card_${surah.number}"),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            Image(
              painter = painterResource(id = R.drawable.img_mushaf_hero_1796262422868),
              contentDescription = "${surah.nameArabic} سورة نمبر ${surah.number}",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors =
                        if (isSelected) {
                          listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
                            Color(0xFF0E3524).copy(alpha = 0.94f),
                          )
                        } else {
                          listOf(
                            Color(0xFF14452F).copy(alpha = 0.58f),
                            Color(0xFF0F2D1F).copy(alpha = 0.90f),
                          )
                        }
                    )
                  )
                  .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Surface(
                color =
                  if (isSelected) MaterialTheme.colorScheme.secondary
                  else Color.Black.copy(alpha = 0.32f),
                contentColor = if (isSelected) Color.White else Color(0xFFF6E9C9),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopEnd),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                  Text(
                    text = if (isSelected) "منتخب" else surah.revelationPlaceSindhi,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = surah.nameArabic,
                  fontFamily = AmiriFontFamily,
                  fontSize = 22.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "سورة نمبر ${surah.number} | آيتون ${surah.ayahCount}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = Color(0xFFF6E9C9),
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

  if (showFullSearch) {
    SurahSearchPickerDialog(
      selectedSurah = selectedSurah,
      onSelectSurah = onSelectSurah,
      onDismiss = { showFullSearch = false },
    )
  }
}

@Composable
fun SurahSelectionDropdownButton(
  selectedSurah: SurahInfo,
  onSelectSurah: (SurahInfo) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "surah_dropdown_button",
) {
  var showSurahPicker by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    FilledTonalButton(
      onClick = { showSurahPicker = true },
      shape = RoundedCornerShape(14.dp),
      contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
      colors =
        ButtonDefaults.filledTonalButtonColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
          .testTag(testTag),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(
          text = selectedSurah.number.toString(),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
      }
      Spacer(Modifier.width(5.dp))
      Text(
        text = selectedSurah.nameArabic,
        fontFamily = AmiriFontFamily,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Icon(
        imageVector = Icons.Rounded.ArrowDropDown,
        contentDescription = "سورة تبديل ڪريو",
        modifier = Modifier.size(22.dp),
      )
    }
  }

  if (showSurahPicker) {
    SurahSearchPickerDialog(
      selectedSurah = selectedSurah,
      onSelectSurah = onSelectSurah,
      onDismiss = { showSurahPicker = false },
    )
  }
}

@Composable
private fun SurahSearchPickerDialog(
  selectedSurah: SurahInfo,
  onSelectSurah: (SurahInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val filtered =
    remember(query) {
      val q = query.trim().lowercase(Locale.ROOT)
      if (q.isEmpty()) {
        SurahCatalog.allSurahs
      } else {
        SurahCatalog.allSurahs.filter { s ->
          s.number.toString() == q ||
            s.nameArabic.contains(query.trim()) ||
            s.englishName.lowercase(Locale.ROOT).contains(q)
        }
      }
    }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
      modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp).testTag("surah_picker_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "سورة جو نالو يا نمبر چونڊيو",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
          }
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = { Text("نالو يا سورة نمبر (1-114)...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(onClick = { query = "" }) {
                Icon(Icons.Rounded.Clear, contentDescription = "صاف ڪريو")
              }
            }
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("surah_picker_search_input"),
        )

        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(filtered, key = { it.number }) { surah ->
            val isSelected = surah.number == selectedSurah.number
            Surface(
              onClick = {
                onSelectSurah(surah)
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              color =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.background,
              border =
                if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondaryContainer,
                  contentColor =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = surah.number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "سورة نمبر ${surah.number} • آيتون ${surah.ayahCount} • ${surah.revelationPlaceSindhi}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "منتخب",
                    tint = MaterialTheme.colorScheme.primary,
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
