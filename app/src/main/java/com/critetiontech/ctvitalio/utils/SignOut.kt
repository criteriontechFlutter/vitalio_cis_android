package com.critetiontech.ctvitalio.utils

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import coil.imageLoader
import com.critetiontech.ctvitalio.data.remote.auth.SessionTokens
import com.critetiontech.ctvitalio.data.repository.ChatRepositoryImpl
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.reminder.AppointmentReminders
import com.critetiontech.ctvitalio.reminder.MedicineReminderScheduler
import com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/** Signs the patient out: tells the server, then removes their data from the phone. */
object SignOut {

    private const val TAG = "SignOut"
    // Outlives the screen that signed out, so the server call isn't cut off with it.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Works offline too; the server is then not told, and pushes are ignored while nobody is signed in. */
    fun run(context: Context) {
        val app = context.applicationContext
        val prefs = PrefsManager(app)
        // Read before clearing. The server knows this phone under the member who entered the OTP.
        val uhid = prefs.getLoginUhid() ?: prefs.getPatient()?.uhId
        val savedToken = prefs.getDeviceToken()
        val tokens = SessionTokens.get()

        clearPatientData(app)
        scope.launch { clearCachedFiles(app) }
        SubscriptionGate.reset()
        // Patient is gone, so these cancel every medicine and appointment alarm.
        MedicineReminderScheduler.requestSync(app)
        AppointmentReminders.requestSync(app)

        if (!uhid.isNullOrBlank()) scope.launch {
            val token = savedToken?.takeIf { it.isNotBlank() } ?: resolveDeviceToken(app)
            val result = AppDependencies.logout()(uhid, token, tokens)
            if (result is DomainResult.Error) Log.w(TAG, "server logout failed: ${result.exception.message}")
        }
    }

    /**
     * Removes what the app saved about the patient. Two things stay, encrypted, because they exist
     * nowhere else: logs still waiting to upload, and medicine reminders made on this phone.
     */
    fun clearPatientData(context: Context) {
        PrefsManager(context).clearAll()
        SessionTokens.set(null)
        context.getSharedPreferences(ChatRepositoryImpl.GROUP_PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSystemService(NotificationManager::class.java)?.cancelAll()
    }

    /** Deletes photos, reports and prescriptions picked for upload or sharing, and downloaded images. */
    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearCachedFiles(context: Context) {
        runCatching {
            context.cacheDir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
            File(context.cacheDir, "shared").deleteRecursively()
            context.imageLoader.memoryCache?.clear()
            context.imageLoader.diskCache?.clear()
        }.onFailure { Log.w(TAG, "could not clear cached files", it) }
    }
}
