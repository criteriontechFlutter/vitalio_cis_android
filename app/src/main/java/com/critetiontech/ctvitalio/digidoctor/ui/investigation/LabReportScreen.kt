package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabParameter
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTest
import com.critetiontech.ctvitalio.digidoctor.navigation.openParameterTrend
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.AnimatedEnter
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController

/** The tests of one lab bill, each parameter with its result and normal range. */
@Composable
fun LabReportScreen(bill: InvestigationBill, viewModel: LabReportViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current
    val navController = LocalNavController.current
    LaunchedEffect(bill) { viewModel.load(bill) }
    val state by viewModel.tests.collectAsState()

    CommonAppBar(title = bill.subCategoryName.ifBlank { stringResource(R.string.dd_inv_tab_lab) }) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            LoadStateContent(
                state,
                isEmpty = { tests -> tests.all { it.parameters.isEmpty() } },
                emptyMessage = stringResource(R.string.dd_inv_empty_report),
                onRetry = viewModel::retry,
            ) { tests ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item { ReportHeader(bill) }
                    itemsIndexed(tests, key = { i, t -> "$i-${t.itemId}" }) { i, test ->
                        AnimatedEnter(index = i) {
                            LabTestCard(test) { p -> navController.openParameterTrend(p.id, p.name, p.unit) }
                        }
                    }
                }
            }
        }
    }
}

/** Category, date and report number of the bill a detail screen shows. */
@Composable
internal fun ReportHeader(bill: InvestigationBill) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        CategoryPill(bill.subCategoryName.ifBlank { bill.categoryName }, colors.primaryBlueColor)
        if (bill.itemNames.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(bill.itemNames, color = colors.textDarkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        DateLine(formatBillDate(bill.collectionDate))
        if (bill.billNo.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.dd_inv_report_no, bill.billNo), color = colors.textGreyColor, fontSize = 13.sp)
        }
    }
}

@Composable
private fun LabTestCard(test: LabTest, onTrend: (LabParameter) -> Unit) {
    val colors = LocalMyColorScheme.current
    val abnormal = test.parameters.count { it.status == HealthStatus.ABNORMAL }
    // "All normal" only when every parameter could be judged and none is out of range
    val allNormal = test.parameters.isNotEmpty() && test.parameters.all { it.status == HealthStatus.NORMAL }
    InvestigationCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(test.name, color = colors.textDarkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (test.collectedAt.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.dd_inv_collected, formatIsoDateTime(test.collectedAt)),
                        color = colors.textGreyColor,
                        fontSize = 13.sp,
                    )
                }
            }
            val badge = when {
                abnormal > 0 -> stringResource(R.string.dd_inv_abnormal_count, abnormal) to AbnormalRed
                allNormal -> stringResource(R.string.dd_inv_all_normal) to NormalGreen
                else -> null
            }
            badge?.let { (text, tint) ->
                Text(
                    text,
                    color = tint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tint.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            HeaderCell(stringResource(R.string.dd_inv_col_test), Modifier.weight(1.4f))
            HeaderCell(stringResource(R.string.dd_inv_col_result), Modifier.weight(1f))
            HeaderCell(stringResource(R.string.dd_inv_col_range), Modifier.weight(1.1f))
            Spacer(Modifier.width(32.dp))
        }
        test.parameters.forEachIndexed { i, p ->
            if (i > 0) HorizontalDivider(color = colors.borderGreyLightColor.copy(alpha = 0.5f))
            ParameterRow(p, onTrend = { onTrend(p) })
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(text, color = LocalMyColorScheme.current.textGreyColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

@Composable
private fun ParameterRow(p: LabParameter, onTrend: () -> Unit) {
    val colors = LocalMyColorScheme.current
    val status = p.status
    val outOfRange = status == HealthStatus.ABNORMAL
    val result = htmlToText(p.result).ifBlank { "--" }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Column(Modifier.weight(1.4f).padding(end = 8.dp)) {
            Text(p.name, color = colors.textDarkColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            val remark = htmlToText(p.remark)
            if (remark.isNotEmpty()) Text(remark, color = colors.textGreyColor, fontSize = 12.sp)
        }
        Row(Modifier.weight(1f).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (status != HealthStatus.UNKNOWN) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(status.color(colors.textDarkColor)))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                if (p.unit.isNotBlank() && result != "--") "$result ${p.unit}" else result,
                color = status.color(colors.textDarkColor),
                fontSize = 14.sp,
                fontWeight = if (outOfRange) FontWeight.Bold else FontWeight.SemiBold,
            )
        }
        Text(
            htmlToText(p.normalRange).ifBlank { "--" },
            color = colors.textGreyColor,
            fontSize = 12.sp,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1.1f),
        )
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            if (p.hasNumericResult && p.id > 0) {
                Icon(
                    Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = stringResource(R.string.dd_inv_view_trend, p.name),
                    tint = colors.primaryBlueColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .bounceClick(onClick = onTrend)
                        .background(colors.primaryBlueColor.copy(alpha = 0.08f))
                        .padding(5.dp)
                        .size(18.dp),
                )
            }
        }
    }
}
