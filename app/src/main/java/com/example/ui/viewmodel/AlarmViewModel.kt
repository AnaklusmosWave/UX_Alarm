package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.AlarmTimeCalculator
import com.example.alarm.RingtoneHelper
import com.example.alarm.RingtonePreviewPlayer
import com.example.alarm.SystemRingtoneItem
import com.example.alarm.VibrationHelper
import com.example.data.AlarmEntity
import com.example.data.AlarmRepository
import com.example.data.AlarmSettings
import com.example.data.CustomRingtoneEntity
import com.example.data.RingtoneSource
import com.example.data.VibrationPattern
import com.example.data.VolumeButtonAction
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

data class AlarmDraft(
    val id: Int = 0,
    val hour: Int = 7,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val repeatDaysMask: Int = 0,
    val label: String = "",
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "預設鬧鐘鈴聲",
    val ringtoneSource: RingtoneSource = RingtoneSource.SYSTEM,
    val volume: Float = 0.85f,
    val fadeInSeconds: Int = 0,
    val vibrationEnabled: Boolean = false,
    val vibrationPattern: VibrationPattern = VibrationPattern.NONE,
    val snoozeEnabled: Boolean = false,
    val snoozeDurationMinutes: Int = 5,
    val snoozeMaxCount: Int = 3,
    val isBatchMode: Boolean = false,
    val batchIntervalMinutes: Int = 10,
    val batchCount: Int = 3
) {
    fun toEntity(): AlarmEntity = AlarmEntity(
        id = id,
        hour = hour,
        minute = minute,
        enabled = enabled,
        repeatDaysMask = repeatDaysMask,
        label = label.trim(),
        ringtoneUri = ringtoneUri,
        ringtoneTitle = ringtoneTitle.ifBlank { "預設鬧鐘鈴聲" },
        ringtoneSource = ringtoneSource.name,
        volume = volume.coerceIn(0.0f, 1.0f),
        fadeInSeconds = fadeInSeconds,
        vibrationEnabled = vibrationEnabled,
        vibrationPattern = vibrationPattern.name,
        snoozeEnabled = snoozeEnabled,
        snoozeDurationMinutes = snoozeDurationMinutes,
        snoozeMaxCount = snoozeMaxCount
    )

    companion object {
        fun fromEntity(entity: AlarmEntity): AlarmDraft = AlarmDraft(
            id = entity.id,
            hour = entity.hour,
            minute = entity.minute,
            enabled = entity.enabled,
            repeatDaysMask = entity.repeatDaysMask,
            label = entity.label,
            ringtoneUri = entity.ringtoneUri,
            ringtoneTitle = entity.ringtoneTitle,
            ringtoneSource = entity.sourceEnum,
            volume = entity.volume,
            fadeInSeconds = entity.fadeInSeconds,
            vibrationEnabled = entity.vibrationEnabled,
            vibrationPattern = entity.patternEnum,
            snoozeEnabled = entity.snoozeEnabled,
            snoozeDurationMinutes = entity.snoozeDurationMinutes,
            snoozeMaxCount = entity.snoozeMaxCount
        )
    }
}

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShowUndoDelete(val message: String, val alarm: AlarmEntity) : UiEvent
}

