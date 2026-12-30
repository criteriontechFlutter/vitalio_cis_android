package com.critetiontech.ctvitalio

import com.critetiontech.ctvitalio.ui.feedback.AppNavTransitions
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.imePadding
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.critetiontech.ctvitalio.ui.screens.auth.LoginScreen
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.ui.screens.settings.FeatureGate
import com.critetiontech.ctvitalio.ui.navigation.LocalNavController
import com.critetiontech.ctvitalio.ui.screens.activity.AddActivityScreen
import com.critetiontech.ctvitalio.ui.screens.activity.ActivityHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.report.AddLabResultsScreen
import com.critetiontech.ctvitalio.ui.screens.medicine.AddMedicineReminderScreen
import com.critetiontech.ctvitalio.ui.screens.profile.AddMemberScreen
import com.critetiontech.ctvitalio.ui.screens.report.AiReportScreen
import com.critetiontech.ctvitalio.ui.screens.profile.AllergiesScreen
import com.critetiontech.ctvitalio.ui.screens.wellness.ArticleDetailScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.BookingConfirmationScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.BookingDetails
import com.critetiontech.ctvitalio.ui.screens.appointment.BookingDetailsScreen
import com.critetiontech.ctvitalio.ui.screens.device.ConnectWatchScreen
import com.critetiontech.ctvitalio.ui.screens.vital.ConnectionScreen
import com.critetiontech.ctvitalio.ui.screens.device.HealthConnectSyncScreen
import com.critetiontech.ctvitalio.ui.screens.device.OmronDeviceScreen
import com.critetiontech.ctvitalio.ui.screens.device.YonkerDeviceScreen
 import com.critetiontech.ctvitalio.ui.screens.diet.DietChecklistScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.DoctorDetailsScreen
import com.critetiontech.ctvitalio.ui.screens.symptom.SymptomHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.home.DrawerScreen
import com.critetiontech.ctvitalio.ui.screens.profile.EmergencyContactsScreen
import com.critetiontech.ctvitalio.ui.screens.profile.HealthShareScreen
import com.critetiontech.ctvitalio.ui.screens.settings.FAQScreen
import com.critetiontech.ctvitalio.ui.screens.profile.FamilyHealthScreen
import com.critetiontech.ctvitalio.ui.screens.settings.FeedbackScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.FindDoctorsTopSection
import com.critetiontech.ctvitalio.ui.screens.fluid.FluidDataInputScreen
import com.critetiontech.ctvitalio.ui.screens.fluid.FluidInputHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.fluid.FluidOutputHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.medicine.InteractionCheckerScreen
import com.critetiontech.ctvitalio.ui.screens.medicine.InteractionInstructionView
import com.critetiontech.ctvitalio.viewmodel.medicine.InteractionCheckerViewModel
import com.critetiontech.ctvitalio.ui.screens.report.LabReportsScreen
import com.critetiontech.ctvitalio.digidoctor.navigation.digiDoctorGraph
import com.critetiontech.ctvitalio.ui.screens.medicine.ManageMedicationsPreview
import com.critetiontech.ctvitalio.ui.screens.medicine.ManageMedicationsScreen
import com.critetiontech.ctvitalio.ui.screens.profile.MedicalProfileScreen
import com.critetiontech.ctvitalio.ui.screens.medicine.MedicineReminderScreen
import com.critetiontech.ctvitalio.ui.screens.profile.MyObserversScreen
import com.critetiontech.ctvitalio.ui.screens.auth.OtpScreen
import com.critetiontech.ctvitalio.ui.screens.auth.PersonalInfoScreen
import com.critetiontech.ctvitalio.ui.screens.report.PrescriptionScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.PreviewFindDoctors
 import com.critetiontech.ctvitalio.ui.screens.medicine.RemindersScreen
