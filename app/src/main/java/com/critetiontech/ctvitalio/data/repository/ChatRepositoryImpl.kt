package com.critetiontech.ctvitalio.data.repository

import android.content.Context
import android.util.Log
import com.critetiontech.ctvitalio.data.remote.chat.ChatGroupDto
import com.critetiontech.ctvitalio.data.remote.chat.ChatHubClient
import com.critetiontech.ctvitalio.data.remote.chat.ChatMessageDto
import com.critetiontech.ctvitalio.data.remote.chat.belongsTo
import com.critetiontech.ctvitalio.data.remote.chat.chatGroupName
import com.critetiontech.ctvitalio.data.remote.chat.isText
import com.critetiontech.ctvitalio.data.remote.chat.pickChatGroup
import com.critetiontech.ctvitalio.data.remote.chat.toDomain
import com.critetiontech.ctvitalio.data.remote.network.ApiClients
import com.critetiontech.ctvitalio.data.remote.network.ApiHelper
import com.critetiontech.ctvitalio.domain.model.ChatLiveEvent
import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatPatientInfo
import com.critetiontech.ctvitalio.domain.model.ChatPeer
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.ChatRepository
import com.critetiontech.ctvitalio.data.remote.network.ApiEndpoints
import com.critetiontech.ctvitalio.utils.AppGson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.retryWhen
import okhttp3.MultipartBody
import java.util.UUID

