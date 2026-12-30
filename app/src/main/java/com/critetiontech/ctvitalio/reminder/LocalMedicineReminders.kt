package com.critetiontech.ctvitalio.reminder

import android.content.Context
import com.critetiontech.ctvitalio.data.local.SecureStore
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.utils.AppGson
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.absoluteValue

/**
 * A reminder kept on this device only, for a medicine the server's medicine master doesn't know
 * (e.g. one from a Digi Doctor HIS prescription, which has no Vitalio medicine id to save with).
 *
 * It rings through the same alarms as server reminders, but nothing about it reaches the server:
 * no adherence, and it is lost with the app's data.
 */
data class LocalMedicineReminder(
    val name: String,
    /** e.g. "Tablet · 650 mg"; shown under the name in the alarm. */
    val dose: String = "",
    val instructions: String = "",
    /** "HH:mm", sorted. */
    val times: List<String> = emptyList(),
    /** "yyyy-MM-dd". */
    val startDate: String = LocalDate.now().toString(),
    /** Last day it rings, "yyyy-MM-dd"; null keeps it going until removed. */
    val endDate: String? = null,
) {
    /** Same medicine name = same reminder; also the base of its doses' ids. */
    val id: String get() = name.trim().lowercase()

    fun localTimes(): List<LocalTime> = times.mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }.sorted()

    fun isActiveOn(date: LocalDate): Boolean {
        val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return false
        val end = endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return !date.isBefore(start) && (end == null || !date.isAfter(end))
    }

    /** True once its last day has gone by. */
    fun isFinished(today: LocalDate = LocalDate.now()): Boolean =
        endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.isBefore(today) == true

    /** This reminder's doses on [dates], as the alarm scheduler takes them. */
    fun doses(dates: List<LocalDate>): List<ReminderDose> {
        val intakeId = ReminderDose.localIntakeId(id)
        return dates.filter { isActiveOn(it) }.flatMap { date ->
            localTimes().map { time ->
                ReminderDose(
                    intakeId = intakeId,
                    medicineName = name.trim(),
                    dose = dose,
                    instructions = instructions,
                    scheduledDateTime = date.atTime(time).toString(),
                )
            }
        }
    }
}

/** Device-only medicine reminders, kept per patient so switching member doesn't mix them. */
object LocalMedicineReminders {

    private const val PREFS = "local_medicine_reminders"
    private val listType = object : TypeToken<List<LocalMedicineReminder>>() {}.type

    private fun key(): String? = AppDependencies.prefs.getPatient()?.pid?.let { "reminders_$it" }

    fun all(context: Context): List<LocalMedicineReminder> {
        val key = key() ?: return emptyList()
        val json = SecureStore.prefs(context, PREFS).getString(key, null) ?: return emptyList()
        return runCatching { AppGson.fromJson<List<LocalMedicineReminder>>(json, listType) }.getOrNull().orEmpty()
    }

    fun find(context: Context, name: String): LocalMedicineReminder? =
        all(context).firstOrNull { it.id == name.trim().lowercase() }

    /** Adds or replaces the reminder for that medicine, then re-arms the alarms. */
    fun save(context: Context, reminder: LocalMedicineReminder) {
        write(context, all(context).filterNot { it.id == reminder.id } + reminder)
        MedicineReminderScheduler.refreshLocalReminders(context)
    }

    fun remove(context: Context, name: String) {
        val id = name.trim().lowercase()
        write(context, all(context).filterNot { it.id == id })
        MedicineReminderScheduler.refreshLocalReminders(context)
    }

    /** Today's and tomorrow's doses of every reminder, for the alarm scheduler. */
    fun upcomingDoses(context: Context, today: LocalDate = LocalDate.now()): List<ReminderDose> {
        val dates = listOf(today, today.plusDays(1))
        return all(context).flatMap { it.doses(dates) }
    }

    private fun write(context: Context, list: List<LocalMedicineReminder>) {
        val key = key() ?: return
        // Reminders past their last day are dropped as the list is saved
        val kept = list.filterNot { it.isFinished() }
        SecureStore.prefs(context, PREFS).edit()
            .putString(key, AppGson.toJson(kept, listType))
            .apply()
    }

    /** A stable id for [reminderId]'s doses, below every server id and the test alarm's. */
    internal fun intakeIdFor(reminderId: String): Int =
        -(ReminderDose.LOCAL_ID_BASE + (reminderId.hashCode().toLong().absoluteValue % 1_000_000_000L).toInt())
}
