package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlarmScheduler.ACTION_SHOW_UPCOMING) {
            val triggerMillis = intent.getLongExtra(AlarmScheduler.EXTRA_UPCOMING_TRIGGER_TIME, 0L)
            if (triggerMillis > System.currentTimeMillis()) {
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_UPCOMING_LABEL).orEmpty()
                val use24Hour = intent.getBooleanExtra(AlarmScheduler.EXTRA_UPCOMING_USE_24H, true)
                AlarmScheduler.showUpcomingNotificationNow(
                    context = context,
                    triggerMillis = triggerMillis,
                    label = label,
                    use24Hour = use24Hour
                )
            }
            return
        }

        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)
        val snoozeCount = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0)

        val serviceIntent = Intent(context, AlarmRingService::class.java).apply {
            action = AlarmRingService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
