package com.critetiontech.ctvitalio

object Routes {

    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val OTP = "otp/{mobile}"
    const val VITALS = "vitals"
    const val FLUID = "fluid"
    const val SYMPTOMSTRACKER = "symptomsTracker"
    const val SYMPTOMS = "symptoms"
    const val SYMPTOMSHISTORY = "symptomsHistory"
    const val MEDICINETAILS = "medicinedetails"
    const val DIGITAL_TWIN = "digital_twin"
    const val HEALTH_ORBIT = "health_orbit"
    const val MEDICINE = "medicine"
    const val DIET = "diet"
    const val INTERACTION = "interaction"
    const val APPOINTMENTS = "appointments"
    const val ARTICLES = "articles"
    const val MANAGE_MEDICINE = "manageMedicine"
    const val FINDDOCTOR = "findDoctor"
    const val DOCTORDETAILS = "doctorDetails"
    const val BOOKINGCONFERMATION = "bookingConfirmation"
    const val BOOKINGDETAILS = "bookingDetails"
    const val SELECTCLINIC = "selectClinic"
    const val DRAWER = "drawer"
    const val PERSONALIFSCREEN = "personalInfoScreen"
    const val LABREPORTS = "labReports"
    const val ALLERGIESSCREEN = "AllergiesScreen"
    const val ADDLABRESULTS = "AddLabResultsScreen"
    const val MANAGEMEDICAIONS  = "ManageMedicationsPreview"
    const val ADDMEDICINEREMINDER  = "AddMedicineReminderScreen"
    /** [ADDMEDICINEREMINDER] with optional pre-fill; the bare route still matches. */
    const val ADDMEDICINEREMINDER_PATTERN = "AddMedicineReminderScreen?name={name}&doses={doses}&note={note}"

    /** Reminder form pre-filled from a prescription line: medicine to search, doses a day (0 = unknown), note. */
    fun addMedicineReminder(name: String, dosesPerDay: Int, note: String): String {
        fun enc(v: String) = android.net.Uri.encode(v)
        return "AddMedicineReminderScreen?name=${enc(name)}&doses=$dosesPerDay&note=${enc(note)}"
    }
    const val INTERACTIONCHECKER  = "InteractionCheckerScreen"
    const val INTERACTIONINSTRUCTION = "InteractionInstructionScreen"
    const val DIETCHECKLIST  = "DietChecklistScreen"
    const val NUTRIENTS = "NutrientSearchScreen"
    const val DIET_BOX = "DietBoxScreen"
    const val DIET_PLAN_BUILDER = "DietPlanBuilderScreen?planId={planId}"
    const val DIET_ADD_FOOD = "DietAddFoodScreen/{mealTimeId}"
    const val NUTRITION_ANALYTICS = "NutritionAnalyticsScreen"

    fun dietPlanBuilder(planId: Int? = null) = if (planId == null) "DietPlanBuilderScreen" else "DietPlanBuilderScreen?planId=$planId"
    fun dietAddFood(mealTimeId: Int) = "DietAddFoodScreen/$mealTimeId"
    const val PRESCRIPTION  = "PrescriptionScreen"
    const val PRESCRIPTION_DETAIL = "PrescriptionDetailScreen/{pmId}?doctor={doctor}&dept={dept}&date={date}"

    fun prescriptionDetail(pmId: Int, doctor: String?, department: String?, date: String?): String {
        fun enc(v: String?) = android.net.Uri.encode(v.orEmpty())
        return "PrescriptionDetailScreen/$pmId?doctor=${enc(doctor)}&dept=${enc(department)}&date=${enc(date)}"
    }
    const val FLUIDDATAINPUT  = "FluidDataInputScreen"
    const val FLUIDOUTPUTHISTORY  = "FluidOutputHistoryScreen"
    const val FLUIDINPUTHISTORY  = "FluidInputHistoryScreen"
    const val VITALHISTORY  = "VitalHistoryScreen"
    const val CONNECTION  = "ConnectionScreen"
    const val ARTICALEDETAILS  = "ArticleDetailScreen"
    const val MYOBSERVERS  = "MyObserversScreen"
    const val FAMILYHEALTH  = "FamilyHealthScreen"
    const val ADDACTIVITY  = "AddActivityScreen"
    const val ACTIVITYHISTORY  = "ActivityHistoryScreen"
    const val REMINDERS  = "RemindersScreen"
    const val EMERGENCYCONTACTS  = "EmergencyContactsScreen"
    const val HEALTHSHARE  = "HealthShareScreen"
    const val CONNECTWATCH  = "ConnectWatchScreen"
    const val SHAREDACCOUNT  = "SharedAccountScreen"
    const val ADDMEMBER  = "AddMemberScreen"
    const val FAQ  = "FAQScreen"
    const val FEEDBACK  = "FeedbackScreen"
    const val MEDICALPROFILE  = "MedicalProfileScreen"
    const val RESEARCHARTICLES  = "ResearchArticlesScreen"
    const val AIREPORT  = "AiReportScreen"
    const val UPLOADPRESCRIPTION  = "UploadPrescriptionScreen"
    const val PRESCRIPTIONANALYSIS  = "PrescriptionAnalysisScreen"
    const val HEALTHCONNECTSYNC = "HealthConnectSyncScreen"
    const val OMRON_DEVICE = "OmronDeviceScreen"
    const val YONKER_DEVICE = "YonkerDeviceScreen"
    const val PERMISSIONS = "PermissionsScreen"
    /** Terms / Privacy web page; append "/TERMS" or "/PRIVACY" (LegalPage name). */
    const val LEGAL = "LegalScreen"
    const val BREATHING_THERAPY = "BreathingTherapyScreen"
    const val EDITPROFILE = "EditProfileScreen"
    const val MEDICINE_REMINDER_SETTINGS = "MedicineReminderSettingsScreen"
    const val FEATURE_FLAGS_ADMIN = "FeatureFlagsAdminScreen"
    const val MY_SUBSCRIPTION = "MySubscriptionScreen"
    const val UPGRADE_PLAN = "UpgradePlanScreen"
    const val PAYMENT_HISTORY = "PaymentHistoryScreen"
    /** Upgrade Plan's nav pattern; mode=renew opens it as Renew Plan. */
    const val UPGRADE_PLAN_PATTERN = "$UPGRADE_PLAN?mode={mode}"
    fun upgradePlan(renew: Boolean = false) = if (renew) "$UPGRADE_PLAN?mode=renew" else UPGRADE_PLAN

}