package com.critetiontech.ctvitalio.data.remote.network

import com.critetiontech.ctvitalio.config.ApiConfig

/** Paths of the Vitalio backend APIs. Hosts are in [ApiConfig]; the client for each host is in [ApiClients]. */
object ApiEndpoints {
    const val CORPORATE_EMPLOYEE_LOGIN = "api/LogInForVitalioApp/SendLoginOtp"
    const val VERIFY_LOG_IN_OTP_FOR_SHFC_APP = "api/LogInForVitalioApp/VerifyOTP"
    /** On ApiConfig.MODULE_4084. Same request and answer as VerifyOTP, plus a login `token`. Not on every server yet. */
    const val VERIFY_PATIENT_OTP = "api/Users/VerifyPatientOTP"
    /** On ApiConfig.MODULE_4084. POST {refreshToken}: new `token` and `refreshToken`, or 401 when the login has ended. */
    const val REFRESH_TOKEN = "api/Users/RefreshToken"
    const val REVOKE_TOKEN = "api/Users/RevokeToken"
    /** GET UHID, deviceToken: stops this phone's pushes for the patient. */
    const val LOGOUT = "api/LogInForVitalioApp/LogOutOTPForVitalioApp"
    const val GET_PATIENT_DETAILS_BY_MOBILE_NO = "api/PatientRegistration/GetPatientDetailsByMobileNo"
    const val FETCH_LAST_VITAL = "api/PatientVital/FetchLastVital"
    const val ADD_VITAL = "api/PatientVital/AddVital"
    const val GET_SYMPTOMS = "api/PatientPrescription/FetchSymtomsOrDiagnosis"
    const val INSERT_SYMTOMS = "api/PatientPrescription/AddSymtomsOrDiagnosis"
    const val GET_PROBLEMS_WITH_ICON = "Patient/getProblemsWithIcon"
    const val GET_ALL_PROBLEMS = "Patient/getAllProblems"
    const val GET_ALL_DEPARTMENT_MASTER = "api/DepartmentMaster/GetAllDepartmentMaster"
    const val FETCH_DOCTORS_AVALABILITY = "api/DoctorShiftConfiguration/GetDoctorShiftConfiguration"
    const val FETCH_DOCTOR_SHIFT_CONFIG = "api/DoctorShiftConfiguration/GetDoctorShiftConfigurationByDoctorId"
    const val GET_DOCTOR_PROFILE = "api/Users/GetDoctorProfile"
    const val FETCH_AVAILABLE_SLOTS = "api/DoctorOPDSchedule/FetchAvailableSlots"
    const val BOOK_APPOINTMENT = "api/PatientRegistration/BookAppointment"
    const val ADD_OUTPUT = "api/output/AddOutput"
    const val FETCH_OUTPUT = "api/output/FetchOutput"
    const val OUTPUT_SUMMARY_BY_DATE_RANGE = "api/output/OutputSummaryByDateRange"
    const val GET_MANUAL_FOOD_ASSIGN_LIST = "api/ManualFoodAssign/GetManualFoodAssignList"
    const val ADD_INTAKE = "api/FoodIntake/AddIntake"
    const val FETCH_INTAKE = "api/FoodIntake/FetchIntake"
    const val FLUID_SUMMARY_BY_DATE_RANGE = "api/ManualFoodAssign/FluidSummaryByDateRange"

    // Diet plans (ApiClients.module4094)
    const val GET_ALL_DIET_PLAN_BY_PID = "api/DietPlan/GetAllDietPlanByPid"
    const val GET_DIET_PLAN_BY_DAY = "api/DietPlan/GetDietPlanByDay"
    const val UPDATE_DIET_PLAN_STATUS = "api/DietPlan/UpdateDietPlanStatus"
    const val REMOVE_DIET_PLAN = "api/DietPlan/RemoveDietPlan"
    const val UPDATE_DIET_INTAKE = "api/DietPlan/UpdateDietIntake"
    const val INSERT_DIET_PLAN = "api/DietPlan/InsertDietPlan"
    const val GET_DAILY_DIET_OVERVIEW = "api/DietPlan/GetDailyDietOverview"
    const val UPLOAD_LABREPORT_URL = "${ApiConfig.AI_UPLOAD}uploadLabreport/"
    const val FETCH_MEDIA = "api/PatientMediaData/FetchMedia"
    const val FETCH_VITAL_BY_DATE = "api/PatientVital/FetchVitalByDate"
    const val FETCH_VITAL_ANALYTICS = "api/PatientVital/FetchVitalAnalytics"
    const val FETCH_PATIENT_MEDICINE_INTAKE = "api/PatientMedicineIntake/FetchPatientMedicineIntake"
    const val FETCH_PATIENT_MEDICINE_INTAKE_BY_DATE = "api/PatientMedicineIntake/FetchPatientMedicineIntakeByDate"
    const val INSERT_MEDICINE_INTAKE = "api/PatientMedicineIntake/InsertEmployeeMedicineIntake"
    const val UPDATE_PATIENT_PROFILE = "api/PatientRegistration/UpdatePatientProfile"
    const val ADD_ALLERGIES = "api/PatientPrescription/AddAllergies"
    const val FETCH_ALLERGIES = "api/PatientPrescription/FetchAllergies"
    /** jsonAllergy: a JSON array of one allergy, found by its `id`. Says success even if no record matches. */
    const val UPDATE_ALLERGIES = "api/PatientPrescription/UpdateAllergies"
    /** id: the allergy's `id` from FetchAllergies. Says success even if no record matches. */
    const val DELETE_ALLERGIES = "api/PatientPrescription/DeleteAllergies"
    const val GET_PATIENT_DASHBOARD_DATA = "api/PatientDashboard/GetPatientDashboardData"
    const val FETCH_UPCOMING_APPOINTMENT_LIST = "api/PatientRegistration/FetchUpcomingAppointmentList"
    const val APPOINTMENT_HISTORY = "api/PatientRegistration/AppointmentHistory"
    const val FETCH_SHIFT_TYPE_SETTING = "api/ShiftMaster/FetchShiftTypeSetting"
    const val FETCH_SCHEDULE = "api/DoctorOPDSchedule/FetchSchedule"
    const val GET_LATEST_TOKEN = "api/PatientRegistration/GetLatestToken"
    const val FETCH_CONSENT = "api/ConcentMaster/FetchConcent"
    const val ADD_CONSENT = "api/PatientPrescription/AddConcent"

