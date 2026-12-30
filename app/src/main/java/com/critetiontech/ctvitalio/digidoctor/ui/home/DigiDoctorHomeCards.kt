package com.critetiontech.ctvitalio.digidoctor.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.navigation.DigiDoctorRoutes
import com.critetiontech.ctvitalio.digidoctor.navigation.rememberDigiDoctorEnabled
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.ui.theme.AppTextStyles
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController

// Not red or green: those mean abnormal / normal inside the screens
private val InvestigationAccent = Color(0xFF4F46E5)
private val PrescriptionAccent = Color(0xFF0284C7)

/**
 * Home entries for the Digi Doctor features, in the style of the home quick actions.
 * Renders nothing for patients outside the Digi Doctor client.
 */
@Composable
fun DigiDoctorHomeCards(modifier: Modifier = Modifier) {
    if (!rememberDigiDoctorEnabled()) return
    val navController = LocalNavController.current

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeEntry(
            icon = Icons.Rounded.Science,
            accent = InvestigationAccent,
            title = stringResource(R.string.dd_inv_title),
            subtitle = stringResource(R.string.dd_inv_home_subtitle),
            onClick = { navController.navigate(DigiDoctorRoutes.INVESTIGATIONS) },
        )
        HomeEntry(
            icon = Icons.Rounded.MedicalServices,
            accent = PrescriptionAccent,
            title = stringResource(R.string.dd_rx_title),
            subtitle = stringResource(R.string.dd_rx_home_subtitle),
            onClick = { navController.navigate(DigiDoctorRoutes.PRESCRIPTIONS) },
        )
    }
}

@Composable
private fun HomeEntry(icon: ImageVector, accent: Color, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.dashboardContainerColor)
            .bounceClick(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.1f)),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTextStyles.style14BCN())
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = AppTextStyles.style12GCN())
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(20.dp))
    }
}
