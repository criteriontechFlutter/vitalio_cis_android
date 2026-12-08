package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Green and red mean a result's status only: normal or out of range. Everything else (lists,
// categories, headers) stays in the app's neutral blue so colour never suggests a result.
internal val NormalGreen = Color(0xFF16A34A)
internal val AbnormalRed = Color(0xFFDC2626)

internal val CardShape = RoundedCornerShape(24.dp)

/** Green for normal, red for out of range, [neutral] when there's no range to judge by. */
internal fun HealthStatus.color(neutral: Color): Color = when (this) {
    HealthStatus.NORMAL -> NormalGreen
    HealthStatus.ABNORMAL -> AbnormalRed
    HealthStatus.UNKNOWN -> neutral
}

internal fun InvestigationTab.icon(): ImageVector = when (this) {
    InvestigationTab.LAB -> Icons.Rounded.Science
    InvestigationTab.RADIOLOGY -> Icons.Rounded.MonitorHeart
    InvestigationTab.MICROBIOLOGY -> Icons.Rounded.Biotech
}

/** The tab a bill belongs to, from the server's type (2 = microbiology, 3/4 = radiology). */
internal fun InvestigationBill.tab(): InvestigationTab = when (type) {
    2 -> InvestigationTab.MICROBIOLOGY
    3, 4 -> InvestigationTab.RADIOLOGY
    else -> InvestigationTab.LAB
}

// ── Formatting ─────────────────────────────────────────────────────────────────

private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
private val dayMonthYearTime = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.getDefault())

/** "10/11/2025" → "10 Nov 2025"; anything else is shown as sent. */
internal fun formatBillDate(raw: String): String = runCatching {
    LocalDate.parse(raw.trim(), DateTimeFormatter.ofPattern("dd/MM/yyyy")).format(dayMonthYear)
}.getOrDefault(raw)

/** "2025-11-10T10:33:00" → "10 Nov 2025, 10:33 AM"; midnight drops the time. */
internal fun formatIsoDateTime(raw: String): String = runCatching {
    val t = LocalDateTime.parse(raw.trim().substringBefore('.'))
    if (t.hour == 0 && t.minute == 0) t.format(dayMonthYear) else t.format(dayMonthYearTime)
}.getOrDefault(raw)

/** Server HTML (results, remarks) as plain text: tags and &nbsp; runs gone, blank lines collapsed. */
internal fun htmlToText(html: String): String {
    if (html.isBlank()) return ""
    val text = if ('<' in html || '&' in html) {
        HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
    } else html
    return text.replace(' ', ' ')
        .lines()
        .map { it.replace(Regex(" {2,}"), " ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}

// ── Building blocks ───────────────────────────────────────────────────────────

/** A white rounded card, as used across the app's report screens. */
@Composable
internal fun InvestigationCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalMyColorScheme.current
    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .shadow(3.dp, CardShape, ambientColor = Color(0x14000000), spotColor = Color(0x14000000))
            .clip(CardShape)
            .background(colors.dashboardContainerColor)
            .then(if (onClick != null) Modifier.bounceClick(onClick = onClick) else Modifier)
            .padding(18.dp),
        content = content,
    )
}

/** Coloured category pill: "● BIOCHEMISTRY". */
@Composable
internal fun CategoryPill(text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun DateLine(text: String) {
    val colors = LocalMyColorScheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.textGreyColor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = colors.textGreyColor, fontSize = 14.sp)
    }
}

/** A row of a report list: category, test names, date, report number. */
@Composable
internal fun BillCard(bill: InvestigationBill, onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    val tab = bill.tab()
    val accent = colors.primaryBlueColor
    InvestigationCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(46.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)),
            ) {
                Icon(tab.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    bill.itemNames.ifBlank { bill.subCategoryName.ifBlank { bill.categoryName } },
                    color = colors.textDarkColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    listOf(bill.subCategoryName, bill.categoryName).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                    color = colors.textGreyColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textGreyColor)
        }
        HorizontalDivider(
            color = colors.borderGreyLightColor.copy(alpha = 0.6f),
            modifier = Modifier.padding(vertical = 14.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { DateLine(formatBillDate(bill.collectionDate)) }
            if (bill.billNo.isNotBlank()) {
                Text(
                    stringResource(R.string.dd_inv_report_no, bill.billNo),
                    color = colors.textGreyColor,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
            }
        }
        if (bill.testCount > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (bill.testCount == 1) stringResource(R.string.dd_inv_tests_count_one)
                else stringResource(R.string.dd_inv_tests_count, bill.testCount),
                color = colors.textGreyColor,
                fontSize = 13.sp,
            )
        }
    }
}

/** Pill tabs: Lab tests · Radiology · Microbiology. */
@Composable
internal fun InvestigationTabs(selected: InvestigationTab, onSelect: (InvestigationTab) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalMyColorScheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(colors.dashboardContainerColor)
            .padding(4.dp),
    ) {
        InvestigationTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val bg by animateColorAsState(if (isSelected) colors.primaryBlueColor else Color.Transparent, label = "ddTabBg")
            val fg by animateColorAsState(if (isSelected) Color.White else colors.textGreyColor, label = "ddTabFg")
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .bounceClick { onSelect(tab) }
                    .padding(vertical = 11.dp),
            ) {
                Text(
                    stringResource(
                        when (tab) {
                            InvestigationTab.LAB -> R.string.dd_inv_tab_lab
                            InvestigationTab.RADIOLOGY -> R.string.dd_inv_tab_radiology
                            InvestigationTab.MICROBIOLOGY -> R.string.dd_inv_tab_microbiology
                        },
                    ),
                    color = fg,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Small selectable pill, e.g. the lab tab's period filter. */
@Composable
internal fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    val bg by animateColorAsState(if (selected) colors.primaryBlueColor.copy(alpha = 0.12f) else colors.dashboardContainerColor, label = "ddPillBg")
    val fg by animateColorAsState(if (selected) colors.primaryBlueColor else colors.textGreyColor, label = "ddPillFg")
    Text(
        text,
        color = fg,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .bounceClick(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Loading spinner, error with retry, or empty message, centred in the space left. */
@Composable
internal fun StatusMessage(
    icon: ImageVector?,
    message: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null,
) {
    val colors = LocalMyColorScheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(color = colors.primaryBlueColor, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
        } else if (icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(72.dp).clip(CircleShape).background(colors.primaryBlueColor.copy(alpha = 0.08f)),
            ) {
                Icon(icon, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(32.dp))
            }
        }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text(message, color = colors.textGreyColor, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.dd_inv_retry),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.primaryBlueColor)
                    .bounceClick(onClick = onRetry)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
            )
        }
    }
}

/** Renders a [LoadState]: spinner, error + retry, the empty message, or [content]. */
@Composable
internal fun <T> LoadStateContent(
    state: LoadState<T>,
    isEmpty: (T) -> Boolean,
    emptyMessage: String,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    when (state) {
        LoadState.Loading -> StatusMessage(icon = null, message = "", loading = true, modifier = Modifier.fillMaxSize())
        LoadState.Failed -> StatusMessage(
            icon = Icons.Rounded.CloudOff,
            message = stringResource(R.string.dd_inv_load_failed),
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
        )
        is LoadState.Loaded ->
            if (isEmpty(state.data)) StatusMessage(Icons.Rounded.SearchOff, emptyMessage, Modifier.fillMaxSize())
            else content(state.data)
    }
}

internal val ListPadding = PaddingValues(top = 4.dp, bottom = 32.dp)
