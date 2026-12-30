package com.critetiontech.ctvitalio.viewmodel.subscription

import android.content.Context
import android.os.SystemClock
import com.critetiontech.ctvitalio.utils.MyApplication
import com.critetiontech.ctvitalio.Routes
import com.critetiontech.ctvitalio.config.AppFeature
import com.critetiontech.ctvitalio.config.FeatureFlags
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.model.SubscriptionDetails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Locks the app while the signed-in patient's plan has expired: only renewing, choosing another
 * plan, payment history and signing out stay reachable until the plan is active again.
 *
 * Fed by every subscription load ([loadSubscription]), and checked on its own at app start and
 * when the app comes back to the foreground. It never locks on a guess: no plan loaded yet (first
 * launch offline, a server error) leaves the app open, and so does having no plan at all.
 */
object SubscriptionGate {

    sealed interface State {
        /** Not known yet (or no patient): the app stays open. */
        data object Unknown : State
        data object Open : State
        data class Locked(val plan: SubscriptionDetails) : State
    }

    /** Routes that stay open while locked: sign-in and everything needed to renew. */
    val allowedRoutes: Set<String> = setOf(
        Routes.LOGIN,
        Routes.OTP,
        Routes.MY_SUBSCRIPTION,
        Routes.UPGRADE_PLAN_PATTERN,
        Routes.PAYMENT_HISTORY,
    )

    private const val RECHECK_MS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<State>(State.Unknown)
    val state: StateFlow<State> = _state.asStateFlow()

    private var pid = 0
    private var checkedAt = 0L
    private var job: Job? = null

    val isLocked: Boolean get() = _state.value is State.Locked

    /** The signed-in patient's plan as last loaded; null = none or not loaded yet. */
    @Volatile var currentPlan: SubscriptionDetails? = null
        private set

    private val store by lazy { MyApplication.appContext.getSharedPreferences("subscription_gate", Context.MODE_PRIVATE) }

    /**
     * Feature ids in the patient's plan, which decide the modules shown
     * ([com.critetiontech.ctvitalio.config.PlanFeatures]). Null = not known or no plan: nothing is
     * hidden. Saved per patient so the right modules show from the first frame after a restart.
     */
    private val _planFeatureIds = MutableStateFlow(savedFeatureIds(AppDependencies.prefs.getPatient()?.pid ?: 0))
    val planFeatureIds: StateFlow<Set<Int>?> = _planFeatureIds.asStateFlow()

    private fun savedFeatureIds(patientPid: Int): Set<Int>? =
        if (patientPid <= 0) null
        else runCatching {
            store.getString("features_$patientPid", null)?.split(',')?.mapNotNull { it.toIntOrNull() }?.toSet()
        }.getOrNull()

    private fun saveFeatureIds(patientPid: Int, ids: Set<Int>?) {
        store.edit().apply {
            if (ids == null) remove("features_$patientPid") else putString("features_$patientPid", ids.joinToString(","))
        }.apply()
    }

    /** Checks the plan again, at most once a minute unless [force]d (after a payment). */
    fun refresh(force: Boolean = false) {
        val patient = AppDependencies.prefs.getPatient()
        if (patient == null || patient.pid <= 0) {
            reset()
            return
        }
        val fresh = patient.pid == pid && SystemClock.elapsedRealtime() - checkedAt < RECHECK_MS
        if (!force && fresh) return
        if (job?.isActive == true && !force) return
        job = scope.launch { loadSubscription() }
    }

    /** Signed out: nothing to lock. */
    fun reset() {
        pid = 0
        checkedAt = 0L
        _state.value = State.Unknown
        _planFeatureIds.value = null
        currentPlan = null
    }

    internal fun publish(patientPid: Int, result: SubscriptionUiState) {
        // A load for someone who is no longer signed in (member switch, logout) is stale.
        if (patientPid <= 0 || patientPid != AppDependencies.prefs.getPatient()?.pid) return
        if (patientPid != pid) {
            currentPlan = null
            _state.value = State.Unknown
            _planFeatureIds.value = savedFeatureIds(patientPid)
        }
        pid = patientPid
        checkedAt = SystemClock.elapsedRealtime()
        _state.value = when {
            // Clients without subscriptions (Digi Doctor) are never locked.
            !FeatureFlags.isEnabled(AppFeature.SUBSCRIPTION) -> State.Open
            result is SubscriptionUiState.Loaded && result.plan.isExpired -> State.Locked(result.plan)
            result is SubscriptionUiState.Loaded || result is SubscriptionUiState.None -> State.Open
            // A failed load keeps what was known.
            else -> _state.value
        }
        when (result) {
            is SubscriptionUiState.Loaded -> currentPlan = result.plan
            is SubscriptionUiState.None -> currentPlan = null
            else -> Unit
        }
        val ids = when {
            !FeatureFlags.isEnabled(AppFeature.SUBSCRIPTION) -> null
            result is SubscriptionUiState.Loaded -> result.plan.parsedFeatures.map { it.id }.filter { it > 0 }.toSet()
            result is SubscriptionUiState.None -> null
            else -> return
        }
        _planFeatureIds.value = ids
        saveFeatureIds(patientPid, ids)
    }
}
