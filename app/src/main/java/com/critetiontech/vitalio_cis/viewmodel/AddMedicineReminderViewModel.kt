package com.critetiontech.ctvitalio.viewmodel

import com.critetiontech.ctvitalio.ui.feedback.Haptics

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.model.InsertMedicineRequest
import com.critetiontech.ctvitalio.model.SearchMedicineItem
import com.critetiontech.ctvitalio.reminder.MedicineReminderScheduler
import com.critetiontech.ctvitalio.utils.MyApplication
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TimeSlot(val id: Long = System.currentTimeMillis(), var time: Date = Date(), var isSelected: Boolean = false)

class AddMedicineReminderViewModel : ViewModel() {

    private val searchMedicineUseCase = AppDependencies.searchMedicine()
    private val insertMedicineUseCase = AppDependencies.insertMedicine()
    private val prefs = AppDependencies.prefs

    // ── Search ────────────────────────────────────────────────────────────────
    var medicineName by mutableStateOf("")
    var searchResults by mutableStateOf<List<SearchMedicineItem>>(emptyList())
    var selectedMedicine by mutableStateOf<SearchMedicineItem?>(null)
    var isSearching by mutableStateOf(false)

    private val searchCache = mutableMapOf<String, List<SearchMedicineItem>>()
    private var debounceJob: Job? = null

    fun onMedicineNameChange(value: String) {
        medicineName = value
        if (selectedMedicine?.brandName == value) return
        selectedMedicine = null
        searchMedicineDebounced(value)
    }

    fun clearMedicineSelection() {
        selectedMedicine = null
        medicineName = ""
        searchResults = emptyList()
    }

    fun selectMedicine(item: SearchMedicineItem) {
        selectedMedicine = item
        medicineName = item.brandName
        searchResults = emptyList()
    }

