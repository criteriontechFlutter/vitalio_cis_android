package com.critetiontech.ctvitalio.viewmodel.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.di.AppDependencies
import com.critetiontech.ctvitalio.domain.model.ChatLiveEvent
import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatMessageStatus
import com.critetiontech.ctvitalio.domain.model.ChatPatientInfo
import com.critetiontech.ctvitalio.domain.model.ChatPeer
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.ui.feedback.Haptics
import com.critetiontech.ctvitalio.utils.MyApplication
import com.critetiontech.ctvitalio.utils.genderNameFor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class ChatUiState(
    /** Waiting for the dashboard (nurse id) or the first history load. */
    val loading: Boolean = true,
    val messages: List<ChatMessage> = emptyList(),
    /** Set when the dashboard has no active member: there is nobody to chat with yet. */
    val noCareTeam: Boolean = false,
    /** The history couldn't be loaded and nothing is shown. */
    val loadError: String? = null,
    /** Live updates are connected; false while (re)connecting. */
    val live: Boolean = false,
)

class ChatViewModel : ViewModel() {

    private val deps = AppDependencies
    private val getHistory = deps.getChatHistory()
    private val sendMessage = deps.sendChatMessage()
    private val observeChat = deps.observeChat()
    private val createChatGroup = deps.createChatGroup()

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var peer: ChatPeer? = null
    private var liveJob: Job? = null
    private var patientInfo: ChatPatientInfo? = null

    /**
     * True until the chat group (CreateGroup, with the patient's details) has been made. The
     * repository makes it once per patient and nurse, when the chat is first started; later
     * messages and visits skip it.
     */
    private var needsChatGroup = true
    private val chatGroupLock = Mutex()

    /**
     * Called with the dashboard's nurse id. Opens the conversation the first time, and again only
     * if the nurse changes.
     */
    fun bind(nurseId: Int?, dashboardLoaded: Boolean) {
        if (nurseId == null || nurseId <= 0) {
            if (peer == null) _state.update { it.copy(loading = !dashboardLoaded, noCareTeam = dashboardLoaded) }
            return
        }
        if (peer?.peerId == nurseId) return
        val patient = deps.prefs.getPatient() ?: run {
            _state.update {
                it.copy(loading = false, loadError = MyApplication.appContext.getString(R.string.profile_session_expired_long))
            }
            return
        }
        val newPeer = ChatPeer(
            patientId = patient.pid,
            patientName = listOfNotNull(patient.firstName, patient.lastName).joinToString(" ").trim(),
            clientId = patient.clientId,
            peerId = nurseId,
            peerName = PEER_NAME,
        )
        peer = newPeer
        patientInfo = ChatPatientInfo(
            name = newPeer.patientName,
            age = patient.age.orEmpty().takeWhile { it.isDigit() }.toIntOrNull() ?: 0,
            gender = patient.genderName.takeUnless { it.isNullOrBlank() } ?: genderNameFor(patient.genderId),
            id = patient.uhId.orEmpty(),
            profile = chatProfile(patient),
        )
        needsChatGroup = true
        _state.value = ChatUiState(loading = true)
        loadHistory(newPeer, showSpinner = true)
        listen(newPeer)
    }

    fun retryLoad() {
        val p = peer ?: return
        _state.update { it.copy(loadError = null) }
        loadHistory(p, showSpinner = true)
    }

    fun send(text: String) {
        val p = peer ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val local = ChatMessage(
            id = 0,
            key = "local-${UUID.randomUUID()}",
            text = trimmed,
            isMine = true,
            sentAtMillis = System.currentTimeMillis(),
            serverDate = null,
            serverTime = null,
            status = ChatMessageStatus.SENDING,
        )
        _state.update { it.copy(messages = it.messages + local) }
        deliver(p, local)
    }

    /** Sends a message that failed again. */
    fun retry(key: String) {
        val p = peer ?: return
        val failed = _state.value.messages.firstOrNull { it.key == key && it.status == ChatMessageStatus.FAILED } ?: return
        replace(key) { it.copy(status = ChatMessageStatus.SENDING) }
        deliver(p, failed)
    }

    private fun deliver(p: ChatPeer, local: ChatMessage) {
        viewModelScope.launch {
            createGroupIfFirst(p)
            when (val r = sendMessage(p, local.text)) {
                is DomainResult.Success -> {
                    Haptics.success()
                    // Keep the local key so the bubble doesn't jump in the list.
                    replace(local.key) {
                        r.data.copy(key = local.key, sentAtMillis = r.data.sentAtMillis ?: local.sentAtMillis)
                    }
                }
                is DomainResult.Error -> {
                    Log.e(TAG, "send failed: ${r.exception.message}")
                    replace(local.key) { it.copy(status = ChatMessageStatus.FAILED) }
                }
            }
        }
    }

