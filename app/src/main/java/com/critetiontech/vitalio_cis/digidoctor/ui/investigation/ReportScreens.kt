package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.domain.model.MicrobiologyTest
import com.critetiontech.ctvitalio.digidoctor.domain.model.ReportResult
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.AnimatedEnter
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.utils.ReportDownloader

// ── Radiology ─────────────────────────────────────────────────────────────────

/** A radiology bill: its written findings, or links to its images in PACS. */
@Composable
fun RadiologyReportScreen(bill: InvestigationBill, viewModel: RadiologyReportViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current
    LaunchedEffect(bill) { viewModel.load(bill) }
    val state by viewModel.content.collectAsState()

    CommonAppBar(title = bill.subCategoryName.ifBlank { stringResource(R.string.dd_inv_tab_radiology) }) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            LoadStateContent(
                state,
                isEmpty = {
                    when (it) {
                        is RadiologyContent.Report -> it.results.isEmpty()
                        is RadiologyContent.Images -> it.links.isEmpty()
                    }
                },
                emptyMessage = stringResource(R.string.dd_inv_empty_report),
                onRetry = viewModel::retry,
            ) { content ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item { ReportHeader(bill, InvestigationTab.RADIOLOGY) }
                    when (content) {
                        is RadiologyContent.Report ->
                            itemsIndexed(content.results) { i, r -> AnimatedEnter(index = i) { RadiologyResultCard(r) } }
                        is RadiologyContent.Images ->
                            itemsIndexed(content.links) { i, link -> AnimatedEnter(index = i) { PacsLinkCard(i + 1, link) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadiologyResultCard(r: ReportResult) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        Text(r.itemName, color = colors.textDarkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (r.collectedAt.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            DateLine(listOf(formatIsoDateTime(r.collectedAt), r.testTime.takeIf { it.isNotBlank() && it != "NA" })
                .filterNotNull().joinToString(" · "))
        }
        ResultText(r.result)
        RemarkText(r.remark)
    }
}

@Composable
private fun PacsLinkCard(number: Int, link: String) {
    val colors = LocalMyColorScheme.current
    val context = LocalContext.current
    val noApp = stringResource(R.string.dd_inv_no_app)
    InvestigationCard(onClick = {
        if (!ReportDownloader.openRemote(context, link)) Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show()
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.dd_inv_images_title), color = colors.textGreyColor, fontSize = 13.sp)
                Text(stringResource(R.string.dd_inv_image_link, number), color = colors.textDarkColor, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.primaryBlueColor.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.dd_inv_open_images), color = colors.primaryBlueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ── Microbiology ──────────────────────────────────────────────────────────────

/** The culture / smear results of a microbiology bill. */
@Composable
fun MicrobiologyReportScreen(bill: InvestigationBill, viewModel: MicrobiologyReportViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current
    LaunchedEffect(bill.billNo) { viewModel.load(bill.billNo) }
    val state by viewModel.tests.collectAsState()

    CommonAppBar(title = bill.subCategoryName.ifBlank { stringResource(R.string.dd_inv_tab_microbiology) }) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            LoadStateContent(
                state,
                isEmpty = { it.isEmpty() },
                emptyMessage = stringResource(R.string.dd_inv_empty_report),
                onRetry = viewModel::retry,
            ) { tests ->
                // The server returns every microbiology test of the bill; the one tapped comes first.
                val ordered = tests.sortedByDescending { bill.itemNames.isNotBlank() && it.itemName.equals(bill.itemNames, ignoreCase = true) }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item { ReportHeader(bill, InvestigationTab.MICROBIOLOGY) }
                    itemsIndexed(ordered) { i, t -> AnimatedEnter(index = i) { MicrobiologyTestCard(t) } }
                }
            }
        }
    }
}

@Composable
private fun MicrobiologyTestCard(test: MicrobiologyTest) {
    val colors = LocalMyColorScheme.current
    InvestigationCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(test.itemName, color = colors.textDarkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (test.isCultureSterile) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SterileGreen.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SterileGreen, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.dd_inv_culture_sterile), color = SterileGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (test.collectedAt.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            DateLine(formatIsoDateTime(test.collectedAt))
        }
        test.results.forEachIndexed { i, r ->
            Spacer(Modifier.height(if (i == 0) 14.dp else 4.dp))
            if (i > 0) HorizontalDivider(color = colors.borderGreyLightColor.copy(alpha = 0.5f), modifier = Modifier.padding(bottom = 10.dp))
            if (r.itemName.isNotBlank() && !r.itemName.equals(test.itemName, ignoreCase = true)) {
                Text(r.itemName, color = colors.textGreyColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            ResultText(r.result, topSpacing = 2)
            RemarkText(r.remark)
        }
    }
}

private val SterileGreen = Color(0xFF15803D)

// ── Shared result text ────────────────────────────────────────────────────────

@Composable
private fun ResultText(html: String, topSpacing: Int = 12) {
    val text = htmlToText(html)
    if (text.isEmpty() || text == "NA") return
    val colors = LocalMyColorScheme.current
    Spacer(Modifier.height(topSpacing.dp))
    Text(text, color = colors.textDarkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun RemarkText(html: String) {
    val text = htmlToText(html)
    if (text.isEmpty()) return
    val colors = LocalMyColorScheme.current
    Spacer(Modifier.height(10.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.dashboardBackgroundColor)
            .padding(12.dp),
    ) {
        Text(stringResource(R.string.dd_inv_remark), color = colors.textGreyColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(text, color = colors.textDarkColor, fontSize = 14.sp)
    }
}
