package com.critetiontech.ctvitalio.ui.navigation
import androidx.navigation.NavHostController
import androidx.compose.runtime.staticCompositionLocalOf

val LocalNavController = staticCompositionLocalOf<NavHostController> {
    error("NavController not provided")
}