package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.SurahCatalog
import com.example.model.SurahInfo
import com.example.ui.theme.AmiriFontFamily
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun SurahWheelPickerDialog(
  selectedSurah: SurahInfo,
  onSelectSurah: (SurahInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  val surahs = SurahCatalog.allSurahs
  val initialIndex =
    remember(selectedSurah.number) {
      surahs.indexOfFirst { it.number == selectedSurah.number }.coerceAtLeast(0)
    }

  val numberListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
  val nameListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
  val numberFling = rememberSnapFlingBehavior(lazyListState = numberListState)
  val nameFling = rememberSnapFlingBehavior(lazyListState = nameListState)

  var currentIndex by remember(initialIndex) { mutableIntStateOf(initialIndex) }
  var hasInitializedHaptic by remember { mutableStateOf(false) }

  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val numberCenteredIndex by remember {
    derivedStateOf { findCenteredItemIndex(numberListState, currentIndex) }
  }
  val nameCenteredIndex by remember {
    derivedStateOf { findCenteredItemIndex(nameListState, currentIndex) }
  }

  // Sync Number Wheel -> Name Wheel
  LaunchedEffect(numberCenteredIndex, numberListState.isScrollInProgress) {
    if (numberListState.isScrollInProgress && !nameListState.isScrollInProgress) {
      if (currentIndex != numberCenteredIndex) {
        currentIndex = numberCenteredIndex
      }
      nameListState.scrollToItem(numberCenteredIndex)
    } else if (!numberListState.isScrollInProgress && !nameListState.isScrollInProgress) {
      if (currentIndex != numberCenteredIndex) {
        currentIndex = numberCenteredIndex
      }
    }
  }

  // Sync Name Wheel -> Number Wheel
  LaunchedEffect(nameCenteredIndex, nameListState.isScrollInProgress) {
    if (nameListState.isScrollInProgress && !numberListState.isScrollInProgress) {
      if (currentIndex != nameCenteredIndex) {
        currentIndex = nameCenteredIndex
      }
      numberListState.scrollToItem(nameCenteredIndex)
    }
  }

  LaunchedEffect(currentIndex) {
    if (hasInitializedHaptic) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    } else {
      hasInitializedHaptic = true
    }
  }

  fun jumpToSurahIndex(targetIdx: Int) {
    val bounded = targetIdx.coerceIn(0, surahs.lastIndex)
    currentIndex = bounded
    scope.launch {
      launch { numberListState.animateScrollToItem(bounded) }
      launch { nameListState.animateScrollToItem(bounded) }
    }
  }

  val activeSurah = surahs.getOrElse(currentIndex) { selectedSurah }
  val itemHeight = 52.dp
  val wheelHeight = itemHeight * 5

  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
      modifier = Modifier.fillMaxWidth().testTag("surah_wheel_picker_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "سورة نمبر ۽ نالو چونڊيو",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )

        // Live preview banner for the currently locked Surah
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier =
                Modifier.size(42.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${activeSurah.number}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = activeSurah.nameArabic,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text =
                  "${activeSurah.englishName} • ${activeSurah.revelationPlaceSindhi} • ${activeSurah.ayahCount} آيتون",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Up Stepper Button (Previous Surah)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(
            onClick = { jumpToSurahIndex(currentIndex - 1) },
            enabled = currentIndex > 0,
            modifier = Modifier.size(48.dp).testTag("surah_wheel_up_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowUp,
              contentDescription = "مٿي سورة",
              modifier = Modifier.size(28.dp),
            )
          }
        }

        // Twin Synchronized Combination-Lock Wheels: Number (1..114) + Name
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().height(wheelHeight),
        ) {
          Box(modifier = Modifier.fillMaxSize()) {
            // Center Lock Selection Highlight Window
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
              modifier =
                Modifier.align(Alignment.Center)
                  .fillMaxWidth()
                  .padding(horizontal = 6.dp)
                  .height(itemHeight),
            ) {}

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Wheel 1: Surah Number (1..114)
                LazyColumn(
                  state = numberListState,
                  flingBehavior = numberFling,
                  contentPadding = PaddingValues(vertical = itemHeight * 2),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier =
                    Modifier.width(86.dp)
                      .fillMaxHeight()
                      .testTag("surah_number_wheel_list"),
                ) {
                  itemsIndexed(surahs, key = { _, item -> "num_${item.number}" }) { idx, item ->
                    val dist = abs(idx - currentIndex)
                    val scale =
                      when (dist) {
                        0 -> 1.08f
                        1 -> 0.88f
                        else -> 0.74f
                      }
                    val alpha =
                      when (dist) {
                        0 -> 1.0f
                        1 -> 0.65f
                        else -> 0.35f
                      }
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(itemHeight)
                          .clickable { jumpToSurahIndex(idx) }
                          .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                          },
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = item.number.toString().padStart(3, '0'),
                        fontSize = if (dist == 0) 22.sp else 18.sp,
                        fontWeight = if (dist == 0) FontWeight.ExtraBold else FontWeight.Medium,
                        color =
                          if (dist == 0) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }

                // Vertical Drum Separator
                Box(
                  modifier =
                    Modifier.width(1.5.dp)
                      .fillMaxHeight()
                      .padding(vertical = 18.dp)
                      .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                )

                // Wheel 2: Surah Name
                LazyColumn(
                  state = nameListState,
                  flingBehavior = nameFling,
                  contentPadding = PaddingValues(vertical = itemHeight * 2),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier =
                    Modifier.weight(1f)
                      .fillMaxHeight()
                      .testTag("surah_name_wheel_list"),
                ) {
                  itemsIndexed(surahs, key = { _, item -> "name_${item.number}" }) { idx, item ->
                    val dist = abs(idx - currentIndex)
                    val scale =
                      when (dist) {
                        0 -> 1.04f
                        1 -> 0.88f
                        else -> 0.76f
                      }
                    val alpha =
                      when (dist) {
                        0 -> 1.0f
                        1 -> 0.65f
                        else -> 0.35f
                      }
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .height(itemHeight)
                          .clickable { jumpToSurahIndex(idx) }
                          .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                          }
                          .padding(horizontal = 8.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = item.nameArabic,
                        fontFamily = AmiriFontFamily,
                        fontSize = if (dist == 0) 22.sp else 18.sp,
                        fontWeight = if (dist == 0) FontWeight.Bold else FontWeight.Medium,
                        color =
                          if (dist == 0) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              }
            }

            // Subtle top & bottom barrel curvature fade
            Box(
              modifier =
                Modifier.align(Alignment.TopCenter)
                  .fillMaxWidth()
                  .height(itemHeight)
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        Color.Transparent,
                      )
                    )
                  )
            )
            Box(
              modifier =
                Modifier.align(Alignment.BottomCenter)
                  .fillMaxWidth()
                  .height(itemHeight)
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color.Transparent,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                      )
                    )
                  )
            )
          }
        }

        // Down Stepper Button (Next Surah)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(
            onClick = { jumpToSurahIndex(currentIndex + 1) },
            enabled = currentIndex < surahs.lastIndex,
            modifier = Modifier.size(48.dp).testTag("surah_wheel_down_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = "هيٺ سورة",
              modifier = Modifier.size(28.dp),
            )
          }
        }

        // Confirm / Cancel Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("surah_wheel_cancel_button"),
          ) {
            Text(text = "بند ڪريو", fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = {
              onSelectSurah(activeSurah)
              onDismiss()
            },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.weight(1.3f)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("surah_wheel_confirm_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = "چونڊيو (${activeSurah.number})", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

private fun findCenteredItemIndex(listState: LazyListState, fallbackIndex: Int): Int {
  val layoutInfo = listState.layoutInfo
  val visible = layoutInfo.visibleItemsInfo
  if (visible.isEmpty()) return fallbackIndex
  val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
  return visible.minByOrNull { item -> abs((item.offset + item.size / 2) - viewportCenter) }?.index
    ?: fallbackIndex
}
