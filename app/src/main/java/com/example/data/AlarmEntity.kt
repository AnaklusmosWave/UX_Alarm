package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RingtoneSource {
    SYSTEM,
    CUSTOM
}

enum class VibrationPattern(
    val displayName: String,
    val timings: LongArray,
    val amplitudes: IntArray,
    val repeatIndex: Int
) {
    NONE(
        displayName = "無震動",
        timings = longArrayOf(),
        amplitudes = intArrayOf(),
        repeatIndex = -1
    ),
    STANDARD(
        displayName = "標準",
        timings = longArrayOf(0, 600, 400),
        amplitudes = intArrayOf(0, 220, 0),
        repeatIndex = 1
    ),
    PULSE(
        displayName = "心跳",
        timings = longArrayOf(0, 180, 120, 240, 650),
        amplitudes = intArrayOf(0, 200, 0, 255, 0),
        repeatIndex = 1
    ),
    ESCALATING(
        displayName = "漸強",
        timings = longArrayOf(0, 200, 200, 300, 200, 450, 300),
        amplitudes = intArrayOf(0, 90, 0, 160, 0, 255, 0),
        repeatIndex = 1
    ),
    GENTLE(
        displayName = "輕柔",
        timings = longArrayOf(0, 400, 700),
        amplitudes = intArrayOf(0, 110, 0),
        repeatIndex = 1
    );

    companion object {
        fun fromKey(key: String?): VibrationPattern =
            entries.firstOrNull { it.name == key } ?: STANDARD
    }
}

enum class VolumeButtonAction(val displayName: String) {
    SNOOZE("貪睡"),
    DISMISS("關閉鬧鐘"),
    VOLUME("調整音量");

    companion object {
        fun fromKey(key: String?): VolumeButtonAction =
            entries.firstOrNull { it.name == key } ?: SNOOZE
    }
}

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    /**
     * 7-bit mask for repeat weekdays:
     * bit 0 = Sunday, bit 1 = Monday, ..., bit 6 = Saturday.
     * 0 = one-time alarm.
     */
    val repeatDaysMask: Int = 0,
    val label: String = "",
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "預設鬧鐘鈴聲",
    val ringtoneSource: String = RingtoneSource.SYSTEM.name,
    val volume: Float = 0.85f,
    val fadeInSeconds: Int = 30,
    val vibrationEnabled: Boolean = true,
    val vibrationPattern: String = VibrationPattern.STANDARD.name,
    val snoozeEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 5,
    val snoozeMaxCount: Int = 3
) {
    val patternEnum: VibrationPattern
        get() = VibrationPattern.fromKey(vibrationPattern)

    val sourceEnum: RingtoneSource
        get() = if (ringtoneSource == RingtoneSource.CUSTOM.name) {
            RingtoneSource.CUSTOM
        } else {
            RingtoneSource.SYSTEM
        }
}
