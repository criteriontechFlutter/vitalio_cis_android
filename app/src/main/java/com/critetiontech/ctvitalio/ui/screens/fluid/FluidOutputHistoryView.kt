package com.critetiontech.ctvitalio.ui.screens.fluid

import com.critetiontech.ctvitalio.ui.screens.vital.DateMode
import com.critetiontech.ctvitalio.ui.screens.vital.changeDate
import com.critetiontech.ctvitalio.ui.feedback.HapticIconButton

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.core.*
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.ui.theme.AppTextStyles
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.theme.isAppDark
import androidx.compose.ui.res.stringResource
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.viewmodel.fluid.IntakeOutputViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.core.graphics.toColorInt

@Composable
private fun outputShimmerBrush(): Brush {
    val shimmerColors = if (isAppDark)
        listOf(Color(0xFF2A3138), Color(0xFF3A434D), Color(0xFF2A3138))
    else listOf(Color(0xFFE0E0E0), Color(0xFFF5F5F5), Color(0xFFE0E0E0))
    val transition = rememberInfiniteTransition(label = "outShimmer")
    val translateX by transition.animateFloat(
        initialValue = -600f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "outShimmerX"
    )
    return Brush.linearGradient(shimmerColors, start = Offset(translateX, 0f), end = Offset(translateX + 600f, 0f))
}

@Composable
private fun FluidOutputLogShimmer() {
    val brush = outputShimmerBrush()
    repeat(5) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(brush))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.fillMaxWidth(0.5f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(modifier = Modifier.fillMaxWidth(0.33f).height(11.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                }
                Box(modifier = Modifier.width(48.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(brush))
            }
            HorizontalDivider(Modifier, thickness = 0.7.dp, color = if (isAppDark) LocalMyColorScheme.current.borderGreyLightColor else Color(0xFFE0E0E0))
        }
    }
}

private fun colourNameToColor(colour: String): Color {
    if (colour.startsWith("#")) {
        return try {
            Color(colour.toColorInt())
        } catch (_: Exception) {
            Color.Gray
        }
    }
    return when (colour.trim().lowercase()) {
        "red" -> Color(0xFFE53935)
        "yellow" -> Color(0xFFE9DB8A)
        "light yellow" -> Color(0xFFF4F1C9)
        "dark yellow" -> Color(0xFFF4C400)
        "amber" -> Color(0xFFFFA000)
        "orange" -> Color(0xFFFF6D00)
        "brown" -> Color(0xFF6D4C41)
        "dark" -> Color(0xFF8D4E2A)
        else -> Color.Gray
    }
}

/** Display-only translation of the server colour name; unknown values are shown as-is. */
@Composable
private fun colourDisplayName(colour: String): String = when (colour.trim().lowercase()) {
    "red" -> stringResource(R.string.track_urine_red)
    "yellow" -> stringResource(R.string.track_urine_yellow)
    "light yellow" -> stringResource(R.string.track_colour_light_yellow)
    "dark yellow" -> stringResource(R.string.track_colour_dark_yellow)
    "amber" -> stringResource(R.string.track_urine_amber)
    "orange" -> stringResource(R.string.track_colour_orange)
    "brown" -> stringResource(R.string.track_urine_brown)
    "dark" -> stringResource(R.string.track_colour_dark)
    else -> colour
}