import com.critetiontech.ctvitalio.ui.screens.wellness.ResearchArticlesScreen
import com.critetiontech.ctvitalio.ui.screens.appointment.SelectClinicScreen
import com.critetiontech.ctvitalio.ui.screens.profile.SharedAccountScreen
import com.critetiontech.ctvitalio.ui.screens.symptom.SymptomTrackerScreen
import com.critetiontech.ctvitalio.ui.screens.symptom.SymptomsView
import com.critetiontech.ctvitalio.ui.screens.vital.VitalHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.vital.VitalsScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.BloodScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.ChronicDiseaseScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.CreateAccountPreviewScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.DobScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.FamilyHistoryScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.FluidDetailsScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.FluidIntakeDetailsScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.GenderScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.HeightScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.HydrationScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.LocationScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.RegistrationCompletedView
import com.critetiontech.ctvitalio.ui.screens.onboarding.ReminderPreferenceScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.ReminderScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.ThankYouView
import com.critetiontech.ctvitalio.ui.screens.onboarding.WeightScreen
import com.critetiontech.ctvitalio.ui.screens.onboarding.WelcomeScreen
import com.critetiontech.ctvitalio.ui.theme.LocalThemeViewModel
import com.critetiontech.ctvitalio.ui.theme.MyAppTheme
import com.critetiontech.ctvitalio.consultation.callPush
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.critetiontech.ctvitalio.viewmodel.report.UploadReportViewModel
import com.critetiontech.ctvitalio.viewmodel.report.UploadPrescriptionViewModel
import com.critetiontech.ctvitalio.ui.screens.report.UploadPrescriptionScreen
import com.critetiontech.ctvitalio.ui.screens.report.PrescriptionAnalysisScreen
import com.critetiontech.ctvitalio.ui.adaptive.AdaptiveLayoutProvider
import com.critetiontech.ctvitalio.voice.VoiceNavigationManager
import com.critetiontech.ctvitalio.ui.screens.home.DashboardScreen
import com.google.gson.Gson
import androidx.lifecycle.lifecycleScope
import com.critetiontech.ctvitalio.healthconnect.WearableSync
import kotlinx.coroutines.launch
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState

class MainActivity : ComponentActivity() {

