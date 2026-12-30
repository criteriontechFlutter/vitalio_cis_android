package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.InvestigationBill
import com.critetiontech.ctvitalio.digidoctor.navigation.openLabBill
import com.critetiontech.ctvitalio.digidoctor.navigation.openMicrobiologyBill
import com.critetiontech.ctvitalio.digidoctor.navigation.openRadiologyBill
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.feedback.AnimatedEnter
import com.critetiontech.ctvitalio.ui.feedback.HapticEvent
import com.critetiontech.ctvitalio.ui.feedback.rememberHaptics
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController

/** Digi Doctor's investigation history: lab, radiology and microbiology reports from the HIS. */
@Composable
fun InvestigationScreen(viewModel: InvestigationListViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current
    val navController = LocalNavController.current
    val haptic = rememberHaptics()

    var tab by rememberSaveable { mutableStateOf(InvestigationTab.LAB) }
    LaunchedEffect(tab) { viewModel.onTabShown(tab) }

    val lab by viewModel.lab.collectAsState()
    val radiology by viewModel.radiology.collectAsState()
    val microbiology by viewModel.microbiology.collectAsState()
    val period by viewModel.period.collectAsState()

    CommonAppBar(title = stringResource(R.string.dd_inv_title)) {
        Column(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            InvestigationTabs(
                selected = tab,
                onSelect = {
                    if (it != tab) haptic(HapticEvent.Selection)
                    tab = it
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )

            if (tab == InvestigationTab.LAB) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 14.dp),
                ) {
                    items(LabPeriod.entries) { p ->
                        FilterPill(
                            text = stringResource(
                                when (p) {
                                    LabPeriod.ALL -> R.string.dd_inv_period_all
                                    LabPeriod.LAST_3 -> R.string.dd_inv_period_3
                                    LabPeriod.LAST_6 -> R.string.dd_inv_period_6
                                    LabPeriod.LAST_12 -> R.string.dd_inv_period_12
                                },
                            ),
                            selected = p == period,
                            onClick = {
                                if (p != period) haptic(HapticEvent.Selection)
                                viewModel.setPeriod(p)
                            },
                        )
                    }
                }
            }

            Box(Modifier.weight(1f).padding(top = 8.dp)) {
                when (tab) {
                    InvestigationTab.LAB -> BillList(
                        state = lab,
                        emptyMessage = stringResource(R.string.dd_inv_empty_lab),
                        onRetry = { viewModel.refresh(InvestigationTab.LAB) },
                        onOpen = { navController.openLabBill(it) },
                    )
                    InvestigationTab.RADIOLOGY -> BillList(
                        state = radiology,
                        emptyMessage = stringResource(R.string.dd_inv_empty_radiology),
                        onRetry = { viewModel.refresh(InvestigationTab.RADIOLOGY) },
                        onOpen = { navController.openRadiologyBill(it) },
                    )
                    InvestigationTab.MICROBIOLOGY -> BillList(
                        state = microbiology,
                        emptyMessage = stringResource(R.string.dd_inv_empty_microbiology),
                        onRetry = { viewModel.refresh(InvestigationTab.MICROBIOLOGY) },
                        onOpen = { navController.openMicrobiologyBill(it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BillList(
    state: LoadState<List<InvestigationBill>>,
    emptyMessage: String,
    onRetry: () -> Unit,
    onOpen: (InvestigationBill) -> Unit,
) {
    LoadStateContent(state, isEmpty = { it.isEmpty() }, emptyMessage = emptyMessage, onRetry = onRetry) { bills ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
            itemsIndexed(bills, key = { i, b -> "$i-${b.billNo}-${b.subCategoryId}-${b.collectionDate}" }) { i, bill ->
                AnimatedEnter(index = i) { BillCard(bill, onClick = { onOpen(bill) }) }
            }
        }
    }
}
