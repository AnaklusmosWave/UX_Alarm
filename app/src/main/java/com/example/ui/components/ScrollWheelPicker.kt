package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.VibrationHelper
import com.example.ui.theme.IndigoContainerMuted
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun AlarmWheelTimePicker(
    hour24: Int,
    minute: Int,
    use24Hour: Boolean,
    onTimeChange: (hour24: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 62.dp
    val visibleCount = 3
    val pickerHeight = itemHeight * visibleCount

    val isPm = hour24 >= 12
    val displayHour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }

    val hoursList = remember(use24Hour) {
        if (use24Hour) (0..23).map { it.toString().padStart(2, '0') }
        else (1..12).map { it.toString().padStart(2, '0') }
    }
    val minutesList = remember { (0..59).map { it.toString().padStart(2, '0') } }
    val periodsList = remember { listOf("上午", "下午") }

    val selectedHourIdx = if (use24Hour) hour24.coerceIn(0, 23) else (displayHour12 - 1).coerceIn(0, 11)
    val selectedMinIdx = minute.coerceIn(0, 59)
    val selectedPeriodIdx = if (isPm) 1 else 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Center indigo selection highlight bar
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(itemHeight)
                .clip(RoundedCornerShape(18.dp))
                .background(IndigoContainerMuted)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(pickerHeight),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!use24Hour) {
                WheelColumn(
                    items = periodsList,
                    selectedIndex = selectedPeriodIdx,
                    itemHeight = itemHeight,
                    circular = false,
                    textSizeSp = 22,
                    modifier = Modifier
                        .width(86.dp)
                        .testTag("wheel_period"),
                    onSelectedIndexChange = { newPeriodIdx ->
                        val wantPm = newPeriodIdx == 1
                        val base = if (displayHour12 == 12) 0 else displayHour12
                        val newHour24 = if (wantPm) base + 12 else base
                        if (newHour24 != hour24) onTimeChange(newHour24, minute)
                    }
                )
            }

            WheelColumn(
                items = hoursList,
                selectedIndex = selectedHourIdx,
                itemHeight = itemHeight,
                circular = true,
                textSizeSp = 44,
                modifier = Modifier
                    .width(96.dp)
                    .testTag("wheel_hour"),
                onSelectedIndexChange = { newIdx ->
                    val newHour24 = if (use24Hour) {
                        newIdx
                    } else {
                        val h12 = newIdx + 1
                        val base = if (h12 == 12) 0 else h12
                        if (isPm) base + 12 else base
                    }
                    if (newHour24 != hour24) onTimeChange(newHour24, minute)
                }
            )

            Text(
                text = ":",
                style = TextStyle(
                    fontFamily = OutfitFontFamily,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IndigoLight
                ),
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.Center
            )

            WheelColumn(
                items = minutesList,
                selectedIndex = selectedMinIdx,
                itemHeight = itemHeight,
                circular = true,
                textSizeSp = 44,
                modifier = Modifier
                    .width(96.dp)
                    .testTag("wheel_minute"),
                onSelectedIndexChange = { newMin ->
                    if (newMin != minute) onTimeChange(hour24, newMin)
                }
            )
        }

        // Top & bottom subtle dark fade masks
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ObsidianCard, Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianCard)
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelColumn(
    items: List<String>,
    selectedIndex: Int,
    itemHeight: Dp,
    circular: Boolean,
    textSizeSp: Int,
    modifier: Modifier = Modifier,
    onSelectedIndexChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val count = items.size
    val virtualCount = if (circular && count > 1) 1000 * count else count
    val middleOffset = if (circular && count > 1) (virtualCount / 2) - ((virtualCount / 2) % count) else 0
    val initialVirtualIndex = middleOffset + selectedIndex.coerceIn(0, (count - 1).coerceAtLeast(0))

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialVirtualIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val currentOnSelectedIndexChange by rememberUpdatedState(onSelectedIndexChange)
    var lastReported by remember { mutableIntStateOf(selectedIndex) }

    // Synchronize if external value changes (e.g. switching 24h mode)
    LaunchedEffect(selectedIndex, count, circular) {
        if (selectedIndex != lastReported) {
            lastReported = selectedIndex
            val target = middleOffset + selectedIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
            listState.scrollToItem(target)
        }
    }

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index ?: listState.firstVisibleItemIndex
        }
    }

    LaunchedEffect(listState, count, circular) {
        snapshotFlow { centeredIndex }
            .map { virtualIdx -> if (circular && count > 0) virtualIdx % count else virtualIdx }
            .distinctUntilChanged()
            .collect { realIdx ->
                if (realIdx in items.indices && realIdx != lastReported) {
                    lastReported = realIdx
                    VibrationHelper.tick(context)
                    currentOnSelectedIndexChange(realIdx)
                }
            }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 3)
    ) {
        items(count = virtualCount, key = { it }) { virtualIdx ->
            val realIdx = if (circular && count > 0) virtualIdx % count else virtualIdx
            val isCentered = virtualIdx == centeredIndex
            val dist = abs(virtualIdx - centeredIndex)
            val alpha = when {
                isCentered -> 1f
                dist == 1 -> 0.42f
                else -> 0.16f
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clickable {
                        scope.launch {
                            listState.animateScrollToItem(virtualIdx)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = items[realIdx],
                    style = TextStyle(
                        fontFamily = OutfitFontFamily,
                        fontSize = if (isCentered) textSizeSp.sp else (textSizeSp - 8).coerceAtLeast(16).sp,
                        fontWeight = if (isCentered) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum",
                        color = if (isCentered) TextPrimary else TextMuted
                    ),
                    modifier = Modifier.alpha(alpha),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
