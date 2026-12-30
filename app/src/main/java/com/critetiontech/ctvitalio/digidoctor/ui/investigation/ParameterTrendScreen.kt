package com.critetiontech.ctvitalio.digidoctor.ui.investigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.domain.model.HealthStatus
import com.critetiontech.ctvitalio.digidoctor.domain.model.LabTrendPoint
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme

/** Past readings of one lab parameter, drawn against its normal range. */
@Composable
fun ParameterTrendScreen(
    parameterId: Int,
    name: String,
    unit: String,
    viewModel: ParameterTrendViewModel = viewModel(),
) {
    val colors = LocalMyColorScheme.current
    LaunchedEffect(parameterId) { viewModel.load(parameterId) }
    val state by viewModel.points.collectAsState()

    CommonAppBar(title = name.ifBlank { stringResource(R.string.dd_inv_trend_title) }) {
        Box(Modifier.fillMaxSize().background(colors.dashboardBackgroundColor)) {
            LoadStateContent(
                state,
                isEmpty = { it.isEmpty() },
                emptyMessage = stringResource(R.string.dd_inv_trend_empty),
                onRetry = viewModel::retry,
            ) { points ->
                val latest = points.last()
                LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding) {
                    item {
                        InvestigationCard {
                            Text(stringResource(R.string.dd_inv_trend_latest), color = colors.textGreyColor, fontSize = 13.sp)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    latest.value.display(),
                                    color = latest.status().color(colors.textDarkColor),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (unit.isNotBlank()) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(unit, color = colors.textGreyColor, fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
                                }
                            }
                            Text(formatIsoDateTime(latest.takenAt), color = colors.textGreyColor, fontSize = 13.sp)
                            if (latest.min != null && latest.max != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.dd_inv_trend_range, latest.min.display(), latest.max.display()),
                                    color = colors.textGreyColor,
                                    fontSize = 13.sp,
                                )
                            }
                            if (points.size > 1) {
                                Spacer(Modifier.height(20.dp))
                                TrendChart(points, Modifier.fillMaxWidth().height(200.dp))
                            }
                        }
                    }
                    item {
                        InvestigationCard {
                            Text(stringResource(R.string.dd_inv_trend_history), color = colors.textDarkColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            points.asReversed().forEachIndexed { i, p ->
                                if (i > 0) HorizontalDivider(color = colors.borderGreyLightColor.copy(alpha = 0.5f))
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                    Text(formatIsoDateTime(p.takenAt), color = colors.textGreyColor, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    if (p.status() != HealthStatus.UNKNOWN) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(p.status().color(colors.textDarkColor)))
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        listOf(p.value.display(), unit).filter { it.isNotBlank() }.joinToString(" "),
                                        color = p.status().color(colors.textDarkColor),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LabTrendPoint.isOutOfRange(): Boolean =
    (min != null && value < min) || (max != null && value > max)

/** Normal (green) only when there's a range to be inside; no range, no colour. */
private fun LabTrendPoint.status(): HealthStatus = when {
    isOutOfRange() -> HealthStatus.ABNORMAL
    min != null || max != null -> HealthStatus.NORMAL
    else -> HealthStatus.UNKNOWN
}

/** 11.30 → "11.3", 5400.0 → "5400". */
private fun Double.display(): String =
    if (this % 1.0 == 0.0) toLong().toString() else String.format(java.util.Locale.US, "%.2f", this).trimEnd('0').trimEnd('.')

/** Line of the readings in time order, over a shaded band for the normal range. */
@Composable
private fun TrendChart(points: List<LabTrendPoint>, modifier: Modifier) {
    val colors = LocalMyColorScheme.current
    val line = colors.primaryBlueColor
    val band = colors.primaryBlueColor.copy(alpha = 0.08f)
    val grid = colors.borderGreyLightColor.copy(alpha = 0.6f)
    val low = points.last().min
    val high = points.last().max

    val values = points.map { it.value } + listOfNotNull(low, high)
    val span = (values.max() - values.min()).takeIf { it > 0 } ?: 1.0
    val yMin = values.min() - span * 0.15
    val yMax = values.max() + span * 0.15

    Canvas(modifier) {
        val pad = 8.dp.toPx()
        val w = size.width - pad * 2
        val h = size.height - pad * 2
        fun x(i: Int) = pad + if (points.size == 1) w / 2 else w * i / (points.size - 1)
        fun y(v: Double) = pad + (h * (1 - (v - yMin) / (yMax - yMin))).toFloat()

        if (low != null && high != null) {
            drawRect(band, topLeft = Offset(0f, y(high)), size = Size(size.width, y(low) - y(high)))
            drawLine(grid, Offset(0f, y(high)), Offset(size.width, y(high)), strokeWidth = 1.dp.toPx())
            drawLine(grid, Offset(0f, y(low)), Offset(size.width, y(low)), strokeWidth = 1.dp.toPx())
        }

        val path = Path()
        points.forEachIndexed { i, p ->
            if (i == 0) path.moveTo(x(i), y(p.value)) else path.lineTo(x(i), y(p.value))
        }
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        points.forEachIndexed { i, p ->
            val c = Offset(x(i), y(p.value))
            drawCircle(colors.dashboardContainerColor, radius = 6.dp.toPx(), center = c)
            drawCircle(if (p.isOutOfRange()) AbnormalRed else line, radius = 4.dp.toPx(), center = c)
        }
    }
}