class ChatRepositoryImpl(
    private val context: Context,
    private val hub: ChatHubClient,
) : ChatRepository {
    private val endpoints = ApiEndpoints

    override suspend fun getHistory(peer: ChatPeer): DomainResult<List<ChatMessage>> = coroutineScope {
        val groupId = groupIdOf(peer)
        if (groupId <= 0L) return@coroutineScope fetchHistory(peer, groupId = 0L)
        // Messages sent before the app used the group sit outside it: show both as one chat.
        val direct = async { fetchHistory(peer, groupId = 0L) }
        when (val group = fetchHistory(peer, groupId)) {
            is DomainResult.Error -> {
                direct.cancel()
                group
            }
            is DomainResult.Success -> {
                val older = when (val d = direct.await()) {
                    is DomainResult.Success -> d.data
                    is DomainResult.Error -> {
                        Log.w(TAG, "direct messages not loaded: ${d.exception.message}")
                        emptyList()
                    }
                }
                DomainResult.Success((older + group.data).distinctBy { it.key }.sortedWith(oldestFirst))
            }
        }
    }

    /** One GetUserChat: the group's messages, or the direct ones when [groupId] is 0. */
    private suspend fun fetchHistory(peer: ChatPeer, groupId: Long): DomainResult<List<ChatMessage>> = try {
        val params = mapOf<String, Any>(
            "sendFrom" to peer.patientId,
            "sendTo" to if (groupId > 0L) 0 else peer.peerId,
            "groupId" to groupId,
            // The server's maximum; it sends only the newest 20 without this.
            "pageSize" to 100,
            "pConversionType" to "",
        )
        // Never cached: an old copy would hide the nurse's newest replies.
        val response = ApiHelper().callApi(context, endpoints.getUserChat, showNoConnectionToast = false) { url ->
            ApiClients.chat.dynamicGet(url = url, params = params)
        }
        val json = response.parseJson()
        val rows = json?.get("responseValue")?.firstArray()
        when {
            response.isSuccessful && json?.status() != 0 && rows != null -> DomainResult.Success(
                AppGson.fromJson(rows, Array<ChatMessageDto>::class.java)
                    .filter { it.isText }
                    .map { it.toDomain(peer, key = keyFor(it), fallbackMillis = null) }
                    // Served newest first; the chat reads oldest to newest.
                    .sortedWith(oldestFirst)
            )
            // A conversation that hasn't started yet.
            response.isSuccessful && json?.get("responseValue")?.isJsonNull != false -> DomainResult.Success(emptyList())
            json.isNoRecord() -> DomainResult.Success(emptyList())
            else -> DomainResult.Error(Exception(json.serverMessage() ?: "API Error: ${response.code()}"))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    override suspend fun sendText(peer: ChatPeer, text: String): DomainResult<ChatMessage> = try {
        // Field names (typo included) as the deployed ChatService documents them.
        // In the group, as the nurse's web chat reads it; a group message has no single receiver.
        val groupId = groupIdOf(peer)
        val inGroup = groupId > 0L
        val fields = linkedMapOf(
            "SendFrom" to peer.patientId.toString(),
            "SendFromName" to peer.patientName,
            "SendTo" to if (inGroup) "0" else peer.peerId.toString(),
            "SendToName" to peer.peerName,
            "Message" to text,
            "MessageType" to "1",
            "IsGroupChating" to inGroup.toString(),
            "GroupId" to groupId.toString(),
            "IsContact" to "false",
            "IsPatient" to "true",
            "pConversionType" to "",
        )
        val parts = fields.map { (name, value) -> MultipartBody.Part.createFormData(name, value) }
        val response = ApiHelper().callApi(context, endpoints.saveUserChat, showNoConnectionToast = false) { url ->
            ApiClients.chat.dynamicMultipartPost(url = url, parts = parts)
        }
        val json = response.parseJson()
        val saved = json?.get("responseValue")?.takeIf { it.isJsonObject }
        if (response.isSuccessful && json?.status() != 0) {
            val dto = saved?.let { AppGson.fromJson(it, ChatMessageDto::class.java) }
                ?: ChatMessageDto(sendFrom = peer.patientId.toLong(), sendTo = peer.peerId.toLong(), message = text)
            DomainResult.Success(dto.toDomain(peer, key = keyFor(dto), fallbackMillis = System.currentTimeMillis()))
        } else {
            DomainResult.Error(Exception(json.serverMessage() ?: "API Error: ${response.code()}"))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    override suspend fun ensureChatGroup(peer: ChatPeer, patient: ChatPatientInfo): DomainResult<Unit> = try {
        when {
            groupIdOf(peer) > 0L -> DomainResult.Success(Unit)
            // Ask the hub first: the group may have been made on another phone or before a reinstall.
            // Without an answer nothing is created, so a retry can't leave a second group behind.
            !refreshGroup(peer) -> DomainResult.Error(Exception("The chat hub refused AddUser"))
            groupIdOf(peer) > 0L -> DomainResult.Success(Unit)
            else -> when (val made = postGroup(peer, patient)) {
                is DomainResult.Error -> made
                is DomainResult.Success -> {
                    // CreateGroup doesn't return the new id; AddUser lists it (and joins us to it).
                    refreshGroup(peer)
                    if (groupIdOf(peer) > 0L) made
                    else DomainResult.Error(Exception("The new chat group is not in AddUser's list"))
                }
            }
        }
    } catch (e: TimeoutCancellationException) {
        DomainResult.Error(Exception("Chat is not connected", e))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        DomainResult.Error(e)
    }

    private suspend fun postGroup(peer: ChatPeer, patient: ChatPatientInfo): DomainResult<Unit> {
        val name = chatGroupName(peer.patientName, patient.id)
        // The deployed ChatService (port 4100) reads query params and ignores a JSON body; the
        // build on port 7100 reads the body, with the patient's details. Both are sent.
        val params = mapOf<String, Any>(
            "Id" to 0,
            "GroupName" to name,
            "MemberIdList[0]" to peer.patientId,
            "MemberIdList[1]" to peer.peerId,
            "UserID" to peer.patientId,
        )
        val body = mapOf<String, Any>(
            "id" to 0,
            "groupName" to name,
            "memberIdList" to listOf(peer.patientId, peer.peerId),
            "userID" to peer.patientId,
            "userInfo" to patient.profile + mapOf(
                "name" to patient.name,
                "age" to patient.age,
                "gender" to patient.gender,
                "id" to patient.id,
            ),
        )
        val response = ApiHelper().callApi(context, endpoints.chatCreateGroup, showNoConnectionToast = false) { url ->
            ApiClients.chat.queryAndBodyPost(url = url, params = params, body = body)
        }
        val json = response.parseJson()
        return if (response.isSuccessful && json?.status() != 0) DomainResult.Success(Unit)
        else DomainResult.Error(Exception(json.serverMessage() ?: "API Error: ${response.code()}"))
    }

    /** Reads the group's id from a new AddUser. False if the hub refused it. */
    private suspend fun refreshGroup(peer: ChatPeer): Boolean {
        val groups = hub.refreshGroups(clientId = peer.clientId, userId = peer.patientId) ?: return false
        saveGroup(peer, groups)
        return true
    }

    /** Remembers which of [groups] is the chat with [peer]. True if that changed. */
    private fun saveGroup(peer: ChatPeer, groups: List<ChatGroupDto>): Boolean {
        val key = groupKey(peer)
        val before = groupIdOf(peer)
        val otherNurses = groupPrefs.all
            .filterKeys { it != key && it.startsWith("group_${peer.clientId}_${peer.patientId}_") }
            .values.filterIsInstance<Long>().toSet()
        val now = pickChatGroup(groups, saved = before, name = chatGroupName(peer.patientName, ""), otherNurses = otherNurses)
        if (now == before) return false
        groupPrefs.edit().putLong(key, now).apply()
        return true
    }

    /** The server's groupId of each patient and nurse's chat group, as AddUser last gave it. */
    private val groupPrefs by lazy { context.getSharedPreferences(GROUP_PREFS, Context.MODE_PRIVATE) }

    /** The chat group shared with [peer], or 0 when none has been made yet. */
    private fun groupIdOf(peer: ChatPeer): Long = groupPrefs.getLong(groupKey(peer), 0L)

    private fun groupKey(peer: ChatPeer) = "group_${peer.clientId}_${peer.patientId}_${peer.peerId}"

    override fun liveEvents(peer: ChatPeer): Flow<ChatLiveEvent> =
        hub.events(clientId = peer.clientId, userId = peer.patientId)
            .mapNotNull { event ->
                when (event) {
                    is ChatHubClient.Event.Connected ->
                        ChatLiveEvent.Connected(groupChanged = event.groups?.let { saveGroup(peer, it) } ?: false)
                    is ChatHubClient.Event.Received -> event.payload.toLiveMessage(peer)
                }
            }
            .retryWhen { cause, attempt ->
                if (cause is CancellationException) return@retryWhen false
                Log.w(TAG, "Chat hub dropped (${cause.message}); retry ${attempt + 1}")
                emit(ChatLiveEvent.Disconnected)
                // 2 s, 4 s, 8 s ... capped at 30 s; keeps trying while the chat is open.
                delay(minOf(2_000L shl attempt.toInt().coerceAtMost(4), 30_000L))
                true
            }

    /**
     * A nurse's message to this patient, or null for anything else: the hub also echoes the
     * patient's own messages (already shown from SaveUserChat) and broadcasts other patients'
     * messages to every device of the same client.
     */
    private fun JsonElement.toLiveMessage(peer: ChatPeer): ChatLiveEvent? {
        val value = (takeIf { it.isJsonObject }?.asJsonObject?.get("responseValue") ?: this)
            .takeIf { it.isJsonObject } ?: return null
        val dto = runCatching { AppGson.fromJson(value, ChatMessageDto::class.java) }.getOrNull() ?: return null
        if (!dto.belongsTo(peer, groupIdOf(peer)) || !dto.isText) return null
        val message = dto.toDomain(peer, key = keyFor(dto), fallbackMillis = System.currentTimeMillis())
        return if (message.isMine) null else ChatLiveEvent.NewMessage(message)
    }

    private fun keyFor(dto: ChatMessageDto): String =
        dto.id?.takeIf { it > 0 }?.let { "id-$it" } ?: "tmp-${UUID.randomUUID()}"

    private fun retrofit2.Response<okhttp3.ResponseBody>.parseJson(): JsonObject? {
        val text = (if (isSuccessful) body() else errorBody())?.string()
        return text?.let { runCatching { JsonParser.parseString(it).asJsonObject }.getOrNull() }
    }

    /** GetUserChat's rows: a plain array, or the first table of a serialized DataSet. */
    private fun JsonElement.firstArray(): JsonArray? = when {
        isJsonArray -> asJsonArray
        isJsonObject -> asJsonObject.entrySet().firstNotNullOfOrNull { (_, v) -> v.takeIf { it.isJsonArray }?.asJsonArray }
        else -> null
    }

    private fun JsonObject.status(): Int? =
        get("status")?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asInt }.getOrNull() }

    private fun JsonObject?.isNoRecord(): Boolean =
        this?.serverMessage()?.contains("no record", ignoreCase = true) == true

    private fun JsonObject?.serverMessage(): String? {
        if (this == null) return null
        val value = get("responseValue")?.takeIf { it.isJsonPrimitive }?.asString
        val message = get("message")?.takeIf { it.isJsonPrimitive }?.asString
        return listOf(value, message).firstOrNull { !it.isNullOrBlank() && !it.equals("failure", ignoreCase = true) }
    }

    companion object {
        private const val TAG = "ChatRepository"
        /** Preferences holding the chat group ids; cleared on sign out. */
        const val GROUP_PREFS = "chat_groups"
        private val oldestFirst = compareBy<ChatMessage>({ it.sentAtMillis ?: 0L }, { it.id })
    }
}
