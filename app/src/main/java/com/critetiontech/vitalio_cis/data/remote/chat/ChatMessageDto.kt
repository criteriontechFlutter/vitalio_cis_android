package com.critetiontech.ctvitalio.data.remote.chat

import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatPeer
import com.google.gson.annotations.SerializedName
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * A message as ChatService sends it: a GetUserChat row, the SaveUserChat result, or the
 * `responseValue` of a hub ReceiveMessage. Every field is optional because the three differ
 * (only GetUserChat rows carry `id` and `messageDateTime`).
 */
data class ChatMessageDto(
    @SerializedName(value = "id", alternate = ["Id", "chatId", "ChatId"])
    val id: Long? = null,
    @SerializedName(value = "sendFrom", alternate = ["SendFrom"])
    val sendFrom: Long? = null,
    @SerializedName(value = "sendTo", alternate = ["SendTo"])
    val sendTo: Long? = null,
    @SerializedName(value = "message", alternate = ["Message"])
    val message: String? = null,
    @SerializedName(value = "messageType", alternate = ["MessageType"])
    val messageType: Int? = null,
    @SerializedName(value = "chatDate", alternate = ["ChatDate"])
    val chatDate: String? = null,
    @SerializedName(value = "chatTime", alternate = ["ChatTime"])
    val chatTime: String? = null,
    @SerializedName(value = "messageDateTime", alternate = ["MessageDateTime", "createdDate", "CreatedDate"])
    val messageDateTime: String? = null,
    @SerializedName(value = "isPatient", alternate = ["IsPatient"])
    val isPatient: Boolean? = null,
    @SerializedName(value = "isGroupChating", alternate = ["IsGroupChating", "isGroupChatting"])
    val isGroupChating: Boolean? = null,
    @SerializedName(value = "groupId", alternate = ["GroupId"])
    val groupId: Long? = null,
)

/**
 * True when this message is part of the patient's chat with [peer]: sent in their chat group
 * ([chatGroupId], 0 when there is none yet), or directly between the two in either direction.
 */
internal fun ChatMessageDto.belongsTo(peer: ChatPeer, chatGroupId: Long): Boolean {
    val group = groupId ?: 0L
    if (group > 0L) return group == chatGroupId
    if (isGroupChating == true) return false
    val from = sendFrom ?: return false
    val to = sendTo ?: return false
    val patient = peer.patientId.toLong()
    val nurse = peer.peerId.toLong()
    return (from == patient && to == nurse) || (from == nurse && to == patient)
}

/** Text messages only for now; files and audio (messageType 2) are skipped. */
internal val ChatMessageDto.isText: Boolean get() = (messageType ?: 1) == 1 && !message.isNullOrBlank()

/**
 * [fallbackMillis] stands in for the send time when the server gave no `messageDateTime`
 * (SaveUserChat results and live messages, which are "now").
 */
internal fun ChatMessageDto.toDomain(peer: ChatPeer, key: String, fallbackMillis: Long?): ChatMessage {
    val patient = peer.patientId.toLong()
    // Ids decide the side. isPatient only breaks a tie (nurse id equal to the pid), since
    // GetUserChat may echo the request's isPatient on every row.
    val mine = when {
        sendFrom == patient && sendTo != patient -> true
        // Also covers group messages, whose sendTo is 0.
        sendFrom != null && sendFrom != patient -> false
        sendTo == patient && sendFrom != patient -> false
        else -> isPatient ?: true
    }
    return ChatMessage(
        id = id ?: 0L,
        key = key,
        text = message.orEmpty(),
        isMine = mine,
        sentAtMillis = parseServerDateTime(messageDateTime) ?: fallbackMillis,
        serverDate = chatDate,
        serverTime = chatTime,
    )
}

/** "2026-12-14T10:30:00", with or without fractions; the server writes local time. */
private fun parseServerDateTime(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    return runCatching {
        LocalDateTime.parse(value.trim().removeSuffix("Z").replace(' ', 'T'))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()
}