@Composable
fun FluidOutputHistoryScreen(
    viewModel: IntakeOutputViewModel = viewModel(),
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }

    val outputList by viewModel.outputList.collectAsState()
    val outputSummaryList by viewModel.outputSummaryList.collectAsState()
    val isLoading by viewModel.outputLoading.collectAsState()

    val colors = LocalMyColorScheme.current
    val mode = when (selectedTab) {
        0 -> DateMode.DAILY
        1 -> DateMode.WEEKLY
        else -> DateMode.MONTHLY
    }

    LaunchedEffect(currentDate, selectedTab) {
        when (selectedTab) {
            0 -> viewModel.fetchOutput(currentDate.toString())
            1 -> {
                val start = currentDate.with(DayOfWeek.MONDAY)
                val end = start.plusDays(6)
                viewModel.fetchOutputSummary(start.toString(), end.toString())
            }
            else -> {
                val start = currentDate.withDayOfMonth(1)
                val end = currentDate.withDayOfMonth(currentDate.lengthOfMonth())
                viewModel.fetchOutputSummary(start.toString(), end.toString())
            }
        }
    }

    val filteredDaily = remember(outputList, currentDate) {
        outputList.filter { it.outputDateFormat == currentDate.toString() }
    }

    val totalQuantity = when (selectedTab) {
        0 -> filteredDaily.sumOf { it.quantity }
        else -> outputSummaryList.sumOf { it.quantity }
    }

    var screenVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { screenVisible = true }
    val tabAlpha by animateFloatAsState(
        targetValue = if (screenVisible) 1f else 0f,
        animationSpec = tween(350, easing = FastOutSlowInEasing), label = "tabAlpha"
    )
    val tabY by animateFloatAsState(
        targetValue = if (screenVisible) 0f else -20f,
        animationSpec = tween(350, easing = FastOutSlowInEasing), label = "tabY"
    )
    val logCardAlpha by animateFloatAsState(
        targetValue = if (screenVisible) 1f else 0f,
        animationSpec = tween(400, delayMillis = 150, easing = FastOutSlowInEasing), label = "logAlpha"
    )
    val logCardY by animateFloatAsState(
        targetValue = if (screenVisible) 0f else 24f,
        animationSpec = tween(400, delayMillis = 150, easing = FastOutSlowInEasing), label = "logY"
    )

    CommonAppBar(
        title = stringResource(R.string.track_fluid_output_history),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(colors.dashboardBackgroundColor)
                .padding(16.dp)
        ) {
            Box(modifier = Modifier.graphicsLayer { alpha = tabAlpha; translationY = tabY }) {
            outputTabSection(
                selected = selectedTab,
                onTabChange = { selectedTab = it }
            )
            }

            Spacer(Modifier.height(16.dp))

            Box(modifier = Modifier.graphicsLayer { alpha = tabAlpha; translationY = tabY }) {
            outputDateRow(
                currentDate = currentDate,
                mode = mode,
                onPrevious = {
                    currentDate = changeDate(currentDate, mode, false)
                },
                onNext = {
                    currentDate = changeDate(currentDate, mode, true)
                }
            )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.dashboardContainerColor),
                modifier = Modifier.graphicsLayer { alpha = logCardAlpha; translationY = logCardY }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(R.string.track_fluid_output_log), style = AppTextStyles.style16BCN()
                        )
                        Row {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = colors.textDarkColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.textDarkColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (isLoading) {
                        FluidOutputLogShimmer()
                    } else if (selectedTab == 0) {
                        if (filteredDaily.isEmpty()) {
                            Text(
                                stringResource(R.string.track_no_records_found),
                                style = AppTextStyles.style14GCN(),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            filteredDaily.forEachIndexed { idx, item ->
                                val itemAlpha by animateFloatAsState(
                                    targetValue = if (screenVisible) 1f else 0f,
                                    animationSpec = tween(300, delayMillis = 250 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "outItem_$idx"
                                )
                                val itemY by animateFloatAsState(
                                    targetValue = if (screenVisible) 0f else 16f,
                                    animationSpec = tween(300, delayMillis = 250 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "outItemY_$idx"
                                )
                                Box(modifier = Modifier.graphicsLayer { alpha = itemAlpha; translationY = itemY }) {
                                FluidOutputItem(
                                    title = if (item.colour.isEmpty()) stringResource(R.string.track_unknown) else colourDisplayName(item.colour),
                                    time = if (item.isPending) stringResource(R.string.offline_pending_row, item.outputTimeFormat) else item.outputTimeFormat,
                                    value = "${item.quantity} ml",
                                    color = colourNameToColor(item.colour)
                                )
                                }
                            }
                        }
                    } else {
                        if (outputSummaryList.isEmpty()) {
                            Text(
                                stringResource(R.string.track_no_records_found),
                                style = AppTextStyles.style14GCN(),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            outputSummaryList.forEachIndexed { idx, item ->
                                val itemAlpha by animateFloatAsState(
                                    targetValue = if (screenVisible) 1f else 0f,
                                    animationSpec = tween(300, delayMillis = 250 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "summaryOut_$idx"
                                )
                                val itemY by animateFloatAsState(
                                    targetValue = if (screenVisible) 0f else 16f,
                                    animationSpec = tween(300, delayMillis = 250 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "summaryOutY_$idx"
                                )
                                val formattedDate = try {
                                    LocalDateTime.parse(item.outputDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                                        .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                                } catch (_: Exception) {
                                    item.outputDate
                                }
                                Box(modifier = Modifier.graphicsLayer { alpha = itemAlpha; translationY = itemY }) {
                                FluidOutputItem(
                                    title = formattedDate,
                                    time = if (item.repetition != 1) stringResource(R.string.track_record_count_many, item.repetition)
                                        else stringResource(R.string.track_record_count_one, item.repetition),
                                    value = "${item.quantity} ml",
                                    color = Color(0xFF2F6BFF)
                                )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row {
                Text(stringResource(R.string.track_total_output) + " ", style = AppTextStyles.style14GCN())
                Text("$totalQuantity ml", style = AppTextStyles.style14GCN())
            }
        }
    }
}


@Composable
fun outputTabSection(selected: Int, onTabChange: (Int) -> Unit) {

    val tabs = listOf(
        stringResource(R.string.track_daily),
        stringResource(R.string.track_weekly),
        stringResource(R.string.track_monthly)
    )

    val colors = LocalMyColorScheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(colors.dashboardContainerColor, RoundedCornerShape(20.dp))
            .padding(4.dp)
    ) {

        tabs.forEachIndexed { i, text ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected == i) Color(0xFF2F6BFF)
                        else Color.Transparent
                    )
                    .clickable { onTabChange(i) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    color = if (selected == i) Color.White else colors.textGreyColor
                )
            }
        }
    }
}

/* ================= DATE ROW ================= */

@Composable
fun outputDateRow(
    currentDate: LocalDate,
    mode: DateMode,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {

    val colors = LocalMyColorScheme.current
    val text = when (mode) {

        DateMode.DAILY -> {
            currentDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        }

        DateMode.WEEKLY -> {
            val start = currentDate.with(DayOfWeek.MONDAY)
            val end = start.plusDays(6)

            "${start.dayOfMonth} - ${end.dayOfMonth} ${end.month}"
        }

        DateMode.MONTHLY -> {
            currentDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
    ) {

        HapticIconButton(
            onClick = { onPrevious() },
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = colors.btnDarkColor
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
        }

        Text(text, style = AppTextStyles.style14GCN())
        HapticIconButton(
            onClick = { onNext() },
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = colors.btnDarkColor
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }

    }
}

@Composable
fun FluidOutputItem(
    title: String,
    time: String,
    value: String,
    color: Color,
) {

    Column {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(title,
                    style = AppTextStyles.style14BCN())
                Text(time,
                    style = AppTextStyles.style12GCN())
            }

            Text(
                value,
                style = AppTextStyles.style14BCN())
        }

        HorizontalDivider(Modifier, thickness = 0.7.dp, color = if (isAppDark) LocalMyColorScheme.current.borderGreyLightColor else Color(0xFFE0E0E0))
    }
}

