package com.critetiontech.ctvitalio.data.remote.chat

import com.critetiontech.ctvitalio.domain.model.ChatPeer
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageDtoTest {

    private val peer = ChatPeer(patientId = 13, patientName = "P", clientId = 45, peerId = 1431, peerName = "Nurse")

    private fun mine(dto: ChatMessageDto) = dto.toDomain(peer, key = "k", fallbackMillis = null).isMine

    @Test
    fun `the nurse's group message is not the patient's, though the server marks it isPatient`() {
        assertFalse(mine(ChatMessageDto(sendFrom = 1431, sendTo = 0, groupId = 106, isPatient = true)))
    }

    @Test
    fun `the patient's own messages stay theirs, in the group and outside it`() {
        assertTrue(mine(ChatMessageDto(sendFrom = 13, sendTo = 0, groupId = 106)))
        assertTrue(mine(ChatMessageDto(sendFrom = 13, sendTo = 1431, groupId = 0)))
    }

    @Test
    fun `only this chat's group belongs to it`() {
        assertTrue(ChatMessageDto(sendFrom = 1431, sendTo = 0, groupId = 106).belongsTo(peer, 106))
        assertFalse(ChatMessageDto(sendFrom = 1431, sendTo = 0, groupId = 107).belongsTo(peer, 106))
        assertFalse(ChatMessageDto(sendFrom = 1431, sendTo = 0, groupId = 107).belongsTo(peer, 0))
    }

    @Test
    fun `direct messages belong only between the patient and the nurse`() {
        assertTrue(ChatMessageDto(sendFrom = 1431, sendTo = 13, groupId = 0).belongsTo(peer, 106))
        assertFalse(ChatMessageDto(sendFrom = 1431, sendTo = 1107, groupId = 0).belongsTo(peer, 106))
        assertFalse(ChatMessageDto(sendFrom = 1431, sendTo = 0, isGroupChating = true).belongsTo(peer, 106))
    }
}
