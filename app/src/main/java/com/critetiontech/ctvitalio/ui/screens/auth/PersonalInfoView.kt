package com.critetiontech.ctvitalio.ui.screens.auth

import com.critetiontech.ctvitalio.ui.feedback.HapticButton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.font.FontWeight
import com.critetiontech.ctvitalio.ui.components.ProfileRing
import com.critetiontech.ctvitalio.utils.bloodGroupNameFor
import com.critetiontech.ctvitalio.utils.genderNameFor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ContactPhone
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.viewmodel.auth.PersonalInfoViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.components.CommonAppBar
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme



@Composable
fun PersonalInfoScreen(viewModel: PersonalInfoViewModel = viewModel()) {
    val colors = LocalMyColorScheme.current

    // What login (VerifyOTP) and Update Profile saved; re-read each time this screen is shown
    val patient by viewModel.patient.collectAsState()
    val patientRevision by com.critetiontech.ctvitalio.utils.PrefsManager.patientRevision.collectAsState()
    LaunchedEffect(patientRevision) { viewModel.load() }

    val navController = LocalNavController.current
    val p = patient

    CommonAppBar(
        title = stringResource(R.string.profile_personal_info),
        actions = {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.dashboardBackgroundColor)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Profile photo in the same turning ring as the dashboard and drawer
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ProfileRing(size = 116.dp, ringWidth = 3.dp, gap = 3.dp) {
                        AsyncImage(
                            model = p?.imageUrl?.takeIf { it.isNotEmpty() },
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop,
                            error = painterResource(id = R.drawable.img),
                            placeholder = painterResource(id = R.drawable.img),
                            fallback = painterResource(id = R.drawable.img)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        listOfNotNull(p?.firstName, p?.lastName).joinToString(" ").trim(),
                        color = colors.textDarkColor, fontSize = 18.sp, fontWeight = FontWeight.SemiBold
                    )
                    p?.uhId?.takeIf { it.isNotBlank() }?.let {
                        Text(stringResource(R.string.profile_uhid, it), color = colors.textGreyColor, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard {
                        ProfileInfoRow(stringResource(R.string.profile_first_name), p?.firstName.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_last_name), p?.lastName.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_sex), p?.genderName?.ifBlank { null } ?: p?.genderId?.takeIf { it > 0 }?.let(::genderNameFor).orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_date_of_birth), displayDob(p?.dob.orEmpty()))
                        ProfileInfoRow(stringResource(R.string.profile_age), p?.age.orEmpty())
                    }
                    InfoCard {
                        ProfileInfoRow(stringResource(R.string.profile_blood_group), p?.bloodGroupName?.ifBlank { null } ?: p?.bloodGroupId?.let(::bloodGroupNameFor).orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_height), displayMeasure(p?.height))
                        ProfileInfoRow(stringResource(R.string.profile_weight), displayMeasure(p?.weight))
                    }
                    InfoCard {
                        ProfileInfoRow(stringResource(R.string.profile_mobile_no), p?.mobileNo.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_email), p?.emailAddress.orEmpty())
                    }
                    EmergencyContactsLink { navController.navigate(com.critetiontech.ctvitalio.Routes.EMERGENCYCONTACTS) }
                    InfoCard {
                        ProfileInfoRow(stringResource(R.string.profile_street_address), p?.address.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_zip_code), p?.zip.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_city), p?.cityName.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_state), p?.stateName.orEmpty())
                        ProfileInfoRow(stringResource(R.string.profile_country), p?.countryName.orEmpty())
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bottom button → Edit Profile, which saves through the Update Profile API
            HapticButton(
                onClick = { navController.navigate(com.critetiontech.ctvitalio.Routes.EDITPROFILE) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primaryBlueColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(55.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.profile_edit_personal_info))
            }
        }
    }
}

/** "2000-03-01T00:00:00" → "01 Mar 2000"; anything unparseable is shown as is. */
private fun displayDob(raw: String): String {
    if (raw.isBlank()) return ""
    return runCatching {
        java.time.LocalDate.parse(raw.take(10)).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.getDefault()))
    }.getOrDefault(raw)
}

/** "176.00/cm" → "176 cm", "76.50/kg" → "76.5 kg". */
private fun displayMeasure(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val (value, unit) = raw.split("/", limit = 2).let { it[0].trim() to it.getOrNull(1)?.trim().orEmpty() }
    val number = value.toDoubleOrNull() ?: return raw
    if (number <= 0) return ""
    val shown = if (number % 1.0 == 0.0) number.toLong().toString() else number.toString()
    return "$shown $unit".trim()
}

/** Row that opens Emergency Contacts, styled like the info cards around it. */
@Composable
private fun EmergencyContactsLink(onClick: () -> Unit) {
    val colors = LocalMyColorScheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.dashboardContainerColor)
            .bounceClick(onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primaryBlueColor.copy(alpha = 0.12f)),
        ) {
            Icon(Icons.Rounded.ContactPhone, contentDescription = null, tint = colors.primaryBlueColor, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.profile_menu_emergency_contacts), color = colors.textDarkColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.profile_emergency_contacts_link_subtitle), color = colors.textGreyColor, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textGreyColor)
    }
}

@Composable
fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalMyColorScheme.current
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = colors.dashboardContainerColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun ProfileInfoRow(label: String, value: String) {
    val colors = LocalMyColorScheme.current
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = colors.textGreyColor,
            fontSize = 14.sp,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = value.ifEmpty { "—" },
            color = colors.textDarkColor,
            fontSize = 14.sp,
            modifier = Modifier.weight(0.6f)
        )
    }
}