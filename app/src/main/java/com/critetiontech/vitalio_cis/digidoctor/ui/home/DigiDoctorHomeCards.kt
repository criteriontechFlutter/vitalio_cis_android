package com.critetiontech.ctvitalio.digidoctor.ui.home

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.digidoctor.navigation.DigiDoctorRoutes
import com.critetiontech.ctvitalio.digidoctor.navigation.rememberDigiDoctorEnabled
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.utils.AppTextStyles
import com.critetiontech.myapplication.utils.LocalNavController

private val InvestigationAccent = Color(0xFFE11D48)

/**
 * Home entries for the Digi Doctor features, in the style of the home quick actions.
 * Renders nothing for patients outside the Digi Doctor client.
 */
@Composable
fun DigiDoctorHomeCards(modifier: Modifier = Modifier) {
    if (!rememberDigiDoctorEnabled()) return
    val colors = LocalMyColorScheme.current
    val navController = LocalNavController.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.dashboardContainerColor)
            .bounceClick { navController.navigate(DigiDoctorRoutes.INVESTIGATIONS) }
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(InvestigationAccent.copy(alpha = 0.1f)),
        ) {
            Icon(Icons.Rounded.Science, contentDescription = null, tint = InvestigationAccent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.dd_inv_title), style = AppTextStyles.style14BCN())
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.dd_inv_home_subtitle), style = AppTextStyles.style12GCN())
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFAAAAAA), modifier = Modifier.size(20.dp))
    }
}
