package com.critetiontech.ctvitalio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.domain.model.LoginPatient
import com.critetiontech.ctvitalio.ui.feedback.bounceClick
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme

/**
 * Lists the patients linked to one mobile number: photo (or initial), name, age • gender and UHID.
 * Used at login to pick who signs in, and in the drawer to switch member. [currentUhid], when set,
 * is marked and can't be picked again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberPickerSheet(
    members: List<LoginPatient>,
    title: String,
    subtitle: String?,
    onSelect: (LoginPatient) -> Unit,
    onDismiss: () -> Unit,
    currentUhid: String? = null,
) {
    val colors = LocalMyColorScheme.current
    val accent = Color(0xFF1E63D5)
    AppBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
        icon = Icons.Rounded.People,
        iconTint = accent,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            modifier = Modifier.heightIn(max = 420.dp),
        ) {
            items(members, key = { it.uhid }) { member ->
                val isCurrent = member.uhid == currentUhid
                val shape = RoundedCornerShape(14.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .then(if (isCurrent) Modifier.background(accent.copy(alpha = 0.06f)) else Modifier)
                        .border(
                            if (isCurrent) 1.5.dp else 1.dp,
                            if (isCurrent) accent.copy(alpha = 0.6f) else colors.borderGreyLightColor.copy(alpha = 0.6f),
                            shape,
                        )
                        .bounceClick(enabled = !isCurrent) { onSelect(member) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    // Initial underneath; the photo covers it once loaded, and a missing or broken photo leaves it showing
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)),
                    ) {
                        Text(
                            text = member.name.trim().firstOrNull()?.uppercase() ?: "?",
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        if (member.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = member.imageUrl,
                                contentDescription = stringResource(R.string.profile_cd_profile_photo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = member.name.ifBlank { member.uhid },
                            color = colors.textDarkColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val gender = when (member.genderId) {
                            1 -> stringResource(R.string.auth_onb_gender_male)
                            2 -> stringResource(R.string.auth_onb_gender_female)
                            3 -> stringResource(R.string.auth_onb_gender_other)
                            else -> ""
                        }
                        val details = listOf(member.age, gender).filter { it.isNotBlank() }.joinToString(" • ")
                        if (details.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(text = details, color = colors.textGreyColor, fontSize = 12.sp, maxLines = 1)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.auth_otp_pick_patient_uhid, member.uhid),
                            color = colors.textGreyColor,
                            fontSize = 12.sp,
                        )
                    }
                    if (isCurrent) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.profile_member_current),
                            tint = accent,
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textGreyColor,
                        )
                    }
                }
            }
        }
    }
}
