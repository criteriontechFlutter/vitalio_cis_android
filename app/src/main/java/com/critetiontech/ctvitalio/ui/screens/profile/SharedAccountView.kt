package com.critetiontech.ctvitalio.ui.screens.profile

import com.critetiontech.ctvitalio.ui.feedback.HapticIconButton


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.theme.isAppDark
import com.critetiontech.ctvitalio.ui.theme.AppTextStyles
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController
import com.critetiontech.ctvitalio.Routes
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme


// Data Model
data class Member(
    val name: String,
    val id: String
)

// Main Screen
@Composable
fun SharedAccountScreen() {

    val members = listOf(
        Member("Shamsa Juma", "AD87958"),
        Member("Ayush Dhyan", "AD87958"),
        Member("Surya Kala", "AD87958"),
        Member("Sumit Bose", "AD87958")
    )


    val navController = LocalNavController.current
    val colors = LocalMyColorScheme.current
    CommonAppBar(
        title = stringResource(R.string.profile_shared_account),
        actions = {
            Box(modifier = Modifier
                .background(color = colors.btnWhiteColor)
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .clickable {
                    navController.navigate(Routes.ADDMEMBER)
                }) {
                Text(
                    text = stringResource(R.string.profile_add_member),
                    style = AppTextStyles.style12PCB()
                )
            }
        }
    )
    {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.dashboardBackgroundColor)
                .padding(16.dp)
        ) {


            // List
            members.forEach {
                MemberItem(member = it)
            }
        }
    }
}

// Item UI
@Composable
fun MemberItem(member: Member) {

    val colors = LocalMyColorScheme.current
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colors.dashboardContainerColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {

        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Profile Circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(if (isAppDark) colors.borderGreyLightColor else Color.LightGray, CircleShape)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = AppTextStyles.style14BCN(),
                )
                Text(
                    text = member.id,
                    style = AppTextStyles.style12GCN(),
                )
            }

            // Export Icon (Clickable)
            HapticIconButton(
                onClick = {
                    println("Export clicked: ${member.name}")
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = stringResource(R.string.profile_cd_export),
                    tint = colors.btnDarkColor
                )
            }
        }
    }
}