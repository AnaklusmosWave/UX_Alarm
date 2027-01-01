package com.example.alarm

import android.app.ActivityOptions
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.AppDatabase
import com.example.data.SettingsDataStore
import com.example.data.VibrationPattern
import com.example.ui.ringing.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveRingState(
    val alarmId: Int = -1,
    val label: String = "",
    val ringtoneTitle: String = "",
    val snoozeEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 5,
    val snoozeRemaining: Int = 3,
    val canSnooze: Boolean = true,
    val isPreview: Boolean = false,
    val flipToDismissEnabled: Boolean = false
)

class AlarmRingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var currentAlarm: AlarmEntity? = null
    private var currentSnoozeCount: Int = 0
    private var isPreviewMode: Boolean = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private var flipDetector: FlipToDismissDetector? = null
    private var flipSetupJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AlarmNotificationChannels.ensureChannels(this)
        when (intent?.action) {
            ACTION_DISMISS -> {
                handleDismiss()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                handleSnooze()
                return START_NOT_STICKY
            }
            ACTION_START_PREVIEW -> {
                val label = intent.getStringExtra(EXTRA_PREVIEW_LABEL).orEmpty()
                val ringtoneUri = intent.getStringExtra(EXTRA_PREVIEW_URI).orEmpty()
                val ringtoneTitle = intent.getStringExtra(EXTRA_PREVIEW_TITLE).orEmpty()
                val volume = intent.getFloatExtra(EXTRA_PREVIEW_VOLUME, 0.85f)
                val fadeInSec = intent.getIntExtra(EXTRA_PREVIEW_FADE_IN, 15)
                val vibEnabled = intent.getBooleanExtra(EXTRA_PREVIEW_VIB_ENABLED, true)
                val vibPattern = intent.getStringExtra(EXTRA_PREVIEW_VIB_PATTERN)
                    ?: VibrationPattern.STANDARD.name
                val snoozeMin = intent.getIntExtra(EXTRA_PREVIEW_SNOOZE_MIN, 5)
                val previewAlarm = AlarmEntity(
                    id = -99,
                    hour = 7,
                    minute = 0,
                    label = label.ifBlank { "測試預覽鬧鐘" },
                    ringtoneUri = ringtoneUri,
                    ringtoneTitle = ringtoneTitle.ifBlank { getString(R.string.ringtone_default_name) },
                    volume = volume,
                    fadeInSeconds = fadeInSec,
                    vibrationEnabled = vibEnabled,
                    vibrationPattern = vibPattern,
                    snoozeEnabled = true,
                    snoozeDurationMinutes = snoozeMin,
                    snoozeMaxCount = 3
                )
                isPreviewMode = true
                currentAlarm = previewAlarm
                currentSnoozeCount = 0
                startRinging(previewAlarm, isPreview = true, snoozeCount = 0)
            }
            else -> {
                val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
                val snoozeCount = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_COUNT, 0) ?: 0
                isPreviewMode = false
                currentSnoozeCount = snoozeCount

                // Seed initial active state synchronously so a fast-launched AlarmRingActivity stays open
                if (_activeRingState.value == null) {
                    _activeRingState.value = ActiveRingState(
                        alarmId = alarmId,
                        label = getString(R.string.ring_default_label),
                        isPreview = false
                    )
                }

                // Immediately show foreground notification before DB lookup to satisfy Android FGS timing rule
                startForegroundSafe(
                    title = getString(R.string.ring_default_label),
                    content = getString(R.string.notif_channel_alarm),
                    alarmId = alarmId,
                    snoozeMinutes = 5,
                    canSnooze = true,
                    isPreview = false
                )

                scope.launch {
                    val db = AppDatabase.getInstance(applicationContext)
                    val alarm = db.alarmDao().getAlarmById(alarmId)
                        ?: AlarmEntity(
                            id = alarmId,
                            hour = 7,
                            minute = 0,
                            label = getString(R.string.ring_default_label)
                        )
                    currentAlarm = alarm
                    startRinging(alarm, isPreview = false, snoozeCount = snoozeCount)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startRinging(alarm: AlarmEntity, isPreview: Boolean, snoozeCount: Int) {
        acquireWakeLock()
        if (!isPreview) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            nm?.cancel(AlarmNotificationChannels.NOTIF_ID_UPCOMING)
        }
        val canSnooze = alarm.snoozeEnabled && (
            alarm.snoozeMaxCount < 0 || snoozeCount < alarm.snoozeMaxCount
        )
        val remaining = if (alarm.snoozeMaxCount < 0) -1 else (alarm.snoozeMaxCount - snoozeCount).coerceAtLeast(0)

        _activeRingState.value = ActiveRingState(
            alarmId = alarm.id,
            label = alarm.label.ifBlank { getString(R.string.ring_default_label) },
            ringtoneTitle = alarm.ringtoneTitle,
            snoozeEnabled = alarm.snoozeEnabled,
            snoozeDurationMinutes = alarm.snoozeDurationMinutes,
            snoozeRemaining = remaining,
            canSnooze = canSnooze,
            isPreview = isPreview
        )

        startForegroundSafe(
            title = alarm.label.ifBlank { getString(R.string.ring_default_label) },
            content = getString(R.string.notif_channel_alarm),
            alarmId = alarm.id,
            snoozeMinutes = alarm.snoozeDurationMinutes,
            canSnooze = canSnooze,
            isPreview = isPreview
        )

        // Launch full-screen ringing activity directly (also attached to fullScreenIntent)
        wakeUpScreenBriefly()
        val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_IS_PREVIEW, isPreview)
        }
        runCatching { startActivity(ringIntent) }

        startAudioWithFadeIn(alarm)
        if (alarm.vibrationEnabled && alarm.patternEnum != VibrationPattern.NONE) {
            VibrationHelper.startLoop(this, alarm.patternEnum)
        }
        startFlipDetectorIfEnabled(alarm.id)
    }

    private fun startFlipDetectorIfEnabled(expectedAlarmId: Int) {
        stopFlipDetector()
        flipSetupJob = scope.launch {
            val enabled = runCatching {
                SettingsDataStore(applicationContext).settingsFlow.first().flipToDismissEnabled
            }.getOrDefault(true)
            val active = _activeRingState.value ?: return@launch
            if (active.alarmId != expectedAlarmId) return@launch

            if (enabled) {
                val detector = FlipToDismissDetector(this@AlarmRingService)
                val started = detector.start {
                    handleDismiss()
                }
                if (started) {
                    flipDetector = detector
                    _activeRingState.value = active.copy(flipToDismissEnabled = true)
                }
            }
        }
    }

    private fun stopFlipDetector() {
        flipSetupJob?.cancel()
        flipSetupJob = null
        flipDetector?.stop()
        flipDetector = null
    }

    private fun startForegroundSafe(
        title: String,
        content: String,
        alarmId: Int,
        snoozeMinutes: Int,
        canSnooze: Boolean,
        isPreview: Boolean = false
    ) {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_IS_PREVIEW, isPreview)
        }
        val fullScreenPending = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val creatorOptions = ActivityOptions.makeBasic()
                .setPendingIntentCreatorBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
            PendingIntent.getActivity(
                this,
                alarmId.coerceAtLeast(1),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                creatorOptions
            )
        } else {
            PendingIntent.getActivity(
                this,
                alarmId.coerceAtLeast(1),
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val useQuietNotification = AlarmScheduler.canDrawOverlays(this)
        val builder = if (useQuietNotification) {
            NotificationCompat.Builder(this, AlarmNotificationChannels.CHANNEL_RINGING_QUIET)
                .setSmallIcon(R.drawable.ic_notif_alarm)
                .setContentTitle(title)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setAutoCancel(false)
                .setSilent(true)
                .setBadgeIconType(NotificationCompat.BADGE_ICON_NONE)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setContentIntent(fullScreenPending)
        } else {
            val dismissPending = PendingIntent.getService(
                this,
                1001,
                Intent(this, AlarmRingService::class.java).apply { action = ACTION_DISMISS },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Builder(this, AlarmNotificationChannels.CHANNEL_RINGING)
                .setSmallIcon(R.drawable.ic_notif_alarm)
                .setContentTitle(title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setAutoCancel(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullScreenPending, true)
                .setContentIntent(fullScreenPending)
                .addAction(0, getString(R.string.notif_action_dismiss), dismissPending)
                .also { notifBuilder ->
                    if (canSnooze) {
                        val snoozePending = PendingIntent.getService(
                            this,
                            1002,
                            Intent(this, AlarmRingService::class.java).apply { action = ACTION_SNOOZE },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        notifBuilder.addAction(
                            0,
                            getString(R.string.ring_snooze_button, snoozeMinutes),
                            snoozePending
                        )
                    }
                }
        }

        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                AlarmNotificationChannels.NOTIF_ID_RINGING,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(AlarmNotificationChannels.NOTIF_ID_RINGING, notification)
        }
    }

    private fun startAudioWithFadeIn(alarm: AlarmEntity) {
        stopAudio()
        if (alarm.volume <= 0f) return
        requestAudioFocus()
        val uri = RingtoneHelper.resolveAlarmUri(this, alarm.ringtoneUri) ?: return
        val initialVol = AlarmTimeCalculator.computeFadeInVolume(alarm.volume, alarm.fadeInSeconds, 0L)
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(this@AlarmRingService, uri)
                isLooping = true
                setVolume(initialVol, initialVol)
                prepare()
                start()
            }
            mediaPlayer = player

            if (alarm.fadeInSeconds > 0) {
                val startTime = System.currentTimeMillis()
                val durationMs = alarm.fadeInSeconds * 1000L
                fadeJob = scope.launch {
                    while (isActive) {
                        val elapsed = System.currentTimeMillis() - startTime
                        val vol = AlarmTimeCalculator.computeFadeInVolume(
                            targetVolume = alarm.volume,
                            fadeInSeconds = alarm.fadeInSeconds,
                            elapsedMs = elapsed
                        )
                        runCatching { mediaPlayer?.setVolume(vol, vol) }
                        if (elapsed >= durationMs) break
                        delay(200L)
                    }
                }
            }
        }
    }

    private fun handleDismiss() {
        stopFlipDetector()
        val alarm = currentAlarm
        if (alarm == null && _activeRingState.value == null) {
            finishAndStop()
            return
        }
        currentAlarm = null
        val preview = isPreviewMode
        stopAudio()
        VibrationHelper.stop(this)
        _activeRingState.value = null

        if (!preview && alarm != null && alarm.id > 0) {
            scope.launch {
                val db = AppDatabase.getInstance(applicationContext)
                val dao = db.alarmDao()
                if (alarm.repeatDaysMask == 0) {
                    dao.setAlarmEnabled(alarm.id, false)
                    AlarmScheduler.cancelAlarm(applicationContext, alarm.id)
                } else {
                    AlarmScheduler.scheduleAlarm(applicationContext, alarm)
                }
                val settings = SettingsDataStore(applicationContext).settingsFlow.first()
                AlarmScheduler.updateUpcomingNotification(
                    applicationContext,
                    dao.getEnabledAlarms(),
                    settings
                )
                finishAndStop()
            }
        } else {
            finishAndStop()
        }
    }

    private fun handleSnooze() {
        stopFlipDetector()
        val alarm = currentAlarm
        if (alarm == null && _activeRingState.value == null) {
            finishAndStop()
            return
        }
        currentAlarm = null
        val preview = isPreviewMode
        val nextSnoozeCount = currentSnoozeCount + 1
        stopAudio()
        VibrationHelper.stop(this)
        _activeRingState.value = null

        if (!preview && alarm != null && alarm.id > 0) {
            val triggerAt = System.currentTimeMillis() + alarm.snoozeDurationMinutes * 60_000L
            AlarmScheduler.scheduleAlarm(
                context = applicationContext,
                alarm = alarm,
                customTriggerMillis = triggerAt,
                isSnooze = true,
                snoozeCount = nextSnoozeCount
            )
        }
        finishAndStop()
    }

    private fun finishAndStop() {
        releaseWakeLock()
        releaseAudioFocus()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "amoled_alarm:ring_wakelock"
        ).apply {
            acquire(10 * 60 * 1000L) // max 10 min safety timeout
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeUpScreenBriefly() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (pm.isInteractive) return
        runCatching {
            val screenLock = pm.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "amoled_alarm:screen_wakeup"
            )
            screenLock.acquire(3_000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun requestAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .build()
            audioFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        }
    }

    private fun releaseAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        }
        audioFocusRequest = null
    }

    private fun stopAudio() {
        fadeJob?.cancel()
        fadeJob = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    override fun onDestroy() {
        stopFlipDetector()
        stopAudio()
        VibrationHelper.stop(this)
        releaseWakeLock()
        releaseAudioFocus()
        _activeRingState.value = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.alarm.ACTION_START"
        const val ACTION_START_PREVIEW = "com.example.alarm.ACTION_START_PREVIEW"
        const val ACTION_DISMISS = "com.example.alarm.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.example.alarm.ACTION_SNOOZE"

        const val EXTRA_PREVIEW_LABEL = "extra_preview_label"
        const val EXTRA_PREVIEW_URI = "extra_preview_uri"
        const val EXTRA_PREVIEW_TITLE = "extra_preview_title"
        const val EXTRA_PREVIEW_VOLUME = "extra_preview_volume"
        const val EXTRA_PREVIEW_FADE_IN = "extra_preview_fade_in"
        const val EXTRA_PREVIEW_VIB_ENABLED = "extra_preview_vib_enabled"
        const val EXTRA_PREVIEW_VIB_PATTERN = "extra_preview_vib_pattern"
        const val EXTRA_PREVIEW_SNOOZE_MIN = "extra_preview_snooze_min"

        private val _activeRingState = MutableStateFlow<ActiveRingState?>(null)
        val activeRingState: StateFlow<ActiveRingState?> = _activeRingState.asStateFlow()

        fun startPreview(
            context: Context,
            label: String = "",
            ringtoneUri: String = "",
            ringtoneTitle: String = "",
            volume: Float = 0.85f,
            fadeInSeconds: Int = 15,
            vibrationEnabled: Boolean = true,
            vibrationPattern: String = VibrationPattern.STANDARD.name,
            snoozeMinutes: Int = 5
        ) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_START_PREVIEW
                putExtra(EXTRA_PREVIEW_LABEL, label)
                putExtra(EXTRA_PREVIEW_URI, ringtoneUri)
                putExtra(EXTRA_PREVIEW_TITLE, ringtoneTitle)
                putExtra(EXTRA_PREVIEW_VOLUME, volume)
                putExtra(EXTRA_PREVIEW_FADE_IN, fadeInSeconds)
                putExtra(EXTRA_PREVIEW_VIB_ENABLED, vibrationEnabled)
                putExtra(EXTRA_PREVIEW_VIB_PATTERN, vibrationPattern)
                putExtra(EXTRA_PREVIEW_SNOOZE_MIN, snoozeMinutes)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendDismiss(context: Context) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_DISMISS
            }
            context.startService(intent)
        }

        fun sendSnooze(context: Context) {
            val intent = Intent(context, AlarmRingService::class.java).apply {
                action = ACTION_SNOOZE
            }
            context.startService(intent)
        }
    }
}
