package com.example.alarm

import com.example.data.AlarmEntity
import java.util.Calendar
import kotlin.math.max

object AlarmTimeCalculator {

    const val MASK_EVERY_DAY = 0b1111111
    const val MASK_WEEKDAYS = 0b0111110 // Mon..Fri (bits 1..5)
    const val MASK_WEEKENDS = 0b1000001 // Sun (bit 0) + Sat (bit 6)

    private val DAY_LABELS = arrayOf("週日", "週一", "週二", "週三", "週四", "週五", "週六")
    private val DAY_SHORT_LABELS = arrayOf("日", "一", "二", "三", "四", "五", "六")

    fun dayShortLabel(dayIndex: Int): String = DAY_SHORT_LABELS[dayIndex.coerceIn(0, 6)]

    fun isDaySelected(mask: Int, dayIndex: Int): Boolean = (mask and (1 shl dayIndex)) != 0

    fun toggleDay(mask: Int, dayIndex: Int): Int = mask xor (1 shl dayIndex)

    fun formatRepeatSummary(mask: Int): String {
        val normalized = mask and MASK_EVERY_DAY
        return when (normalized) {
            0 -> "僅一次"
            MASK_EVERY_DAY -> "每天"
            MASK_WEEKDAYS -> "工作日"
            MASK_WEEKENDS -> "週末"
            else -> {
                val labels = (0..6)
                    .filter { isDaySelected(normalized, it) }
                    .map { DAY_SHORT_LABELS[it] }
                "每週" + labels.joinToString("、")
            }
        }
    }

    /**
     * Computes the next epoch millisecond trigger time strictly after [nowMillis].
     */
    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }

        val normalizedMask = repeatDaysMask and MASK_EVERY_DAY
        if (normalizedMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (dayOffset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dayIndex = check.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0=Sun..6=Sat
            if (isDaySelected(normalizedMask, dayIndex) && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }

        // Fallback safety (should never hit when normalizedMask != 0)
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun findNextEnabledAlarm(
        alarms: List<AlarmEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<AlarmEntity, Long>? {
        return alarms
            .filter { it.enabled }
            .map { it to computeNextTriggerMillis(it.hour, it.minute, it.repeatDaysMask, nowMillis) }
            .minByOrNull { it.second }
    }

    /**
     * Returns pair of (days, hours, minutes) remaining until trigger.
     */
    fun computeRemainingParts(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): Triple<Long, Long, Long> {
        val diffMillis = max(0L, triggerMillis - nowMillis)
        val totalMinutes = (diffMillis + 59_999L) / 60_000L // round up so 59s reads 1m
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        return Triple(days, hours, minutes)
    }

    fun formatCountdownParts(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMillis = triggerMillis - nowMillis
        if (diffMillis <= 0L) return "即將響鈴"
        val (days, hours, minutes) = computeRemainingParts(triggerMillis, nowMillis)
        return buildString {
            if (days > 0) append("${days} 天 ")
            if (hours > 0) append("${hours} 小時 ")
            if (minutes > 0 || (days == 0L && hours == 0L)) append("${minutes} 分鐘")
        }.trim()
    }

    fun formatDateTimeSubtitle(
        triggerMillis: Long,
        use24Hour: Boolean
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val dayLabel = DAY_LABELS[cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY]
        val timeText = formatDisplayTime(
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            use24Hour = use24Hour
        )
        return "${month}月${day}日 $dayLabel $timeText"
    }

    fun formatDisplayTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        val m = minute.toString().padStart(2, '0')
        return if (use24Hour) {
            "${hour.toString().padStart(2, '0')}:$m"
        } else {
            val period = if (hour < 12) "上午" else "下午"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            "$period $h12:$m"
        }
    }

    fun formatTimeDigitsOnly(hour: Int, minute: Int, use24Hour: Boolean): Pair<String, String?> {
        val m = minute.toString().padStart(2, '0')
        return if (use24Hour) {
            "${hour.toString().padStart(2, '0')}:$m" to null
        } else {
            val period = if (hour < 12) "上午" else "下午"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            "${h12.toString().padStart(2, '0')}:$m" to period
        }
    }

    /**
     * Smooth exponential volume curve for gradual alarm fade-in.
     * [elapsedMs] out of [fadeInSeconds] produces a multiplier in [0.0f..1.0f].
     */
    fun computeFadeInVolume(
        targetVolume: Float,
        fadeInSeconds: Int,
        elapsedMs: Long
    ): Float {
        val clampedTarget = targetVolume.coerceIn(0.0f, 1.0f)
        if (clampedTarget <= 0f || fadeInSeconds <= 0) return clampedTarget
        val durationMs = fadeInSeconds * 1000L
        val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        // Ease-in quadratic curve feels natural to human hearing
        val curve = 0.08f + 0.92f * (progress * progress)
        return (clampedTarget * curve).coerceIn(0.0f, clampedTarget)
    }

    /**
     * Generates a deduplicated list of (hour, minute) pairs starting at [startHour]:[startMinute]
     * spaced by [intervalMinutes], wrapping cleanly past midnight.
     */
    fun computeBatchTimes(
        startHour: Int,
        startMinute: Int,
        intervalMinutes: Int,
        count: Int
    ): List<Pair<Int, Int>> {
        val safeStart = (startHour.coerceIn(0, 23) * 60) + startMinute.coerceIn(0, 59)
        val safeInterval = intervalMinutes.coerceIn(1, 180)
        val safeCount = count.coerceAtLeast(2)
        val maxSteps = minOf(safeCount, 24 * 60)
        val seen = BooleanArray(24 * 60)
        val result = ArrayList<Pair<Int, Int>>(minOf(maxSteps, 64))
        for (index in 0 until maxSteps) {
            val totalMinutes = (safeStart + index * safeInterval) % (24 * 60)
            if (seen[totalMinutes]) break
            seen[totalMinutes] = true
            result.add((totalMinutes / 60) to (totalMinutes % 60))
        }
        return result
    }
}
