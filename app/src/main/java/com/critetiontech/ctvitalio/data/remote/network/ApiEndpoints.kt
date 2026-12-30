package com.critetiontech.ctvitalio.data.remote.network

import com.critetiontech.ctvitalio.config.ApiConfig

/** Paths of the Vitalio backend APIs. Hosts are in [ApiConfig]; the client for each host is in [ApiClients]. */
object ApiEndpoints {
    const val corporateEmployeeLogin = "api/LogInForVitalioApp/SendLoginOtp"
    const val verifyLogInOTPForSHFCApp = "api/LogInForVitalioApp/VerifyOTP"
    /** On ApiConfig.MODULE_4084. Same request and answer as VerifyOTP, plus a login `token`. Not on every server yet. */
    const val verifyPatientOtp = "api/Users/VerifyPatientOTP"
    /** On ApiConfig.MODULE_4084. POST {refreshToken}: new `token` and `refreshToken`, or 401 when the login has ended. */
    const val refreshToken = "api/Users/RefreshToken"
    const val revokeToken = "api/Users/RevokeToken"
    /** GET UHID, deviceToken: stops this phone's pushes for the patient. */
    const val logout = "api/LogInForVitalioApp/LogOutOTPForVitalioApp"
    const val getPatientDetailsByMobileNo = "api/PatientRegistration/GetPatientDetailsByMobileNo"
    const val fetchLastVital = "api/PatientVital/FetchLastVital"
    const val addVital = "api/PatientVital/AddVital"
    const val getSymptoms = "api/PatientPrescription/FetchSymtomsOrDiagnosis"
    const val insertSymtoms = "api/PatientPrescription/AddSymtomsOrDiagnosis"
    const val getProblemsWithIcon = "Patient/getProblemsWithIcon"
    const val getAllProblems = "Patient/getAllProblems"
    const val getAllDepartmentMaster = "api/DepartmentMaster/GetAllDepartmentMaster"
    const val fetchDoctorsAvalability = "api/DoctorShiftConfiguration/GetDoctorShiftConfiguration"
    const val fetchDoctorShiftConfig = "api/DoctorShiftConfiguration/GetDoctorShiftConfigurationByDoctorId"
    const val getDoctorProfile = "api/Users/GetDoctorProfile"
    const val fetchAvailableSlots = "api/DoctorOPDSchedule/FetchAvailableSlots"
    const val bookAppointment = "api/PatientRegistration/BookAppointment"
    const val addOutput = "api/output/AddOutput"
    const val fetchOutput = "api/output/FetchOutput"
    const val outputSummaryByDateRange = "api/output/OutputSummaryByDateRange"
    const val getManualFoodAssignList = "api/ManualFoodAssign/GetManualFoodAssignList"
    const val addIntake = "api/FoodIntake/AddIntake"
    const val fetchIntake = "api/FoodIntake/FetchIntake"
    const val fluidSummaryByDateRange = "api/ManualFoodAssign/FluidSummaryByDateRange"

    // Diet plans (ApiClients.module4094)
    const val getAllDietPlanByPid = "api/DietPlan/GetAllDietPlanByPid"
    const val getDietPlanByDay = "api/DietPlan/GetDietPlanByDay"
    const val updateDietPlanStatus = "api/DietPlan/UpdateDietPlanStatus"
    const val removeDietPlan = "api/DietPlan/RemoveDietPlan"
    const val updateDietIntake = "api/DietPlan/UpdateDietIntake"
    const val insertDietPlan = "api/DietPlan/InsertDietPlan"
    const val getDailyDietOverview = "api/DietPlan/GetDailyDietOverview"
    const val uploadLabreportUrl = "${ApiConfig.AI_UPLOAD}uploadLabreport/"
    const val fetchMedia = "api/PatientMediaData/FetchMedia"
    const val fetchVitalByDate = "api/PatientVital/FetchVitalByDate"
    const val fetchVitalAnalytics = "api/PatientVital/FetchVitalAnalytics"
    const val fetchPatientMedicineIntake = "api/PatientMedicineIntake/FetchPatientMedicineIntake"
    const val fetchPatientMedicineIntakeByDate = "api/PatientMedicineIntake/FetchPatientMedicineIntakeByDate"
    const val insertMedicineIntake = "api/PatientMedicineIntake/InsertEmployeeMedicineIntake"
    const val updatePatientProfile = "api/PatientRegistration/UpdatePatientProfile"
    const val addAllergies = "api/PatientPrescription/AddAllergies"
    const val fetchAllergies = "api/PatientPrescription/FetchAllergies"
    /** jsonAllergy: a JSON array of one allergy, found by its `id`. Says success even if no record matches. */
    const val updateAllergies = "api/PatientPrescription/UpdateAllergies"
    /** id: the allergy's `id` from FetchAllergies. Says success even if no record matches. */
    const val deleteAllergies = "api/PatientPrescription/DeleteAllergies"
    const val getPatientDashboardData = "api/PatientDashboard/GetPatientDashboardData"
    const val fetchUpcomingAppointmentList = "api/PatientRegistration/FetchUpcomingAppointmentList"
    const val appointmentHistory = "api/PatientRegistration/AppointmentHistory"
    const val fetchShiftTypeSetting = "api/ShiftMaster/FetchShiftTypeSetting"
    const val fetchSchedule = "api/DoctorOPDSchedule/FetchSchedule"
    const val getLatestToken = "api/PatientRegistration/GetLatestToken"
    const val fetchConsent = "api/ConcentMaster/FetchConcent"
    const val addConsent = "api/PatientPrescription/AddConcent"