    /**
     * Creates the chat group before the chat's first message. Best effort: a failure
     * doesn't stop the message, and the request is tried again with the next one.
     */
    private suspend fun createGroupIfFirst(p: ChatPeer) {
        chatGroupLock.withLock {
            if (!needsChatGroup || peer != p) return
            val info = patientInfo ?: return
            when (val r = createChatGroup(p, info)) {
                is DomainResult.Success -> {
                    needsChatGroup = false
                    // The hub joins a user to their groups in AddUser: reconnect to join the new one.
                    if (r.data) listen(p)
                }
                is DomainResult.Error -> Log.e(TAG, "create chat group failed: ${r.exception.message}")
            }
        }
    }

    private fun loadHistory(p: ChatPeer, showSpinner: Boolean) {
        viewModelScope.launch {
            if (showSpinner) _state.update { it.copy(loading = true) }
            when (val r = getHistory(p)) {
                is DomainResult.Success -> {
                    _state.update { s ->
                        // Messages still on their way (or failed) aren't on the server yet: keep them at the end.
                        val unsent = s.messages.filter { it.status != ChatMessageStatus.SENT }
                        s.copy(loading = false, loadError = null, messages = r.data + unsent)
                    }
                }
                is DomainResult.Error -> {
                    Log.e(TAG, "history failed: ${r.exception.message}")
                    _state.update {
                        it.copy(
                            loading = false,
                            // A quiet refresh failing keeps what is already on screen.
                            loadError = if (it.messages.isEmpty())
                                MyApplication.appContext.getString(R.string.chat_load_failed) else null,
                        )
                    }
                }
            }
        }
    }

    private fun listen(p: ChatPeer) {
        liveJob?.cancel()
        liveJob = viewModelScope.launch {
            var connectedBefore = false
            // The repository reconnects by itself; "live" drops while it does.
            observeChat(p).collect { event ->
                when (event) {
                    ChatLiveEvent.Connected -> {
                        _state.update { it.copy(live = true) }
                        // After a drop, fetch whatever arrived while we were away.
                        if (connectedBefore) loadHistory(p, showSpinner = false)
                        connectedBefore = true
                    }
                    ChatLiveEvent.Disconnected -> _state.update { it.copy(live = false) }
                    is ChatLiveEvent.NewMessage -> {
                        _state.update { s ->
                            if (s.messages.any { it.key == event.message.key }) s
                            else s.copy(messages = s.messages + event.message)
                        }
                    }
                }
            }
        }
        // Mark not-live whenever the connection is being (re)established.
        _state.update { it.copy(live = false) }
    }

    private fun replace(key: String, transform: (ChatMessage) -> ChatMessage) {
        _state.update { s -> s.copy(messages = s.messages.map { if (it.key == key) transform(it) else it }) }
    }

    private companion object {
        const val TAG = "ChatViewModel"

        /** Everything else the app knows about the patient, for CreateGroup's userInfo. Blank fields are left out. */
        @Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON") // Gson can leave "non-null" fields null.
        fun chatProfile(p: com.critetiontech.ctvitalio.model.Patient): Map<String, Any> {
            val fields = linkedMapOf<String, Any?>(
                "pid" to p.pid,
                "uhid" to p.uhId,
                "crNo" to p.crNo,
                "clientId" to p.clientId,
                "firstName" to p.firstName,
                "lastName" to p.lastName,
                "profileImage" to p.imageUrl,
                "dob" to p.dob,
                "genderId" to p.genderId,
                "mobileNo" to p.mobileNo,
                "countryCallingCode" to p.countryCallingCode,
                "email" to p.emailAddress,
                "bloodGroup" to (p.bloodGroupName ?: com.critetiontech.ctvitalio.utils.bloodGroupNameFor(p.bloodGroupId)),
                "height" to p.height,
                "weight" to p.weight,
                "address" to p.address,
                "city" to p.cityName,
                "state" to p.stateName,
                "country" to p.countryName,
                "zip" to p.zip,
                "guardianName" to p.guardianName,
                "guardianRelation" to p.guardianRelationName,
                "department" to p.departmentName,
            )
            return fields.filterValues { v ->
                when (v) {
                    null -> false
                    is String -> v.isNotBlank()
                    is Int -> v > 0
                    else -> true
                }
            }.mapValues { (_, v) -> if (v is String) v.trim() else v!! }
        }
        /** SendToName for now; the dashboard gives the nurse's id but not their name. */
        const val PEER_NAME = "Nurse"
    }
}
