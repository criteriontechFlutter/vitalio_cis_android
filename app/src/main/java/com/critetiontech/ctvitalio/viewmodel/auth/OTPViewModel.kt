package com.critetiontech.ctvitalio.viewmodel.auth

import com.critetiontech.ctvitalio.R
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.Routes
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.model.LoginPatient
import com.critetiontech.ctvitalio.utils.MyApplication
import com.critetiontech.ctvitalio.utils.PrefsManager
import com.critetiontech.ctvitalio.utils.resolveDeviceToken
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class OTPViewModel : ViewModel() {

    private val verifyOtpUseCase = AppDependencies.verifyOtp()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    fun clearError() { _errorMessage.value = null }

    private val _navigationEvent = MutableSharedFlow<String>()
    val navigationEvent: SharedFlow<String> = _navigationEvent

    private val sendOtpUseCase = AppDependencies.sendOtp()

    /** Registered patients for the entered number, from SendLoginOtp. */
    private val _patients = MutableStateFlow(LoginSession.patients)
    val patients: StateFlow<List<LoginPatient>> = _patients

    /** OTP waiting for the user to pick which patient to sign in as; non-null shows the picker. */
    private val _pendingOtp = MutableStateFlow<String?>(null)
    val pendingOtp: StateFlow<String?> = _pendingOtp

    private val _resending = MutableStateFlow(false)
    val resending: StateFlow<Boolean> = _resending

    /**
     * Verify button / 6th digit. With several patients on this number, ask which one first;
     * otherwise verify straight away with the only patient's UHID (or the entered key as a fallback).
     */
    fun submit(enteredKey: String, otp: String) {
        if (_loading.value || otp.length != 6) return
        val list = _patients.value
        if (list.size > 1) {
            _pendingOtp.value = otp
        } else {
            verifyOtp(list.singleOrNull()?.uhid ?: enteredKey, otp)
        }
    }

    fun onPatientSelected(patient: LoginPatient) {
        val otp = _pendingOtp.value ?: return
        _pendingOtp.value = null
        verifyOtp(patient.uhid, otp)
    }

    fun dismissPatientPicker() { _pendingOtp.value = null }

    /** Sends a fresh OTP; returns false through [onDone] when it failed so the timer isn't restarted. */
    fun resendOtp(enteredKey: String, onDone: (Boolean) -> Unit) {
        if (_resending.value) return
        _resending.value = true
        viewModelScope.launch {
            _errorMessage.value = null
            when (val result = sendOtpUseCase(enteredKey)) {
                is DomainResult.Success -> {
                    if (result.data.isNotEmpty()) {
                        LoginSession.patients = result.data
                        _patients.value = result.data
                    }
                    onDone(true)
                }
                is DomainResult.Error -> {
                    _errorMessage.value = result.exception.message ?: MyApplication.appContext.getString(R.string.auth_common_error_unknown)
                    Log.e("OTPViewModel", "resendOtp error", result.exception)
                    onDone(false)
                }
            }
            _resending.value = false
        }
    }

    private fun verifyOtp(uhid: String, otp: String) {
        // Auto-submit on the 6th digit and the Verify button can both fire; run only one at a time
        if (_loading.value) return
        // Show the loader right away — the FCM token fetch below can take a moment before the API call starts
        _loading.value = true
        viewModelScope.launch {
            val deviceToken = resolveDeviceToken(MyApplication.appContext)
            _errorMessage.value = null
            when (val result = verifyOtpUseCase(uhid, otp, deviceToken)) {
                is DomainResult.Success -> {
                    // Remember every patient on this number for "Switch member"; the verified one
                    // uses VerifyOTP's copy (it carries crNo), the rest SendLoginOtp's profiles
                    val verified = result.data
                    val members = LoginSession.patients.mapNotNull { it.profile }
                        .map { if (it.uhId == verified.uhId) verified else it }
                        .let { list -> if (list.any { it.uhId == verified.uhId }) list else listOf(verified) + list }
                    PrefsManager(MyApplication.appContext).saveLinkedMembers(members)
                    LoginSession.patients = emptyList()
                    _navigationEvent.emit(Routes.DASHBOARD)
                }
                is DomainResult.Error -> {
                    _errorMessage.value = result.exception.message ?: MyApplication.appContext.getString(R.string.auth_otp_error_failed)
                    Log.e("OTPViewModel", "verifyOtp error", result.exception)
                }
            }
            _loading.value = false
        }
    }
}
