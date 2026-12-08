package com.critetiontech.ctvitalio.utils

import android.content.Context
import android.content.Intent
import com.critetiontech.ctvitalio.reminder.AppointmentReminders
import com.critetiontech.ctvitalio.reminder.MedicineReminderScheduler

/**
 * Switches the signed-in patient to another member linked to the same mobile number.
 * The OTP proved ownership of the number at login, so no new OTP is asked for.
 */
object MemberSwitch {

    /** Members to offer; empty or a single member means there's nothing to switch to. */
    fun members(context: Context): List<Patient> = PrefsManager(context).getLinkedMembers()

    /**
     * Makes [member] the current patient: drops the previous patient's cached data, re-arms
     * reminders for the new one, then restarts the app's screens so every ViewModel and cached
     * list is rebuilt for them (the activity-scoped ViewModels outlive a plain navigation).
     */
    fun switchTo(context: Context, member: Patient) {
        val app = context.applicationContext
        val prefs = PrefsManager(app)
        val current = prefs.getPatient()
        if (current?.uhId == member.uhId) return

        // Keep the outgoing patient's latest local copy (photo, edits) for switching back
        val members = prefs.getLinkedMembers().map { if (current != null && it.uhId == current.uhId) current else it }
        prefs.saveLinkedMembers(members)
        val target = members.firstOrNull { it.uhId == member.uhId } ?: member

        prefs.clearPatientScopedData()
        prefs.savePatient(target)

        MedicineReminderScheduler.requestSync(app)
        AppointmentReminders.requestSync(app)

        val launch = app.packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        app.startActivity(Intent.makeRestartActivityTask(launch.component))
    }
}
