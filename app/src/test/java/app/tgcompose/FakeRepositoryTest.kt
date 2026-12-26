package app.tgcompose

import app.tgcompose.data.model.AuthState
import app.tgcompose.data.repository.FakeTelegramRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeRepositoryTest {

    @Test
    fun authFlowWithTwoFactor() = runTest {
        val repo = FakeTelegramRepository()
        assertTrue(repo.authState.value is AuthState.LoggedOut)
        repo.submitPhoneNumber("+852 90000000")
        assertTrue(repo.authState.value is AuthState.WaitingCode)
        repo.submitCode("00000") // demo code that triggers 2FA screen
        assertTrue(repo.authState.value is AuthState.WaitingPassword)
        repo.submitPassword("anything")
        assertTrue(repo.authState.value is AuthState.LoggedIn)
    }

    @Test
    fun sendEditDeleteAndReact() = runTest {
        val repo = FakeTelegramRepository()
        val before = repo.messages(1L).value.size // Saved Messages: no auto-reply
        repo.sendMessage(1L, "测试消息")
        val after = repo.messages(1L).value
        assertEquals(before + 1, after.size)
        val sent = after.last()
        assertEquals("测试消息", sent.text)
        assertTrue(sent.outgoing)

        repo.editMessage(1L, sent.id, "改过了")
        assertEquals("改过了", repo.messages(1L).value.last().text)
        assertTrue(repo.messages(1L).value.last().edited)

        repo.toggleReaction(1L, sent.id, "❤️")
        assertEquals(1, repo.messages(1L).value.last().reactions.size)
        repo.toggleReaction(1L, sent.id, "❤️")
        assertTrue(repo.messages(1L).value.last().reactions.isEmpty())

        repo.deleteMessage(1L, sent.id)
        assertEquals(before, repo.messages(1L).value.size)
    }

    @Test
    fun chatActionsToggle() = runTest {
        val repo = FakeTelegramRepository()
        val wasMuted = repo.chat(2L)!!.muted
        repo.toggleMute(2L)
        assertEquals(!wasMuted, repo.chat(2L)!!.muted)
        repo.markRead(2L)
        assertEquals(0, repo.chat(2L)!!.unreadCount)
    }
}
