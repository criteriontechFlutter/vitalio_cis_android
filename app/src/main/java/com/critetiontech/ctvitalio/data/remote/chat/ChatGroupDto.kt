package com.critetiontech.ctvitalio.data.remote.chat

import com.google.gson.JsonElement

/** One of the user's chat groups, from the chat list that the hub's AddUser returns. */
data class ChatGroupDto(val id: Long, val name: String)

/** CreateGroup refuses a blank name or one longer than this. */
private const val MAX_GROUP_NAME = 50

/** The name for a patient's group with their nurse: the patient's name, or their UHID without one. */
internal fun chatGroupName(patientName: String, uhid: String): String =
    patientName.trim().ifEmpty { "Patient ${uhid.trim()}".trim() }.take(MAX_GROUP_NAME).trim()

/**
 * The groups in an AddUser reply, or null if the hub refused the user. The list mixes people and
 * groups: a group row has isGroupChating set, and its memberId is the group's id.
 */
internal fun chatGroupsIn(reply: JsonElement?): List<ChatGroupDto>? {
    val envelope = reply?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
    if (envelope.get("status")?.text() != "1") return null
    val rows = envelope.get("responseValue")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
    return rows.mapNotNull { row ->
        val chat = row.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        // 1 from the hub today; true if the column is ever sent as it is stored.
        if (chat.get("isGroupChating")?.text() !in setOf("1", "true")) return@mapNotNull null
        val id = chat.get("memberId")?.text()?.toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
        ChatGroupDto(id, chat.get("memberName")?.text().orEmpty())
    }
}

/**
 * The group to chat in, or 0 when there is none. The list doesn't say who else is in a group, so:
 * the [saved] one if it still exists, else the newest named [name], else the newest of the rest.
 * [otherNurses] are groups this device used with other nurses; they are never picked.
 */
internal fun pickChatGroup(groups: List<ChatGroupDto>, saved: Long, name: String, otherNurses: Set<Long>): Long {
    val usable = groups.filter { it.id !in otherNurses }
    if (usable.any { it.id == saved }) return saved
    return (usable.filter { it.name.trim().equals(name, ignoreCase = true) }.ifEmpty { usable })
        .maxOfOrNull { it.id } ?: 0L
}

private fun JsonElement.text(): String? = takeIf { it.isJsonPrimitive }?.asString