    // Activity
    const val GET_ALL_ACTIVITY_MASTER = "api/ActivityMaster/GetAllActivityMaster"
    const val FETCH_PATIENT_ACTIVITY = "api/PatientPhysicalActivityTracker/FetchPatientActivity"
    const val ADD_PATIENT_ACTIVITY = "api/PatientPhysicalActivityTracker/AddPatientActivity"
    const val REMOVE_PATIENT_ACTIVITY = "api/PatientPhysicalActivityTracker/RemovePatientActivity"

    // Emergency contacts
    const val GET_EMERGENCY_CONTACTS = "api/EmergencyContact/GetEmergencyContactByPid"
    const val INSERT_EMERGENCY_CONTACT = "api/EmergencyContact/InsertEmergencyContact"
    const val UPDATE_EMERGENCY_CONTACT = "api/EmergencyContact/UpdateEmergencyContact"
    const val REMOVE_EMERGENCY_CONTACT = "api/EmergencyContact/RemoveEmergencyContact"

    // Health record sharing
    const val GET_ALL_HEALTH_SHARE_LINKS = "api/PatientHealthShare/GetAllPatientHealthShareLinks"
    const val GENERATE_HEALTH_SHARE_LINK = "api/PatientHealthShare/GeneratePatientHealthShareLink"
    const val REVOKE_HEALTH_SHARE_LINK = "api/PatientHealthShare/RevokePatientHealthLink"

    // Family health history
    const val GET_FAMILY_HEALTH_HISTORY = "api/PatientFamilyHealthHistory/GetPatientFamilyHealthHistory"
    const val INSERT_FAMILY_HEALTH_HISTORY = "api/PatientFamilyHealthHistory/InsertPatientFamilyHealthHistory"
    const val DELETE_FAMILY_HEALTH_HISTORY = "api/PatientFamilyHealthHistory/DeletePatientFamilyHealthHistory"
    const val GET_ALL_DISEASES = "api/KnowMedApis/getAllDiseaseByAlphabet"

    // Video consultation (ApiClients.consultation)
    const val CONSULTATION_JOIN = "api/consultation/join"
    const val CONSULTATION_DECLINE = "api/consultation/decline"
    const val CONSULTATION_END = "api/consultation/end"

    // Care-team chat (ApiClients.chat). Routes sit at the server root, no "api/" prefix.
    const val SAVE_USER_CHAT = "SaveUserChat"
    const val GET_USER_CHAT = "GetUserChat"
    /** Creates the patient's chat group with the nurse, for the first message. Its id comes from the hub's AddUser. */
    const val CHAT_CREATE_GROUP = "CreateGroup"
    /** SignalR hub path, appended to ApiConfig.MODULE_4100. */
    const val CHAT_HUB = "ChatHubService"

    // Subscription and billing (plans on 4082, payment modes on 4119, bills on 4088)
    const val GET_SUBSCRIPTION_DETAILS = "api/PatientRegistration/GetSubscriptionDetailsByPid"
    const val GET_ALL_SUBSCRIPTION_PLANS = "api/SubscriptionPlan/GetAllSubscriptionPlans"
    const val GET_ALL_FEATURE_ADD_ON = "api/FeatureAddOn/GetAllFeatureAddOn"
    const val GET_PAYMENT_MODES = "api/PaymentModeMaster/GetPaymentModeMaster"
    const val UPGRADE_PATIENT_PLAN = "api/PatientRegistration/UpgradePatientPlan"
    const val ADD_BILL = "api/Billing/AddBill"
    const val FETCH_PREVIOUS_BILLS = "api/Billing/FetchPreviousBills"
    const val GET_FEATURE_USAGE = "api/ActivityLogs/GetFeatureUsage"
    const val LOG_FEATURE_USE = "api/ActivityLogs/PatientSubscriptionLogs"

    // Past prescriptions
    const val PATIENT_MEDICAL_SUMMARY = "api/PatientHistoryByUHID/PatientMedicalSummary"
    const val PATIENT_MEDICAL_DETAILS = "api/PatientHistoryByUHID/PatientMedicalDetails"
}
