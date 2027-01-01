package com.example

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.ui.screens.AlarmEditorScreen
import com.example.ui.screens.AlarmListScreen
import com.example.ui.screens.RingtonePickerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AmoledAlarmTheme
import com.example.ui.viewmodel.AlarmViewModel
import com.example.ui.viewmodel.UiEvent

private object AlarmRoutes {
    const val ALARM_LIST = "alarm_list"
    const val ALARM_EDITOR = "alarm_editor"
    const val RINGTONE_PICKER = "ringtone_picker"
    const val DEFAULT_RINGTONE_PICKER = "default_ringtone_picker"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private val alarmViewModel: AlarmViewModel by viewModels {
        val app = application as AlarmApplication
        AlarmViewModel.Factory(
            application = app,
            repository = app.container.alarmRepository,
            previewPlayer = app.container.previewPlayer
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            val vm = alarmViewModel
            val settings by vm.settings.collectAsStateWithLifecycle()
            // Collect continuously (not paused in ON_STOP) so background expiry snaps Compose immediately
            val isLightMode by vm.isLightMode.collectAsState()
            val themeSnapGeneration by vm.themeSnapGeneration.collectAsState()
            val view = LocalView.current
            val lastBarSnapGen = remember { mutableIntStateOf(themeSnapGeneration) }
            LaunchedEffect(isLightMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setRecentsScreenshotEnabled(!isLightMode)
                }
            }
            LaunchedEffect(isLightMode, themeSnapGeneration) {
                val shouldSnapBars = lastBarSnapGen.intValue != themeSnapGeneration
                lastBarSnapGen.intValue = themeSnapGeneration
                if (!shouldSnapBars) {
                    val midpointDelayMs = (settings.themeTransitionDurationMs / 2L).coerceAtLeast(0L)
                    if (midpointDelayMs > 0L) {
                        kotlinx.coroutines.delay(midpointDelayMs)
                    }
                }
                val controller = WindowInsetsControllerCompat(window, view)
                controller.isAppearanceLightStatusBars = isLightMode
                controller.isAppearanceLightNavigationBars = isLightMode
            }
            AmoledAlarmTheme(
                foregroundColorHex = settings.primaryTextColorHex,
                isLightMode = isLightMode,
                transitionDurationMs = settings.themeTransitionDurationMs,
                snapKey = themeSnapGeneration
            ) {
                AlarmAppNavHost(viewModel = vm)
            }
        }
    }

    override fun onStart() {
        alarmViewModel.onAppForegroundChanged(true)
        if (!alarmViewModel.isLightMode.value) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(true)
            }
            val controller = WindowInsetsControllerCompat(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        super.onStart()
    }

    override fun onStop() {
        alarmViewModel.onAppForegroundChanged(false)
        super.onStop()
    }
}