    private fun searchMedicineDebounced(query: String) {
        debounceJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) { searchResults = emptyList(); isSearching = false; return }
        val key = trimmed.lowercase()
        searchCache[key]?.let { searchResults = it; isSearching = false; return }
        debounceJob = viewModelScope.launch {
            delay(300)
            isSearching = true
            when (val r = searchMedicineUseCase(trimmed)) {
                is DomainResult.Success -> {
                    searchCache[key] = r.data
                    searchResults = r.data
                }
                is DomainResult.Error -> Log.e("AddMedicineVM", r.exception.message.orEmpty())
            }
            isSearching = false
        }
    }

    // ── Frequency ─────────────────────────────────────────────────────────────
    var frequency by mutableStateOf("")
    var frequencyValue by mutableStateOf(2)
    var selectedDays by mutableStateOf<Set<String>>(emptySet())
    var selectedDates by mutableStateOf<List<Int>>(emptyList())

    val apiFrequencyValue: String get() = if (frequency == "Every x day") "$frequencyValue" else "0"
    val apiWeekDays: String
        get() {
            if (frequency != "Every week") return ""
            val dayMapping = listOf(
                "Sunday" to "SU", "Monday" to "MO", "Tuesday" to "TU",
                "Wednesday" to "WE", "Thursday" to "TH", "Friday" to "FR", "Saturday" to "SA"
            )
            return dayMapping.filter { (id, _) -> selectedDays.contains(id) }
                .joinToString(",") { it.second }
        }
    val apiMonthlyDates: String
        get() {
            if (selectedDates.isEmpty()) return ""
            return selectedDates.sorted().joinToString(", ") { formatOrdinal(it) }
        }

    private fun formatOrdinal(n: Int): String {
        val suffix = when {
            n in 11..13 -> "th"
            n % 10 == 1 -> "st"
            n % 10 == 2 -> "nd"
            n % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$n$suffix"
    }

    // ── Instructions ──────────────────────────────────────────────────────────
    var instructions by mutableStateOf("")

    // ── Dates ─────────────────────────────────────────────────────────────────
    var startDate by mutableStateOf(Date())
    var endDate by mutableStateOf(Date())

    val dateFormatter = SimpleDateFormat("MM/dd/yyyy", Locale.US)
    val apiDateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val startDateFormatted: String get() = dateFormatter.format(startDate)
    val endDateFormatted: String get() = dateFormatter.format(endDate)

    // ── Time Slots ────────────────────────────────────────────────────────────
    var timeSlots by mutableStateOf(listOf(TimeSlot()))
    var showTimePicker by mutableStateOf(false)
    var activeSlotIndex by mutableStateOf(0)

    fun addTimeSlot() { timeSlots = timeSlots + TimeSlot() }
    fun removeTimeSlot(index: Int) {
        if (timeSlots.size > 1 && index > 0)
            timeSlots = timeSlots.toMutableList().also { it.removeAt(index) }
    }
    fun updateSlotTime(index: Int, time: Date) {
        timeSlots = timeSlots.toMutableList().also { list ->
            list[index] = list[index].copy(time = time, isSelected = true)
        }
    }

    // ── Insert ────────────────────────────────────────────────────────────────
    private val _isInserting = MutableStateFlow(false)
    val isInserting: StateFlow<Boolean> = _isInserting

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _insertSuccess = MutableStateFlow(false)
    val insertSuccess: StateFlow<Boolean> = _insertSuccess

    fun clearError() { _errorMessage.value = null }
    fun clearSuccess() { _insertSuccess.value = false }

    fun insertMedicineReminder() {
        viewModelScope.launch {
            val medicine = selectedMedicine ?: run { _errorMessage.value = MyApplication.appContext.getString(com.critetiontech.ctvitalio.R.string.med_error_no_medicine_selected); return@launch }
            _isInserting.value = true
            _errorMessage.value = null

            val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
            val jsonArray = JSONArray()
            timeSlots.forEach { slot ->
                val obj = JSONObject()
                obj.put("timeSlot", timeFmt.format(slot.time))
                jsonArray.put(obj)
            }

            val patient = prefs.getPatient()
            val request = InsertMedicineRequest(
                pid = "${patient?.pid ?: 0}",
                medicineId = medicine.medicineID,
                dosageType = medicine.dosageFormName,
                dosageStrength = medicine.doseStrength.toInt(),
                frequency = frequency,
                frequencyValue = apiFrequencyValue,
                weekDays = apiWeekDays,
                monthDates = apiMonthlyDates,
                instructions = instructions,
                timeSlotsJson = jsonArray.toString(),
                startdate = apiDateFormatter.format(startDate),
                enddate = apiDateFormatter.format(endDate),
                clientId = "${patient?.clientId ?: 0}"
            )

            Log.d("AddMedicineVM", "Request: $request")

            when (val r = insertMedicineUseCase(request)) {
                is DomainResult.Success -> {
                    if (r.data.status == 1) {
                        _insertSuccess.value = true
                        Haptics.success()
                        MedicineReminderScheduler.requestSync(MyApplication.appContext)
                    } else {
                        _errorMessage.value = r.data.responseValue ?: r.data.message
                        Haptics.error()
                    }
                }
                is DomainResult.Error -> {
                    _errorMessage.value = r.exception.message ?: MyApplication.appContext.getString(com.critetiontech.ctvitalio.R.string.med_error_unknown)
                    Haptics.error()
                    Log.e("AddMedicineVM", r.exception.message.orEmpty())
                }
            }
            _isInserting.value = false
        }
    }

    // ── Pre-fill ──────────────────────────────────────────────────────────────
    private var prefilled = false

    /**
     * Fills the form from a prescription line, once per screen: [name] goes into the search (the
     * patient still picks the match, since saving needs its medicine id), [dosesPerDay] > 0 sets
     * "Every day" with that many time slots, and [note] becomes the instructions.
     */
    fun prefill(name: String, dosesPerDay: Int, note: String) {
        if (prefilled) return
        prefilled = true
        onMedicineNameChange(name.trim())
        if (note.isNotBlank()) instructions = note
        if (dosesPerDay > 0) {
            frequency = "Every day"
            timeSlots = defaultSlotHours(dosesPerDay).mapIndexed { i, hour ->
                val time = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, hour)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                }.time
                TimeSlot(id = System.currentTimeMillis() + i, time = time, isSelected = true)
            }
        }
    }

    /** Usual times for 1–4 doses a day; more doses are spread from 6 AM to 10 PM. */
    private fun defaultSlotHours(doses: Int): List<Int> = when (doses) {
        1 -> listOf(9)
        2 -> listOf(9, 21)
        3 -> listOf(8, 14, 20)
        4 -> listOf(8, 12, 16, 20)
        else -> List(doses) { 6 + it * 16 / (doses - 1) }
    }

    fun resetFields() {
        medicineName = ""
        selectedMedicine = null
        searchResults = emptyList()
        frequency = ""
        frequencyValue = 2
        selectedDays = emptySet()
        selectedDates = emptyList()
        instructions = ""
        startDate = Date()
        endDate = Date()
        timeSlots = listOf(TimeSlot())
        showTimePicker = false
        activeSlotIndex = 0
        _errorMessage.value = null
        _insertSuccess.value = false
    }
}
