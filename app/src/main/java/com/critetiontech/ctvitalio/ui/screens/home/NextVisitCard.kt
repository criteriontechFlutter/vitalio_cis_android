package com.critetiontech.ctvitalio.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.model.PatientVisitInfo
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.theme.AppTextStyles
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val OverdueAmber = Color(0xFFD97706)

/** "2026-12-09T00:00:00" → 2026-12-09; null when unreadable. */
internal fun parseNextVisitDate(raw: String?): LocalDate? =
    raw?.trim()?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** "Dengue, Typhoid" → ["Dengue", "Typhoid"]. */
internal fun splitDiagnosis(raw: String?): List<String> =
    raw.orEmpty().split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/**
 * Compact Home card with the next visit date and the diagnosis the hospital recorded.
 * Renders nothing when the dashboard sent neither.
 */
@Composable
fun NextVisitCard(info: PatientVisitInfo?, modifier: Modifier = Modifier) {
    val visitDate = parseNextVisitDate(info?.nextVisitDate)
    val diagnoses = splitDiagnosis(info?.diagnosis)
    if (visitDate == null && diagnoses.isEmpty()) return

    val colors = LocalMyColorScheme.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.dashboardContainerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (visitDate != null) {
            InfoRow(
                Icons.Rounded.EventAvailable,
                stringResource(R.string.home_next_visit),
                trailing = { RelativeBadge(visitDate) },
            ) {
                Text(
                    visitDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())),
                    style = AppTextStyles.style14BCB(),
                )
            }
        }
        if (visitDate != null && diagnoses.isNotEmpty()) {
            // Starts under the text, not the icon.
            HorizontalDivider(
                Modifier.padding(start = 44.dp, top = 10.dp, bottom = 10.dp),
                thickness = 0.5.dp,
                color = colors.borderGreyLightColor,
            )
        }
        if (diagnoses.isNotEmpty()) {
            InfoRow(Icons.Rounded.MedicalInformation, stringResource(R.string.home_diagnosis)) {
                Text(
                    diagnoses.joinToString("  ·  "),
                    style = AppTextStyles.style14BCN(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

/** Icon, small label over a value, and for the visit row a "In 7 days" badge on the right. */
@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    trailing: (@Composable () -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    val blue = LocalMyColorScheme.current.primaryBlueColor
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(blue.copy(alpha = 0.1f)),
        ) {
            Icon(icon, contentDescription = null, tint = blue, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = AppTextStyles.style12GCN())
            value()
        }
        trailing?.invoke()
    }
}

@Composable
private fun RelativeBadge(date: LocalDate) {
    val days = ChronoUnit.DAYS.between(LocalDate.now(), date)
    val text = when {
        days == 0L -> stringResource(R.string.home_visit_today)
        days == 1L -> stringResource(R.string.home_visit_tomorrow)
        days > 1L -> stringResource(R.string.home_visit_in_days, days.toInt())
        days == -1L -> stringResource(R.string.home_visit_yesterday)
        else -> stringResource(R.string.home_visit_days_ago, (-days).toInt())
    }
    // A past date means the follow-up was missed or not updated yet.
    val color = if (days < 0) OverdueAmber else LocalMyColorScheme.current.primaryBlueColor
    Text(
        text,
        style = AppTextStyles.style12BCB(color = color),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