    // Activity
    const val getAllActivityMaster = "api/ActivityMaster/GetAllActivityMaster"
    const val fetchPatientActivity = "api/PatientPhysicalActivityTracker/FetchPatientActivity"
    const val addPatientActivity = "api/PatientPhysicalActivityTracker/AddPatientActivity"
    const val removePatientActivity = "api/PatientPhysicalActivityTracker/RemovePatientActivity"

    // Emergency contacts
    const val getEmergencyContacts = "api/EmergencyContact/GetEmergencyContactByPid"
    const val insertEmergencyContact = "api/EmergencyContact/InsertEmergencyContact"
    const val updateEmergencyContact = "api/EmergencyContact/UpdateEmergencyContact"
    const val removeEmergencyContact = "api/EmergencyContact/RemoveEmergencyContact"

    // Health record sharing
    const val getAllHealthShareLinks = "api/PatientHealthShare/GetAllPatientHealthShareLinks"
    const val generateHealthShareLink = "api/PatientHealthShare/GeneratePatientHealthShareLink"
    const val revokeHealthShareLink = "api/PatientHealthShare/RevokePatientHealthLink"

    // Family health history
    const val getFamilyHealthHistory = "api/PatientFamilyHealthHistory/GetPatientFamilyHealthHistory"
    const val insertFamilyHealthHistory = "api/PatientFamilyHealthHistory/InsertPatientFamilyHealthHistory"
    const val deleteFamilyHealthHistory = "api/PatientFamilyHealthHistory/DeletePatientFamilyHealthHistory"
    const val getAllDiseases = "api/KnowMedApis/getAllDiseaseByAlphabet"

    // Video consultation (ApiClients.consultation)
    const val consultationJoin = "api/consultation/join"
    const val consultationDecline = "api/consultation/decline"
    const val consultationEnd = "api/consultation/end"

    // Care-team chat (ApiClients.chat). Routes sit at the server root, no "api/" prefix.
    const val saveUserChat = "SaveUserChat"
    const val getUserChat = "GetUserChat"
    /** Creates the patient's chat group with the nurse, for the first message. Its id comes from the hub's AddUser. */
    const val chatCreateGroup = "CreateGroup"
    /** SignalR hub path, appended to ApiConfig.MODULE_4100. */
    const val chatHub = "ChatHubService"

    // Subscription and billing (plans on 4082, payment modes on 4119, bills on 4088)
    const val getSubscriptionDetails = "api/PatientRegistration/GetSubscriptionDetailsByPid"
    const val getAllSubscriptionPlans = "api/SubscriptionPlan/GetAllSubscriptionPlans"
    const val getAllFeatureAddOn = "api/FeatureAddOn/GetAllFeatureAddOn"
    const val getPaymentModes = "api/PaymentModeMaster/GetPaymentModeMaster"
    const val upgradePatientPlan = "api/PatientRegistration/UpgradePatientPlan"
    const val addBill = "api/Billing/AddBill"
    const val fetchPreviousBills = "api/Billing/FetchPreviousBills"
    const val getFeatureUsage = "api/ActivityLogs/GetFeatureUsage"
    const val logFeatureUse = "api/ActivityLogs/PatientSubscriptionLogs"

    // Past prescriptions
    const val patientMedicalSummary = "api/PatientHistoryByUHID/PatientMedicalSummary"
    const val patientMedicalDetails = "api/PatientHistoryByUHID/PatientMedicalDetails"
}
