package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmTimeCalculator
import com.example.data.AlarmEntity
import com.example.data.AlarmSettings
import com.example.ui.components.AlarmCardWeekdayBadges
import com.example.ui.components.AlarmSwitch
import com.example.ui.components.AlarmToastSnackbar
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoContainerMuted
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.OnIndigoPrimary
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextDimDisabled
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    alarms: List<AlarmEntity>,
    settings: AlarmSettings,
    nowMillis: Long,
    selectedIds: Set<Int>,
    snackbarHostState: SnackbarHostState,
    isLightMode: Boolean,
    lightModeRemainingSeconds: Int,
    onToggleLightMode: () -> Unit,
    onAddClick: () -> Unit,
    onAddBatchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAlarmClick: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onToggleSelection: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onQuickPreset: (hour: Int, minute: Int, repeatMask: Int, label: String) -> Unit
) {
    val context = LocalContext.current
    val inSelectionMode = selectedIds.isNotEmpty()

    BackHandler(enabled = inSelectionMode) {
        onClearSelection()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var exactAlarmGranted by remember {
        mutableStateOf(AlarmScheduler.canScheduleExactAlarms(context))
    }
    var fullScreenIntentGranted by remember {
        mutableStateOf(AlarmScheduler.canUseFullScreenIntent(context))
    }
    var overlayGranted by remember {
        mutableStateOf(AlarmScheduler.canDrawOverlays(context))
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAlarmGranted = AlarmScheduler.canScheduleExactAlarms(context)
                fullScreenIntentGranted = AlarmScheduler.canUseFullScreenIntent(context)
                overlayGranted = AlarmScheduler.canDrawOverlays(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotifPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val nextAlarmPair = remember(alarms, nowMillis) {
        AlarmTimeCalculator.findNextEnabledAlarm(alarms, nowMillis)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack),
            containerColor = AmoledBlack,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
            AnimatedVisibility(
                visible = !inSelectionMode,
                enter = fadeIn(spring()),
                exit = fadeOut(spring())
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(end = 6.dp, bottom = 10.dp)
                ) {
                    // Permanently expanded secondary icon button for batch interval alarms
                    Surface(
                        onClick = onAddBatchClick,
                        shape = CircleShape,
                        color = ObsidianElevated,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .padding(end = 7.dp)
                            .size(48.dp)
                            .border(
                                width = 1.dp,
                                color = IndigoPrimary.copy(alpha = 0.65f),
                                shape = CircleShape
                            )
                            .testTag("add_batch_alarm_fab")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryAdd,
                                contentDescription = stringResource(R.string.cd_add_batch_alarm),
                                tint = IndigoLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = onAddClick,
                        shape = CircleShape,
                        containerColor = IndigoPrimary,
                        contentColor = OnIndigoPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp,
                            focusedElevation = 0.dp,
                            hoveredElevation = 0.dp
                        ),
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("add_alarm_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_alarm),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val ambientGlowColor = IndigoGlow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .drawBehind {
                    // Subtle ambient indigo glow centered behind countdown hero
                    val radius = size.minDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (nextAlarmPair != null) ambientGlowColor.copy(alpha = 0.16f)
                                else Color.Transparent,
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.16f),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(size.width * 0.5f, size.height * 0.16f)
                    )
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Top Header — gear icon pinned top-right (or multi-select bar)
                AnimatedContent(
                    targetState = inSelectionMode,
                    label = "header_mode"
                ) { selecting ->
                    if (selecting) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onClearSelection,
                                modifier = Modifier.testTag("clear_selection_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_selection),
                                    tint = TextPrimary
                                )
                            }
                            Text(
                                text = stringResource(R.string.ring_selected_count, selectedIds.size),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onSelectAll,
                                modifier = Modifier.testTag("select_all_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = stringResource(R.string.cd_select_all),
                                    tint = IndigoLight
                                )
                            }
                            IconButton(
                                onClick = onDeleteSelected,
                                modifier = Modifier.testTag("delete_selected_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = ErrorRed
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, end = 10.dp, top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnimatedVisibility(
                                    visible = isLightMode,
                                    enter = fadeIn(
                                        tween(
                                            durationMillis = (settings.themeTransitionDurationMs * 0.8f).toInt(),
                                            easing = FastOutSlowInEasing
                                        )
                                    ),
                                    exit = fadeOut(
                                        tween(
                                            durationMillis = (settings.themeTransitionDurationMs * 0.7f).toInt(),
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = IndigoContainerMuted,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .border(
                                                width = 1.dp,
                                                color = IndigoPrimary.copy(alpha = 0.25f),
                                                shape = CircleShape
                                            )
                                            .testTag("light_mode_countdown")
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%02d:%02d",
                                                lightModeRemainingSeconds.coerceAtLeast(0) / 60,
                                                lightModeRemainingSeconds.coerceAtLeast(0) % 60
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = IndigoLight,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onToggleLightMode,
                                    modifier = Modifier.testTag("light_mode_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isLightMode) Icons.Outlined.DarkMode
                                        else Icons.Outlined.LightMode,
                                        contentDescription = if (isLightMode) {
                                            stringResource(R.string.cd_switch_to_dark_mode)
                                        } else {
                                            stringResource(
                                                R.string.cd_switch_to_light_mode,
                                                settings.lightModeDurationMinutes
                                            )
                                        },
                                        tint = if (isLightMode) IndigoLight else TextPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onSettingsClick,
                                    modifier = Modifier.testTag("settings_gear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = stringResource(R.string.cd_settings),
                                        tint = TextPrimary,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable Content: Countdown Hero + Optional Permission Banner + Alarm Cards
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 168.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Centered Hero Countdown inspired by One UI reference
                    item(key = "hero_countdown") {
                        CountdownHero(
                            alarmsEmpty = alarms.isEmpty(),
                            nextAlarmPair = nextAlarmPair,
                            nowMillis = nowMillis,
                            use24Hour = settings.use24HourFormat
                        )
                    }

                    // Exact alarm permission prompt card (above notification permission prompt)
                    if (!exactAlarmGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        item(key = "exact_alarm_banner") {
                            PermissionPromptBanner(
                                icon = Icons.Outlined.WarningAmber,
                                message = stringResource(R.string.settings_exact_alarm_needed),
                                actionLabel = stringResource(R.string.settings_open_system_settings),
                                buttonTestTag = "grant_exact_alarm_btn",
                                onActionClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            )
                        }
                    }

                    // Android 14+ full-screen intent permission prompt so alarms can pop up automatically
                    if (!fullScreenIntentGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        item(key = "full_screen_banner") {
                            PermissionPromptBanner(
                                icon = Icons.Outlined.WarningAmber,
                                message = stringResource(R.string.perm_fullscreen_banner),
                                actionLabel = stringResource(R.string.settings_open_system_settings),
                                buttonTestTag = "grant_fullscreen_intent_btn",
                                onActionClick = {
                                    val launched = runCatching {
                                        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                        context.startActivity(intent)
                                    }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = "package:${context.packageName}".toUri()
                                            }
                                            context.startActivity(fallback)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Overlay permission prompt so alarms can jump to the foreground even while unlocked
                    if (!overlayGranted) {
                        item(key = "overlay_banner") {
                            PermissionPromptBanner(
                                icon = Icons.Outlined.WarningAmber,
                                message = stringResource(R.string.perm_overlay_banner),
                                actionLabel = stringResource(R.string.settings_open_system_settings),
                                buttonTestTag = "grant_overlay_btn",
                                onActionClick = {
                                    val launched = runCatching {
                                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                            data = "package:${context.packageName}".toUri()
                                        }
                                        context.startActivity(intent)
                                    }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = "package:${context.packageName}".toUri()
                                            }
                                            context.startActivity(fallback)
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Graceful Android 13+ notification permission prompt card
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        item(key = "notif_banner") {
                            PermissionPromptBanner(
                                icon = Icons.Outlined.NotificationsActive,
                                message = stringResource(R.string.perm_notif_banner),
                                actionLabel = stringResource(R.string.perm_grant_action),
                                buttonTestTag = "grant_notif_permission_btn",
                                onActionClick = {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            )
                        }
                    }

                    if (alarms.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyAlarmsCard(onQuickPreset = onQuickPreset)
                        }
                    } else {
                        items(items = alarms, key = { it.id }) { alarm ->
                            val isSelected = alarm.id in selectedIds
                            SwipeToToggleAlarmRow(
                                enabled = alarm.enabled,
                                inSelectionMode = inSelectionMode,
                                thresholdFraction = settings.swipeThresholdPercent / 100f,
                                onToggle = { targetEnabled -> onToggleAlarm(alarm, targetEnabled) }
                            ) {
                                AlarmCardItem(
                                    alarm = alarm,
                                    settings = settings,
                                    inSelectionMode = inSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (inSelectionMode) onToggleSelection(alarm.id)
                                        else onAlarmClick(alarm)
                                    },
                                    onLongClick = { onToggleSelection(alarm.id) },
                                    onToggle = { enabled -> onToggleAlarm(alarm, enabled) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
        ) { snackbarData ->
            AlarmToastSnackbar(snackbarData = snackbarData)
        }
    }
}

@Composable
private fun SwipeToToggleAlarmRow(
    enabled: Boolean,
    inSelectionMode: Boolean,
    thresholdFraction: Float,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentThreshold by rememberUpdatedState(thresholdFraction.coerceIn(0.3f, 0.95f))
    val currentOnToggle by rememberUpdatedState(onToggle)

    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    val offsetX = remember { Animatable(0f) }

    val isPastThreshold by remember {
        derivedStateOf {
            cardWidthPx > 0f && abs(offsetX.value) >= cardWidthPx * currentThreshold
        }
    }
    val isTurningOn by remember { derivedStateOf { offsetX.value > 1f } }
    val isTurningOff by remember { derivedStateOf { offsetX.value < -1f } }

    LaunchedEffect(isPastThreshold) {
        if (isPastThreshold) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(inSelectionMode) {
        if (inSelectionMode && offsetX.value != 0f) {
            offsetX.snapTo(0f)
        }
    }

    val bgColor by animateColorAsState(
        targetValue = when {
            isTurningOn && isPastThreshold -> IndigoPrimary.copy(alpha = 0.82f)
            isTurningOn -> IndigoContainer
            isTurningOff && isPastThreshold -> ObsidianOutline.copy(alpha = 0.9f)
            isTurningOff -> ObsidianElevated
            else -> Color.Transparent
        },
        label = "swipe_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isTurningOn && isPastThreshold -> IndigoLight
            isTurningOn -> IndigoPrimary.copy(alpha = 0.6f)
            isTurningOff && isPastThreshold -> TextSecondary
            isTurningOff -> ObsidianOutline
            else -> Color.Transparent
        },
        label = "swipe_border"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { cardWidthPx = it.width.toFloat() }
    ) {
        // Revealed background action card
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(26.dp))
                .background(bgColor)
                .border(
                    width = if (isTurningOn || isTurningOff) 1.dp else 0.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(horizontal = 24.dp),
            contentAlignment = if (isTurningOn) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            if (isTurningOn) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AlarmOn,
                        contentDescription = "開啟鬧鐘",
                        tint = if (isPastThreshold) OnIndigoPrimary else IndigoLight,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "開啟鬧鐘",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPastThreshold) OnIndigoPrimary else IndigoLight
                    )
                }
            } else if (isTurningOff) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "關閉鬧鐘",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPastThreshold) TextPrimary else TextSecondary
                    )
                    Icon(
                        imageVector = Icons.Outlined.AlarmOff,
                        contentDescription = "關閉鬧鐘",
                        tint = if (isPastThreshold) TextPrimary else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Foreground sliding card with opaque backing so revealed text never bleeds through
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = offsetX.value }
                .background(AmoledBlack, RoundedCornerShape(26.dp))
                .draggable(
                    enabled = !inSelectionMode,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val maxDrag = cardWidthPx
                        if (maxDrag > 0f) {
                            val minOffset = if (currentEnabled) -maxDrag else 0f
                            val maxOffset = if (currentEnabled) 0f else maxDrag
                            val next = (offsetX.value + delta).coerceIn(minOffset, maxOffset)
                            coroutineScope.launch { offsetX.snapTo(next) }
                        }
                    },
                    onDragStopped = {
                        // Pure distance threshold: velocity is intentionally ignored so short flicks never trigger early
                        val shouldToggle = cardWidthPx > 0f &&
                            abs(offsetX.value) >= cardWidthPx * currentThreshold
                        val targetEnabled = !currentEnabled
                        coroutineScope.launch {
                            if (shouldToggle) {
                                currentOnToggle(targetEnabled)
                            }
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun PermissionPromptBanner(
    icon: ImageVector,
    message: String,
    actionLabel: String,
    buttonTestTag: String,
    onActionClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = IndigoContainerMuted,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, IndigoPrimary.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = IndigoLight,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.testTag(buttonTestTag)
            ) {
                Text(
                    text = actionLabel,
                    color = IndigoLight,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CountdownHero(
    alarmsEmpty: Boolean,
    nextAlarmPair: Pair<AlarmEntity, Long>?,
    nowMillis: Long,
    use24Hour: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 20.dp)
            .heightIn(min = 152.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (nextAlarmPair == null) {
                Text(
                    text = if (alarmsEmpty) stringResource(R.string.countdown_no_alarms)
                    else stringResource(R.string.countdown_all_off),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 35.sp,
                        lineHeight = 45.sp
                    ),
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                val (alarm, triggerMillis) = nextAlarmPair
                val remaining = AlarmTimeCalculator.formatCountdownParts(triggerMillis, nowMillis)
                val subtitle = AlarmTimeCalculator.formatDateTimeSubtitle(triggerMillis, use24Hour)
                val isSoon = remaining == "即將響鈴"
                val headlineFontSize = if (remaining.contains("天")) 28.sp else 36.sp
                val headlineLineHeight = if (remaining.contains("天")) 36.sp else 45.sp

                Text(
                    text = if (isSoon) remaining else "將於 $remaining",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = headlineFontSize,
                        lineHeight = headlineLineHeight,
                        letterSpacing = (-0.5).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isSoon) {
                    Text(
                        text = stringResource(R.string.countdown_suffix),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = headlineFontSize,
                            lineHeight = headlineLineHeight,
                            letterSpacing = (-0.5).sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                val labelSuffix = alarm.label.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                Text(
                    text = "$subtitle$labelSuffix",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 19.sp,
                        lineHeight = 28.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = IndigoLight.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmCardItem(
    alarm: AlarmEntity,
    settings: AlarmSettings,
    inSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val active = alarm.enabled
    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> IndigoContainer.copy(alpha = 0.7f)
            active -> ObsidianCard
            else -> ObsidianCard.copy(alpha = 0.72f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> IndigoPrimary
            active -> ObsidianOutline
            else -> ObsidianOutline.copy(alpha = 0.5f)
        },
        label = "card_border"
    )
    val timeColor by animateColorAsState(
        targetValue = if (active) TextPrimary else TextDimDisabled,
        label = "time_color"
    )
    val repeatColor by animateColorAsState(
        targetValue = if (active) IndigoLight else TextDimDisabled,
        label = "repeat_color"
    )

    val (digits, period) = AlarmTimeCalculator.formatTimeDigitsOnly(
        hour = alarm.hour,
        minute = alarm.minute,
        use24Hour = settings.use24HourFormat
    )
    val repeatSummary = AlarmTimeCalculator.formatRepeatSummary(alarm.repeatDaysMask)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("alarm_card_${alarm.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Full Time (never clipped) + Repeat Summary + Switch / Checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (period != null) {
                        Text(
                            text = period,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (active) TextSecondary else TextDimDisabled,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                    Text(
                        text = digits,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = timeColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = repeatSummary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = repeatColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (inSelectionMode) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle
                                else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) IndigoPrimary else TextMuted,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    } else {
                        AlarmSwitch(
                            checked = alarm.enabled,
                            onCheckedChange = onToggle,
                            modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                        )
                    }
                }
            }

            // Bottom Row: Optional Label + Weekday Indicator Badges
            if (alarm.label.isNotBlank() || alarm.repeatDaysMask != 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active) TextSecondary else TextDimDisabled,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (alarm.repeatDaysMask != 0) {
                        Spacer(modifier = Modifier.width(12.dp))
                        AlarmCardWeekdayBadges(
                            repeatDaysMask = alarm.repeatDaysMask,
                            alarmEnabled = active,
                            weekStartsOnMonday = settings.weekStartsOnMonday
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyAlarmsCard(
    onQuickPreset: (hour: Int, minute: Int, repeatMask: Int, label: String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = ObsidianCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(28.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(IndigoContainerMuted)
                    .border(1.dp, IndigoPrimary.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = IndigoLight,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.empty_alarms_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onQuickPreset(7, 0, AlarmTimeCalculator.MASK_EVERY_DAY, "起床") },
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = IndigoLight
                    ),
                    modifier = Modifier.testTag("preset_morning_btn")
                ) {
                    Text(stringResource(R.string.quick_preset_morning))
                }
                OutlinedButton(
                    onClick = { onQuickPreset(8, 0, AlarmTimeCalculator.MASK_WEEKDAYS, "上班") },
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianElevated,
                        contentColor = IndigoLight
                    ),
                    modifier = Modifier.testTag("preset_workday_btn")
                ) {
                    Text(stringResource(R.string.quick_preset_workday))
                }
            }
        }
    }
}
