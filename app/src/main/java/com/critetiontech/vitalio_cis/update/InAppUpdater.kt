package com.critetiontech.ctvitalio.update

import android.app.Activity
import android.content.SharedPreferences
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.edit
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Google Play in-app updates. A normal release is offered as a "flexible" update: Play asks, downloads
 * in the background while the patient keeps using the app, then [readyToInstall] shows a Restart bar.
 * A release published with update priority 4 or 5 (Play Developer API) uses Play's full-screen flow.
 *
 * Does nothing useful for builds not known to Play (sideloaded, no Play Store): the check just fails
 * and is logged.
 */
class InAppUpdater(
    private val manager: AppUpdateManager,
    private val prefs: SharedPreferences,
    private val launcher: ActivityResultLauncher<IntentSenderRequest>,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _readyToInstall = MutableStateFlow(false)
    /** An update is downloaded; [install] restarts the app into it. */
    val readyToInstall: StateFlow<Boolean> = _readyToInstall

    private var restartHidden = false
    private var askedType: Int? = null

    private val listener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADED -> showRestart()
            InstallStatus.FAILED -> Log.e(TAG, "update failed: ${state.installErrorCode()}")
            else -> Unit
        }
    }

    init { manager.registerListener(listener) }

    fun release() = manager.unregisterListener(listener)

    /** Call whenever the app comes to the foreground. */
    fun check() {
        manager.appUpdateInfo
            .addOnSuccessListener(::onInfo)
            .addOnFailureListener { Log.w(TAG, "update check failed: ${it.message}") }
    }

    private fun onInfo(info: AppUpdateInfo) {
        val action = decide(
            availability = info.updateAvailability(),
            downloaded = info.installStatus() == InstallStatus.DOWNLOADED,
            priority = info.updatePriority(),
            flexibleAllowed = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
            immediateAllowed = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
            askedAlready = askedType != null,
            sinceDeclined = now() - prefs.getLong(KEY_DECLINED_AT, 0L),
        )
        Log.d(TAG, "availability=${info.updateAvailability()} version=${info.availableVersionCode()} → $action")
        when (action) {
            Action.NONE -> Unit
            Action.SHOW_RESTART -> showRestart()
            Action.ASK_FLEXIBLE -> start(info, AppUpdateType.FLEXIBLE)
            Action.ASK_IMMEDIATE -> start(info, AppUpdateType.IMMEDIATE)
        }
    }

    private fun start(info: AppUpdateInfo, type: Int) {
        askedType = type
        runCatching { manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(type)) }
            .onFailure { Log.e(TAG, "couldn't open the update prompt: ${it.message}") }
    }

    /** Play's prompt closed. "No thanks" on a normal update isn't asked again for [ASK_AGAIN_MS]. */
    fun onPromptResult(resultCode: Int) {
        if (resultCode == Activity.RESULT_CANCELED && askedType == AppUpdateType.FLEXIBLE) {
            prefs.edit { putLong(KEY_DECLINED_AT, now()) }
        }
    }

    private fun showRestart() { if (!restartHidden) _readyToInstall.value = true }

    /** "Later" on the Restart bar: hidden until the app is next started. */
    fun hideRestart() {
        restartHidden = true
        _readyToInstall.value = false
    }

    fun install() {
        manager.completeUpdate().addOnFailureListener { Log.e(TAG, "install failed: ${it.message}") }
    }

    enum class Action { NONE, SHOW_RESTART, ASK_FLEXIBLE, ASK_IMMEDIATE }

    companion object {
        private const val TAG = "InAppUpdater"
        const val PREFS = "in_app_update"
        const val KEY_DECLINED_AT = "declined_at"
        const val ASK_AGAIN_MS = 24 * 60 * 60 * 1000L
        const val URGENT_PRIORITY = 4

        fun decide(
            availability: Int,
            downloaded: Boolean,
            priority: Int,
            flexibleAllowed: Boolean,
            immediateAllowed: Boolean,
            askedAlready: Boolean,
            sinceDeclined: Long,
        ): Action = when {
            downloaded -> Action.SHOW_RESTART
            // A full-screen update the user left half way: Play requires the app to bring it back.
            availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS ->
                if (priority >= URGENT_PRIORITY && immediateAllowed) Action.ASK_IMMEDIATE else Action.NONE
            availability != UpdateAvailability.UPDATE_AVAILABLE || askedAlready -> Action.NONE
            priority >= URGENT_PRIORITY && immediateAllowed -> Action.ASK_IMMEDIATE
            // A clock set back makes this negative: ask rather than stay quiet for ever.
            sinceDeclined in 0 until ASK_AGAIN_MS -> Action.NONE
            flexibleAllowed -> Action.ASK_FLEXIBLE
            else -> Action.NONE
        }
    }
}
