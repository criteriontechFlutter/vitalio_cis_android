package com.critetiontech.ctvitalio.di

import com.critetiontech.ctvitalio.data.repository.ActivityRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.AllergyRepositoryImpl
import com.critetiontech.ctvitalio.domain.usecase.activity.AddPatientActivityUseCase
import com.critetiontech.ctvitalio.domain.usecase.activity.FetchActivityMasterUseCase
import com.critetiontech.ctvitalio.data.repository.AuthRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.ConsultationRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.DoctorRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.EmergencyContactRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.HealthShareRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.FamilyHealthHistoryRepositoryImpl
import com.critetiontech.ctvitalio.domain.usecase.familyhistory.AddFamilyHealthHistoryUseCase
import com.critetiontech.ctvitalio.domain.usecase.familyhistory.GetFamilyHealthHistoryUseCase
import com.critetiontech.ctvitalio.domain.usecase.familyhistory.RemoveFamilyHealthHistoryUseCase
import com.critetiontech.ctvitalio.data.repository.FluidRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.DietRepositoryImpl
import com.critetiontech.ctvitalio.domain.usecase.diet.FetchDefaultServingUseCase
import com.critetiontech.ctvitalio.domain.usecase.diet.FetchDietPlansUseCase
import com.critetiontech.ctvitalio.domain.usecase.diet.FetchFoodNutritionUseCase
import com.critetiontech.ctvitalio.domain.usecase.diet.FetchFoodUnitsUseCase
import com.critetiontech.ctvitalio.domain.usecase.diet.InsertDietPlanUseCase
import com.critetiontech.ctvitalio.domain.usecase.diet.SearchFoodsUseCase
import com.critetiontech.ctvitalio.data.repository.MedicineRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.ProfileRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.ReportRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.SymptomRepositoryImpl
import com.critetiontech.ctvitalio.data.repository.VitalRepositoryImpl
import com.critetiontech.ctvitalio.domain.usecase.allergy.AddAllergyUseCase
import com.critetiontech.ctvitalio.domain.usecase.allergy.FetchAllergiesUseCase
import com.critetiontech.ctvitalio.domain.usecase.auth.SendOtpUseCase
import com.critetiontech.ctvitalio.domain.usecase.auth.VerifyOtpUseCase
import com.critetiontech.ctvitalio.domain.usecase.consultation.DeclineCallUseCase
import com.critetiontech.ctvitalio.domain.usecase.consultation.EndCallUseCase
import com.critetiontech.ctvitalio.domain.usecase.consultation.JoinCallUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.BookAppointmentUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.FetchAppointmentHistoryUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.FetchAvailableSlotsUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.FetchDoctorProfileUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.FetchDoctorsUseCase
import com.critetiontech.ctvitalio.domain.usecase.doctor.FetchUpcomingAppointmentsUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.AddIntakeUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.AddOutputUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.FetchFluidSummaryUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.FetchIntakeUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.FetchOutputSummaryUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.FetchOutputUseCase
import com.critetiontech.ctvitalio.domain.usecase.fluid.GetManualFoodListUseCase
import com.critetiontech.ctvitalio.domain.usecase.medicine.FetchMedicineByDateUseCase
import com.critetiontech.ctvitalio.domain.usecase.medicine.FetchMedicineIntakeUseCase
import com.critetiontech.ctvitalio.domain.usecase.medicine.InsertMedicineUseCase
import com.critetiontech.ctvitalio.domain.usecase.medicine.MarkMedicineIntakeUseCase
import com.critetiontech.ctvitalio.domain.usecase.medicine.SearchMedicineUseCase
import com.critetiontech.ctvitalio.domain.usecase.profile.FetchCitiesUseCase
import com.critetiontech.ctvitalio.domain.usecase.profile.FetchCountriesUseCase
import com.critetiontech.ctvitalio.domain.usecase.profile.FetchStatesUseCase
import com.critetiontech.ctvitalio.domain.usecase.profile.UpdateProfileUseCase
import com.critetiontech.ctvitalio.domain.usecase.report.AiReportUseCase
import com.critetiontech.ctvitalio.domain.usecase.report.FetchMediaUseCase
import com.critetiontech.ctvitalio.domain.usecase.report.InsertInvestigationResultUseCase
import com.critetiontech.ctvitalio.domain.usecase.report.UploadMediaUseCase
import com.critetiontech.ctvitalio.domain.usecase.report.UploadPrescriptionUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.FetchSymptomsUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.GetAllProblemsUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.GetProblemsWithIconUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.GetSymptomHistoryUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.GetSymptomsToReviewUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.SaveSymptomsUseCase
import com.critetiontech.ctvitalio.domain.usecase.symptom.InsertSymptomsUseCase
import com.critetiontech.ctvitalio.domain.usecase.vital.AddVitalUseCase
import com.critetiontech.ctvitalio.domain.usecase.vital.FetchLastVitalUseCase
import com.critetiontech.ctvitalio.domain.usecase.vital.FetchVitalAnalyticsUseCase
import com.critetiontech.ctvitalio.domain.usecase.vital.SaveMeasuredVitalsUseCase
import com.critetiontech.ctvitalio.network.NetworkMonitor
import com.critetiontech.ctvitalio.config.ApiConfig
import com.critetiontech.ctvitalio.data.remote.chat.ChatHubClient
import com.critetiontech.ctvitalio.data.repository.ChatRepositoryImpl
import com.critetiontech.ctvitalio.domain.usecase.chat.GetChatHistoryUseCase
import com.critetiontech.ctvitalio.domain.usecase.chat.ObserveChatUseCase
import com.critetiontech.ctvitalio.domain.usecase.chat.CreateChatGroupUseCase
import com.critetiontech.ctvitalio.domain.usecase.chat.SendChatMessageUseCase
import com.critetiontech.ctvitalio.utils.ApiEndPointCorporateModule
import com.critetiontech.ctvitalio.utils.MyApplication
import com.critetiontech.ctvitalio.utils.PrefsManager

