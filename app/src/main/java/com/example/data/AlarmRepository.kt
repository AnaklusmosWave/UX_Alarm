package com.example.data

import android.content.Context
import android.net.Uri
import com.example.alarm.AlarmScheduler
import com.example.alarm.RingtoneHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AlarmRepository(
    private val context: Context,
    private val alarmDao: AlarmDao,
    private val settingsDataStore: SettingsDataStore
) {
    val alarmsFlow: Flow<List<AlarmEntity>> = alarmDao.observeAllAlarms()
    val customRingtonesFlow: Flow<List<CustomRingtoneEntity>> = alarmDao.observeCustomRingtones()
    val settingsFlow: Flow<AlarmSettings> = settingsDataStore.settingsFlow

    suspend fun getAlarmById(id: Int): AlarmEntity? = alarmDao.getAlarmById(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        val savedId = if (alarm.id == 0) {
            alarmDao.insertAlarm(alarm)
        } else {
            alarmDao.updateAlarm(alarm)
            alarm.id.toLong()
        }
        val persisted = alarm.copy(id = savedId.toInt())
        if (persisted.enabled) {
            AlarmScheduler.scheduleAlarm(context, persisted)
        } else {
            AlarmScheduler.cancelAlarm(context, persisted.id)
        }
        syncUpcomingNotification()
        return savedId
    }

    suspend fun saveAlarmsBatch(alarms: List<AlarmEntity>): Int {
        if (alarms.isEmpty()) return 0
        val ids = alarmDao.insertAlarms(alarms)
        alarms.forEachIndexed { index, alarm ->
            val persisted = alarm.copy(id = ids[index].toInt())
            if (persisted.enabled) {
                AlarmScheduler.scheduleAlarm(context, persisted)
            }
        }
        syncUpcomingNotification()
        return alarms.size
    }

    suspend fun restoreAlarm(alarm: AlarmEntity): Long {
        val id = alarmDao.insertAlarm(alarm)
        val restored = alarm.copy(id = id.toInt())
        if (restored.enabled) {
            AlarmScheduler.scheduleAlarm(context, restored)
        }
        syncUpcomingNotification()
        return id
    }

    suspend fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        alarmDao.setAlarmEnabled(alarm.id, enabled)
        val updated = alarm.copy(enabled = enabled)
        if (enabled) {
            AlarmScheduler.scheduleAlarm(context, updated)
        } else {
            AlarmScheduler.cancelAlarm(context, updated.id)
        }
        syncUpcomingNotification()
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        AlarmScheduler.cancelAlarm(context, alarm.id)
        alarmDao.deleteAlarm(alarm)
        syncUpcomingNotification()
    }

    suspend fun deleteAlarmsByIds(ids: List<Int>) {
        ids.forEach { AlarmScheduler.cancelAlarm(context, it) }
        alarmDao.deleteAlarmsByIds(ids)
        syncUpcomingNotification()
    }

    suspend fun importCustomRingtone(uri: Uri): Result<CustomRingtoneEntity> {
        val result = RingtoneHelper.importAudioFile(context, uri)
        return result.map { entity ->
            val id = alarmDao.insertCustomRingtone(entity)
            entity.copy(id = id.toInt())
        }
    }

    suspend fun deleteCustomRingtone(ringtone: CustomRingtoneEntity) {
        RingtoneHelper.deleteCustomAudioFile(ringtone.localFilePath)
        alarmDao.deleteCustomRingtone(ringtone)
    }

    suspend fun syncUpcomingNotification() {
        val enabled = alarmDao.getEnabledAlarms()
        val settings = settingsDataStore.settingsFlow.first()
        AlarmScheduler.updateUpcomingNotification(context, enabled, settings)
    }

    suspend fun setUse24HourFormat(value: Boolean) {
        settingsDataStore.setUse24HourFormat(value)
        syncUpcomingNotification()
    }

    suspend fun setWeekStartsOnMonday(value: Boolean) {
        settingsDataStore.setWeekStartsOnMonday(value)
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        settingsDataStore.setDefaultSnoozeMinutes(minutes)
    }

    suspend fun setDefaultFadeInSeconds(seconds: Int) {
        settingsDataStore.setDefaultFadeInSeconds(seconds)
    }

    suspend fun setDefaultVibrationPattern(pattern: VibrationPattern) {
        settingsDataStore.setDefaultVibrationPattern(pattern)
    }

    suspend fun setVolumeButtonAction(action: VolumeButtonAction) {
        settingsDataStore.setVolumeButtonAction(action)
    }

    suspend fun setShowUpcomingNotification(value: Boolean) {
        settingsDataStore.setShowUpcomingNotification(value)
        syncUpcomingNotification()
    }

    suspend fun setSwipeThresholdPercent(percent: Int) {
        settingsDataStore.setSwipeThresholdPercent(percent)
    }

    suspend fun setPrimaryTextColorHex(hex: String) {
        settingsDataStore.setPrimaryTextColorHex(hex)
    }

    suspend fun setCustomTextColorHex(hex: String) {
        settingsDataStore.setCustomTextColorHex(hex)
    }

    suspend fun setDefaultRingtone(uri: String, title: String, source: RingtoneSource) {
        settingsDataStore.setDefaultRingtone(uri, title, source)
    }

    suspend fun setLightModeDurationMinutes(minutes: Int) {
        settingsDataStore.setLightModeDurationMinutes(minutes)
    }

    suspend fun setThemeTransitionDurationMs(durationMs: Int) {
        settingsDataStore.setThemeTransitionDurationMs(durationMs)
    }

    suspend fun setFlipToDismissEnabled(value: Boolean) {
        settingsDataStore.setFlipToDismissEnabled(value)
    }
}
