package com.critetiontech.ctvitalio.ui.screens.fluid

import com.critetiontech.ctvitalio.ui.screens.vital.DateMode
import com.critetiontech.ctvitalio.ui.screens.vital.changeDate
import com.critetiontech.ctvitalio.model.STANDARD_FLUID_INTAKE_ML
import com.critetiontech.ctvitalio.ui.feedback.HapticIconButton

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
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
import com.critetiontech.ctvitalio.ui.theme.softTint
import androidx.compose.ui.res.stringResource
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.viewmodel.fluid.IntakeOutputViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
private fun historyShimmerBrush(): Brush {
    val shimmerColors = if (isAppDark)
        listOf(Color(0xFF2A3138), Color(0xFF3A434D), Color(0xFF2A3138))
    else listOf(Color(0xFFE0E0E0), Color(0xFFF5F5F5), Color(0xFFE0E0E0))
    val transition = rememberInfiniteTransition(label = "histShimmer")
    val translateX by transition.animateFloat(
        initialValue = -600f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "histShimmerX"
    )
    return Brush.linearGradient(shimmerColors, start = Offset(translateX, 0f), end = Offset(translateX + 600f, 0f))
}

@Composable
private fun FluidHistoryLogShimmer() {
    val brush = historyShimmerBrush()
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

private val legendColors = listOf(
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFF9C27B0),
    Color(0xFFFF9800)
)

