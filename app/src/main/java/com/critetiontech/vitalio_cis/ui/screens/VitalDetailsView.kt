package com.critetiontech.ctvitalio.ui.screens

import androidx.compose.material.icons.rounded.Palette

import com.critetiontech.ctvitalio.ui.feedback.contentStateOf

import com.critetiontech.ctvitalio.ui.feedback.ContentStateCrossfade

import com.critetiontech.ctvitalio.ui.feedback.HapticIconButton
import com.critetiontech.ctvitalio.ui.feedback.HapticTextButton


import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.theme.isAppDark
import com.critetiontech.ctvitalio.utils.MyApplication
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.ui.draw.clip
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.utils.AppTextStyles
import com.critetiontech.myapplication.utils.LocalNavController
import com.critetiontech.ctvitalio.Routes
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.viewmodel.VitalDetailViewModel
import com.critetiontech.ctvitalio.ui.adaptive.rememberResponsiveDimens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// ─── Shimmer ─────────────────────────────────────────────────────────────────

@Composable
private fun vitalShimmerBrush(): Brush {
    val shimmerBase = LocalMyColorScheme.current.borderGreyLightColor
    val shimmerColors = if (isAppDark) listOf(shimmerBase.copy(alpha = 0.35f), shimmerBase.copy(alpha = 0.15f), shimmerBase.copy(alpha = 0.35f))
        else listOf(Color(0xFFE0E0E0), Color(0xFFF5F5F5), Color(0xFFE0E0E0))
    val transition = rememberInfiniteTransition(label = "vitalShimmer")
    val translateX by transition.animateFloat(
        initialValue = -600f, targetValue = 600f,
        animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart),
        label = "vitalShimmerX"
    )
    return Brush.linearGradient(shimmerColors, start = Offset(translateX, 0f), end = Offset(translateX + 600f, 0f))
}

@Composable
private fun VitalCardShimmer(brush: Brush) {
    val colors = LocalMyColorScheme.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.dashboardContainerColor)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Title placeholder
                Box(modifier = Modifier.width(130.dp).height(16.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                Spacer(modifier = Modifier.height(12.dp))
                // Value + unit row
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(modifier = Modifier.width(64.dp).height(26.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.width(36.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Time placeholder
                Box(modifier = Modifier.width(80.dp).height(11.dp).clip(RoundedCornerShape(4.dp)).background(brush))
            }
            // "Add Vital" placeholder
            Box(modifier = Modifier.width(52.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(brush))
        }
    }
}

@Composable
private fun VitalListShimmer() {
    val brush = vitalShimmerBrush()
    repeat(6) { VitalCardShimmer(brush) }
}

// ─────────────────────────────────────────────────────────────────────────────

// Value colours: normal / borderline / abnormal.
private val VitalNormal     = Color(0xFF1F5BE0)
private val VitalBorderline = Color(0xFFE0A100)
private val VitalAbnormal   = Color(0xFFE5172F)

/**
 * How a reading compares with its reference range. [None] is for measurements that have no
 * normal/abnormal range on their own (height, weight) or vitals we don't know.
 */
enum class VitalStatus(@StringRes private val labelRes: Int?, val color: Color) {
    Normal(R.string.home_status_normal_caps, VitalNormal),
    Borderline(R.string.home_status_borderline_caps, VitalBorderline),
    Abnormal(R.string.home_status_abnormal_caps, VitalAbnormal),
    None(null, VitalNormal);

    /** Localized label ("NORMAL", …); empty for [None]. */
    val label: String get() = labelRes?.let { MyApplication.appContext.getString(it) } ?: ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitalsScreen(viewModel: VitalDetailViewModel = viewModel()) {

    val colors = LocalMyColorScheme.current
    var showInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.fetchLastVital()
    }

    if (showInfoDialog) {
        VitalColorInfoDialog(onDismiss = { showInfoDialog = false })
    }

    val navController = LocalNavController.current

    CommonAppBar(
        title = stringResource(R.string.home_vitals_title),
        actions = {
//            HapticIconButton(onClick = { navController.navigate(Routes.HEALTH_ORBIT) }) {
//                Icon(
//                    imageVector = androidx.compose.material.icons.Icons.Default.Analytics,
//                    contentDescription = stringResource(R.string.home_cd_health_orbit),
//                    tint = colors.textDarkColor
//                )
//            }
            HapticIconButton(onClick = { showInfoDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = stringResource(R.string.home_cd_color_info),
                    tint = colors.textDarkColor
                )
            }
        }
    ) {
        val vitalDimens = rememberResponsiveDimens()

        Column(
            modifier = Modifier
                .padding(vitalDimens.screenPadding)
                .background(colors.dashboardBackgroundColor)
                .verticalScroll(rememberScrollState())
        ) {
            val vitals  by viewModel.vitalList.collectAsState()
            val loading by viewModel.loading.collectAsState()
            val loadFailed by viewModel.loadFailed.collectAsState()

            ContentStateCrossfade(
                state = contentStateOf(loading = loading, empty = vitals.isEmpty()),
                loading = {
                    VitalListShimmer()
                },
                empty = {
                    if (loadFailed) {
                        com.critetiontech.ctvitalio.ui.components.LoadFailedMessage(
                            title = stringResource(R.string.load_failed_vitals),
                            onRetry = { viewModel.fetchLastVital() },
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    } else Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.home_no_vitals_recorded), color = colors.textGreyColor)
                    }
                },
            ) {
                val bpSys = vitals.find { it.vitalName.equals("BP_Sys", true) }
                val bpDia = vitals.find { it.vitalName.equals("BP_Dias", true) }

                if (bpSys != null && bpDia != null) {
                    VitalCard(
                        title    = "Blood Pressure",
                        value    = "${bpSys.vitalValue.toInt()}/${bpDia.vitalValue.toInt()}",
                        unit     = displayUnit(bpSys.unit),
                        color    = getBpColor(bpSys.vitalValue, bpDia.vitalValue),
                        time     = formatTimeAgo(bpSys.vitalDateTime),
                        vitalIds = "${bpSys.vitalID},${bpDia.vitalID}"
                    )
                }

                vitals
                    .filter { it.vitalName != "BP_Sys" && it.vitalName != "BP_Dias" }
                    .forEach { vital ->
                        VitalCard(
                            title    = getVitalDisplayName(vital.vitalName),
                            value    = formatValue(vital.vitalValue),
                            unit     = displayUnit(vital.unit, vital.vitalValue),
                            color    = getVitalValueColor(vital.vitalName, vital.vitalValue),
                            time     = formatTimeAgo(vital.vitalDateTime),
                            vitalIds = "${vital.vitalID}"
                        )
                    }

            }
        }
    }
}

