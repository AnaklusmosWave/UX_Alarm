package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.AlarmTimeCalculator
import com.example.data.AlarmSettings
import com.example.data.VibrationPattern
import com.example.ui.components.AlarmSwitch
import com.example.ui.components.AlarmWheelTimePicker
import com.example.ui.components.BatchAlarmConfigCard
import com.example.ui.components.WeekdayPickerRow
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianTrackOff
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AlarmDraft
import kotlin.math.roundToInt

@Composable
fun AlarmEditorScreen(
    draft: AlarmDraft,
    settings: AlarmSettings,
    isPreviewing: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onOpenRingtonePicker: () -> Unit,
    onTogglePreview: () -> Unit,
    onTimeChange: (Int, Int) -> Unit,
    onToggleDay: (Int) -> Unit,
    onSetRepeatMask: (Int) -> Unit,
    onLabelChange: (String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onFadeInEnabledChange: (Boolean) -> Unit,
    onFadeInChange: (Int) -> Unit,
    onVibrationEnabledChange: (Boolean) -> Unit,
    onVibrationPatternChange: (VibrationPattern) -> Unit,
    onSnoozeEnabledChange: (Boolean) -> Unit,
    onSnoozeDurationChange: (Int) -> Unit,
    onSnoozeMaxCountChange: (Int) -> Unit,
    onBatchIntervalChange: (Int) -> Unit,
    onBatchCountChange: (Int) -> Unit
) {
    BackHandler { onBack() }

    val nextTrigger = AlarmTimeCalculator.computeNextTriggerMillis(
        hour = draft.hour,
        minute = draft.minute,
        repeatDaysMask = draft.repeatDaysMask
    )
    val countdownHint = AlarmTimeCalculator.formatCountdownParts(nextTrigger)
    val batchTimes = if (draft.isBatchMode) {
        AlarmTimeCalculator.computeBatchTimes(
            startHour = draft.hour,
            startMinute = draft.minute,
            intervalMinutes = draft.batchIntervalMinutes,
            count = draft.batchCount
        )
    } else {
        emptyList()
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    @OptIn(ExperimentalLayoutApi::class)
    val isImeVisible = WindowInsets.isImeVisible
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            focusManager.clearFocus()
        }
        wasImeVisible = isImeVisible
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Editor Top Bar: Cancel / Title / Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onBack()
                    },
                    modifier = Modifier.testTag("editor_cancel_btn")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            draft.isBatchMode -> stringResource(R.string.editor_title_batch)
                            draft.id == 0 -> stringResource(R.string.editor_title_new)
                            else -> stringResource(R.string.editor_title_edit)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = if (draft.isBatchMode) {
                            "共 ${batchTimes.size} 個 · 首個於 ${countdownHint}後響鈴"
                        } else {
                            "將於 ${countdownHint}後響鈴"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = IndigoLight
                    )
                }

                TextButton(
                    onClick = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSave()
                    },
                    modifier = Modifier.testTag("editor_save_btn")
                ) {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IndigoLight
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Prominent Scroll-Wheel Time Picker
                AlarmWheelTimePicker(
                    hour24 = draft.hour,
                    minute = draft.minute,
                    use24Hour = settings.use24HourFormat,
                    onTimeChange = onTimeChange
                )

                if (draft.isBatchMode) {
                    BatchAlarmConfigCard(
                        intervalMinutes = draft.batchIntervalMinutes,
                        count = draft.batchCount,
                        batchTimes = batchTimes,
                        use24HourFormat = settings.use24HourFormat,
                        onIntervalChange = onBatchIntervalChange,
                        onCountChange = onBatchCountChange
                    )
                }

                // Repeat Days Card
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.repeat_section),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = AlarmTimeCalculator.formatRepeatSummary(draft.repeatDaysMask),
                            style = MaterialTheme.typography.labelLarge,
                            color = IndigoLight
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeekdayPickerRow(
                        repeatDaysMask = draft.repeatDaysMask,
                        weekStartsOnMonday = settings.weekStartsOnMonday,
                        onToggleDay = onToggleDay,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectionChip(
                            label = stringResource(R.string.repeat_every_day),
                            selected = draft.repeatDaysMask == AlarmTimeCalculator.MASK_EVERY_DAY,
                            onClick = { onSetRepeatMask(AlarmTimeCalculator.MASK_EVERY_DAY) }
                        )
                        SelectionChip(
                            label = stringResource(R.string.repeat_weekdays),
                            selected = draft.repeatDaysMask == AlarmTimeCalculator.MASK_WEEKDAYS,
                            onClick = { onSetRepeatMask(AlarmTimeCalculator.MASK_WEEKDAYS) }
                        )
                        SelectionChip(
                            label = stringResource(R.string.repeat_weekends),
                            selected = draft.repeatDaysMask == AlarmTimeCalculator.MASK_WEEKENDS,
                            onClick = { onSetRepeatMask(AlarmTimeCalculator.MASK_WEEKENDS) }
                        )
                        SelectionChip(
                            label = stringResource(R.string.repeat_once),
                            selected = draft.repeatDaysMask == 0,
                            onClick = { onSetRepeatMask(0) }
                        )
                    }
                }

                // Label Input Card
                EditorSectionCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Label,
                            contentDescription = null,
                            tint = IndigoLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.field_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.label,
                        onValueChange = onLabelChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.field_label_hint),
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndigoPrimary,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedContainerColor = ObsidianElevated,
                            unfocusedContainerColor = ObsidianElevated,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = IndigoLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_label_input")
                    )
                }

                // Sound, Volume & Fade-In Card
                EditorSectionCard {
                    // Ringtone selector row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenRingtonePicker)
                            .padding(vertical = 6.dp)
                            .testTag("editor_ringtone_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = IndigoLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.field_ringtone),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = draft.ringtoneTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IndigoLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = ObsidianOutline
                    )

                    // Volume slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.field_volume),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${(draft.volume * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = IndigoLight
                        )
                    }
                    Slider(
                        value = draft.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = IndigoPrimary,
                            inactiveTrackColor = ObsidianTrackOff
                        ),
                        modifier = Modifier.testTag("editor_volume_slider")
                    )
                }

                // Fade-In Volume Card (standalone toggle matching Vibration & Snooze)
                val fadeInEnabled = draft.fadeInSeconds > 0
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.field_fade_in),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        AlarmSwitch(
                            checked = fadeInEnabled,
                            onCheckedChange = onFadeInEnabledChange,
                            contentDescriptionText = stringResource(R.string.field_fade_in),
                            modifier = Modifier.testTag("editor_fade_in_switch")
                        )
                    }

                    AnimatedVisibility(visible = fadeInEnabled) {
                        val fadeOptions = listOf(
                            15 to stringResource(R.string.fade_15s),
                            30 to stringResource(R.string.fade_30s),
                            60 to stringResource(R.string.fade_60s)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            fadeOptions.forEach { (sec, label) ->
                                SelectionChip(
                                    label = label,
                                    selected = draft.fadeInSeconds == sec,
                                    onClick = { onFadeInChange(sec) }
                                )
                            }
                        }
                    }
                }

                // Vibration Card
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Vibration,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.field_vibration),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        AlarmSwitch(
                            checked = draft.vibrationEnabled,
                            onCheckedChange = onVibrationEnabledChange,
                            contentDescriptionText = stringResource(R.string.field_vibration)
                        )
                    }

                    AnimatedVisibility(visible = draft.vibrationEnabled) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VibrationPattern.entries
                                .filter { it != VibrationPattern.NONE }
                                .forEach { pattern ->
                                    SelectionChip(
                                        label = pattern.displayName,
                                        selected = draft.vibrationPattern == pattern,
                                        onClick = { onVibrationPatternChange(pattern) }
                                    )
                                }
                        }
                    }
                }

                // Snooze Card
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Snooze,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(R.string.field_snooze),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        AlarmSwitch(
                            checked = draft.snoozeEnabled,
                            onCheckedChange = onSnoozeEnabledChange,
                            contentDescriptionText = stringResource(R.string.field_snooze)
                        )
                    }

                    AnimatedVisibility(visible = draft.snoozeEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.field_snooze_duration),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            val durOptions = listOf(
                                5 to stringResource(R.string.snooze_5m),
                                10 to stringResource(R.string.snooze_10m),
                                15 to stringResource(R.string.snooze_15m),
                                30 to stringResource(R.string.snooze_30m)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                durOptions.forEach { (min, label) ->
                                    SelectionChip(
                                        label = label,
                                        selected = draft.snoozeDurationMinutes == min,
                                        onClick = { onSnoozeDurationChange(min) }
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.field_snooze_limit),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            val countOptions = listOf(
                                3 to stringResource(R.string.snooze_count_3),
                                5 to stringResource(R.string.snooze_count_5),
                                -1 to stringResource(R.string.snooze_count_unlimited)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                countOptions.forEach { (cnt, label) ->
                                    SelectionChip(
                                        label = label,
                                        selected = draft.snoozeMaxCount == cnt,
                                        onClick = { onSnoozeMaxCountChange(cnt) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Utility Actions: Preview & Delete (edit mode)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePreview,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isPreviewing) IndigoContainer else ObsidianCard,
                            contentColor = IndigoLight
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("editor_preview_btn")
                    ) {
                        Icon(
                            imageVector = if (isPreviewing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPreviewing) stringResource(R.string.action_stop_preview)
                            else stringResource(R.string.action_preview_alarm)
                        )
                    }

                    if (draft.id > 0) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ErrorContainer.copy(alpha = 0.65f),
                                contentColor = ErrorRed
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("editor_delete_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_delete_this_alarm))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
fun EditorSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianCard,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (selected) IndigoPrimary else ObsidianElevated)
            .border(
                width = 1.dp,
                color = if (selected) IndigoPrimary else ObsidianOutline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) OnIndigoPrimary else TextSecondary,
            maxLines = 1
        )
    }
}