    /** Offers a newer Play Store version inside the app. */
    private lateinit var updater: com.critetiontech.ctvitalio.update.InAppUpdater
    private val updatePrompt = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
    ) { updater.onPromptResult(it.resultCode) }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.critetiontech.ctvitalio.utils.LocaleHelper.wrap(newBase))
    }


    override fun onResume() {
        super.onResume()
        updater.check()
        // Back in the foreground: has the plan expired (or been renewed) meanwhile?
        com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.refresh()
        // Pull new readings from the user's watch/health apps (throttled inside); not while locked
        if (!com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.isLocked) {
            lifecycleScope.launch { WearableSync.syncIfDue(applicationContext) }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        logPushTap(intent)
    }

    /** A push tapped while the app was in the background brings its data in the launch intent. */
    private fun logPushTap(intent: android.content.Intent?) {
        val extras = intent?.extras ?: return
        if (!extras.containsKey("google.message_id")) return
        val data = extras.keySet().associateWith { extras.get(it) }
        android.util.Log.d("FCM", "Opened from push: $data")
        // A call push that Firebase showed itself (app was closed): tapping it means "join"
        val call = extras.callPush()
        if (call is com.critetiontech.ctvitalio.model.CallPush.Incoming) {
            startActivity(com.critetiontech.ctvitalio.consultation.CallActivity.intent(this, call.call, answer = true))
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        updater = com.critetiontech.ctvitalio.update.InAppUpdater(
            manager = com.google.android.play.core.appupdate.AppUpdateManagerFactory.create(applicationContext),
            prefs = getSharedPreferences(com.critetiontech.ctvitalio.update.InAppUpdater.PREFS, MODE_PRIVATE),
            launcher = updatePrompt,
        )
        logPushTap(intent)
        setContent {
            val navController = rememberNavController()
            val uploadReportViewModel: UploadReportViewModel = viewModel()
            val uploadPrescriptionViewModel: UploadPrescriptionViewModel = viewModel()
            val interactionViewModel: InteractionCheckerViewModel = viewModel()
            val context = LocalContext.current
            VoiceNavigationManager.initTts(this)
            AdaptiveLayoutProvider {
            MyAppTheme {
                CompositionLocalProvider(LocalNavController provides navController) {
                    Surface(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize(),
                     ) {
                        val sessionExpired by com.critetiontech.ctvitalio.data.remote.auth.VitalioAuth.sessionExpired.collectAsState()
                        androidx.compose.runtime.LaunchedEffect(sessionExpired) {
                            if (!sessionExpired) return@LaunchedEffect
                            // Several calls can fail together; only the first signs out.
                            if (PrefsManager(context).getPatient() != null) {
                                android.widget.Toast.makeText(context, context.getString(R.string.auth_session_expired), android.widget.Toast.LENGTH_LONG).show()
                                com.critetiontech.ctvitalio.utils.SignOut.run(context)
                                navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                            }
                            com.critetiontech.ctvitalio.data.remote.auth.VitalioAuth.expiryHandled()
                        }
                        NavHost(
                            navController = navController,
                            // The window is adjustResize (manifest), which on Android 15+ no
                            // longer shrinks the window — so shrink every screen above the
                            // keyboard here, once. Screens' own imePadding() then become no-ops.
                            modifier = androidx.compose.ui.Modifier.imePadding(),
                            startDestination = if (PrefsManager(context).getPatient()?.uhId?.isNotEmpty()
                                    ?: false) Routes.DASHBOARD else Routes.LOGIN,
                            enterTransition = AppNavTransitions.enter,
                            exitTransition = AppNavTransitions.exit,
                            popEnterTransition = AppNavTransitions.popEnter,
                            popExitTransition = AppNavTransitions.popExit,
                        ) {
                            composable(Routes.DASHBOARD) { DashboardScreen() }
                            composable(Routes.LOGIN) { LoginScreen() }
                            composable(Routes.LEGAL + "/{page}") { backStackEntry ->
                                val page = backStackEntry.arguments?.getString("page")
                                    ?.let { runCatching { com.critetiontech.ctvitalio.ui.screens.settings.LegalPage.valueOf(it) }.getOrNull() }
                                    ?: com.critetiontech.ctvitalio.ui.screens.settings.LegalPage.PRIVACY
                                com.critetiontech.ctvitalio.ui.screens.settings.LegalWebViewScreen(page)
                            }
                            composable(Routes.MANAGEMEDICAIONS) { FeatureGate(AppFeature.MEDICINE) { ManageMedicationsPreview() } }
                            composable(
                                Routes.ADDMEDICINEREMINDER_PATTERN,
                                arguments = listOf(
                                    navArgument("name") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("doses") { type = NavType.IntType; defaultValue = 0 },
                                    navArgument("note") { type = NavType.StringType; defaultValue = "" },
                                ),
                            ) { entry ->
                                val args = entry.arguments
                                FeatureGate(AppFeature.MEDICINE) {
                                    AddMedicineReminderScreen(
                                        prefillName = args?.getString("name").orEmpty(),
                                        prefillDosesPerDay = args?.getInt("doses") ?: 0,
                                        prefillNote = args?.getString("note").orEmpty(),
                                    )
                                }
                            }
                            composable(Routes.INTERACTIONCHECKER) { FeatureGate(AppFeature.INTERACTION_CHECKER) { InteractionCheckerScreen(viewModel = interactionViewModel) } }
                            composable(Routes.INTERACTIONINSTRUCTION) { FeatureGate(AppFeature.INTERACTION_CHECKER) { InteractionInstructionView(viewModel = interactionViewModel) } }
                            composable(Routes.DIETCHECKLIST) { FeatureGate(AppFeature.DIET) { DietChecklistScreen() } }
                            composable(Routes.NUTRIENTS) { FeatureGate(AppFeature.DIET) { com.critetiontech.ctvitalio.ui.screens.diet.NutrientSearchScreen() } }
                            composable(Routes.DIET_BOX) { FeatureGate(AppFeature.DIET) { com.critetiontech.ctvitalio.ui.screens.diet.DietBoxScreen() } }
                            composable(
                                Routes.DIET_PLAN_BUILDER,
                                arguments = listOf(navArgument("planId") { type = NavType.IntType; defaultValue = -1 }),
                            ) { entry ->
                                val planId = entry.arguments?.getInt("planId")?.takeIf { it > 0 }
                                FeatureGate(AppFeature.DIET) { com.critetiontech.ctvitalio.ui.screens.diet.DietPlanBuilderScreen(planId = planId) }
                            }
                            composable(
                                Routes.DIET_ADD_FOOD,
                                arguments = listOf(navArgument("mealTimeId") { type = NavType.IntType }),
                            ) { entry ->
                                FeatureGate(AppFeature.DIET) { com.critetiontech.ctvitalio.ui.screens.diet.DietAddFoodScreen(mealTimeId = entry.arguments?.getInt("mealTimeId") ?: 1) }
                            }
                            composable(Routes.NUTRITION_ANALYTICS) { FeatureGate(AppFeature.DIET) { com.critetiontech.ctvitalio.ui.screens.diet.NutritionAnalyticsScreen() } }
                            composable(Routes.PRESCRIPTION) { FeatureGate(AppFeature.PRESCRIPTIONS) { PrescriptionScreen() } }
                            composable(Routes.PAYMENT_HISTORY) { FeatureGate(AppFeature.SUBSCRIPTION) { com.critetiontech.ctvitalio.ui.screens.subscription.PaymentHistoryScreen() } }
                            composable(Routes.MY_SUBSCRIPTION) { FeatureGate(AppFeature.SUBSCRIPTION) { com.critetiontech.ctvitalio.ui.screens.subscription.SubscriptionScreen() } }
                            composable(
                                Routes.UPGRADE_PLAN_PATTERN,
                                arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "" }),
                            ) { FeatureGate(AppFeature.SUBSCRIPTION) { com.critetiontech.ctvitalio.ui.screens.subscription.UpgradePlanScreen() } }
                            composable(
                                Routes.PRESCRIPTION_DETAIL,
                                arguments = listOf(
                                    navArgument("pmId") { type = NavType.IntType },
                                    navArgument("doctor") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("dept") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("date") { type = NavType.StringType; defaultValue = "" },
                                )
                            ) { entry ->
                                val args = entry.arguments
                                FeatureGate(AppFeature.PRESCRIPTIONS) {
                                    com.critetiontech.ctvitalio.ui.screens.report.PrescriptionDetailScreen(
                                        pmId = args?.getInt("pmId") ?: 0,
                                        doctorName = args?.getString("doctor")?.takeIf { it.isNotBlank() },
                                        departmentName = args?.getString("dept")?.takeIf { it.isNotBlank() },
                                        visitDate = args?.getString("date")?.takeIf { it.isNotBlank() },
                                    )
                                }
                            }
                            composable(Routes.FLUIDDATAINPUT) { FeatureGate(AppFeature.FLUID) { FluidDataInputScreen() } }
                            composable(Routes.FLUIDOUTPUTHISTORY) { FeatureGate(AppFeature.FLUID) { FluidOutputHistoryScreen() } }
                            composable(Routes.FLUIDINPUTHISTORY) { FeatureGate(AppFeature.FLUID) { FluidInputHistoryScreen() } }
                            composable(
                                route = "${Routes.VITALHISTORY}?vitalIds={vitalIds}&vitalName={vitalName}&unit={unit}",
                                arguments = listOf(
                                    navArgument("vitalIds") { type = NavType.StringType; defaultValue = "" },
                                    navArgument("vitalName") { type = NavType.StringType; defaultValue = "Vital" },
                                    navArgument("unit") { type = NavType.StringType; defaultValue = "" }
                                )
                            ) { backStackEntry ->
                                val vitalIds = backStackEntry.arguments?.getString("vitalIds") ?: ""
                                val vitalName = backStackEntry.arguments?.getString("vitalName") ?: "Vital"
                                val unit = backStackEntry.arguments?.getString("unit") ?: ""
                                FeatureGate(AppFeature.VITALS) { VitalHistoryScreen(vitalIds = vitalIds, vitalName = vitalName, unit = unit) }
                            }
                            composable(
                                Routes.ADDLABRESULTS
                            ) {

                                FeatureGate(AppFeature.LAB_REPORTS) { AddLabResultsScreen(

                                    viewModel =
                                        uploadReportViewModel
                                ) }
                            }

                            composable(
                                Routes.AIREPORT
                            ) {

                                FeatureGate(AppFeature.LAB_REPORTS) { AiReportScreen(

                                    viewModel =
                                        uploadReportViewModel
                                ) }
                            }
                            composable(Routes.UPLOADPRESCRIPTION) {
                                FeatureGate(AppFeature.PRESCRIPTIONS) { UploadPrescriptionScreen(viewModel = uploadPrescriptionViewModel) }
                            }
                            composable(Routes.PRESCRIPTIONANALYSIS) {
                                FeatureGate(AppFeature.PRESCRIPTIONS) { PrescriptionAnalysisScreen(viewModel = uploadPrescriptionViewModel) }
                            }
                            composable(
                                route = Routes.CONNECTION + "/{vitalName}/{unitName}"
                            ) { backStackEntry ->

                                val vitalName =
                                    backStackEntry.arguments
                                        ?.getString("vitalName") ?: ""
                                val unitName =
                                    backStackEntry.arguments
                                        ?.getString("unitName") ?: ""

                                ConnectionScreen(
                                    vitalName = vitalName,
                                    unitName = unitName
                                )
                            }
                            composable(Routes.ARTICALEDETAILS) { ArticleDetailScreen() }
                            composable(Routes.MYOBSERVERS) { MyObserversScreen() }
                            composable(Routes.FAMILYHEALTH) { FeatureGate(AppFeature.FAMILY_HEALTH_HISTORY) { FamilyHealthScreen() } }
                            composable(Routes.ADDACTIVITY) { FeatureGate(AppFeature.ACTIVITY) { AddActivityScreen() } }
                            composable(Routes.ACTIVITYHISTORY) { FeatureGate(AppFeature.ACTIVITY) { ActivityHistoryScreen() } }
                            composable(Routes.REMINDERS) { RemindersScreen() }
                            composable(Routes.EMERGENCYCONTACTS) { FeatureGate(AppFeature.EMERGENCY_CONTACTS) { EmergencyContactsScreen() } }
                            composable(Routes.HEALTHSHARE) { FeatureGate(AppFeature.SHARE_HEALTH_RECORDS) { HealthShareScreen() } }
                            composable(Routes.CONNECTWATCH) { ConnectWatchScreen() }
                            composable(Routes.SHAREDACCOUNT) { SharedAccountScreen() }
                            composable(Routes.ADDMEMBER) { AddMemberScreen() }
                            composable(Routes.FAQ) { FeatureGate(AppFeature.FAQ) { FAQScreen() } }
                            composable(Routes.FEEDBACK) { FeatureGate(AppFeature.FEEDBACK) { FeedbackScreen() } }
                            composable(
                                Routes.OTP,
                                arguments = listOf(navArgument("mobile") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val mobile = backStackEntry.arguments?.getString("mobile") ?: ""
                                OtpScreen(mobile = mobile)
                            }
                            composable(Routes.SELECTCLINIC) { FeatureGate(AppFeature.APPOINTMENTS) { SelectClinicScreen() } }
                            composable(Routes.MEDICALPROFILE) { MedicalProfileScreen() }
                            composable(Routes.BOOKINGDETAILS+"/{bookingDetails}",
                                arguments = listOf(
                                    navArgument("bookingDetails") { type = NavType.StringType }
                                )) {backStackEntry ->
                                val json = backStackEntry.arguments?.getString("bookingDetails")

                                val bookingDetails =
                                    Gson().fromJson(json, BookingDetails::class.java)

                                FeatureGate(AppFeature.APPOINTMENTS) { BookingDetailsScreen(
                                    bookingDetails =bookingDetails) } }

                            composable(Routes.BOOKINGCONFERMATION+"/{bookingDetails}",

                                arguments = listOf(
                                    navArgument("bookingDetails") { type = NavType.StringType }
                                ))
                            { backStackEntry ->

                                val json = backStackEntry.arguments?.getString("bookingDetails")

                                val bookingDetails =
                                    Gson().fromJson(json, BookingDetails::class.java)

                                FeatureGate(AppFeature.APPOINTMENTS) { BookingConfirmationScreen(
                                bookingDetails =bookingDetails

                            ) }
                            }
                            composable(Routes.DOCTORDETAILS+"/{doctorId}/{days}",
                                arguments = listOf(
                                    navArgument("doctorId") { type = NavType.StringType },
                                    navArgument("days") { type = NavType.StringType }
                                )
                            ) { backStackEntry ->

                                val doctorId = backStackEntry.arguments?.getString("doctorId") ?: ""
                                val days = backStackEntry.arguments?.getString("days") ?: ""
                                FeatureGate(AppFeature.APPOINTMENTS) { DoctorDetailsScreen(
                                    doctorId = doctorId,
                                    days = days,
                                 ) } }


                            composable(Routes.ALLERGIESSCREEN) { FeatureGate(AppFeature.ALLERGIES) { AllergiesScreen() } }
                            composable(Routes.VITALS) { FeatureGate(AppFeature.VITALS) { VitalsScreen() } }
                            composable(Routes.SYMPTOMSTRACKER) { FeatureGate(AppFeature.SYMPTOMS) { SymptomTrackerScreen() } }
                            composable(Routes.APPOINTMENTS) { FeatureGate(AppFeature.APPOINTMENTS) { FindDoctorsTopSection() } }
                            composable(Routes.SYMPTOMS) { FeatureGate(AppFeature.SYMPTOMS) { SymptomsView() } }
                            composable(Routes.SYMPTOMSHISTORY) { FeatureGate(AppFeature.SYMPTOMS) { SymptomHistoryScreen() } }
                            composable(Routes.MANAGE_MEDICINE) { FeatureGate(AppFeature.MEDICINE) { ManageMedicationsScreen() } }
                            composable(Routes.MEDICINE) { FeatureGate(AppFeature.MEDICINE) { MedicineReminderScreen() } }
                            composable(Routes.DRAWER) { DrawerScreen() }
                            composable(Routes.PERSONALIFSCREEN) { PersonalInfoScreen() }
                            composable(Routes.LABREPORTS) { FeatureGate(AppFeature.LAB_REPORTS) { LabReportsScreen() } }
                            // Digi Doctor features (client 1285 only): see digidoctor/
                            digiDoctorGraph()
                            composable(Routes.FINDDOCTOR) { FeatureGate(AppFeature.APPOINTMENTS) { PreviewFindDoctors() } }
                            composable(Routes.RESEARCHARTICLES) { ResearchArticlesScreen() }
                            composable(Routes.HEALTHCONNECTSYNC) { HealthConnectSyncScreen() }
                            composable(Routes.PERMISSIONS) { com.critetiontech.ctvitalio.ui.screens.settings.PermissionsScreen() }
                            composable(Routes.OMRON_DEVICE + "/{model}") { backStackEntry ->
                                OmronDeviceScreen(modelCode = backStackEntry.arguments?.getString("model").orEmpty())
                            }
                            composable(Routes.YONKER_DEVICE + "/{kind}") { backStackEntry ->
                                YonkerDeviceScreen(kindCode = backStackEntry.arguments?.getString("kind").orEmpty())
                            }
                            composable("welcome") { WelcomeScreen( ) }
                            composable("gender") { GenderScreen( ) }
                            composable("dob") { DobScreen( ) }
                            composable("blood") { BloodScreen( ) }
                            composable("location") { LocationScreen( ) }
                            composable("reminder") { ReminderScreen( ) }
                            composable("hydration") { HydrationScreen( ) }
                            composable("weight") { WeightScreen( ) }
                            composable("height") { HeightScreen( ) }
                            composable("chronicDisease") { ChronicDiseaseScreen( ) }
                            composable("familyHistory") { FamilyHistoryScreen( ) }
                            composable("createAccount") { CreateAccountPreviewScreen( ) }
                            composable("thankYou") { ThankYouView( ) }
                            composable("reminderPreference") { ReminderPreferenceScreen( ) }
                            composable("fluidIntakeDetails") { FluidIntakeDetailsScreen( ) }
                            composable("fluidDetails") { FluidDetailsScreen( ) }
                            composable("registrationCompleted") { RegistrationCompletedView( ) }
                            composable(Routes.BREATHING_THERAPY) { com.critetiontech.ctvitalio.ui.screens.wellness.BreathingTherapyScreen() }
                            composable(Routes.DIGITAL_TWIN) { com.critetiontech.ctvitalio.ui.screens.wellness.DigitalTwinScreen() }
                            composable(Routes.HEALTH_ORBIT) { com.critetiontech.ctvitalio.ui.screens.home.HealthOrbitScreen() }
                            composable(Routes.EDITPROFILE) { com.critetiontech.ctvitalio.ui.screens.profile.EditProfileScreen() }
                            composable(Routes.MEDICINE_REMINDER_SETTINGS) { FeatureGate(AppFeature.MEDICINE) { com.critetiontech.ctvitalio.ui.screens.medicine.MedicineReminderSettingsScreen() } }
                            composable(Routes.FEATURE_FLAGS_ADMIN) { com.critetiontech.ctvitalio.ui.screens.settings.FeatureFlagsAdminScreen() }
                        }

                        // Status/navigation bar icons that stay readable on every page: dark icons
                        // on the light theme, light icons on the dark theme and on the blue
                        // login/OTP header. Home sets its own (it changes while pulling down).
                        val backStack by navController.currentBackStackEntryAsState()
                        val route = backStack?.destination?.route

                        // Expired plan: the lock screen covers every page but those needed to renew,
                        // however the page was reached (drawer, tabs, a notification, voice).
                        val gate by com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.state.collectAsState()
                        androidx.compose.runtime.LaunchedEffect(route) {
                            com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.refresh()
                        }
                        val locked = gate as? com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.State.Locked
                        if (locked != null && route != null &&
                            route !in com.critetiontech.ctvitalio.viewmodel.subscription.SubscriptionGate.allowedRoutes
                        ) {
                            com.critetiontech.ctvitalio.ui.screens.subscription.SubscriptionLockedScreen(locked.plan)
                        }
                        val updateReady by updater.readyToInstall.collectAsState()
                        com.critetiontech.ctvitalio.ui.components.UpdateReadyBar(
                            // Only on Home, where it covers nothing: on other pages it would sit on Login/Save buttons.
                            visible = updateReady && route == Routes.DASHBOARD,
                            onRestart = updater::install, onLater = updater::hideRestart,
                        )
                        val darkTheme = com.critetiontech.ctvitalio.ui.theme.isAppDark
                        val view = androidx.compose.ui.platform.LocalView.current
                        androidx.compose.runtime.LaunchedEffect(route, darkTheme) {
                            if (route == null || route == Routes.DASHBOARD) return@LaunchedEffect
                            val blueHeader = route == Routes.LOGIN || route == Routes.OTP
                            androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                                isAppearanceLightStatusBars = !darkTheme && !blueHeader
                                isAppearanceLightNavigationBars = !darkTheme
                            }
                        }
                    }
                }
            }
            }
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        updater.release()
        VoiceNavigationManager.releaseTts()
    }
}