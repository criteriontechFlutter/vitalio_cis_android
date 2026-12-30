package com.critetiontech.ctvitalio.utils

import android.app.Application
import android.content.Context
import com.critetiontech.ctvitalio.healthconnect.WearableSync
import com.critetiontech.ctvitalio.reminder.HealthNudges
import com.critetiontech.ctvitalio.omron.OmronManager
import com.critetiontech.ctvitalio.reminder.MedicineAlarmNotifier
import com.critetiontech.ctvitalio.voice.AppVoiceBackend
import com.critetiontech.ctvitalio.voice.VoiceCore
import com.critetiontech.ctvitalio.watch.WatchSessionSync

// @HiltAndroidApp annotation is ready but requires a Hilt-compatible build configuration.
// Will be re-enabled once Hilt annotation processing is unblocked (Kotlin 2.1.0 + AGP 8.11.0 compatibility).
class MyApplication : Application() {

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(LocaleHelper.wrap(base))
    }

    companion object {
        lateinit var appContext: Context
            private set
    }

    override fun onCreate() {
        super.onCreate()
        appContext = applicationContext
        com.critetiontech.ctvitalio.config.FeatureFlags.init()
        MedicineAlarmNotifier.ensureChannels(this)
        HealthNudges.ensureChannel(this)
        HealthNudges.schedule(this)
        com.critetiontech.ctvitalio.data.offline.OfflineOutbox.requestSync(this)
        WearableSync.schedule(this)
        OmronManager.init(this)
        VoiceCore.backend = AppVoiceBackend
        WatchSessionSync.start(this)
        // Older releases logged nearby Bluetooth devices here
        if (!com.critetiontech.ctvitalio.BuildConfig.DEBUG) java.io.File(filesDir, "omron_diag.txt").delete()
    }
}
