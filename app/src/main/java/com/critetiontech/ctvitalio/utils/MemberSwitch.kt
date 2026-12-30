package com.critetiontech.ctvitalio.utils

import com.critetiontech.ctvitalio.model.Patient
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
        // Switching drops the saved data of the current member; offline that leaves both members
        // with empty screens until the network returns, so wait for it.
        val online = NetworkUtils.isConnected(app) &&
            com.critetiontech.ctvitalio.network.ServerReachability.reachable.value
        if (!online) {
            android.widget.Toast.makeText(app, app.getString(com.critetiontech.ctvitalio.R.string.offline_switch_member), android.widget.Toast.LENGTH_LONG).show()
            return
        }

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
