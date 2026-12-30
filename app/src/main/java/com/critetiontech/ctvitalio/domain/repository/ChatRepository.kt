package com.critetiontech.ctvitalio.domain.repository

import com.critetiontech.ctvitalio.domain.model.ChatLiveEvent
import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatPatientInfo
import com.critetiontech.ctvitalio.domain.model.ChatPeer
import com.critetiontech.ctvitalio.domain.model.DomainResult
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    /** The whole conversation with [peer], oldest first. */
    suspend fun getHistory(peer: ChatPeer): DomainResult<List<ChatMessage>>

    /** Sends a text message; returns it as the server saved it. */
    suspend fun sendText(peer: ChatPeer, text: String): DomainResult<ChatMessage>

    /**
     * Makes sure the patient and [peer] have a chat group whose id is known, creating one (with the
     * patient's details) only if the hub lists none. Needs [liveEvents] to be collected meanwhile.
     */
    suspend fun ensureChatGroup(peer: ChatPeer, patient: ChatPatientInfo): DomainResult<Unit>

    /**
     * Live messages from [peer] while collected. Reconnects by itself after a drop and emits
     * [ChatLiveEvent.Connected] each time it is (re)connected.
     */
    fun liveEvents(peer: ChatPeer): Flow<ChatLiveEvent>
}
