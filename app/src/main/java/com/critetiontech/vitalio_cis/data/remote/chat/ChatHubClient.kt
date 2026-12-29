package com.critetiontech.ctvitalio.data.remote.chat

import android.util.Log
import com.google.gson.JsonElement
import com.microsoft.signalr.Action1
import com.microsoft.signalr.HubConnectionBuilder
import com.microsoft.signalr.OnClosedCallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import java.io.IOException

/**
 * SignalR connection to ChatService's ChatHubService. One connection per collection of [events];
 * cancelling the collector stops it. A drop or a failed start ends the flow with an error, so the
 * caller decides how to retry.
 */
class ChatHubClient(private val hubUrl: String) {

    sealed interface Event {
        data object Connected : Event
        /** The `{status, message, responseValue}` envelope of a ReceiveMessage. */
        data class Received(val payload: JsonElement) : Event
    }

    /** Connects and registers [userId] (the patient's pid) under [clientId] with the hub's AddUser. */
    fun events(clientId: Int, userId: Int): Flow<Event> = callbackFlow {
        val connection = HubConnectionBuilder.create(hubUrl).build()

        connection.on(RECEIVE_MESSAGE, Action1<JsonElement> { payload ->
            trySend(Event.Received(payload))
        }, JsonElement::class.java)

        connection.onClosed(OnClosedCallback { error ->
            close(error ?: IOException("Chat connection closed"))
        })

        // Blocking calls: this flow runs on IO (flowOn below).
        connection.start().blockingAwait()
        // The hub keys connections by user id; without this, nurse messages never reach us.
        val reply = connection.invoke(JsonElement::class.java, ADD_USER, clientId, userId).blockingGet()
        // A refusal comes back as status 0, not as an exception. Only status and message are
        // logged: responseValue holds the user's chat list.
        val envelope = reply?.takeIf { it.isJsonObject }?.asJsonObject
        Log.w(TAG, "AddUser($clientId, $userId): status=${envelope?.get("status")}, message=${envelope?.get("message")}")
        trySend(Event.Connected)

        awaitClose { runCatching { connection.stop() } }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val TAG = "ChatHubClient"
        const val RECEIVE_MESSAGE = "ReceiveMessage"
        const val ADD_USER = "AddUser"
    }
}
