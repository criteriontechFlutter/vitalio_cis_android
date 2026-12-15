package com.critetiontech.ctvitalio.digidoctor.ui.prescription

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.Medicine
import com.critetiontech.ctvitalio.reminder.LocalMedicineReminder
import com.critetiontech.ctvitalio.reminder.LocalMedicineReminders
import com.critetiontech.ctvitalio.ui.components.AppTimePickerDialog
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Sets a device-only reminder for one prescribed medicine: its times (pre-set from OD/BD/TDS/QID)
 * and how many days (pre-set from the prescribed duration). The HIS medicine has no Vitalio
 * medicine id, so the server's reminder can't take it; see [LocalMedicineReminder].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RxReminderSheet(
    medicine: Medicine,
    onDismiss: () -> Unit,
    /** After saving or removing; [saved] is false when the reminder was removed. */
    onDone: (saved: Boolean) -> Unit,
) {
    val colors = LocalMyColorScheme.current
    val context = LocalContext.current
    val existing = remember(medicine.name) { LocalMedicineReminders.find(context, medicine.name) }

    var times by remember {
        mutableStateOf(existing?.localTimes() ?: defaultTimes(medicine.dosesPerDay))
    }
    val prescribedDays = medicine.durationDays
    var ongoing by remember {
        mutableStateOf(if (existing != null) existing.endDate == null else prescribedDays == null)
    }
    var days by remember {
        mutableIntStateOf(existing?.let { daysLeft(it) } ?: prescribedDays ?: 7)
    }
    // Index being edited; times.size means a new time
    var pickerFor by remember { mutableStateOf<Int?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.dashboardContainerColor,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
        ) {
            Text(stringResource(R.string.dd_rem_title), color = colors.textGreyColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(medicine.name, color = colors.textDarkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            val line = listOf(medicine.form, medicine.frequency, medicine.remark).filter { it.isNotBlank() }.joinToString(" · ")
            if (line.isNotBlank()) Text(line, color = colors.textGreyColor, fontSize = 13.sp)

            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.dd_rem_times), color = colors.textDarkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                times.forEachIndexed { i, time ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.primaryBlueColor.copy(alpha = 0.12f))
                            .bounceClick { pickerFor = i }
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Text(formatTime(time), color = colors.primaryBlueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.dd_rem_remove_time),
                            tint = colors.primaryBlueColor,
                            modifier = Modifier.size(18.dp).clip(CircleShape).bounceClick { times = times - time },
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, colors.primaryBlueColor.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .bounceClick { pickerFor = times.size }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.dd_rem_add_time), color = colors.primaryBlueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dd_rem_ongoing), color = colors.textDarkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.dd_rem_ongoing_hint), color = colors.textGreyColor, fontSize = 12.sp)
                }
                Switch(checked = ongoing, onCheckedChange = { ongoing = it })
            }
            if (!ongoing) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.dd_rem_days), color = colors.textDarkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    StepButton(Icons.Rounded.Remove, enabled = days > 1) { days -= 1 }
                    Text(
                        pluralStringResource(R.plurals.dd_rem_day_count, days, days),
                        color = colors.textDarkColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(84.dp),
                    )
                    StepButton(Icons.Rounded.Add, enabled = days < 365) { days += 1 }
                }
                Spacer(Modifier.height(4.dp))
                val lastDay = LocalDate.now().plusDays(days - 1L)
                Text(
                    stringResource(R.string.dd_rem_until, lastDay.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))),
                    color = colors.textGreyColor,
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.dd_rem_device_only), color = colors.textGreyColor, fontSize = 12.sp)

            Spacer(Modifier.height(18.dp))
            val canSave = times.isNotEmpty()
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (canSave) colors.primaryBlueColor else colors.primaryBlueColor.copy(alpha = 0.4f))
                    .bounceClick {
                        if (!canSave) return@bounceClick
                        val today = LocalDate.now()
                        LocalMedicineReminders.save(
                            context,
                            LocalMedicineReminder(
                                name = medicine.name,
                                dose = medicine.form,
                                instructions = listOf(medicine.frequency, medicine.remark).filter { it.isNotBlank() }.joinToString(" · "),
                                times = times.sorted().map { it.toString() },
                                startDate = today.toString(),
                                endDate = if (ongoing) null else today.plusDays(days - 1L).toString(),
                            ),
                        )
                        onDone(true)
                    },
            ) {
                Text(stringResource(R.string.dd_rem_save), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            if (existing != null) {
                Spacer(Modifier.height(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .bounceClick {
                            LocalMedicineReminders.remove(context, medicine.name)
                            onDone(false)
                        },
                ) {
                    Text(stringResource(R.string.dd_rem_delete), color = Color(0xFFE53935), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    pickerFor?.let { index ->
        val initial = times.getOrNull(index) ?: LocalTime.of(9, 0)
        AppTimePickerDialog(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            onDismiss = { pickerFor = null },
            onConfirm = { h, m ->
                val picked = LocalTime.of(h, m)
                times = (times.toMutableList().apply { if (index < size) set(index, picked) else add(picked) })
                    .distinct().sorted()
                pickerFor = null
            },
        )
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.primaryBlueColor.copy(alpha = if (enabled) 0.12f else 0.05f))
            .bounceClick { if (enabled) onClick() },
    ) {
        Icon(icon, contentDescription = null, tint = colors.primaryBlueColor.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(18.dp))
    }
}

private fun formatTime(time: LocalTime): String = time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

/** Usual times for 1–4 doses a day (the same as the app's other reminder form); none when unclear, e.g. SOS. */
internal fun defaultTimes(dosesPerDay: Int): List<LocalTime> = when (dosesPerDay) {
    1 -> listOf(9)
    2 -> listOf(9, 21)
    3 -> listOf(8, 14, 20)
    4 -> listOf(8, 12, 16, 20)
    else -> if (dosesPerDay > 4) List(dosesPerDay) { 6 + it * 16 / (dosesPerDay - 1) } else emptyList()
}.map { LocalTime.of(it, 0) }

/** Days still to go for a reminder with an end date, today included. */
private fun daysLeft(reminder: LocalMedicineReminder): Int? {
    val end = reminder.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    return (java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), end) + 1).toInt().coerceIn(1, 365)
}
