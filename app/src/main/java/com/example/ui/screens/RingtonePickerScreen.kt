package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.alarm.RingtoneHelper
import com.example.alarm.SystemRingtoneItem
import com.example.data.CustomRingtoneEntity
import com.example.data.RingtoneSource
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoContainerMuted
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RingtonePickerScreen(
    selectedUri: String,
    customRingtones: List<CustomRingtoneEntity>,
    systemRingtones: List<SystemRingtoneItem>,
    previewingUri: String?,
    onBack: () -> Unit,
    onSelectRingtone: (uri: String, title: String, source: RingtoneSource) -> Unit,
    onImportAudioUri: (android.net.Uri) -> Unit,
    onDeleteCustomRingtone: (CustomRingtoneEntity) -> Unit,
    onTogglePreview: (uri: String) -> Unit,
    onStopPreview: () -> Unit
) {
    BackHandler {
        onStopPreview()
        onBack()
    }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onStopPreview()
                        onBack()
                    },
                    modifier = Modifier.testTag("ringtone_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.ringtone_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Zero-permission SAF Audio Import button
                item(key = "import_button") {
                    Button(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoPrimary,
                            contentColor = OnIndigoPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("import_audio_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ringtone_import_btn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Custom Audio Section
                item(key = "custom_header") {
                    Row(
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AudioFile,
                            contentDescription = null,
                            tint = IndigoLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ringtone_section_custom),
                            style = MaterialTheme.typography.labelLarge,
                            color = IndigoLight
                        )
                    }
                }

                if (customRingtones.isEmpty()) {
                    item(key = "custom_empty") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ObsidianCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(22.dp))
                        ) {
                            Text(
                                text = stringResource(R.string.ringtone_custom_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
                            )
                        }
                    }
                } else {
                    items(items = customRingtones, key = { "custom_${it.id}" }) { tone ->
                        val isSelected = selectedUri == tone.localFilePath
                        val isPlaying = previewingUri == tone.localFilePath
                        val durationText = RingtoneHelper.formatDurationMs(tone.durationMs)
                        RingtoneRowCard(
                            title = tone.displayName,
                            subtitle = durationText.ifBlank { null },
                            selected = isSelected,
                            playing = isPlaying,
                            onSelect = {
                                onSelectRingtone(
                                    tone.localFilePath,
                                    tone.displayName,
                                    RingtoneSource.CUSTOM
                                )
                            },
                            onTogglePlay = { onTogglePreview(tone.localFilePath) },
                            onDelete = { onDeleteCustomRingtone(tone) }
                        )
                    }
                }

                // System Tones Section
                item(key = "system_header") {
                    Row(
                        modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LibraryMusic,
                            contentDescription = null,
                            tint = IndigoLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ringtone_section_system),
                            style = MaterialTheme.typography.labelLarge,
                            color = IndigoLight
                        )
                    }
                }

                items(items = systemRingtones, key = { "sys_${it.uri}_${it.title}" }) { tone ->
                    val isSelected = selectedUri == tone.uri ||
                        (selectedUri.isBlank() && tone == systemRingtones.firstOrNull())
                    val isPlaying = previewingUri == tone.uri
                    RingtoneRowCard(
                        title = tone.title,
                        subtitle = null,
                        selected = isSelected,
                        playing = isPlaying,
                        onSelect = {
                            onSelectRingtone(tone.uri, tone.title, RingtoneSource.SYSTEM)
                        },
                        onTogglePlay = { onTogglePreview(tone.uri) },
                        onDelete = null
                    )
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun RingtoneRowCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    playing: Boolean,
    onSelect: () -> Unit,
    onTogglePlay: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) IndigoContainerMuted else ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (selected) IndigoPrimary.copy(alpha = 0.65f) else ObsidianOutline,
                shape = RoundedCornerShape(22.dp)
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle
                else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) IndigoPrimary else TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("ringtone_preview_btn")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (playing) IndigoContainer else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (playing) R.string.cd_stop_preview else R.string.cd_play_preview
                        ),
                        tint = if (playing) IndigoLight else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("ringtone_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = ErrorRed.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
