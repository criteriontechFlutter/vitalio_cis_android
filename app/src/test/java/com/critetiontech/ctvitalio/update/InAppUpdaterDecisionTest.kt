package com.critetiontech.ctvitalio.update

import com.critetiontech.ctvitalio.update.InAppUpdater.Action
import com.google.android.play.core.install.model.UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
import com.google.android.play.core.install.model.UpdateAvailability.UPDATE_AVAILABLE
import com.google.android.play.core.install.model.UpdateAvailability.UPDATE_NOT_AVAILABLE
import org.junit.Assert.assertEquals
import org.junit.Test

class InAppUpdaterDecisionTest {
    private val long = Long.MAX_VALUE

    private fun decide(
        availability: Int = UPDATE_AVAILABLE, downloaded: Boolean = false, priority: Int = 0,
        flexible: Boolean = true, immediate: Boolean = true, asked: Boolean = false, sinceDeclined: Long = long,
    ) = InAppUpdater.decide(availability, downloaded, priority, flexible, immediate, asked, sinceDeclined)

    @Test fun `no update means nothing`() = assertEquals(Action.NONE, decide(UPDATE_NOT_AVAILABLE))
    @Test fun `a normal update is flexible`() = assertEquals(Action.ASK_FLEXIBLE, decide())
    @Test fun `an urgent update is full screen`() = assertEquals(Action.ASK_IMMEDIATE, decide(priority = 4))
    @Test fun `asked once per start`() = assertEquals(Action.NONE, decide(asked = true))
    @Test fun `declined is not asked again within a day`() {
        assertEquals(Action.NONE, decide(sinceDeclined = InAppUpdater.ASK_AGAIN_MS - 1))
        assertEquals(Action.ASK_FLEXIBLE, decide(sinceDeclined = InAppUpdater.ASK_AGAIN_MS))
        assertEquals(Action.ASK_FLEXIBLE, decide(sinceDeclined = -1))
    }
    @Test fun `an urgent update ignores an earlier no`() =
        assertEquals(Action.ASK_IMMEDIATE, decide(priority = 5, sinceDeclined = 0))
    @Test fun `a downloaded update offers restart even if asked`() =
        assertEquals(Action.SHOW_RESTART, decide(downloaded = true, asked = true))
    @Test fun `an interrupted full screen update resumes`() =
        assertEquals(Action.ASK_IMMEDIATE, decide(DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS, priority = 5, asked = true))
    @Test fun `a background download in progress is left alone`() =
        assertEquals(Action.NONE, decide(DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS, asked = true))
}
