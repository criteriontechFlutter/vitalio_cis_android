package com.critetiontech.ctvitalio.viewmodel.symptom

import com.critetiontech.ctvitalio.data.remote.network.reasonOr
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.utils.MyApplication
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.model.SymptomToReview
import com.critetiontech.ctvitalio.model.SymptomItem
import com.critetiontech.ctvitalio.ui.feedback.Haptics
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SymptomQuestionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val questions: List<SymptomToReview> = emptyList(),
    val currentIndex: Int = 0,
    /** True while the answers are being saved after the last question. */
    val saving: Boolean = false,
) {
    val current: SymptomToReview? get() = questions.getOrNull(currentIndex)
}

/** "Do you still have …?" walkthrough over the patient's recorded symptoms. */
class SymptomQuestionViewModel : ViewModel() {

    private val deps = AppDependencies

    private val _state = MutableStateFlow(SymptomQuestionUiState())
    val state: StateFlow<SymptomQuestionUiState> = _state.asStateFlow()

    /**
     * Fired once every answer is saved. Carries true when the patient still has at least one symptom
     * (the screen moves on to adding symptoms), false when every answer was "No" (the screen goes back).
     */
    private val _completed = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val completed: SharedFlow<Boolean> = _completed

    private val _message = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val message: SharedFlow<String> = _message

    /** Per symptom: every visit row with the patient's answer, ready to save. */
    private val answers = linkedMapOf<Int, List<SymptomItem>>()

    init { load() }

    fun load() {
        viewModelScope.launch {
            answers.clear()
            _state.value = SymptomQuestionUiState(loading = true)
            val patient = deps.prefs.getPatient() ?: run {
                _state.value = SymptomQuestionUiState(loading = false, error = MyApplication.appContext.getString(R.string.track_session_expired))
                return@launch
            }
            _state.value = when (val r = deps.getSymptomsToReview()(patient.uhId, patient.clientId.toString())) {
                is DomainResult.Success -> SymptomQuestionUiState(loading = false, questions = r.data)
                is DomainResult.Error -> {
                    Log.e("SymptomQuestionVM", r.exception.message.orEmpty())
                    SymptomQuestionUiState(loading = false, error = MyApplication.appContext.getString(R.string.track_check_connection))
                }
            }
        }
    }

    /** Records the answer (No → isStillFeeling false) for the current symptom; after the last one, saves them all. */
    fun answer(stillFeeling: Boolean) {
        val s = _state.value
        val question = s.current ?: return
        if (s.saving) return
        answers[question.detailId] = question.records.map { it.copy(isStillFeeling = stillFeeling) }

        if (s.currentIndex < s.questions.lastIndex) {
            _state.update { it.copy(currentIndex = it.currentIndex + 1) }
            return
        }

        viewModelScope.launch {
            val patient = deps.prefs.getPatient() ?: run {
                _message.emit(MyApplication.appContext.getString(R.string.track_session_expired))
                return@launch
            }
            _state.update { it.copy(saving = true) }
            val rows = answers.values.flatten()
            when (val r = deps.saveSymptoms()(patient.uhId, patient.clientId, rows)) {
                is DomainResult.Success -> { Haptics.success(); _completed.emit(rows.any { it.isStillFeeling }) }
                is DomainResult.Error -> {
                    Haptics.error()
                    _message.emit(r.reasonOr(R.string.track_symptoms_update_failed))
                    Log.e("SymptomQuestionVM", r.exception.message.orEmpty())
                }
            }
            _state.update { it.copy(saving = false) }
        }
    }
}
