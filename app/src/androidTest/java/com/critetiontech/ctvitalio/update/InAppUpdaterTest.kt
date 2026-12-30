package com.critetiontech.ctvitalio.update

import android.app.Activity
import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityOptionsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.play.core.appupdate.testing.FakeAppUpdateManager
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The whole update flow on a device, against Google's fake Play Store. */
@RunWith(AndroidJUnit4::class)
class InAppUpdaterTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val context = inst.targetContext
    // Its own file, so the app's real "declined" note isn't touched.
    private val prefs = context.getSharedPreferences("in_app_update_test", Context.MODE_PRIVATE)
    private val fake = FakeAppUpdateManager(context)
    private var clock = 10 * InAppUpdater.ASK_AGAIN_MS

    private val launcher = object : ActivityResultLauncher<IntentSenderRequest>() {
        override val contract: ActivityResultContract<IntentSenderRequest, *> = ActivityResultContracts.StartIntentSenderForResult()
        override fun launch(input: IntentSenderRequest, options: ActivityOptionsCompat?) = Unit
        override fun unregister() = Unit
    }

    private fun updater(): InAppUpdater {
        lateinit var u: InAppUpdater
        inst.runOnMainSync { u = InAppUpdater(fake, prefs, launcher) { clock } }
        return u
    }

    private fun onMain(block: () -> Unit) {
        inst.runOnMainSync(block)
        inst.waitForIdleSync()
    }

    @Before fun clean() { prefs.edit().clear().commit() }
    @After fun cleanUp() { context.deleteSharedPreferences("in_app_update_test") }

    @Test fun noUpdate_noPrompt() {
        fake.setUpdateNotAvailable()
        val u = updater()
        onMain { u.check() }
        assertFalse(fake.isConfirmationDialogVisible)
    }

    @Test fun flexible_downloads_thenRestartInstalls() {
        fake.setUpdateAvailable(1000)
        val u = updater()
        onMain { u.check() }
        assertTrue(fake.isConfirmationDialogVisible)
        onMain { fake.userAcceptsUpdate(); fake.downloadStarts() }
        assertFalse(u.readyToInstall.value)
        onMain { fake.downloadCompletes() }
        assertTrue(u.readyToInstall.value)
        onMain { u.install() }
        assertTrue(fake.isInstallSplashScreenVisible)
    }

    @Test fun declined_isAskedAgainNextDayOnly() {
        fake.setUpdateAvailable(1000)
        val first = updater()
        onMain { first.check() }
        onMain { fake.userRejectsUpdate(); first.onPromptResult(Activity.RESULT_CANCELED) }
        val sameDay = updater()
        onMain { sameDay.check() }
        assertFalse(fake.isConfirmationDialogVisible)
        clock += InAppUpdater.ASK_AGAIN_MS
        val nextDay = updater()
        onMain { nextDay.check() }
        assertTrue(fake.isConfirmationDialogVisible)
    }

    @Test fun urgent_isFullScreen() {
        fake.setUpdateAvailable(1000)
        fake.setUpdatePriority(5)
        val u = updater()
        onMain { u.check() }
        assertTrue(fake.isImmediateFlowVisible)
    }

    @Test fun later_hidesTheBarUntilNextStart() {
        fake.setUpdateAvailable(1000)
        val u = updater()
        onMain { u.check() }
        onMain { fake.userAcceptsUpdate(); fake.downloadStarts(); fake.downloadCompletes() }
        onMain { u.hideRestart(); u.check() }
        assertFalse(u.readyToInstall.value)
        val next = updater()
        onMain { next.check() }
        assertTrue(next.readyToInstall.value)
    }
}
