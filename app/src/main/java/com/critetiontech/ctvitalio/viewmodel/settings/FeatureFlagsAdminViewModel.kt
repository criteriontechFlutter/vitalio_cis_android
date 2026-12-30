package com.critetiontech.ctvitalio.viewmodel.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Admin side of the feature switches (see FeatureFlagsRepositoryImpl for where they are saved). */
class FeatureFlagsAdminViewModel : ViewModel() {

    companion object {
        private const val TAG = "FeatureFlagsAdmin"
    }

    private val repository = AppDependencies.featureFlagsRepository

    /** What the admin has saved; null until the first read (or if nothing was ever saved). */
    private val _saved = MutableStateFlow<Map<AppFeature, Boolean>?>(null)
    val saved: StateFlow<Map<AppFeature, Boolean>?> = _saved

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading

    /** Switches whose write hasn't been confirmed by Firestore yet. */
    private val _saving = MutableStateFlow<Set<AppFeature>>(emptySet())
    val saving: StateFlow<Set<AppFeature>> = _saving

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    /** Reading the saved switches failed (e.g. Firestore rules don't allow it). */
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError

    init {
        viewModelScope.launch {
            repository.observeSaved().collect { r ->
                _loading.value = false
                when (r) {
                    is DomainResult.Success -> _saved.value = r.data
                    is DomainResult.Error -> {
                        Log.w(TAG, "Reading feature flags failed", r.exception)
                        _loadError.value = r.exception.localizedMessage
                    }
                }
            }
        }
    }

    fun clearError() { _error.value = null }

    fun setEnabled(feature: AppFeature, enabled: Boolean) {
        val patient = AppDependencies.prefs.getPatient()
        _saving.update { it + feature }
        _saved.update { (it ?: emptyMap()) + (feature to enabled) }
        viewModelScope.launch {
            val r = repository.save(feature, enabled, patient?.mobileNo.orEmpty(), patient?.uhId.orEmpty())
            _saving.update { it - feature }
            if (r is DomainResult.Error) {
                Log.w(TAG, "Saving ${feature.key} failed", r.exception)
                _error.value = r.exception.localizedMessage
                // Undo the optimistic change; the snapshot listener will restore the real value too
                _saved.update { it?.minus(feature) }
            }
        }
    }
}