@Composable
fun FluidInputHistoryScreen(
    viewModel: IntakeOutputViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var currentDate by remember { mutableStateOf(LocalDate.now()) }

    val intakeList by viewModel.intakeList.collectAsState()
    val fluidSummaryList by viewModel.fluidSummaryList.collectAsState()
    val fluidRecommended by viewModel.fluidRecommended.collectAsState()
    val isLoading by viewModel.intakeLoading.collectAsState()

    val colors = LocalMyColorScheme.current
    val mode = when (selectedTab) {
        0 -> DateMode.DAILY
        1 -> DateMode.WEEKLY
        else -> DateMode.MONTHLY
    }

    LaunchedEffect(currentDate, selectedTab) {
        when (selectedTab) {
            0 -> viewModel.fetchIntakeItems(currentDate.toString())
            1 -> {
                val start = currentDate.with(DayOfWeek.MONDAY)
                val end = start.plusDays(6)
                viewModel.fetchFluidSummary(start.toString(), end.toString())
            }
            else -> {
                val start = currentDate.withDayOfMonth(1)
                val end = currentDate.withDayOfMonth(currentDate.lengthOfMonth())
                viewModel.fetchFluidSummary(start.toString(), end.toString())
            }
        }
    }

    val totalIntake = when (selectedTab) {
        0 -> intakeList.sumOf { it.foodQuantity }
        else -> fluidSummaryList.sumOf { it.foodQuantity }
    }

    val recommendedLimit = fluidRecommended ?: STANDARD_FLUID_INTAKE_ML

    val progressFraction = (totalIntake.toFloat() / recommendedLimit).coerceIn(0f, 1f)
    val remaining = (recommendedLimit - totalIntake).coerceAtLeast(0)

    val progressColor = when {
        progressFraction < 0.5f -> Color(0xFF4CAF50)
        progressFraction < 0.85f -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }

    val foodLegendNames = remember(intakeList) {
        intakeList.mapNotNull { it.foodName?.takeIf { n -> n.isNotEmpty() } }.distinct().take(4)
    }

    // Screen-level entrance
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
    val progressCardAlpha by animateFloatAsState(
        targetValue = if (screenVisible) 1f else 0f,
        animationSpec = tween(400, delayMillis = 100, easing = FastOutSlowInEasing), label = "progAlpha"
    )
    val progressCardY by animateFloatAsState(
        targetValue = if (screenVisible) 0f else 24f,
        animationSpec = tween(400, delayMillis = 100, easing = FastOutSlowInEasing), label = "progY"
    )
    val logCardAlpha by animateFloatAsState(
        targetValue = if (screenVisible) 1f else 0f,
        animationSpec = tween(400, delayMillis = 200, easing = FastOutSlowInEasing), label = "logAlpha"
    )
    val logCardY by animateFloatAsState(
        targetValue = if (screenVisible) 0f else 24f,
        animationSpec = tween(400, delayMillis = 200, easing = FastOutSlowInEasing), label = "logY"
    )
    // Animated progress bar — fills from 0 to actual value
    val animatedProgress by animateFloatAsState(
        targetValue = if (screenVisible) progressFraction else 0f,
        animationSpec = tween(900, delayMillis = 300, easing = FastOutSlowInEasing),
        label = "progressBar"
    )

    CommonAppBar(title = stringResource(R.string.track_fluid_input_history)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(colors.dashboardBackgroundColor)
                .padding(16.dp)
        ) {
            Box(modifier = Modifier.graphicsLayer { alpha = tabAlpha; translationY = tabY }) {
                fluidTabSection(selected = selectedTab, onTabChange = { selectedTab = it })
            }

            Spacer(Modifier.height(16.dp))

            Box(modifier = Modifier.graphicsLayer { alpha = tabAlpha; translationY = tabY }) {
                fluidDateRow(
                    currentDate = currentDate,
                    mode = mode,
                    onPrevious = { currentDate = changeDate(currentDate, mode, false) },
                    onNext = { currentDate = changeDate(currentDate, mode, true) }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Progress card — daily only; Recommended is a per-day target
            if (selectedTab == 0) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.dashboardContainerColor),
                    modifier = Modifier.graphicsLayer { alpha = progressCardAlpha; translationY = progressCardY }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(stringResource(R.string.track_recommended), style = AppTextStyles.style12GCN())
                                Text(
                                    "${"%,d".format(recommendedLimit)} ml",
                                    style = AppTextStyles.style14BCN()
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(stringResource(R.string.track_intake), style = AppTextStyles.style12GCN())
                                Text("$totalIntake ml", style = AppTextStyles.style14BCN())
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(softTint(colors.primaryBlueColor, Color(0xFFE8EFFF)))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedProgress)   // animated width
                                    .fillMaxHeight()
                                    .background(progressColor, RoundedCornerShape(5.dp))
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (foodLegendNames.isEmpty()) {
                                    listOf(
                                        stringResource(R.string.track_water),
                                        stringResource(R.string.track_juice),
                                        stringResource(R.string.track_milk),
                                        stringResource(R.string.track_tea)
                                    ).forEachIndexed { idx, name ->
                                        LegendDot(name, legendColors.getOrElse(idx) { Color.Gray })
                                    }
                                } else {
                                    foodLegendNames.forEachIndexed { idx, name ->
                                        LegendDot(name, legendColors.getOrElse(idx) { Color.Gray })
                                    }
                                }
                            }
                            Text(
                                stringResource(R.string.track_remaining_ml, remaining),
                                style = AppTextStyles.style12GCN()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

            // Log card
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
                        Text(stringResource(R.string.track_fluid_intake_log), style = AppTextStyles.style16BCN())
                        Row {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, tint = colors.textDarkColor)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.Check, contentDescription = null, tint = colors.textDarkColor)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (isLoading) {
                        FluidHistoryLogShimmer()
                    } else if (selectedTab == 0) {
                        if (intakeList.isEmpty()) {
                            Text(
                                stringResource(R.string.track_no_records_found),
                                style = AppTextStyles.style14GCN(),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            intakeList.forEachIndexed { idx, item ->
                                val itemAlpha by animateFloatAsState(
                                    targetValue = if (screenVisible) 1f else 0f,
                                    animationSpec = tween(300, delayMillis = 300 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "intakeItem_$idx"
                                )
                                val itemY by animateFloatAsState(
                                    targetValue = if (screenVisible) 0f else 16f,
                                    animationSpec = tween(300, delayMillis = 300 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "intakeItemY_$idx"
                                )
                                val displayTime = if (!item.intakeTimeFormat.isNullOrEmpty()) {
                                    item.intakeTimeFormat
                                } else {
                                    try {
                                        LocalDateTime.parse(
                                            item.foodDate.orEmpty(),
                                            DateTimeFormatter.ISO_DATE_TIME
                                        ).format(DateTimeFormatter.ofPattern("hh:mm a"))
                                    } catch (_: Exception) {
                                        item.foodDate.orEmpty()
                                    }
                                }
                                Box(modifier = Modifier.graphicsLayer { alpha = itemAlpha; translationY = itemY }) {
                                FluidInputItem(
                                    title = item.foodName?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.track_unknown),
                                    time = if (item.isPending) stringResource(R.string.offline_pending_row, displayTime.orEmpty()) else displayTime.orEmpty(),
                                    value = "${item.foodQuantity} ml",
                                    color = legendColors.getOrElse(idx % legendColors.size) { Color.Gray }
                                )
                                }
                            }
                        }
                    } else {
                        if (fluidSummaryList.isEmpty()) {
                            Text(
                                stringResource(R.string.track_no_records_found),
                                style = AppTextStyles.style14GCN(),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        } else {
                            fluidSummaryList.forEachIndexed { idx, item ->
                                val itemAlpha by animateFloatAsState(
                                    targetValue = if (screenVisible) 1f else 0f,
                                    animationSpec = tween(300, delayMillis = 300 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "summaryItem_$idx"
                                )
                                val itemY by animateFloatAsState(
                                    targetValue = if (screenVisible) 0f else 16f,
                                    animationSpec = tween(300, delayMillis = 300 + idx * 55, easing = FastOutSlowInEasing),
                                    label = "summaryItemY_$idx"
                                )
                                val formattedDate = try {
                                    LocalDateTime.parse(
                                        item.givenFoodDate,
                                        DateTimeFormatter.ISO_LOCAL_DATE_TIME
                                    ).format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                                } catch (_: Exception) {
                                    item.givenFoodDate
                                }
                                Box(modifier = Modifier.graphicsLayer { alpha = itemAlpha; translationY = itemY }) {
                                FluidInputItem(
                                    title = formattedDate,
                                    time = stringResource(R.string.track_limit_ml, item.assignedLimit.toString()),
                                    value = "${item.foodQuantity} ml",
                                    color = legendColors.getOrElse(idx % legendColors.size) { Color.Gray }
                                )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.track_total_intake) + "  ", style = AppTextStyles.style14GCN())
                Text("$totalIntake ml", style = AppTextStyles.style16BCN())
            }
        }
    }
}

@Composable
private fun LegendDot(name: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(name, style = AppTextStyles.style12GCN())
    }
}

@Composable
fun fluidTabSection(selected: Int, onTabChange: (Int) -> Unit) {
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

@Composable
fun fluidDateRow(
    currentDate: LocalDate,
    mode: DateMode,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val colors = LocalMyColorScheme.current
    val text = when (mode) {
        DateMode.DAILY -> currentDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
        DateMode.WEEKLY -> {
            val start = currentDate.with(DayOfWeek.MONDAY)
            val end = start.plusDays(6)
            "${start.dayOfMonth} - ${end.dayOfMonth} ${end.month}"
        }
        DateMode.MONTHLY -> currentDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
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
            colors = IconButtonDefaults.iconButtonColors(contentColor = colors.btnDarkColor)
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = androidx.compose.ui.res.stringResource(com.critetiontech.ctvitalio.R.string.a11y_previous))
        }
        Text(text, style = AppTextStyles.style14GCN())
        HapticIconButton(
            onClick = { onNext() },
            colors = IconButtonDefaults.iconButtonColors(contentColor = colors.btnDarkColor)
        ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = androidx.compose.ui.res.stringResource(com.critetiontech.ctvitalio.R.string.a11y_next))
        }
    }
}

@Composable
fun FluidInputItem(
    title: String,
    time: String,
    value: String,
    color: Color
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
                Text(title, style = AppTextStyles.style14BCN())
                Text(time, style = AppTextStyles.style12GCN())
            }
            Text(value, style = AppTextStyles.style14BCN())
        }
        HorizontalDivider(Modifier, thickness = 0.7.dp, color = if (isAppDark) LocalMyColorScheme.current.borderGreyLightColor else Color(0xFFE0E0E0))
    }
}

