package com.critetiontech.ctvitalio.domain.model

/** One message in the patient's chat with their care team. */
data class ChatMessage(
    /** Server id; 0 for a message this device is still sending. */
    val id: Long,
    /** Stable key for lists: the server id, or a local one while sending. */
    val key: String,
    val text: String,
    /** True when the patient wrote it, false when the care team did. */
    val isMine: Boolean,
    /** When it was sent, in epoch millis; null when the server's date couldn't be read. */
    val sentAtMillis: Long?,
    /** The server's own date and time text, shown when [sentAtMillis] is null. */
    val serverDate: String?,
    val serverTime: String?,
    val status: ChatMessageStatus = ChatMessageStatus.SENT,
)

enum class ChatMessageStatus { SENDING, SENT, FAILED }

/** Who the patient is chatting with. */
data class ChatPeer(
    /** Sender: the patient's pid. */
    val patientId: Int,
    val patientName: String,
    val clientId: Int,
    /** Receiver: the nurse's user id (dashboard activeMember). */
    val peerId: Int,
    val peerName: String,
)

/** The patient details sent as `userInfo` when the chat group is created. */
data class ChatPatientInfo(
    val name: String,
    val age: Int,
    val gender: String,
    /** The patient's UHID. */
    val id: String,
    /** The rest of the patient's profile (photo, contact, address, …), blank fields left out. */
    val profile: Map<String, Any> = emptyMap(),
)

/** What the live connection reports. */
sealed interface ChatLiveEvent {
    /**
     * Connected, or reconnected after a drop: messages may have been missed meanwhile.
     * [groupChanged] when the server named a different chat group than the one known so far.
     */
    data class Connected(val groupChanged: Boolean) : ChatLiveEvent
    /** The connection dropped; it is being retried. */
    data object Disconnected : ChatLiveEvent
    data class NewMessage(val message: ChatMessage) : ChatLiveEvent
}