@Composable
private fun AlarmAppNavHost(viewModel: AlarmViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val customRingtones by viewModel.customRingtones.collectAsStateWithLifecycle()
    val systemRingtones by viewModel.systemRingtones.collectAsStateWithLifecycle()
    val previewingUri by viewModel.previewingUri.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val isLightMode by viewModel.isLightMode.collectAsState()
    val lightModeRemainingSeconds by viewModel.lightModeRemainingSeconds.collectAsState()

    val focusManager = LocalFocusManager.current
    val snackbarScope = rememberCoroutineScope()

    val closeEditorToList: () -> Unit = {
        focusManager.clearFocus()
        viewModel.stopPreview()
        val popped = navController.popBackStack(AlarmRoutes.ALARM_LIST, inclusive = false)
        if (!popped) {
            navController.navigate(AlarmRoutes.ALARM_LIST) {
                popUpTo(AlarmRoutes.ALARM_LIST) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(viewModel) {
        var activeSnackbarJob: Job? = null
        viewModel.events.collect { event ->
            activeSnackbarJob?.cancel()
            activeSnackbarJob = snackbarScope.launch {
                when (event) {
                    is UiEvent.ShowMessage -> {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = event.message,
                            duration = SnackbarDuration.Short
                        )
                    }
                    is UiEvent.ShowUndoDelete -> {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = event.message,
                            actionLabel = "復原",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoDelete(event.alarm)
                        }
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AlarmRoutes.ALARM_LIST,
        enterTransition = {
            fadeIn(tween(220)) + slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(260)
            )
        },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = {
            fadeOut(tween(180)) + slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(240)
            )
        }
    ) {
        composable(AlarmRoutes.ALARM_LIST) {
            AlarmListScreen(
                alarms = alarms,
                settings = settings,
                nowMillis = nowMillis,
                selectedIds = selectedIds,
                snackbarHostState = snackbarHostState,
                isLightMode = isLightMode,
                lightModeRemainingSeconds = lightModeRemainingSeconds,
                onToggleLightMode = { viewModel.toggleLightMode() },
                onAddClick = {
                    viewModel.startNewAlarmDraft()
                    navController.navigate(AlarmRoutes.ALARM_EDITOR) {
                        launchSingleTop = true
                    }
                },
                onAddBatchClick = {
                    viewModel.startNewBatchAlarmDraft()
                    navController.navigate(AlarmRoutes.ALARM_EDITOR) {
                        launchSingleTop = true
                    }
                },
                onSettingsClick = {
                    navController.navigate(AlarmRoutes.SETTINGS) {
                        launchSingleTop = true
                    }
                },
                onAlarmClick = { alarm ->
                    viewModel.startEditAlarmDraft(alarm)
                    navController.navigate(AlarmRoutes.ALARM_EDITOR) {
                        launchSingleTop = true
                    }
                },
                onToggleAlarm = { alarm, enabled ->
                    viewModel.toggleAlarm(alarm, enabled)
                },
                onDeleteAlarm = { alarm ->
                    viewModel.deleteAlarmWithUndo(alarm)
                },
                onToggleSelection = { viewModel.toggleSelection(it) },
                onSelectAll = { viewModel.selectAllAlarms() },
                onClearSelection = { viewModel.clearSelection() },
                onDeleteSelected = { viewModel.deleteSelectedAlarms() },
                onQuickPreset = { hour, minute, mask, label ->
                    viewModel.addQuickPreset(hour, minute, mask, label)
                }
            )
        }

        composable(AlarmRoutes.ALARM_EDITOR) {
            AlarmEditorScreen(
                draft = draft,
                settings = settings,
                isPreviewing = previewingUri == draft.ringtoneUri && previewingUri != null,
                onBack = closeEditorToList,
                onSave = {
                    focusManager.clearFocus()
                    viewModel.saveDraft(onSaved = closeEditorToList)
                },
                onDelete = {
                    focusManager.clearFocus()
                    viewModel.deleteDraftAlarm(onDeleted = closeEditorToList)
                },
                onOpenRingtonePicker = {
                    focusManager.clearFocus()
                    viewModel.stopPreview()
                    viewModel.refreshSystemRingtones()
                    navController.navigate(AlarmRoutes.RINGTONE_PICKER) {
                        launchSingleTop = true
                    }
                },
                onTogglePreview = {
                    viewModel.togglePreview(draft.ringtoneUri, draft.volume)
                },
                onTimeChange = { h, m -> viewModel.updateDraftTime(h, m) },
                onToggleDay = { viewModel.toggleDraftDay(it) },
                onSetRepeatMask = { viewModel.setDraftRepeatMask(it) },
                onLabelChange = { viewModel.updateDraftLabel(it) },
                onVolumeChange = { viewModel.updateDraftVolume(it) },
                onFadeInEnabledChange = { viewModel.updateDraftFadeInEnabled(it) },
                onFadeInChange = { viewModel.updateDraftFadeIn(it) },
                onVibrationEnabledChange = { viewModel.updateDraftVibrationEnabled(it) },
                onVibrationPatternChange = { viewModel.updateDraftVibrationPattern(it) },
                onSnoozeEnabledChange = { viewModel.updateDraftSnoozeEnabled(it) },
                onSnoozeDurationChange = { viewModel.updateDraftSnoozeDuration(it) },
                onSnoozeMaxCountChange = { viewModel.updateDraftSnoozeMaxCount(it) },
                onBatchIntervalChange = { viewModel.updateDraftBatchInterval(it) },
                onBatchCountChange = { viewModel.updateDraftBatchCount(it) }
            )
        }

        composable(AlarmRoutes.RINGTONE_PICKER) {
            RingtonePickerScreen(
                selectedUri = draft.ringtoneUri,
                customRingtones = customRingtones,
                systemRingtones = systemRingtones,
                previewingUri = previewingUri,
                onBack = { navController.popBackStack() },
                onSelectRingtone = { uri, title, source ->
                    viewModel.updateDraftRingtone(uri, title, source)
                },
                onImportAudioUri = { viewModel.importCustomRingtone(it) },
                onDeleteCustomRingtone = { viewModel.deleteCustomRingtone(it) },
                onTogglePreview = { viewModel.togglePreview(it, draft.volume) },
                onStopPreview = { viewModel.stopPreview() }
            )
        }

        composable(AlarmRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onSetUse24Hour = { viewModel.setUse24HourFormat(it) },
                onSetWeekStartsMonday = { viewModel.setWeekStartsOnMonday(it) },
                onOpenDefaultRingtonePicker = {
                    viewModel.stopPreview()
                    viewModel.refreshSystemRingtones()
                    navController.navigate(AlarmRoutes.DEFAULT_RINGTONE_PICKER) {
                        launchSingleTop = true
                    }
                },
                onSetDefaultSnooze = { viewModel.setDefaultSnoozeMinutes(it) },
                onSetDefaultFadeIn = { viewModel.setDefaultFadeInSeconds(it) },
                onSetDefaultVibration = { viewModel.setDefaultVibrationPattern(it) },
                onSetVolumeButtonAction = { viewModel.setVolumeButtonAction(it) },
                onSetShowUpcomingNotif = { viewModel.setShowUpcomingNotification(it) },
                onSetSwipeThresholdPercent = { viewModel.setSwipeThresholdPercent(it) },
                onSetPrimaryTextColorHex = { viewModel.setPrimaryTextColorHex(it) },
                onSaveCustomTextColorHex = { viewModel.saveAndApplyCustomTextColorHex(it) },
                onSetLightModeDurationMinutes = { viewModel.setLightModeDurationMinutes(it) },
                onSetThemeTransitionDurationMs = { viewModel.setThemeTransitionDurationMs(it) },
                onSetFlipToDismissEnabled = { viewModel.setFlipToDismissEnabled(it) }
            )
        }

        composable(AlarmRoutes.DEFAULT_RINGTONE_PICKER) {
            val selectedDefaultUri = settings.defaultRingtoneUri
                .ifBlank { systemRingtones.firstOrNull()?.uri.orEmpty() }
            RingtonePickerScreen(
                selectedUri = selectedDefaultUri,
                customRingtones = customRingtones,
                systemRingtones = systemRingtones,
                previewingUri = previewingUri,
                onBack = {
                    viewModel.stopPreview()
                    navController.popBackStack()
                },
                onSelectRingtone = { uri, title, source ->
                    viewModel.setDefaultRingtone(uri, title, source)
                },
                onImportAudioUri = { viewModel.importCustomRingtone(it, applyToDefault = true) },
                onDeleteCustomRingtone = { viewModel.deleteCustomRingtone(it) },
                onTogglePreview = { viewModel.togglePreview(it, 0.85f) },
                onStopPreview = { viewModel.stopPreview() }
            )
        }
    }
}