@Composable
fun VitalColorInfoDialog(onDismiss: () -> Unit) {
    val colors = LocalMyColorScheme.current
    com.critetiontech.ctvitalio.ui.components.AppDialog(
        title = stringResource(R.string.home_vital_color_guide_title),
        message = stringResource(R.string.home_vital_color_guide_message),
        icon = Icons.Rounded.Palette,
        confirmText = stringResource(R.string.home_got_it),
        onDismiss = onDismiss,
    ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                ColorLegendRow(VitalNormal, stringResource(R.string.home_status_normal), stringResource(R.string.home_status_normal_desc))
                ColorLegendRow(VitalBorderline, stringResource(R.string.home_status_borderline), stringResource(R.string.home_status_borderline_desc))
                ColorLegendRow(VitalAbnormal, stringResource(R.string.home_status_abnormal), stringResource(R.string.home_status_abnormal_desc))

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = colors.borderGreyLightColor.copy(alpha = 0.4f))

                Text(stringResource(R.string.home_normal_ranges), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.textDarkColor)

                val ranges = listOf(
                    stringResource(R.string.home_vital_blood_pressure) to "90–120 / 60–80 mmHg",
                    stringResource(R.string.home_range_pulse_heart_rate) to stringResource(R.string.home_range_per_min, "60–100"),
                    stringResource(R.string.home_vital_temperature) to "97–99 °F (36.1–37.2 °C)",
                    "SpO2" to "95–100 %",
                    stringResource(R.string.home_vital_respiratory_rate) to stringResource(R.string.home_range_per_min, "12–20"),
                    stringResource(R.string.home_range_blood_glucose_random) to "70–140 mg/dL",
                    stringResource(R.string.home_range_height_weight) to stringResource(R.string.home_range_tracked_over_time)
                )
                ranges.forEach { (name, range) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, fontSize = 12.sp, color = colors.textGreyColor)
                        Text(range, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textDarkColor)
                    }
                }
            }
    }
}

