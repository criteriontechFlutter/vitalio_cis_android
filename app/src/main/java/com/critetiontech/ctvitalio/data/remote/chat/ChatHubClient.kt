package com.critetiontech.ctvitalio.data.remote.chat

import android.util.Log
import com.google.gson.JsonElement
import com.microsoft.signalr.Action1
import com.microsoft.signalr.HubConnection
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.OnClosedCallback
import io.reactivex.rxjava3.core.Single
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * SignalR connection to ChatService's ChatHubService. One connection per collection of [events];
 * cancelling the collector stops it. A drop or a failed start ends the flow with an error, so the
 * caller decides how to retry.
 */
class ChatHubClient(private val hubUrl: String, private val accessToken: () -> String?) {

    sealed interface Event {
        /** [groups] are the user's chat groups from AddUser, or null if the hub refused it. */
        data class Connected(val groups: List<ChatGroupDto>?) : Event
        /** The `{status, message, responseValue}` envelope of a ReceiveMessage. */
        data class Received(val payload: JsonElement) : Event
    }

    /** The open connection, once AddUser has answered on it. */
    private val current = MutableStateFlow<HubConnection?>(null)

    /** Connects and registers [userId] (the patient's pid) under [clientId] with the hub's AddUser. */
    fun events(clientId: Int, userId: Int): Flow<Event> = callbackFlow {
        val connection = HubConnectionBuilder.create(hubUrl)
            .withAccessTokenProvider(Single.fromCallable { accessToken().orEmpty() })
            .build()

        connection.on(RECEIVE_MESSAGE, Action1<JsonElement> { payload ->
            trySend(Event.Received(payload))
        }, JsonElement::class.java)

        connection.onClosed(OnClosedCallback { error ->
            close(error ?: IOException("Chat connection closed"))
        })

        // Blocking calls: this flow runs on IO (flowOn below).
        connection.start().blockingAwait()
        // The hub keys connections by user id; without this, nurse messages never reach us.
        val groups = addUser(connection, clientId, userId)
        current.value = connection
        trySend(Event.Connected(groups))

        awaitClose {
            current.compareAndSet(connection, null)
            runCatching { connection.stop() }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Calls AddUser again on the open connection (waiting for one if it is still connecting), which
     * also joins the connection to groups made since. Null if refused; throws if there is no connection.
     */
    suspend fun refreshGroups(clientId: Int, userId: Int): List<ChatGroupDto>? = withTimeout(CONNECT_WAIT_MS) {
        val connection = current.filterNotNull().first()
        runInterruptible(Dispatchers.IO) { addUser(connection, clientId, userId) }
    }

    private fun addUser(connection: HubConnection, clientId: Int, userId: Int): List<ChatGroupDto>? {
        val reply = connection.invoke(JsonElement::class.java, ADD_USER, clientId, userId)
            .timeout(ADD_USER_TIMEOUT_S, TimeUnit.SECONDS)
            .blockingGet()
        val groups = chatGroupsIn(reply)
        // A refusal comes back as status 0, not as an exception. No names or messages are logged:
        // responseValue holds the user's chat list.
        val envelope = reply?.takeIf { it.isJsonObject }?.asJsonObject
        Log.w(TAG, "AddUser($clientId, $userId): status=${envelope?.get("status")}, message=${envelope?.get("message")}, groups=${groups?.map { it.id }}")
        return groups
    }

    private companion object {
        const val TAG = "ChatHubClient"
        const val RECEIVE_MESSAGE = "ReceiveMessage"
        const val ADD_USER = "AddUser"
        const val ADD_USER_TIMEOUT_S = 15L
        const val CONNECT_WAIT_MS = 15_000L
    }
}
