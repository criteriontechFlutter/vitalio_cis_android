package com.critetiontech.ctvitalio.domain.usecase.chat

import com.critetiontech.ctvitalio.domain.model.ChatLiveEvent
import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatPatientInfo
import com.critetiontech.ctvitalio.domain.model.ChatPeer
import com.critetiontech.ctvitalio.domain.model.DomainResult
import com.critetiontech.ctvitalio.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow

class GetChatHistoryUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(peer: ChatPeer): DomainResult<List<ChatMessage>> = repository.getHistory(peer)
}

class SendChatMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(peer: ChatPeer, text: String): DomainResult<ChatMessage> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return DomainResult.Error(IllegalArgumentException("Message is empty"))
        return repository.sendText(peer, trimmed)
    }
}

class RequestChatUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(peer: ChatPeer, patient: ChatPatientInfo, notes: String): DomainResult<Unit> =
        repository.requestChat(peer, patient, notes)
}

class ObserveChatUseCase(private val repository: ChatRepository) {
    operator fun invoke(peer: ChatPeer): Flow<ChatLiveEvent> = repository.liveEvents(peer)
}
