package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.alarm.AlarmRingService
import com.example.data.AlarmSettings
import com.example.data.VibrationPattern
import com.example.data.VolumeButtonAction
import com.example.ui.components.AlarmSwitch
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.IndigoContainerMuted
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianTrackOff
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColorOrDefault
import java.util.Locale
import kotlin.math.roundToInt

private val TEXT_COLOR_PRESETS = listOf(
    "#D0D0D0",
    "#B0B0B0",
    "#D8CBB8",
    "#B8C8DC"
)

@Composable
fun SettingsScreen(
    settings: AlarmSettings,
    onBack: () -> Unit,
    onSetUse24Hour: (Boolean) -> Unit,
    onSetWeekStartsMonday: (Boolean) -> Unit,
    onOpenDefaultRingtonePicker: () -> Unit,
    onSetDefaultSnooze: (Int) -> Unit,
    onSetDefaultFadeIn: (Int) -> Unit,
    onSetDefaultVibration: (VibrationPattern) -> Unit,
    onSetVolumeButtonAction: (VolumeButtonAction) -> Unit,
    onSetShowUpcomingNotif: (Boolean) -> Unit,
    onSetSwipeThresholdPercent: (Int) -> Unit,
    onSetPrimaryTextColorHex: (String) -> Unit,
    onSaveCustomTextColorHex: (String) -> Unit,
    onSetLightModeDurationMinutes: (Int) -> Unit,
    onSetThemeTransitionDurationMs: (Int) -> Unit,
    onSetFlipToDismissEnabled: (Boolean) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Display section
                SettingsSectionHeader(stringResource(R.string.settings_section_display))
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_24h_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_24h_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        AlarmSwitch(
                            checked = settings.use24HourFormat,
                            onCheckedChange = onSetUse24Hour,
                            contentDescriptionText = stringResource(R.string.settings_24h_title),
                            modifier = Modifier.testTag("settings_24h_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Text(
                        text = stringResource(R.string.settings_week_start),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SelectionChip(
                            label = stringResource(R.string.settings_week_sun),
                            selected = !settings.weekStartsOnMonday,
                            onClick = { onSetWeekStartsMonday(false) }
                        )
                        SelectionChip(
                            label = stringResource(R.string.settings_week_mon),
                            selected = settings.weekStartsOnMonday,
                            onClick = { onSetWeekStartsMonday(true) }
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    val focusManager = LocalFocusManager.current
                    val hexInputFocusRequester = remember { FocusRequester() }
                    var hexInput by remember(settings.primaryTextColorHex) {
                        mutableStateOf(settings.primaryTextColorHex)
                    }
                    val normalizedInput = normalizeHexColor(hexInput)
                    val isValidHex = normalizedInput != null
                    val currentColor = parseHexColorOrDefault(settings.primaryTextColorHex)
                    val savedCustomHex = settings.customTextColorHex
                    val applyHexInput: () -> Unit = {
                        if (normalizedInput != null) {
                            focusManager.clearFocus()
                            hexInput = normalizedInput
                            val isPreset = TEXT_COLOR_PRESETS.any { it.equals(normalizedInput, ignoreCase = true) }
                            if (isPreset) {
                                onSetPrimaryTextColorHex(normalizedInput)
                            } else {
                                onSaveCustomTextColorHex(normalizedInput)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_text_color_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_text_color_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(currentColor)
                                    .border(1.dp, ObsidianOutline, CircleShape)
                            )
                            Text(
                                text = settings.primaryTextColorHex,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoLight
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TEXT_COLOR_PRESETS.forEach { hex ->
                            val swatchColor = parseHexColorOrDefault(hex)
                            val selected = settings.primaryTextColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        focusManager.clearFocus()
                                        hexInput = hex
                                        onSetPrimaryTextColorHex(hex)
                                    }
                                    .testTag("settings_color_preset_${hex.removePrefix("#")}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) IndigoLight else ObsidianOutline,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = hex,
                                            tint = AmoledBlack,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        // 5th slot: saved custom color (or + placeholder to enter one)
                        val hasCustom = savedCustomHex.isNotBlank()
                        val customSelected = hasCustom &&
                            settings.primaryTextColorHex.equals(savedCustomHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (hasCustom) {
                                        focusManager.clearFocus()
                                        hexInput = savedCustomHex
                                        onSetPrimaryTextColorHex(savedCustomHex)
                                    } else {
                                        hexInputFocusRequester.requestFocus()
                                    }
                                }
                                .testTag("settings_color_custom_slot"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasCustom) parseHexColorOrDefault(savedCustomHex)
                                        else Color.Transparent
                                    )
                                    .border(
                                        width = if (customSelected) 2.5.dp else 1.dp,
                                        color = when {
                                            customSelected -> IndigoLight
                                            hasCustom -> ObsidianOutline
                                            else -> TextMuted
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!hasCustom) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.settings_text_color_hex_hint),
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (customSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = savedCustomHex,
                                        tint = AmoledBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { raw ->
                                if (raw.length <= 7) {
                                    hexInput = raw.uppercase()
                                }
                            },
                            singleLine = true,
                            isError = hexInput.isNotBlank() && !isValidHex,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.settings_text_color_hex_hint),
                                    color = TextMuted
                                )
                            },
                            leadingIcon = {
                                val preview = normalizedInput?.let { parseHexColorOrDefault(it) } ?: Color.Transparent
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(preview)
                                        .border(1.dp, ObsidianOutline, CircleShape)
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { applyHexInput() }),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndigoLight,
                                unfocusedBorderColor = ObsidianOutline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = IndigoLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(hexInputFocusRequester)
                                .testTag("settings_text_color_input")
                        )
                        Button(
                            onClick = applyHexInput,
                            enabled = isValidHex && !normalizedInput.equals(settings.primaryTextColorHex, ignoreCase = true),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IndigoPrimary,
                                contentColor = OnIndigoPrimary,
                                disabledContainerColor = ObsidianOutline,
                                disabledContentColor = TextMuted
                            ),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("settings_text_color_apply_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.settings_text_color_apply),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    var lightDurationSlider by remember(settings.lightModeDurationMinutes) {
                        mutableFloatStateOf(settings.lightModeDurationMinutes.toFloat())
                    }
                    val currentLightDuration = lightDurationSlider.roundToInt().coerceIn(1, 60)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_light_mode_duration_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_light_mode_duration_desc,
                                    currentLightDuration
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_light_mode_duration_value,
                                currentLightDuration
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = IndigoLight
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val durationPresets = listOf(1, 5, 10, 15, 30, 60)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        durationPresets.forEach { min ->
                            SelectionChip(
                                label = stringResource(R.string.settings_light_mode_duration_value, min),
                                selected = currentLightDuration == min,
                                onClick = {
                                    lightDurationSlider = min.toFloat()
                                    onSetLightModeDurationMinutes(min)
                                },
                                modifier = Modifier.testTag("settings_light_duration_chip_$min")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = lightDurationSlider,
                        onValueChange = { lightDurationSlider = it.roundToInt().coerceIn(1, 60).toFloat() },
                        onValueChangeFinished = {
                            onSetLightModeDurationMinutes(lightDurationSlider.roundToInt().coerceIn(1, 60))
                        },
                        valueRange = 1f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = IndigoPrimary,
                            inactiveTrackColor = ObsidianTrackOff
                        ),
                        modifier = Modifier.testTag("settings_light_duration_slider")
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    var transitionSlider by remember(settings.themeTransitionDurationMs) {
                        mutableFloatStateOf(settings.themeTransitionDurationMs.toFloat())
                    }
                    val currentTransitionMs = ((transitionSlider / 100f).roundToInt() * 100).coerceIn(0, 3000)
                    val transitionDisplayText = if (currentTransitionMs == 0) {
                        stringResource(R.string.settings_theme_transition_instant)
                    } else {
                        stringResource(
                            R.string.settings_theme_transition_value,
                            String.format(Locale.US, "%.1f", currentTransitionMs / 1000f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_theme_transition_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_theme_transition_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = transitionDisplayText,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = IndigoLight
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val transitionPresets = listOf(0, 500, 1000, 1500, 2000, 3000)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        transitionPresets.forEach { ms ->
                            val chipLabel = if (ms == 0) {
                                stringResource(R.string.settings_theme_transition_instant)
                            } else {
                                stringResource(
                                    R.string.settings_theme_transition_value,
                                    String.format(Locale.US, "%.1f", ms / 1000f)
                                )
                            }
                            SelectionChip(
                                label = chipLabel,
                                selected = currentTransitionMs == ms,
                                onClick = {
                                    transitionSlider = ms.toFloat()
                                    onSetThemeTransitionDurationMs(ms)
                                },
                                modifier = Modifier.testTag("settings_transition_chip_$ms")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = transitionSlider,
                        onValueChange = {
                            transitionSlider = (((it / 100f).roundToInt() * 100).coerceIn(0, 3000)).toFloat()
                        },
                        onValueChangeFinished = {
                            val snapped = ((transitionSlider / 100f).roundToInt() * 100).coerceIn(0, 3000)
                            onSetThemeTransitionDurationMs(snapped)
                        },
                        valueRange = 0f..3000f,
                        steps = 29,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = IndigoPrimary,
                            inactiveTrackColor = ObsidianTrackOff,
                            activeTickColor = IndigoLight.copy(alpha = 0.4f),
                            inactiveTickColor = TextMuted.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.testTag("settings_transition_slider")
                    )
                }

                // Default alarm behaviors
                SettingsSectionHeader(stringResource(R.string.settings_section_defaults))
                EditorSectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenDefaultRingtonePicker)
                            .padding(vertical = 6.dp)
                            .testTag("settings_default_ringtone_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = IndigoLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_default_ringtone),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = settings.defaultRingtoneTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = stringResource(R.string.settings_default_ringtone),
                            tint = TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Text(
                        text = stringResource(R.string.settings_default_snooze),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val snoozeChoices = listOf(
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
                        snoozeChoices.forEach { (min, label) ->
                            SelectionChip(
                                label = label,
                                selected = settings.defaultSnoozeMinutes == min,
                                onClick = { onSetDefaultSnooze(min) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Text(
                        text = stringResource(R.string.settings_default_fade_in),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val fadeChoices = listOf(
                        0 to stringResource(R.string.fade_off),
                        15 to stringResource(R.string.fade_15s),
                        30 to stringResource(R.string.fade_30s),
                        60 to stringResource(R.string.fade_60s)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fadeChoices.forEach { (sec, label) ->
                            SelectionChip(
                                label = label,
                                selected = settings.defaultFadeInSeconds == sec,
                                onClick = { onSetDefaultFadeIn(sec) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Text(
                        text = stringResource(R.string.settings_default_vibration),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VibrationPattern.entries.forEach { pattern ->
                            SelectionChip(
                                label = pattern.displayName,
                                selected = settings.defaultVibrationPattern == pattern,
                                onClick = { onSetDefaultVibration(pattern) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Text(
                        text = stringResource(R.string.settings_volume_buttons),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VolumeButtonAction.entries.forEach { action ->
                            SelectionChip(
                                label = action.displayName,
                                selected = settings.volumeButtonAction == action,
                                onClick = { onSetVolumeButtonAction(action) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.settings_flip_to_dismiss_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_flip_to_dismiss_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                        AlarmSwitch(
                            checked = settings.flipToDismissEnabled,
                            onCheckedChange = onSetFlipToDismissEnabled,
                            contentDescriptionText = stringResource(R.string.settings_flip_to_dismiss_title),
                            modifier = Modifier.testTag("settings_flip_to_dismiss_switch")
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = ObsidianOutline
                    )

                    var swipeSliderValue by remember(settings.swipeThresholdPercent) {
                        mutableFloatStateOf(settings.swipeThresholdPercent.toFloat())
                    }
                    val displayPercent = swipeSliderValue.roundToInt()
                    val remainingPercent = 100 - displayPercent

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.settings_swipe_threshold_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${displayPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = IndigoLight
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            R.string.settings_swipe_threshold_desc,
                            displayPercent,
                            remainingPercent
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Slider(
                        value = swipeSliderValue,
                        onValueChange = { swipeSliderValue = it },
                        onValueChangeFinished = {
                            onSetSwipeThresholdPercent(swipeSliderValue.roundToInt())
                        },
                        valueRange = 30f..95f,
                        steps = 12,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = IndigoPrimary,
                            inactiveTrackColor = ObsidianTrackOff,
                            activeTickColor = IndigoLight.copy(alpha = 0.55f),
                            inactiveTickColor = TextMuted.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.testTag("settings_swipe_threshold_slider")
                    )
                }

                // Notifications & Reliability section
                SettingsSectionHeader(stringResource(R.string.settings_section_reliability))
                EditorSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_upcoming_notif),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.settings_upcoming_notif_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        }
                        AlarmSwitch(
                            checked = settings.showUpcomingNotification,
                            onCheckedChange = onSetShowUpcomingNotif,
                            contentDescriptionText = stringResource(R.string.settings_upcoming_notif)
                        )
                    }
                }

                // Live Preview Ring Screen Button
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = IndigoContainerMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, IndigoPrimary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            AlarmRingService.startPreview(
                                context = context,
                                label = "測試預覽鬧鐘",
                                fadeInSeconds = settings.defaultFadeInSeconds,
                                vibrationEnabled = settings.defaultVibrationPattern != VibrationPattern.NONE,
                                vibrationPattern = settings.defaultVibrationPattern.name,
                                snoozeMinutes = settings.defaultSnoozeMinutes
                            )
                        }
                        .testTag("settings_preview_ring_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(IndigoPrimary.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayCircleOutline,
                                contentDescription = null,
                                tint = IndigoLight,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_preview_ring_screen),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_preview_ring_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = IndigoLight.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                val sourceDetails = buildList {
                    if (BuildConfig.BUILD_COMMIT_SHA.isNotBlank()) {
                        add(stringResource(R.string.settings_version_commit_prefix, BuildConfig.BUILD_COMMIT_SHA))
                    }
                    if (BuildConfig.BUILD_BRANCH.isNotBlank()) {
                        add(BuildConfig.BUILD_BRANCH)
                    }
                }.joinToString(" · ").ifEmpty {
                    stringResource(R.string.settings_version_local_build)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp, bottom = 18.dp)
                        .testTag("settings_version_label")
                ) {
                    Text(
                        text = stringResource(
                            R.string.settings_version_header,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                            BuildConfig.APP_VERSION_LABEL,
                            BuildConfig.BUILD_TYPE
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary
                    )
                    Text(
                        text = sourceDetails,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextMuted
                    )
                    if (BuildConfig.BUILD_TIME_TAIPEI.isNotBlank()) {
                        Text(
                            text = stringResource(
                                R.string.settings_version_build_time,
                                BuildConfig.BUILD_TIME_TAIPEI
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextMuted
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.settings_version_package,
                            BuildConfig.APPLICATION_ID
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = IndigoLight,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}
