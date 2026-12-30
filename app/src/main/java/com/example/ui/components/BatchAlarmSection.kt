package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.AlarmTimeCalculator
import com.example.ui.screens.EditorSectionCard
import com.example.ui.screens.SelectionChip
import com.example.ui.theme.IndigoContainerMuted
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchAlarmConfigCard(
    intervalMinutes: Int,
    count: Int,
    batchTimes: List<Pair<Int, Int>>,
    use24HourFormat: Boolean,
    onIntervalChange: (Int) -> Unit,
    onCountChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var intervalInput by remember { mutableStateOf(intervalMinutes.toString()) }
    var isIntervalFocused by remember { mutableStateOf(false) }
    LaunchedEffect(intervalMinutes, isIntervalFocused) {
        if (!isIntervalFocused && intervalInput.toIntOrNull() != intervalMinutes) {
            intervalInput = intervalMinutes.toString()
        }
    }

    var countInput by remember { mutableStateOf(count.toString()) }
    var isCountFocused by remember { mutableStateOf(false) }
    LaunchedEffect(count, isCountFocused) {
        if (!isCountFocused && countInput.toIntOrNull() != count) {
            countInput = count.toString()
        }
    }

    val clearInputFocus = {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    EditorSectionCard(modifier = modifier) {
        // Section Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryAdd,
                contentDescription = null,
                tint = IndigoLight,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.batch_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Interval Minutes
        Text(
            text = stringResource(R.string.batch_interval_label),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        val intervalPresets = listOf(5, 10, 15, 20, 30)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            intervalPresets.forEach { preset ->
                SelectionChip(
                    label = "${preset}m",
                    selected = intervalMinutes == preset,
                    onClick = {
                        clearInputFocus()
                        onIntervalChange(preset)
                    },
                    modifier = Modifier.testTag("batch_interval_chip_$preset")
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StepperCircleButton(
                icon = Icons.Rounded.Remove,
                contentDescription = stringResource(R.string.cd_batch_interval_decrease),
                enabled = intervalMinutes > 1,
                onClick = {
                    clearInputFocus()
                    onIntervalChange((intervalMinutes - 1).coerceAtLeast(1))
                },
                testTag = "batch_interval_minus_btn"
            )
            OutlinedTextField(
                value = intervalInput,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }.take(3)
                    intervalInput = digitsOnly
                    digitsOnly.toIntOrNull()?.let { parsed ->
                        if (parsed in 1..180) {
                            onIntervalChange(parsed)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { clearInputFocus() }
                ),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum"
                ),
                suffix = {
                    Text(
                        text = stringResource(R.string.batch_unit_min),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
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
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        val wasFocused = isIntervalFocused
                        isIntervalFocused = focusState.isFocused
                        if (wasFocused && !focusState.isFocused) {
                            val parsed = intervalInput.toIntOrNull()
                            when {
                                parsed == null -> intervalInput = intervalMinutes.toString()
                                parsed < 1 -> {
                                    onIntervalChange(1)
                                    intervalInput = "1"
                                }
                                parsed > 180 -> {
                                    onIntervalChange(180)
                                    intervalInput = "180"
                                }
                                else -> intervalInput = parsed.toString()
                            }
                        }
                    }
                    .testTag("batch_interval_input")
            )
            StepperCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_batch_interval_increase),
                enabled = intervalMinutes < 180,
                onClick = {
                    clearInputFocus()
                    onIntervalChange((intervalMinutes + 1).coerceAtMost(180))
                },
                testTag = "batch_interval_plus_btn"
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = ObsidianOutline
        )

        // Alarm Count
        Text(
            text = stringResource(R.string.batch_count_label),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        val countPresets = listOf(2, 3, 4, 5, 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            countPresets.forEach { preset ->
                SelectionChip(
                    label = "$preset ${stringResource(R.string.batch_unit_count)}",
                    selected = count == preset,
                    onClick = {
                        clearInputFocus()
                        onCountChange(preset)
                    },
                    modifier = Modifier.testTag("batch_count_chip_$preset")
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StepperCircleButton(
                icon = Icons.Rounded.Remove,
                contentDescription = stringResource(R.string.cd_batch_count_decrease),
                enabled = count > 2,
                onClick = {
                    clearInputFocus()
                    onCountChange((count - 1).coerceAtLeast(2))
                },
                testTag = "batch_count_minus_btn"
            )
            OutlinedTextField(
                value = countInput,
                onValueChange = { raw ->
                    val digitsOnly = raw.filter { it.isDigit() }
                    countInput = digitsOnly
                    digitsOnly.toLongOrNull()?.let { parsed ->
                        if (parsed >= 2L) {
                            onCountChange(parsed.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { clearInputFocus() }
                ),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    fontFeatureSettings = "tnum"
                ),
                suffix = {
                    Text(
                        text = stringResource(R.string.batch_unit_count),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                },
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
                    .weight(1f)
                    .onFocusChanged { focusState ->
                        val wasFocused = isCountFocused
                        isCountFocused = focusState.isFocused
                        if (wasFocused && !focusState.isFocused) {
                            val parsed = countInput.toLongOrNull()
                            when {
                                parsed == null -> countInput = count.toString()
                                parsed < 2L -> {
                                    onCountChange(2)
                                    countInput = "2"
                                }
                                else -> {
                                    val safeValue = parsed.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                                    onCountChange(safeValue)
                                    countInput = safeValue.toString()
                                }
                            }
                        }
                    }
                    .testTag("batch_count_input")
            )
            StepperCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_batch_count_increase),
                enabled = count < Int.MAX_VALUE,
                onClick = {
                    clearInputFocus()
                    onCountChange(count + 1)
                },
                testTag = "batch_count_plus_btn"
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 16.dp),
            color = ObsidianOutline
        )

        // Live Preview Pills
        Text(
            text = stringResource(R.string.batch_preview_title, batchTimes.size),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        val previewLimit = 36
        val visibleTimes = if (batchTimes.size > previewLimit) {
            batchTimes.take(previewLimit)
        } else {
            batchTimes
        }
        val hiddenCount = batchTimes.size - visibleTimes.size
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("batch_preview_flow"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleTimes.forEach { (hour, minute) ->
                val formatted = AlarmTimeCalculator.formatDisplayTime(hour, minute, use24HourFormat)
                Surface(
                    shape = CircleShape,
                    color = IndigoContainerMuted,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = IndigoPrimary.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
                ) {
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = IndigoLight,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            if (hiddenCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianElevated,
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = ObsidianOutline,
                        shape = CircleShape
                    )
                ) {
                    Text(
                        text = stringResource(R.string.batch_preview_more, hiddenCount),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .clip(CircleShape)
            .background(ObsidianElevated)
            .border(
                width = 1.dp,
                color = if (enabled) ObsidianOutline else ObsidianOutline.copy(alpha = 0.4f),
                shape = CircleShape
            )
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) IndigoLight else TextMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}
