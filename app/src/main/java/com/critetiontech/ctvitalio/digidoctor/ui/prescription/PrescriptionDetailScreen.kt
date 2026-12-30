package com.critetiontech.ctvitalio.digidoctor.ui.prescription

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.Routes
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.config.rememberFeatureFlags
import com.critetiontech.ctvitalio.digidoctor.domain.model.ClinicalNotes
import com.critetiontech.ctvitalio.digidoctor.domain.model.DietAdvice
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus
import com.critetiontech.ctvitalio.digidoctor.domain.model.Medicine
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionDetails
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalReading
import com.critetiontech.ctvitalio.digidoctor.domain.model.VitalType
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.DateLine
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.InvestigationCard
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.ListPadding
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.color
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.LoadStateContent
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.formatBillDate
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController
import android.widget.Toast
import com.critetiontech.ctvitalio.reminder.AlarmSetup
import com.critetiontech.ctvitalio.reminder.LocalMedicineReminders
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** One visit's prescription: vitals, medicines, the doctor's notes and diet advice. */
@Composable
fun PrescriptionDetailScreen(
    visitId: Long,
    date: String,
    doctor: String,
    department: String,
    viewModel: PrescriptionDetailViewModel = viewModel(),
) {
    val colors = LocalMyColorScheme.current
    val navController = LocalNavController.current
    // Reminders live in Vitalio's medicine module; no button when that module is switched off
    val canRemind = rememberFeatureFlags()[AppFeature.MEDICINE] != false
    val context = LocalContext.current
    // Adult ranges decide which vitals are normal; for a child pulse and BP aren't judged
    val adult = remember { isAdult(PrefsManager(context).getPatient()?.dob) }
    LaunchedEffect(visitId) { viewModel.load(visitId) }
    val state by viewModel.details.collectAsState()
    // HIS medicines aren't in Vitalio's medicine master, so their reminders are kept on the device
    var reminderFor by remember { mutableStateOf<Medicine?>(null) }
    var reminders by remember { mutableStateOf(LocalMedicineReminders.all(context)) }

    CommonAppBar(title = stringResource(R.string.dd_rx_detail_title)) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            LoadStateContent(
                state,
                isEmpty = { it.isEmpty() },
                emptyMessage = stringResource(R.string.dd_rx_detail_empty),
                onRetry = viewModel::retry,
            ) { details ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item { VisitHeader(date, doctor, department) }
                    if (details.vitals.isNotEmpty()) item { VitalsCard(details.vitals, adult) }
                    if (details.medicines.isNotEmpty()) item {
                        MedicinesCard(
                            details.medicines,
                            onAddReminder = if (canRemind) { med -> reminderFor = med } else null,
                            reminderTimes = { med ->
                                reminders.firstOrNull { it.id == med.name.trim().lowercase() }?.localTimes().orEmpty()
                            },
                        )
                    }
                    if (details.notes.isNotEmpty()) item { NotesCard(details.notes) }
                    details.diet?.let { item { DietCard(it) } }
                }
            }
        }
    }

    reminderFor?.let { med ->
        RxReminderSheet(
            medicine = med,
            onDismiss = { reminderFor = null },
            onDone = { saved ->
                reminderFor = null
                reminders = LocalMedicineReminders.all(context)
                if (saved && !AlarmSetup.isComplete(context)) {
                    // Without notifications / exact alarms it would never ring: send them to the setup screen
                    Toast.makeText(context, context.getString(R.string.dd_rem_saved_setup), Toast.LENGTH_LONG).show()
                    navController.navigate(Routes.MEDICINE_REMINDER_SETTINGS)
                } else {
                    val msg = if (saved) R.string.dd_rem_saved else R.string.dd_rem_removed
                    Toast.makeText(context, context.getString(msg), Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

private fun PrescriptionDetails.isEmpty() =
    vitals.isEmpty() && notes.isEmpty() && medicines.isEmpty() && diet == null

/** 18 or older from a "yyyy-MM-dd…" or "dd/MM/yyyy" birth date; an unreadable one counts as adult. */
internal fun isAdult(dob: String?, today: LocalDate = LocalDate.now()): Boolean {
    val raw = dob?.trim().orEmpty()
    val born = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()
        ?: runCatching { LocalDate.parse(raw.take(10), DateTimeFormatter.ofPattern("dd/MM/yyyy")) }.getOrNull()
        ?: return true
    return !born.plusYears(18).isAfter(today)
}

@Composable
private fun VisitHeader(date: String, doctor: String, department: String) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        Text(
            doctor.ifBlank { stringResource(R.string.dd_rx_doctor_unknown) },
            color = colors.textDarkColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        if (department.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(department, color = colors.primaryBlueColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
        if (date.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            DateLine(formatBillDate(date))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val colors = LocalMyColorScheme.current
    Text(text, color = colors.textDarkColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun VitalsCard(vitals: List<VitalReading>, adult: Boolean) {
    InvestigationCard {
        SectionTitle(stringResource(R.string.dd_rx_vitals))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            vitals.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { VitalTile(it, adult, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun VitalTile(vital: VitalReading, adult: Boolean, modifier: Modifier) {
    val colors = LocalMyColorScheme.current
    val status = vital.status(adult)
    val (label, unit) = when (vital.type) {
        VitalType.BP -> R.string.dd_rx_vital_bp to "mmHg"
        VitalType.PULSE -> R.string.dd_rx_vital_pulse to "/min"
        VitalType.TEMPERATURE -> R.string.dd_rx_vital_temp to if (vital.isCelsius) "°C" else "°F"
        VitalType.RBS -> R.string.dd_rx_vital_rbs to "mg/dL"
        VitalType.WEIGHT -> R.string.dd_rx_vital_weight to "kg"
        VitalType.HEIGHT -> R.string.dd_rx_vital_height to "cm"
        VitalType.EYE_PRESSURE_RIGHT -> R.string.dd_rx_vital_iop_right to "mmHg"
        VitalType.EYE_PRESSURE_LEFT -> R.string.dd_rx_vital_iop_left to "mmHg"
    }
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.dashboardBackgroundColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(stringResource(label), color = colors.textGreyColor, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(vital.value, color = status.color(colors.textDarkColor), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text(unit, color = colors.textGreyColor, fontSize = 12.sp, modifier = Modifier.padding(bottom = 2.dp))
        }
        // Said in words too, not by colour alone
        if (status != HealthStatus.UNKNOWN) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(status.color(colors.textGreyColor), CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(if (status == HealthStatus.NORMAL) R.string.dd_rx_vital_normal else R.string.dd_inv_abnormal),
                    color = status.color(colors.textGreyColor),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MedicinesCard(
    medicines: List<Medicine>,
    onAddReminder: ((Medicine) -> Unit)?,
    /** The device-only reminder's times for a medicine; empty when it has none. */
    reminderTimes: (Medicine) -> List<LocalTime>,
) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        SectionTitle(stringResource(R.string.dd_rx_medicines))
        medicines.forEachIndexed { i, med ->
            if (i > 0) HorizontalDivider(color = colors.borderGreyLightColor.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 12.dp))
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primaryBlueColor.copy(alpha = 0.12f)),
                ) {
                    Icon(Icons.Rounded.Medication, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(med.name, color = colors.textDarkColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (med.form.isNotBlank()) Text(med.form, color = colors.textGreyColor, fontSize = 13.sp)
                    val schedule = listOfNotNull(
                        med.frequency.takeIf { it.isNotBlank() },
                        med.duration.takeIf { it.isNotBlank() }?.let { stringResource(R.string.dd_rx_duration, it) },
                    ).joinToString(" · ")
                    if (schedule.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            schedule,
                            color = colors.primaryBlueColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.primaryBlueColor.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (med.remark.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(med.remark, color = colors.textGreyColor, fontSize = 13.sp)
                    }
                    if (onAddReminder != null) {
                        val times = reminderTimes(med)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, colors.primaryBlueColor.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .bounceClick { onAddReminder(med) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = colors.primaryBlueColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (times.isEmpty()) stringResource(R.string.dd_rx_add_reminder)
                                else stringResource(
                                    R.string.dd_rem_set_at,
                                    times.joinToString(", ") { it.format(DateTimeFormatter.ofPattern("h:mm a", java.util.Locale.getDefault())) },
                                ),
                                color = colors.primaryBlueColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesCard(notes: List<ClinicalNotes>) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        SectionTitle(stringResource(R.string.dd_rx_clinical_notes))
        notes.forEachIndexed { i, group ->
            if (i > 0) Spacer(Modifier.height(14.dp))
            Text(notesHeading(group.kind), color = colors.textGreyColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            group.items.forEach { Bullet(it) }
        }
    }
}

@Composable
private fun notesHeading(kind: String): String = when (kind) {
    "symptomsDetails" -> stringResource(R.string.dd_rx_notes_symptoms)
    "patientHistory" -> stringResource(R.string.dd_rx_notes_history)
    "physicalExamination" -> stringResource(R.string.dd_rx_notes_examination)
    "diagnosisDetails" -> stringResource(R.string.dd_rx_notes_diagnosis)
    // Any other group: "treatmentDetails" → "Treatment details".
    else -> kind.replace(Regex("([a-z])([A-Z])"), "$1 $2").lowercase().replaceFirstChar { it.uppercase() }
        .ifBlank { stringResource(R.string.dd_rx_notes_other) }
}

@Composable
private fun ColumnScope.Bullet(text: String) {
    val colors = LocalMyColorScheme.current
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 8.dp).size(6.dp).background(colors.primaryBlueColor, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(text, color = colors.textDarkColor, fontSize = 15.sp)
    }
}

@Composable
private fun DietCard(diet: DietAdvice) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        SectionTitle(stringResource(R.string.dd_rx_diet))
        listOf(
            R.string.dd_rx_diet_recommended to diet.recommended,
            R.string.dd_rx_diet_avoid to diet.avoid,
            R.string.dd_rx_diet_other to diet.other,
        ).filter { it.second.isNotBlank() }.forEachIndexed { i, (label, text) ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            Text(stringResource(label), color = colors.textGreyColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(text, color = colors.textDarkColor, fontSize = 15.sp)
        }
    }
}
