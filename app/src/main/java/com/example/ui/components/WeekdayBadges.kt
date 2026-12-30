package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.TextDimDisabled
import com.example.ui.theme.TextMuted

fun orderedDayIndices(weekStartsOnMonday: Boolean): List<Int> {
    return if (weekStartsOnMonday) listOf(1, 2, 3, 4, 5, 6, 0) else listOf(0, 1, 2, 3, 4, 5, 6)
}

/**
 * Compact weekday dot/letter indicator strip rendered directly on each alarm card.
 */
@Composable
fun AlarmCardWeekdayBadges(
    repeatDaysMask: Int,
    alarmEnabled: Boolean,
    weekStartsOnMonday: Boolean,
    modifier: Modifier = Modifier
) {
    val days = orderedDayIndices(weekStartsOnMonday)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { dayIdx ->
            val selected = AlarmTimeCalculator.isDaySelected(repeatDaysMask, dayIdx)
            val textColor = when {
                selected && alarmEnabled -> IndigoLight
                selected && !alarmEnabled -> TextMuted
                else -> TextDimDisabled.copy(alpha = 0.45f)
            }
            val dotColor = when {
                selected && alarmEnabled -> MaterialTheme.colorScheme.primary
                selected && !alarmEnabled -> TextMuted.copy(alpha = 0.6f)
                else -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected && alarmEnabled) IndigoContainer.copy(alpha = 0.85f) else Color.Transparent)
                    .border(
                        width = if (selected && alarmEnabled) 0.75.dp else 0.dp,
                        color = dotColor.copy(alpha = 0.6f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = AlarmTimeCalculator.dayShortLabel(dayIdx),
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = textColor,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

/**
 * Interactive 48dp minimum touch-target circular weekday selector chips for the alarm editor.
 */
@Composable
fun WeekdayPickerRow(
    repeatDaysMask: Int,
    weekStartsOnMonday: Boolean,
    onToggleDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val days = orderedDayIndices(weekStartsOnMonday)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { dayIdx ->
            val selected = AlarmTimeCalculator.isDaySelected(repeatDaysMask, dayIdx)
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else ObsidianElevated,
                label = "day_bg_$dayIdx"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) OnIndigoPrimary else TextMuted,
                label = "day_fg_$dayIdx"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else ObsidianOutline,
                label = "day_border_$dayIdx"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = "星期${AlarmTimeCalculator.dayShortLabel(dayIdx)}"
                    }
                    .clickable { onToggleDay(dayIdx) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .widthIn(max = 40.dp)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = AlarmTimeCalculator.dayShortLabel(dayIdx),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
