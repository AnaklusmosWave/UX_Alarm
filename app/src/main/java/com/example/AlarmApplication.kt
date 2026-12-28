package com.example

import android.app.Application
import com.example.alarm.AlarmNotificationChannels
import com.example.alarm.RingtonePreviewPlayer
import com.example.data.AlarmRepository
import com.example.data.AppDatabase
import com.example.data.SettingsDataStore

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val alarmRepository: AlarmRepository by lazy {
        AlarmRepository(
            context = application,
            alarmDao = database.alarmDao(),
            settingsDataStore = settingsDataStore
        )
    }
    val previewPlayer: RingtonePreviewPlayer by lazy { RingtonePreviewPlayer(application) }
}

class AlarmApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AlarmNotificationChannels.ensureChannels(this)
        container = AppContainer(this)
    }
}