// Manual service locator used until Hilt annotation processing is unblocked.
// All objects are lazily created and the PrefsManager + repositories are singletons.
object AppDependencies {

    val prefs: PrefsManager by lazy { PrefsManager(MyApplication.appContext) }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(MyApplication.appContext) }

    // Repositories
    val authRepository by lazy { AuthRepositoryImpl(MyApplication.appContext, prefs) }
    val vitalRepository by lazy { VitalRepositoryImpl(MyApplication.appContext, prefs) }
    val allergyRepository by lazy { AllergyRepositoryImpl(MyApplication.appContext, prefs) }
    val fluidRepository by lazy { FluidRepositoryImpl(MyApplication.appContext, prefs) }
    val dietRepository by lazy { DietRepositoryImpl(MyApplication.appContext) }
    val medicineRepository by lazy { MedicineRepositoryImpl(MyApplication.appContext, prefs) }
    val doctorRepository by lazy { DoctorRepositoryImpl(MyApplication.appContext, prefs) }
    val reportRepository by lazy { ReportRepositoryImpl(MyApplication.appContext, prefs) }
    val symptomRepository by lazy { SymptomRepositoryImpl(MyApplication.appContext, prefs) }
    val profileRepository by lazy { ProfileRepositoryImpl(MyApplication.appContext, prefs) }
    val consultationRepository by lazy { ConsultationRepositoryImpl(MyApplication.appContext, prefs) }
    val activityRepository by lazy { ActivityRepositoryImpl(MyApplication.appContext, prefs) }
    val emergencyContactRepository by lazy { EmergencyContactRepositoryImpl(MyApplication.appContext) }
    val healthShareRepository by lazy { HealthShareRepositoryImpl(MyApplication.appContext) }
    val familyHealthHistoryRepository by lazy { FamilyHealthHistoryRepositoryImpl(MyApplication.appContext, prefs) }
    val chatRepository by lazy {
        ChatRepositoryImpl(
            MyApplication.appContext,
            ChatHubClient(ApiConfig.MODULE_7100 + ApiEndPointCorporateModule().chatHub),
        )
    }

    // Use cases — created fresh each time (they're stateless wrappers)
    fun sendOtp() = SendOtpUseCase(authRepository)
    fun verifyOtp() = VerifyOtpUseCase(authRepository)
    fun fetchLastVital() = FetchLastVitalUseCase(vitalRepository)
    fun addVital() = AddVitalUseCase(vitalRepository)
    fun fetchVitalAnalytics() = FetchVitalAnalyticsUseCase(vitalRepository)
    fun fetchAllergies() = FetchAllergiesUseCase(allergyRepository)
    fun addAllergy() = AddAllergyUseCase(allergyRepository)
    fun getManualFoodList() = GetManualFoodListUseCase(fluidRepository)
    fun fetchIntake() = FetchIntakeUseCase(fluidRepository)
    fun addIntake() = AddIntakeUseCase(fluidRepository)
    fun fetchOutput() = FetchOutputUseCase(fluidRepository)
    fun addOutput() = AddOutputUseCase(fluidRepository)
    fun fetchFluidSummary() = FetchFluidSummaryUseCase(fluidRepository)
    fun fetchOutputSummary() = FetchOutputSummaryUseCase(fluidRepository)
    fun fetchDietPlans() = FetchDietPlansUseCase(dietRepository)
    fun fetchPlanDay() = com.critetiontech.ctvitalio.domain.usecase.diet.FetchPlanDayUseCase(dietRepository)
    fun updateDietPlanStatus() = com.critetiontech.ctvitalio.domain.usecase.diet.UpdateDietPlanStatusUseCase(dietRepository)
    fun activateDietPlan() = com.critetiontech.ctvitalio.domain.usecase.diet.ActivateDietPlanUseCase(dietRepository)
    fun removeDietPlan() = com.critetiontech.ctvitalio.domain.usecase.diet.RemoveDietPlanUseCase(dietRepository)
    fun updateDietIntake() = com.critetiontech.ctvitalio.domain.usecase.diet.UpdateDietIntakeUseCase(dietRepository)
    fun fetchDailyDietOverview() = com.critetiontech.ctvitalio.domain.usecase.diet.FetchDailyDietOverviewUseCase(dietRepository)
    fun insertDietPlan() = InsertDietPlanUseCase(dietRepository)
    fun searchFoods() = SearchFoodsUseCase(dietRepository)
    fun fetchFoodUnits() = FetchFoodUnitsUseCase(dietRepository)
    fun fetchFoodNutrition() = FetchFoodNutritionUseCase(dietRepository)
    fun fetchDefaultServing() = FetchDefaultServingUseCase(dietRepository)
    fun fetchMedicineIntake() = FetchMedicineIntakeUseCase(medicineRepository)
    fun markMedicineIntake() = MarkMedicineIntakeUseCase(medicineRepository)
    fun fetchMedicineByDate() = FetchMedicineByDateUseCase(medicineRepository)
    fun searchMedicine() = SearchMedicineUseCase(medicineRepository)
    fun insertMedicine() = InsertMedicineUseCase(medicineRepository)
    fun fetchDoctors() = FetchDoctorsUseCase(doctorRepository)
    fun fetchDepartments() = com.critetiontech.ctvitalio.domain.usecase.doctor.FetchDepartmentsUseCase(doctorRepository)
    fun fetchDoctorProfile() = FetchDoctorProfileUseCase(doctorRepository)
    fun fetchAvailableSlots() = FetchAvailableSlotsUseCase(doctorRepository)
    fun bookAppointment() = BookAppointmentUseCase(doctorRepository)
    fun fetchUpcomingAppointments() = FetchUpcomingAppointmentsUseCase(doctorRepository)
    fun fetchAppointmentHistory() = FetchAppointmentHistoryUseCase(doctorRepository)
    fun fetchMedia() = FetchMediaUseCase(reportRepository)
    fun uploadMedia() = UploadMediaUseCase(reportRepository)
    fun aiReport() = AiReportUseCase(reportRepository)
    fun insertInvestigationResult() = InsertInvestigationResultUseCase(reportRepository)
    fun uploadPrescription() = UploadPrescriptionUseCase(reportRepository)
    fun fetchSymptoms() = FetchSymptomsUseCase(symptomRepository)
    fun insertSymptoms() = InsertSymptomsUseCase(symptomRepository)
    fun getProblemsWithIcon() = GetProblemsWithIconUseCase(symptomRepository)
    fun getAllProblems() = GetAllProblemsUseCase(symptomRepository)
    fun getSymptomsToReview() = GetSymptomsToReviewUseCase(symptomRepository)
    fun getSymptomHistory() = GetSymptomHistoryUseCase(symptomRepository)
    fun saveSymptoms() = SaveSymptomsUseCase(symptomRepository)
    fun getFamilyHealthHistory() = GetFamilyHealthHistoryUseCase(familyHealthHistoryRepository)
    fun addFamilyHealthHistory() = AddFamilyHealthHistoryUseCase(familyHealthHistoryRepository)
    fun removeFamilyHealthHistory() = RemoveFamilyHealthHistoryUseCase(familyHealthHistoryRepository)
    fun updateProfile() = UpdateProfileUseCase(profileRepository)
    fun fetchCountries() = FetchCountriesUseCase(profileRepository)
    fun fetchStates() = FetchStatesUseCase(profileRepository)
    fun fetchCities() = FetchCitiesUseCase(profileRepository)
    fun saveMeasuredVitals() = SaveMeasuredVitalsUseCase(vitalRepository)
    fun joinCall() = JoinCallUseCase(consultationRepository)
    fun declineCall() = DeclineCallUseCase(consultationRepository)
    fun endCall() = EndCallUseCase(consultationRepository)
    fun fetchActivityMaster() = FetchActivityMasterUseCase(activityRepository)
    fun addPatientActivity() = AddPatientActivityUseCase(activityRepository)
    fun getChatHistory() = GetChatHistoryUseCase(chatRepository)
    fun sendChatMessage() = SendChatMessageUseCase(chatRepository)
    fun observeChat() = ObserveChatUseCase(chatRepository)
    fun createChatGroup() = CreateChatGroupUseCase(chatRepository)
}
