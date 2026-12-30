package com.critetiontech.ctvitalio.digidoctor.ui.prescription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.PrescriptionVisit
import com.critetiontech.ctvitalio.digidoctor.navigation.openPrescription
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.DateLine
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.InvestigationCard
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.ListPadding
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.LoadStateContent
import com.critetiontech.ctvitalio.digidoctor.ui.investigation.formatBillDate
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.AnimatedEnter
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController

/** Digi Doctor's OPD visits from the HIS; each opens that visit's prescription. */
@Composable
fun PrescriptionScreen(viewModel: PrescriptionListViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current
    val navController = LocalNavController.current
    val state by viewModel.visits.collectAsState()

    CommonAppBar(title = stringResource(R.string.dd_rx_title)) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor).padding(top = 8.dp)) {
            LoadStateContent(
                state,
                isEmpty = { it.isEmpty() },
                emptyMessage = stringResource(R.string.dd_rx_empty),
                onRetry = viewModel::refresh,
            ) { visits ->
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    itemsIndexed(visits, key = { _, v -> v.id }) { i, visit ->
                        AnimatedEnter(index = i) { VisitCard(visit, onClick = { navController.openPrescription(visit) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitCard(visit: PrescriptionVisit, onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    InvestigationCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(46.dp).clip(CircleShape).background(colors.primaryBlueColor.copy(alpha = 0.12f)),
            ) {
                Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    visit.doctor.ifBlank { stringResource(R.string.dd_rx_doctor_unknown) },
                    color = colors.textDarkColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (visit.department.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        visit.department,
                        color = colors.primaryBlueColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textGreyColor)
        }
        if (visit.summary.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(visit.summary, color = colors.textGreyColor, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(
            color = colors.borderGreyLightColor.copy(alpha = 0.6f),
            modifier = Modifier.padding(vertical = 14.dp),
        )
        DateLine(formatBillDate(visit.date))
    }
}