@Composable
fun ColorLegendRow(color: Color, label: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color)
            Text(description, fontSize = 11.sp, color = LocalMyColorScheme.current.textGreyColor)
        }
    }
}

/**
 * The backend's unit as shown to people. It sends temperature as both "°F" and "F", so a bare
 * "F"/"C" gets its degree sign; everything else is shown exactly as sent.
 *
 * Some readings are saved in Celsius but labelled °F (a 37 shown as "37 °F"). No body temperature
 * is under 50 °F, so a [value] below that is shown as °C, as the Digi Doctor screens already do.
 */
fun displayUnit(raw: String, value: Double? = null): String = when (val u = raw.trim()) {
    "F", "f", "°F", "°f" -> if (value != null && value > 0 && value < 50) "°C" else "°F"
    "C", "c" -> "°C"
    else -> u
}

/** String resource for a vital's English display/backend name, or null when we have no translation. */
@StringRes
fun vitalLabelRes(name: String): Int? = when (name.trim().lowercase()) {
    "blood pressure" -> R.string.home_vital_blood_pressure
    "pulse" -> R.string.home_vital_pulse
    "temperature" -> R.string.home_vital_temperature
    "body temperature" -> R.string.home_vital_body_temperature
    "respiratory rate", "resprate" -> R.string.home_vital_respiratory_rate
    "heart rate", "heartrate" -> R.string.home_vital_heart_rate
    "weight" -> R.string.home_vital_weight
    "body weight" -> R.string.home_vital_body_weight
    "height" -> R.string.home_vital_height
    "blood glucose", "rbs" -> R.string.home_vital_blood_glucose
    "fasting blood glucose", "fbs" -> R.string.home_vital_fasting_blood_glucose
    "blood oxygen (spo2)" -> R.string.home_vital_blood_oxygen
    else -> null
}

/** Translated label for an English vital name; the name itself stays the identifier. */
@Composable
fun localizedVitalName(name: String): String = vitalLabelRes(name)?.let { stringResource(it) } ?: name

fun formatValue(value: Double): String {
    return if (value % 1 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString()
    }
}
fun getVitalDisplayName(vitalName: String): String = when (vitalName.lowercase()) {
    "pulse" -> "Pulse"
    "temperature" -> "Temperature"
    "resprate" -> "Respiratory Rate"
    "spo2" -> "SpO2"
    "heartrate" -> "Heart Rate"
    "weight" -> "Weight"
    "height" -> "Height"
    "rbs" -> "Blood Glucose"
    "fbs" -> "Fasting Blood Glucose"
    else -> vitalName
}

/** Adult reference ranges; [vitalName] is the backend name ("Pulse", "RBS", …) or its display name. */
fun vitalStatus(vitalName: String, value: Double): VitalStatus = when (vitalName.lowercase().trim()) {
    // Resting rate: bradycardia < 60, tachycardia > 100.
    "pulse", "heartrate", "heart rate" -> when {
        value in 60.0..100.0 -> VitalStatus.Normal
        value in 50.0..110.0 -> VitalStatus.Borderline
        else -> VitalStatus.Abnormal
    }
    // Backend sends °F; values ≤ 45 are taken as °C.
    "temperature" -> {
        val tempC = if (value > 45) (value - 32) * 5 / 9 else value
        when {
            tempC in 36.1..37.2 -> VitalStatus.Normal
            tempC >= 35.0 && tempC < 38.0 -> VitalStatus.Borderline   // mild hypothermia / low-grade fever
            else -> VitalStatus.Abnormal                                // hypothermia < 35 °C, fever ≥ 38 °C
        }
    }
    "spo2", "oxygen saturation" -> when {
        value >= 95.0 -> VitalStatus.Normal
        value >= 90.0 -> VitalStatus.Borderline
        else -> VitalStatus.Abnormal                                     // hypoxaemia
    }
    "respiratory rate", "resprate", "rr" -> when {
        value in 12.0..20.0 -> VitalStatus.Normal
        value in 10.0..24.0 -> VitalStatus.Borderline
        else -> VitalStatus.Abnormal
    }
    // Random blood sugar: < 54 is level-2 hypoglycaemia, ≥ 200 is in the diabetic range.
    "blood glucose", "glucose", "rbs" -> when {
        value in 70.0..140.0 -> VitalStatus.Normal
        value >= 54.0 && value < 200.0 -> VitalStatus.Borderline
        else -> VitalStatus.Abnormal
    }
    // Fasting: 70–99 normal, 100–125 prediabetes, ≥ 126 diabetes.
    "fbs" -> when {
        value in 70.0..99.0 -> VitalStatus.Normal
        value >= 54.0 && value < 126.0 -> VitalStatus.Borderline
        else -> VitalStatus.Abnormal
    }
    else -> VitalStatus.None
}

