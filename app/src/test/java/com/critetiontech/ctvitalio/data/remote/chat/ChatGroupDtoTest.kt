package com.critetiontech.ctvitalio.data.remote.chat

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatGroupDtoTest {

    private fun groupsIn(json: String) = chatGroupsIn(JsonParser.parseString(json))
    private fun pick(vararg groups: ChatGroupDto, saved: Long = 0, others: Set<Long> = emptySet()) =
        pickChatGroup(groups.toList(), saved, "Test Patient", others)

    @Test
    fun `reads only group rows, with memberId as the group id`() {
        val reply = """{"status":1,"message":"ok","responseValue":[
            {"memberId":1431,"memberName":"Nurse","isGroupChating":0},
            {"memberId":106,"memberName":"Test Patient","lastChat":"","createdDate":null,"isGroupChating":1},
            {"memberId":107,"memberName":null,"isGroupChating":true}]}"""
        assertEquals(listOf(ChatGroupDto(106, "Test Patient"), ChatGroupDto(107, "")), groupsIn(reply))
    }

    @Test
    fun `no groups is different from a refusal`() {
        assertEquals(emptyList<ChatGroupDto>(), groupsIn("""{"status":1,"responseValue":[]}"""))
        assertNull(groupsIn("""{"status":0,"responseValue":{"code":"chat_connection_failed"}}"""))
        assertNull(chatGroupsIn(null))
    }

    @Test
    fun `picks the saved group while it exists, else the newest with the patient's name`() {
        val a = ChatGroupDto(106, "Test Patient")
        val b = ChatGroupDto(108, "test patient ")
        val c = ChatGroupDto(109, "Something else")
        assertEquals(106, pick(a, b, c, saved = 106))
        assertEquals(108, pick(a, b, c, saved = 50))
        assertEquals(109, pick(c))
        assertEquals(0, pick())
    }

    @Test
    fun `never picks another nurse's group`() {
        assertEquals(0, pick(ChatGroupDto(106, "Test Patient"), others = setOf(106)))
    }

    @Test
    fun `group name is always 1 to 50 characters`() {
        assertEquals("Test Patient", chatGroupName(" Test Patient ", "U1"))
        assertEquals("Patient U1", chatGroupName(" ", "U1"))
        assertEquals("Patient", chatGroupName("", ""))
        assertEquals(50, chatGroupName("x".repeat(80), "U1").length)
    }
}
