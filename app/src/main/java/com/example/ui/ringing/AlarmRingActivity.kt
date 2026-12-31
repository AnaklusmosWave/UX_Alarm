package com.example.ui.ringing

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.alarm.AlarmRingService
import com.example.alarm.AlarmTimeCalculator
import com.example.data.AlarmSettings
import com.example.data.SettingsDataStore
import com.example.data.VolumeButtonAction
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmoledAlarmTheme
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import kotlin.math.roundToInt

class AlarmRingActivity : ComponentActivity() {

    private var volumeButtonAction: VolumeButtonAction = VolumeButtonAction.SNOOZE
    private var use24Hour: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenFlags()

        val initialSettings = runCatching {
            runBlocking { SettingsDataStore(this@AlarmRingActivity).settingsFlow.first() }
        }.getOrDefault(AlarmSettings())
        volumeButtonAction = initialSettings.volumeButtonAction
        use24Hour = initialSettings.use24HourFormat

        setContent {
            AmoledAlarmTheme(foregroundColorHex = initialSettings.primaryTextColorHex) {
                val ringState by AlarmRingService.activeRingState.collectAsStateWithLifecycle()
                LaunchedEffect(ringState) {
                    // Close overlay automatically once dismissed/snoozed from notification or service
                    if (ringState == null) {
                        delay(350L)
                        if (AlarmRingService.activeRingState.value == null) finish()
                    }
                }

                val state = ringState
                if (state != null) {
                    AlarmRingingScreen(
                        label = state.label,
                        ringtoneTitle = state.ringtoneTitle,
                        use24Hour = use24Hour,
                        canSnooze = state.canSnooze,
                        snoozeMinutes = state.snoozeDurationMinutes,
                        isPreview = state.isPreview,
                        flipToDismissEnabled = state.flipToDismissEnabled,
                        onSnooze = {
                            if (!state.isPreview) {
                                Toast.makeText(
                                    this,
                                    getString(R.string.ring_snoozed_toast, state.snoozeDurationMinutes),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            AlarmRingService.sendSnooze(this)
                            finish()
                        },
                        onDismiss = {
                            AlarmRingService.sendDismiss(this)
                            finish()
                        }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(AmoledBlack))
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            when (volumeButtonAction) {
                VolumeButtonAction.SNOOZE -> {
                    if (AlarmRingService.activeRingState.value?.canSnooze == true) {
                        AlarmRingService.sendSnooze(this)
                        finish()
                        return true
                    }
                }
                VolumeButtonAction.DISMISS -> {
                    AlarmRingService.sendDismiss(this)
                    finish()
                    return true
                }
                VolumeButtonAction.VOLUME -> {
                    return super.onKeyDown(keyCode, event)
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun configureLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguard?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun AlarmRingingScreen(
    label: String,
    ringtoneTitle: String,
    use24Hour: Boolean,
    canSnooze: Boolean,
    snoozeMinutes: Int,
    isPreview: Boolean,
    flipToDismissEnabled: Boolean,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }
    val (digits, period) = AlarmTimeCalculator.formatTimeDigitsOnly(
        hour = cal.get(Calendar.HOUR_OF_DAY),
        minute = cal.get(Calendar.MINUTE),
        use24Hour = use24Hour
    )
    val dateSubtitle = remember(nowMillis / 60_000L) {
        AlarmTimeCalculator.formatDateTimeSubtitle(nowMillis, use24Hour).substringBeforeLast(" ")
    }

    val infinite = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val glowPrimary = IndigoPrimary
    val glowSecondary = IndigoGlow

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .drawBehind {
                val center = Offset(size.width * 0.5f, size.height * 0.36f)
                val radius = size.minDimension * 0.65f * pulseScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowPrimary.copy(alpha = pulseAlpha),
                            glowSecondary.copy(alpha = pulseAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top badge
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isPreview) {
                    Text(
                        text = "預覽模式",
                        style = MaterialTheme.typography.labelLarge,
                        color = IndigoLight,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(IndigoContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = IndigoLight
                )
            }

            // Center giant pulsing clock + label
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (period != null) {
                    Text(
                        text = period,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextSecondary
                    )
                }
                Text(
                    text = digits,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 84.sp,
                        lineHeight = 90.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                if (ringtoneTitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = IndigoLight.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ringtoneTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Bottom Controls: Snooze Pill + Slide-to-Dismiss Bar
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (canSnooze) {
                    Button(
                        onClick = onSnooze,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IndigoContainer,
                            contentColor = IndigoLight
                        ),
                        modifier = Modifier
                            .height(58.dp)
                            .border(1.dp, IndigoPrimary.copy(alpha = 0.45f), CircleShape)
                            .testTag("ring_snooze_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ring_snooze_button, snoozeMinutes),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                SlideToDismissBar(
                    text = stringResource(R.string.ring_dismiss_slide),
                    onDismiss = onDismiss
                )

                if (flipToDismissEnabled) {
                    Text(
                        text = stringResource(R.string.ring_flip_to_dismiss_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("ring_flip_dismiss_hint")
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideToDismissBar(
    text: String,
    onDismiss: () -> Unit
) {
    val thumbSize = 60.dp
    val trackHeight = 72.dp
    val horizontalPad = 6.dp
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(trackHeight)
            .clip(CircleShape)
            .background(ObsidianCard)
            .border(1.dp, ObsidianOutline, CircleShape)
            .padding(horizontalPad)
            .testTag("ring_slide_dismiss_track"),
        contentAlignment = Alignment.CenterStart
    ) {
        val maxOffsetPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        var dragOffsetPx by remember { mutableFloatStateOf(0f) }
        val progress = (dragOffsetPx / maxOffsetPx).coerceIn(0f, 1f)

        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = TextSecondary,
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(1f - progress * 0.9f)
        )

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .alpha(0.55f * (1f - progress)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = IndigoLight,
                modifier = Modifier.size(22.dp)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = IndigoLight.copy(alpha = 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(IndigoPrimary)
                .pointerInput(maxOffsetPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetPx >= maxOffsetPx * 0.72f) {
                                onDismiss()
                            } else {
                                dragOffsetPx = 0f
                            }
                        },
                        onDragCancel = { dragOffsetPx = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxOffsetPx)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AlarmOff,
                contentDescription = text,
                tint = OnIndigoPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
