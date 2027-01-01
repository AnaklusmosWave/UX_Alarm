package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.AlarmSettings

object AlarmNotificationChannels {
    const val CHANNEL_RINGING = "alarm_ringing_channel"
    const val CHANNEL_RINGING_QUIET = "alarm_ringing_quiet_channel"
    const val CHANNEL_UPCOMING = "alarm_upcoming_channel"
    const val NOTIF_ID_RINGING = 9001
    const val NOTIF_ID_UPCOMING = 9002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ringChannel = NotificationChannel(
                CHANNEL_RINGING,
                context.getString(R.string.notif_channel_alarm),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_alarm_desc)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            val quietRingChannel = NotificationChannel(
                CHANNEL_RINGING_QUIET,
                context.getString(R.string.notif_channel_alarm_quiet),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = context.getString(R.string.notif_channel_alarm_quiet_desc)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_SECRET
            }
            val upcomingChannel = NotificationChannel(
                CHANNEL_UPCOMING,
                context.getString(R.string.notif_channel_upcoming),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_upcoming_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(ringChannel)
            manager.createNotificationChannel(quietRingChannel)
            manager.createNotificationChannel(upcomingChannel)
        }
    }
}

object AlarmScheduler {

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
    const val EXTRA_TRIGGER_TIME = "extra_trigger_time"
    const val EXTRA_IS_PREVIEW = "extra_is_preview"

    const val ACTION_SHOW_UPCOMING = "com.example.alarm.ACTION_SHOW_UPCOMING"
    const val EXTRA_UPCOMING_TRIGGER_TIME = "extra_upcoming_trigger_time"
    const val EXTRA_UPCOMING_LABEL = "extra_upcoming_label"
    const val EXTRA_UPCOMING_USE_24H = "extra_upcoming_use_24h"
    const val UPCOMING_LEAD_TIME_MS = 15 * 60_000L
    private const val REQUEST_CODE_UPCOMING = 99_999

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notifManager.canUseFullScreenIntent()
        } else {
            true
        }
    }

    fun canDrawOverlays(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun scheduleAlarm(
        context: Context,
        alarm: AlarmEntity,
        customTriggerMillis: Long? = null,
        isSnooze: Boolean = false,
        snoozeCount: Int = 0
    ): Long? {
        if (!alarm.enabled && !isSnooze) {
            cancelAlarm(context, alarm.id)
            return null
        }

        val triggerAt = customTriggerMillis ?: AlarmTimeCalculator.computeNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(
            context = context,
            alarmId = alarm.id,
            isSnooze = isSnooze,
            snoozeCount = snoozeCount,
            triggerMillis = triggerAt
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            if (canScheduleExactAlarms(context)) {
                val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
        return triggerAt
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun updateUpcomingNotification(
        context: Context,
        alarms: List<AlarmEntity>,
        settings: AlarmSettings
    ) {
        AlarmNotificationChannels.ensureChannels(context)
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        cancelUpcomingReminder(context)

        val next = AlarmTimeCalculator.findNextEnabledAlarm(alarms)
        if (!settings.showUpcomingNotification || next == null) {
            notifManager.cancel(AlarmNotificationChannels.NOTIF_ID_UPCOMING)
            return
        }

        val (alarm, triggerMillis) = next
        val notifyAt = triggerMillis - UPCOMING_LEAD_TIME_MS
        val now = System.currentTimeMillis()

        if (notifyAt <= now) {
            // Already within 15 minutes of the alarm — display immediately
            showUpcomingNotificationNow(
                context = context,
                triggerMillis = triggerMillis,
                label = alarm.label,
                use24Hour = settings.use24HourFormat
            )
        } else {
            // More than 15 minutes away — hide now and schedule reminder 15 min prior
            notifManager.cancel(AlarmNotificationChannels.NOTIF_ID_UPCOMING)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = buildUpcomingPendingIntent(
                context = context,
                triggerMillis = triggerMillis,
                label = alarm.label,
                use24Hour = settings.use24HourFormat
            )
            runCatching {
                if (canScheduleExactAlarms(context)) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        notifyAt,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        notifyAt,
                        pendingIntent
                    )
                }
            }
        }
    }

    fun showUpcomingNotificationNow(
        context: Context,
        triggerMillis: Long,
        label: String,
        use24Hour: Boolean
    ) {
        AlarmNotificationChannels.ensureChannels(context)
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val subtitle = AlarmTimeCalculator.formatDateTimeSubtitle(triggerMillis, use24Hour)
        val labelPart = label.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()

        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, AlarmNotificationChannels.CHANNEL_UPCOMING)
            .setSmallIcon(R.drawable.ic_notif_alarm)
            .setContentTitle(context.getString(R.string.notif_upcoming_title))
            .setContentText("$subtitle$labelPart")
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            notifManager.notify(AlarmNotificationChannels.NOTIF_ID_UPCOMING, notification)
        }
    }

    fun cancelUpcomingReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SHOW_UPCOMING
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_UPCOMING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildUpcomingPendingIntent(
        context: Context,
        triggerMillis: Long,
        label: String,
        use24Hour: Boolean
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_SHOW_UPCOMING
            putExtra(EXTRA_UPCOMING_TRIGGER_TIME, triggerMillis)
            putExtra(EXTRA_UPCOMING_LABEL, label)
            putExtra(EXTRA_UPCOMING_USE_24H, use24Hour)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_UPCOMING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        alarmId: Int,
        isSnooze: Boolean,
        snoozeCount: Int,
        triggerMillis: Long
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
            putExtra(EXTRA_TRIGGER_TIME, triggerMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
