package com.critetiontech.ctvitalio.utils

import com.critetiontech.ctvitalio.config.ApiConfig

class ApiEndPointCorporateModule {
    val corporateEmployeeLogin = "api/LogInForVitalioApp/SendLoginOtp"
    val verifyLogInOTPForSHFCApp = "api/LogInForVitalioApp/VerifyOTP"
    val getPatientDetailsByMobileNo = "api/PatientRegistration/GetPatientDetailsByMobileNo"
    val fetchLastVital = "api/PatientVital/FetchLastVital"
    val addVital = "api/PatientVital/AddVital"
    val getSymptoms="api/PatientPrescription/FetchSymtomsOrDiagnosis"
    val insertSymtoms="api/PatientPrescription/AddSymtomsOrDiagnosis"
    val getProblemsWithIcon="Patient/getProblemsWithIcon"
    val getAllProblems="Patient/getAllProblems"
    val getAllDepartmentMaster="api/DepartmentMaster/GetAllDepartmentMaster"
    val fetchDoctorsAvalability="api/DoctorShiftConfiguration/GetDoctorShiftConfiguration"
    val fetchDoctorShiftConfig="api/DoctorShiftConfiguration/GetDoctorShiftConfigurationByDoctorId"
    val getDoctorProfile="api/Users/GetDoctorProfile"
    val fetchAvailableSlots="api/DoctorOPDSchedule/FetchAvailableSlots"
    val bookAppointment="api/PatientRegistration/BookAppointment"
    val addOutput="api/output/AddOutput"
    val fetchOutput="api/output/FetchOutput"
    val outputSummaryByDateRange="api/output/OutputSummaryByDateRange"
    val getManualFoodAssignList="api/ManualFoodAssign/GetManualFoodAssignList"
    val addIntake="api/FoodIntake/AddIntake"
    val fetchIntake="api/FoodIntake/FetchIntake"
    val fluidSummaryByDateRange="api/ManualFoodAssign/FluidSummaryByDateRange"

    // Diet plans (ApiClients.module4094)
    val getAllDietPlanByPid = "api/DietPlan/GetAllDietPlanByPid"
    val getDietPlanByDay = "api/DietPlan/GetDietPlanByDay"
    val updateDietPlanStatus = "api/DietPlan/UpdateDietPlanStatus"
    val removeDietPlan = "api/DietPlan/RemoveDietPlan"
    val updateDietIntake = "api/DietPlan/UpdateDietIntake"
    val insertDietPlan = "api/DietPlan/InsertDietPlan"
    val getDailyDietOverview = "api/DietPlan/GetDailyDietOverview"




      val uploadLabreportUrl = "${ApiConfig.AI_UPLOAD}uploadLabreport/"
    val fetchMedia = "api/PatientMediaData/FetchMedia"

    val fetchVitalByDate="api/PatientVital/FetchVitalByDate"
    val fetchVitalAnalytics="api/PatientVital/FetchVitalAnalytics"
    val fetchPatientMedicineIntake = "api/PatientMedicineIntake/FetchPatientMedicineIntake"
    val fetchPatientMedicineIntakeByDate = "api/PatientMedicineIntake/FetchPatientMedicineIntakeByDate"
    val insertMedicineIntake = "api/PatientMedicineIntake/InsertEmployeeMedicineIntake"
    val updatePatientProfile = "api/PatientRegistration/UpdatePatientProfile"
    val addAllergies = "api/PatientPrescription/AddAllergies"
    val fetchAllergies = "api/PatientPrescription/FetchAllergies"
    val getPatientDashboardData = "api/PatientDashboard/GetPatientDashboardData"
    val fetchUpcomingAppointmentList = "api/PatientRegistration/FetchUpcomingAppointmentList"
    val appointmentHistory = "api/PatientRegistration/AppointmentHistory"

    val fetchShiftTypeSetting = "api/ShiftMaster/FetchShiftTypeSetting"
    val fetchSchedule = "api/DoctorOPDSchedule/FetchSchedule"
    val getLatestToken = "api/PatientRegistration/GetLatestToken"
    val fetchConsent = "api/ConcentMaster/FetchConcent"
    val addConsent = "api/PatientPrescription/AddConcent"

    // Activity
    val getAllActivityMaster = "api/ActivityMaster/GetAllActivityMaster"
    val fetchPatientActivity = "api/PatientPhysicalActivityTracker/FetchPatientActivity"
    val addPatientActivity = "api/PatientPhysicalActivityTracker/AddPatientActivity"
    val removePatientActivity = "api/PatientPhysicalActivityTracker/RemovePatientActivity"

    // Emergency contacts
    val getEmergencyContacts = "api/EmergencyContact/GetEmergencyContactByPid"
    val insertEmergencyContact = "api/EmergencyContact/InsertEmergencyContact"
    val updateEmergencyContact = "api/EmergencyContact/UpdateEmergencyContact"
    val removeEmergencyContact = "api/EmergencyContact/RemoveEmergencyContact"

    // Health record sharing
    val getAllHealthShareLinks = "api/PatientHealthShare/GetAllPatientHealthShareLinks"
    val generateHealthShareLink = "api/PatientHealthShare/GeneratePatientHealthShareLink"
    val revokeHealthShareLink = "api/PatientHealthShare/RevokePatientHealthLink"

    // Family health history
    val getFamilyHealthHistory = "api/PatientFamilyHealthHistory/GetPatientFamilyHealthHistory"
    val insertFamilyHealthHistory = "api/PatientFamilyHealthHistory/InsertPatientFamilyHealthHistory"
    val deleteFamilyHealthHistory = "api/PatientFamilyHealthHistory/DeletePatientFamilyHealthHistory"
    val getAllDiseases = "api/KnowMedApis/getAllDiseaseByAlphabet"

    // Video consultation (ApiClients.consultation)
    val consultationJoin = "api/consultation/join"
    val consultationDecline = "api/consultation/decline"
    val consultationEnd = "api/consultation/end"

    // Care-team chat (ApiClients.chat). Routes sit at the server root, no "api/" prefix.
    val saveUserChat = "SaveUserChat"
    val getUserChat = "GetUserChat"
    /** Creates the patient's chat group with the nurse; sent with the first message of a chat visit. */
    val chatCreateGroup = "CreateGroup"
    /** SignalR hub path, appended to ApiConfig.MODULE_7100. */
    val chatHub = "ChatHubService"
}