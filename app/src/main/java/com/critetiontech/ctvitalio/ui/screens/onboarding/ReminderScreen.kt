package com.critetiontech.ctvitalio.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.ui.feedback.HapticTextButton

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController
import com.critetiontech.ctvitalio.ui.screens.onboarding.components.OnboardingLayout
import com.critetiontech.ctvitalio.ui.screens.onboarding.components.SelectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen( ) {

    val navController = LocalNavController.current
    val timeState = rememberTimePickerState()
    var show by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf<String?>(null) }

    if (show) {
        com.critetiontech.ctvitalio.ui.components.AppTimePickerDialog(
            initialHour = timeState.hour,
            initialMinute = timeState.minute,
            onDismiss = { show = false },
            onConfirm = { h, m ->
                timeState.hour = h
                timeState.minute = m
                time = "%d:%02d".format(h, m)
                show = false
            },
            title = stringResource(R.string.auth_onb_reminder_time),
        )
    }

    OnboardingLayout(
        title = stringResource(R.string.auth_onb_set_reminder),
        buttonText = stringResource(R.string.auth_common_next),
        onNext = { navController.navigate("hydration") }
    ) {
        SelectionCard(time ?: stringResource(R.string.auth_onb_select_time), false) { show = true }
    }
}