/**
 * Normal ≤ 120/80; elevated or stage-1 hypertension up to 139/89 is borderline; ≥ 140 or ≥ 90
 * (stage 2) and hypotension (< 90 or < 60) are abnormal.
 */
fun bpStatus(sys: Double, dia: Double): VitalStatus = when {
    sys < 90 || dia < 60 -> VitalStatus.Abnormal
    sys >= 140 || dia >= 90 -> VitalStatus.Abnormal
    sys <= 120 && dia <= 80 -> VitalStatus.Normal
    else -> VitalStatus.Borderline
}

fun getVitalValueColor(vitalName: String, value: Double): Color = vitalStatus(vitalName, value).color

fun getBpColor(sys: Double, dia: Double): Color = bpStatus(sys, dia).color

@Composable
fun VitalCard(
    title: String,
    value: String,
    unit: String,
    color: Color,
    time: String,
    vitalIds: String = ""
) {
    val navController = LocalNavController.current
    val colors = LocalMyColorScheme.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(shape)
            .background(colors.dashboardContainerColor)
            .clickable {
                val encodedName = Uri.encode(title)
                navController.navigate("${Routes.VITALHISTORY}?vitalIds=$vitalIds&vitalName=$encodedName&unit=${Uri.encode(unit)}")
            }
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = vitalIcon(title),
                contentDescription = null,
                tint = Color(0xFF8A93A3),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = localizedVitalName(title),
                style = AppTextStyles.style14BCN().copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f)
            )
            if (canAddVitalManually(title)) {
                Text(
                    stringResource(R.string.home_add_vital),
                    style = AppTextStyles.style12GCN().copy(fontSize = 11.sp, color = colors.textGreyColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { navController.navigate(Routes.CONNECTION + "/" + Uri.encode(title) + "/" + Uri.encode(unit)) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                color = color,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 28.sp
            )
            if (unit.isNotBlank()) {
                Spacer(Modifier.width(4.dp))
                Text(
                    unit,
                    style = AppTextStyles.style12GCN().copy(fontSize = 13.sp),
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                time,
                style = AppTextStyles.style12GCN().copy(fontSize = 10.sp, color = colors.textDarkColor.copy(alpha = 0.7f)),
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
    }
}

private fun vitalIcon(title: String): ImageVector = when {
    title.contains("pressure", true) -> Icons.Outlined.Speed
    title.contains("pulse", true) || title.contains("heart", true) -> Icons.Outlined.MonitorHeart
    title.contains("spo2", true) || title.contains("oxygen", true) -> Icons.Outlined.WaterDrop
    title.contains("temp", true) -> Icons.Outlined.DeviceThermostat
    title.contains("resp", true) -> Icons.Outlined.Air
    title.contains("glucose", true) || title.contains("rbs", true) || title.contains("sugar", true) -> Icons.Outlined.Bloodtype
    title.contains("weight", true) -> Icons.Outlined.MonitorWeight
    title.contains("height", true) -> Icons.Outlined.Height
    else -> Icons.Outlined.FavoriteBorder
}


fun formatTimeAgo(dateTime: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val date = sdf.parse(dateTime)

        val diff = Date().time - (date?.time ?: 0)

        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)

        when {
            minutes < 1 -> MyApplication.appContext.getString(R.string.home_time_just_now)
            minutes < 60 -> MyApplication.appContext.getString(R.string.home_time_min_ago, minutes)
            hours < 24 -> MyApplication.appContext.getString(R.string.home_time_hr_ago, hours)
            else -> MyApplication.appContext.getString(R.string.home_time_days_ago, TimeUnit.MILLISECONDS.toDays(diff))
        }

    } catch (e: Exception) {
        ""
    }
}
@Composable
fun MiniGraph(color: Color) {

    Canvas(
        modifier = Modifier
            .width(100.dp)
            .height(50.dp)
    ) {

        val path = Path()

        path.moveTo(0f, size.height / 2)

        for (i in 1..10) {

            val x = size.width / 10 * i
            val y = (size.height / 2) + (-20..20).random()

            path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 3f)
        )
    }
}