class AlarmViewModel(
    application: Application,
    private val repository: AlarmRepository,
    private val previewPlayer: RingtonePreviewPlayer
) : AndroidViewModel(application) {

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customRingtones: StateFlow<List<CustomRingtoneEntity>> = repository.customRingtonesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AlarmSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AlarmSettings())

    private val _systemRingtones = MutableStateFlow<List<SystemRingtoneItem>>(emptyList())
    val systemRingtones: StateFlow<List<SystemRingtoneItem>> = _systemRingtones.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _draft = MutableStateFlow(AlarmDraft())
    val draft: StateFlow<AlarmDraft> = _draft.asStateFlow()

    private val _previewingUri = MutableStateFlow<String?>(null)
    val previewingUri: StateFlow<String?> = _previewingUri.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Int>>(emptySet())
    val selectedIds: StateFlow<Set<Int>> = _selectedIds.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    // Temporary light mode (auto-reverts to dark mode after configured duration)
    private var lightModeCountdownJob: Job? = null
    private var lightModeEndsAtElapsedMs: Long? = null
    private var isAppInForeground: Boolean = true
    private val _lightModeRemainingSeconds = MutableStateFlow(0)
    val lightModeRemainingSeconds: StateFlow<Int> = _lightModeRemainingSeconds.asStateFlow()
    private val _themeSnapGeneration = MutableStateFlow(0)
    val themeSnapGeneration: StateFlow<Int> = _themeSnapGeneration.asStateFlow()
    private val _isLightMode = MutableStateFlow(false)
    val isLightMode: StateFlow<Boolean> = _isLightMode.asStateFlow()

    init {
        refreshSystemRingtones()
        // Keep countdown hero synced every 15 seconds
        viewModelScope.launch {
            while (isActive) {
                delay(15_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshNow() {
        _nowMillis.value = System.currentTimeMillis()
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            val endsAt = lightModeEndsAtElapsedMs ?: return
            val remainingMs = endsAt - SystemClock.elapsedRealtime()
            if (remainingMs <= 0L) {
                expireLightMode(snapImmediately = true)
            } else {
                _lightModeRemainingSeconds.value = ((remainingMs + 999L) / 1000L).toInt()
            }
        }
    }

    private fun expireLightMode(snapImmediately: Boolean) {
        lightModeCountdownJob?.cancel()
        lightModeCountdownJob = null
        lightModeEndsAtElapsedMs = null
        if (snapImmediately) {
            _themeSnapGeneration.value += 1
        }
        _lightModeRemainingSeconds.value = 0
        _isLightMode.value = false
    }

    fun toggleLightMode() {
        if (lightModeEndsAtElapsedMs != null) {
            expireLightMode(snapImmediately = false)
        } else {
            val durationSeconds = settings.value.lightModeDurationMinutes.coerceIn(1, 60) * 60
            val endsAt = SystemClock.elapsedRealtime() + durationSeconds * 1000L
            lightModeEndsAtElapsedMs = endsAt
            _lightModeRemainingSeconds.value = durationSeconds
            _isLightMode.value = true
            lightModeCountdownJob?.cancel()
            lightModeCountdownJob = viewModelScope.launch {
                while (isActive) {
                    val remainingMs = endsAt - SystemClock.elapsedRealtime()
                    if (remainingMs <= 0L) {
                        expireLightMode(snapImmediately = !isAppInForeground)
                        break
                    }
                    _lightModeRemainingSeconds.value = ((remainingMs + 999L) / 1000L).toInt()
                    delay(250L)
                }
            }
        }
    }

    fun refreshSystemRingtones() {
        _systemRingtones.value = RingtoneHelper.getSystemAlarmRingtones(getApplication())
    }

    fun startNewAlarmDraft() {
        stopPreview()
        _draft.value = createBaseNewAlarmDraft(isBatchMode = false)
    }

    fun startNewBatchAlarmDraft() {
        stopPreview()
        _draft.value = createBaseNewAlarmDraft(isBatchMode = true)
    }

    private fun createBaseNewAlarmDraft(isBatchMode: Boolean): AlarmDraft {
        val currentSettings = settings.value
        val defaultTone = _systemRingtones.value.firstOrNull()
        val cal = Calendar.getInstance().apply {
            add(Calendar.MINUTE, 30)
            // Round to nearest 5 minutes for a thoughtful default
            val rem = get(Calendar.MINUTE) % 5
            if (rem != 0) add(Calendar.MINUTE, 5 - rem)
        }
        val effectiveUri = currentSettings.defaultRingtoneUri.ifBlank { defaultTone?.uri.orEmpty() }
        val effectiveTitle = if (currentSettings.defaultRingtoneUri.isNotBlank()) {
            currentSettings.defaultRingtoneTitle
        } else {
            defaultTone?.title ?: "預設鬧鐘鈴聲"
        }
        val effectiveSource = if (currentSettings.defaultRingtoneUri.isNotBlank()) {
            currentSettings.defaultRingtoneSource
        } else {
            RingtoneSource.SYSTEM
        }
        return AlarmDraft(
            id = 0,
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            enabled = true,
            repeatDaysMask = 0,
            label = "",
            ringtoneUri = effectiveUri,
            ringtoneTitle = effectiveTitle,
            ringtoneSource = effectiveSource,
            volume = 0.85f,
            fadeInSeconds = currentSettings.defaultFadeInSeconds,
            vibrationEnabled = currentSettings.defaultVibrationPattern != VibrationPattern.NONE,
            vibrationPattern = currentSettings.defaultVibrationPattern,
            snoozeEnabled = false,
            snoozeDurationMinutes = currentSettings.defaultSnoozeMinutes,
            snoozeMaxCount = 3,
            isBatchMode = isBatchMode,
            batchIntervalMinutes = 10,
            batchCount = 3
        )
    }

    fun startEditAlarmDraft(alarm: AlarmEntity) {
        stopPreview()
        _draft.value = AlarmDraft.fromEntity(alarm)
    }

    fun updateDraftTime(hour: Int, minute: Int) {
        _draft.value = _draft.value.copy(hour = hour, minute = minute)
    }

    fun toggleDraftDay(dayIndex: Int) {
        _draft.value = _draft.value.copy(
            repeatDaysMask = AlarmTimeCalculator.toggleDay(_draft.value.repeatDaysMask, dayIndex)
        )
    }

    fun setDraftRepeatMask(mask: Int) {
        _draft.value = _draft.value.copy(repeatDaysMask = mask)
    }

    fun updateDraftLabel(label: String) {
        _draft.value = _draft.value.copy(label = label.take(32))
    }

    fun updateDraftRingtone(uri: String, title: String, source: RingtoneSource) {
        _draft.value = _draft.value.copy(
            ringtoneUri = uri,
            ringtoneTitle = title,
            ringtoneSource = source
        )
    }

    fun updateDraftVolume(volume: Float) {
        val clamped = volume.coerceIn(0.0f, 1.0f)
        _draft.value = _draft.value.copy(volume = clamped)
        if (_previewingUri.value != null) {
            previewPlayer.setVolume(clamped)
        }
    }

    fun updateDraftFadeInEnabled(enabled: Boolean) {
        val nextSec = if (enabled) {
            val current = _draft.value.fadeInSeconds
            when {
                current > 0 -> current
                settings.value.defaultFadeInSeconds > 0 -> settings.value.defaultFadeInSeconds
                else -> 30
            }
        } else {
            0
        }
        _draft.value = _draft.value.copy(fadeInSeconds = nextSec)
    }

    fun updateDraftFadeIn(seconds: Int) {
        _draft.value = _draft.value.copy(fadeInSeconds = seconds)
    }

    fun updateDraftVibrationEnabled(enabled: Boolean) {
        val pattern = if (enabled && _draft.value.vibrationPattern == VibrationPattern.NONE) {
            VibrationPattern.STANDARD
        } else {
            _draft.value.vibrationPattern
        }
        _draft.value = _draft.value.copy(
            vibrationEnabled = enabled,
            vibrationPattern = pattern
        )
        if (enabled) {
            VibrationHelper.previewOnce(getApplication(), pattern)
        } else {
            VibrationHelper.stop(getApplication())
        }
    }

    fun updateDraftVibrationPattern(pattern: VibrationPattern) {
        _draft.value = _draft.value.copy(
            vibrationEnabled = pattern != VibrationPattern.NONE,
            vibrationPattern = pattern
        )
        if (pattern != VibrationPattern.NONE) {
            VibrationHelper.previewOnce(getApplication(), pattern)
        } else {
            VibrationHelper.stop(getApplication())
        }
    }

    fun updateDraftSnoozeEnabled(enabled: Boolean) {
        _draft.value = _draft.value.copy(snoozeEnabled = enabled)
    }

    fun updateDraftSnoozeDuration(minutes: Int) {
        _draft.value = _draft.value.copy(snoozeDurationMinutes = minutes)
    }

    fun updateDraftSnoozeMaxCount(count: Int) {
        _draft.value = _draft.value.copy(snoozeMaxCount = count)
    }

    fun updateDraftBatchInterval(minutes: Int) {
        _draft.value = _draft.value.copy(batchIntervalMinutes = minutes.coerceIn(1, 180))
    }

    fun updateDraftBatchCount(count: Int) {
        _draft.value = _draft.value.copy(batchCount = count.coerceAtLeast(2))
    }

    fun saveDraft(onSaved: () -> Unit) {
        stopPreview()
        val current = _draft.value.copy(enabled = true)
        viewModelScope.launch {
            val msg = if (current.isBatchMode) {
                val times = AlarmTimeCalculator.computeBatchTimes(
                    startHour = current.hour,
                    startMinute = current.minute,
                    intervalMinutes = current.batchIntervalMinutes,
                    count = current.batchCount
                )
                val baseEntity = current.toEntity()
                val entities = times.map { (h, m) ->
                    baseEntity.copy(id = 0, hour = h, minute = m, enabled = true)
                }
                val savedCount = repository.saveAlarmsBatch(entities)
                _nowMillis.value = System.currentTimeMillis()
                "已批次新增 $savedCount 個鬧鐘"
            } else {
                repository.saveAlarm(current.toEntity())
                _nowMillis.value = System.currentTimeMillis()
                val trigger = AlarmTimeCalculator.computeNextTriggerMillis(
                    current.hour,
                    current.minute,
                    current.repeatDaysMask
                )
                "將於 ${AlarmTimeCalculator.formatCountdownParts(trigger)}後響鈴"
            }
            onSaved()
            _events.tryEmit(UiEvent.ShowMessage(msg))
        }
    }

    fun deleteDraftAlarm(onDeleted: () -> Unit) {
        stopPreview()
        val current = _draft.value
        if (current.id <= 0) {
            onDeleted()
            return
        }
        val entity = current.toEntity()
        viewModelScope.launch {
            repository.deleteAlarm(entity)
            _nowMillis.value = System.currentTimeMillis()
            onDeleted()
            _events.tryEmit(UiEvent.ShowUndoDelete("已刪除鬧鐘", entity))
        }
    }

    fun addQuickPreset(hour: Int, minute: Int, repeatMask: Int, label: String) {
        val currentSettings = settings.value
        val defaultTone = _systemRingtones.value.firstOrNull()
        val effectiveUri = currentSettings.defaultRingtoneUri.ifBlank { defaultTone?.uri.orEmpty() }
        val effectiveTitle = if (currentSettings.defaultRingtoneUri.isNotBlank()) {
            currentSettings.defaultRingtoneTitle
        } else {
            defaultTone?.title ?: "預設鬧鐘鈴聲"
        }
        val effectiveSource = if (currentSettings.defaultRingtoneUri.isNotBlank()) {
            currentSettings.defaultRingtoneSource
        } else {
            RingtoneSource.SYSTEM
        }
        val entity = AlarmEntity(
            hour = hour,
            minute = minute,
            enabled = true,
            repeatDaysMask = repeatMask,
            label = label,
            ringtoneUri = effectiveUri,
            ringtoneTitle = effectiveTitle,
            ringtoneSource = effectiveSource.name,
            fadeInSeconds = currentSettings.defaultFadeInSeconds,
            vibrationEnabled = currentSettings.defaultVibrationPattern != VibrationPattern.NONE,
            vibrationPattern = currentSettings.defaultVibrationPattern.name,
            snoozeEnabled = false,
            snoozeDurationMinutes = currentSettings.defaultSnoozeMinutes
        )
        viewModelScope.launch {
            repository.saveAlarm(entity)
            val trigger = AlarmTimeCalculator.computeNextTriggerMillis(hour, minute, repeatMask)
            _events.emit(UiEvent.ShowMessage("將於 ${AlarmTimeCalculator.formatCountdownParts(trigger)}後響鈴"))
            _nowMillis.value = System.currentTimeMillis()
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAlarm(alarm, enabled)
            _nowMillis.value = System.currentTimeMillis()
            if (enabled) {
                val trigger = AlarmTimeCalculator.computeNextTriggerMillis(
                    alarm.hour,
                    alarm.minute,
                    alarm.repeatDaysMask
                )
                _events.emit(
                    UiEvent.ShowMessage("將於 ${AlarmTimeCalculator.formatCountdownParts(trigger)}後響鈴")
                )
            }
        }
    }

    fun deleteAlarmWithUndo(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm)
            _nowMillis.value = System.currentTimeMillis()
            _events.emit(UiEvent.ShowUndoDelete("已刪除鬧鐘", alarm))
        }
    }

    fun undoDelete(alarm: AlarmEntity) {
        viewModelScope.launch {
            repository.restoreAlarm(alarm.copy(id = 0))
            _nowMillis.value = System.currentTimeMillis()
        }
    }

    // Multi-select deletion
    fun toggleSelection(alarmId: Int) {
        val current = _selectedIds.value
        _selectedIds.value = if (alarmId in current) current - alarmId else current + alarmId
    }

    fun selectAllAlarms() {
        val all = alarms.value.map { it.id }.toSet()
        _selectedIds.value = if (_selectedIds.value.size == all.size) emptySet() else all
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun deleteSelectedAlarms() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteAlarmsByIds(ids)
            _selectedIds.value = emptySet()
            _nowMillis.value = System.currentTimeMillis()
            _events.emit(UiEvent.ShowMessage("已刪除 ${ids.size} 個鬧鐘"))
        }
    }

    // Ringtone import & preview
    fun importCustomRingtone(uri: Uri, applyToDefault: Boolean = false) {
        viewModelScope.launch {
            val result = repository.importCustomRingtone(uri)
            result.onSuccess { entity ->
                if (applyToDefault) {
                    repository.setDefaultRingtone(
                        uri = entity.localFilePath,
                        title = entity.displayName,
                        source = RingtoneSource.CUSTOM
                    )
                } else {
                    updateDraftRingtone(
                        uri = entity.localFilePath,
                        title = entity.displayName,
                        source = RingtoneSource.CUSTOM
                    )
                }
                _events.emit(UiEvent.ShowMessage("已匯入：${entity.displayName}"))
            }.onFailure {
                _events.emit(UiEvent.ShowMessage("無法匯入此音訊檔案，請改選其他檔案。"))
            }
        }
    }

    fun deleteCustomRingtone(ringtone: CustomRingtoneEntity) {
        if (_previewingUri.value == ringtone.localFilePath) stopPreview()
        viewModelScope.launch {
            repository.deleteCustomRingtone(ringtone)
            val fallback = _systemRingtones.value.firstOrNull()
            if (_draft.value.ringtoneUri == ringtone.localFilePath) {
                updateDraftRingtone(
                    uri = fallback?.uri.orEmpty(),
                    title = fallback?.title ?: "預設鬧鐘鈴聲",
                    source = RingtoneSource.SYSTEM
                )
            }
            if (settings.value.defaultRingtoneUri == ringtone.localFilePath) {
                repository.setDefaultRingtone(
                    uri = fallback?.uri.orEmpty(),
                    title = fallback?.title ?: "預設鬧鐘鈴聲",
                    source = RingtoneSource.SYSTEM
                )
            }
        }
    }

    fun togglePreview(uri: String, volume: Float = _draft.value.volume) {
        if (_previewingUri.value == uri) {
            stopPreview()
        } else {
            previewPlayer.play(
                uriString = uri,
                volume = volume,
                looping = true,
                onError = {
                    _previewingUri.value = null
                    viewModelScope.launch {
                        _events.emit(UiEvent.ShowMessage("無法播放此鈴聲"))
                    }
                }
            )
            _previewingUri.value = uri
        }
    }

    fun stopPreview() {
        previewPlayer.stop()
        VibrationHelper.stop(getApplication())
        _previewingUri.value = null
    }

    // Global settings updates
    fun setUse24HourFormat(value: Boolean) {
        viewModelScope.launch { repository.setUse24HourFormat(value) }
    }

    fun setWeekStartsOnMonday(value: Boolean) {
        viewModelScope.launch { repository.setWeekStartsOnMonday(value) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { repository.setDefaultSnoozeMinutes(minutes) }
    }

    fun setDefaultFadeInSeconds(seconds: Int) {
        viewModelScope.launch { repository.setDefaultFadeInSeconds(seconds) }
    }

    fun setDefaultVibrationPattern(pattern: VibrationPattern) {
        viewModelScope.launch {
            repository.setDefaultVibrationPattern(pattern)
            if (pattern != VibrationPattern.NONE) {
                VibrationHelper.previewOnce(getApplication(), pattern)
            }
        }
    }

    fun setVolumeButtonAction(action: VolumeButtonAction) {
        viewModelScope.launch { repository.setVolumeButtonAction(action) }
    }

    fun setShowUpcomingNotification(value: Boolean) {
        viewModelScope.launch { repository.setShowUpcomingNotification(value) }
    }

    fun setSwipeThresholdPercent(percent: Int) {
        viewModelScope.launch { repository.setSwipeThresholdPercent(percent) }
    }

    fun setPrimaryTextColorHex(hex: String) {
        viewModelScope.launch { repository.setPrimaryTextColorHex(hex) }
    }

    fun saveAndApplyCustomTextColorHex(hex: String) {
        viewModelScope.launch { repository.setCustomTextColorHex(hex) }
    }

    fun setDefaultRingtone(uri: String, title: String, source: RingtoneSource) {
        viewModelScope.launch { repository.setDefaultRingtone(uri, title, source) }
    }

    fun setLightModeDurationMinutes(minutes: Int) {
        viewModelScope.launch { repository.setLightModeDurationMinutes(minutes) }
    }

    fun setThemeTransitionDurationMs(durationMs: Int) {
        viewModelScope.launch { repository.setThemeTransitionDurationMs(durationMs) }
    }

    fun setFlipToDismissEnabled(value: Boolean) {
        viewModelScope.launch { repository.setFlipToDismissEnabled(value) }
    }

    override fun onCleared() {
        lightModeCountdownJob?.cancel()
        previewPlayer.stop()
        VibrationHelper.stop(getApplication())
        super.onCleared()
    }

    class Factory(
        private val application: Application,
        private val repository: AlarmRepository,
        private val previewPlayer: RingtonePreviewPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmViewModel(application, repository, previewPlayer) as T
        }
    }
}
