package app.tgcompose

import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.ChatFolder
import app.tgcompose.data.model.ChatType
import app.tgcompose.data.model.GifItem
import app.tgcompose.data.model.filterChats
import app.tgcompose.data.model.filterDemoGifs
import app.tgcompose.ui.components.WindowWidthClass
import app.tgcompose.ui.components.avatarColorIndex
import app.tgcompose.ui.components.windowWidthClassFor
import androidx.compose.ui.unit.dp
import app.tgcompose.ui.theme.AppSettings
import app.tgcompose.ui.theme.useDynamicColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    private val chats = listOf(
        Chat(1, "玲奈", ChatType.PRIVATE, "hi", unreadCount = 2),
        Chat(2, "群组A", ChatType.GROUP, "hello", pinned = true),
        Chat(3, "频道B", ChatType.CHANNEL, "news", unreadCount = 5),
        Chat(4, "收藏夹", ChatType.SAVED, "note"),
    )

    @Test
    fun folderFiltering() {
        assertEquals(4, filterChats(chats, ChatFolder.ALL, "").size)
        assertEquals(listOf(1L, 4L), filterChats(chats, ChatFolder.PRIVATE, "").map { it.id })
        assertEquals(listOf(2L), filterChats(chats, ChatFolder.GROUPS, "").map { it.id })
        assertEquals(listOf(3L), filterChats(chats, ChatFolder.CHANNELS, "").map { it.id })
        assertEquals(setOf(1L, 3L), filterChats(chats, ChatFolder.UNREAD, "").map { it.id }.toSet())
    }

    @Test
    fun pinnedFirstAndSearch() {
        assertEquals(2L, filterChats(chats, ChatFolder.ALL, "").first().id)
        assertEquals(listOf(1L), filterChats(chats, ChatFolder.ALL, "玲").map { it.id })
        assertTrue(filterChats(chats, ChatFolder.ALL, "不存在").isEmpty())
    }

    @Test
    fun searchAcrossAllChatsIgnoresFolder() {
        // Animated search looks across every chat, not just current folder.
        val withUsername = chats + Chat(
            5, "某人", ChatType.PRIVATE, "在吗", username = "@someone_demo")
        assertEquals(listOf(5L),
            filterChats(withUsername, ChatFolder.ALL, "someone").map { it.id })
        assertEquals(listOf(2L),
            filterChats(withUsername, ChatFolder.ALL, "hello").map { it.id })
        assertTrue(filterChats(withUsername, ChatFolder.ALL, "  ").size == 5)
    }

    @Test
    fun demoGifKeywordFiltering() {
        val gifs = listOf(
            GifItem("1", "猫猫跳舞", "🐱", keywords = listOf("cat", "猫")),
            GifItem("2", "比心", "❤️", keywords = listOf("love", "爱")),
        )
        assertEquals(2, filterDemoGifs(gifs, "").size)
        assertEquals(listOf("1"), filterDemoGifs(gifs, "cat").map { it.id })
        assertEquals(listOf("1"), filterDemoGifs(gifs, "猫").map { it.id })
        assertEquals(listOf("2"), filterDemoGifs(gifs, "LOVE").map { it.id })
        assertTrue(filterDemoGifs(gifs, "不存在").isEmpty())
    }

    @Test
    fun avatarColorIsDeterministicAndInRange() {
        assertEquals(avatarColorIndex("玲奈"), avatarColorIndex("玲奈"))
        assertTrue(avatarColorIndex("anything") in 0..7)
        assertEquals(0, avatarColorIndex(""))
    }

    @Test
    fun glassTransparencyDefaultsOff() {
        // Fresh installs and upgrades (no stored value) start opaque.
        assertFalse(AppSettings().glassTransparency)
        assertTrue(AppSettings().copy(glassTransparency = true).glassTransparency)
        assertFalse(AppSettings(glassTransparency = true)
            .copy(glassTransparency = false).glassTransparency)
    }

    @Test
    fun dynamicColorNeedsAndroid12() {
        assertTrue(useDynamicColor(requested = true, sdkInt = 31))
        assertTrue(useDynamicColor(requested = true, sdkInt = 35))
        assertFalse(useDynamicColor(requested = true, sdkInt = 30))
        assertFalse(useDynamicColor(requested = false, sdkInt = 35))
    }

    @Test
    fun windowWidthClassBreakpoints() {
        // Mainstream phones portrait
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(320.dp))
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(360.dp))
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(393.dp))
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(412.dp))
        assertEquals(WindowWidthClass.COMPACT, windowWidthClassFor(599.dp))
        // Large phone landscape / foldable unfolded / small tablet
        assertEquals(WindowWidthClass.MEDIUM, windowWidthClassFor(600.dp))
        assertEquals(WindowWidthClass.MEDIUM, windowWidthClassFor(800.dp))
        assertEquals(WindowWidthClass.MEDIUM, windowWidthClassFor(839.dp))
        // Tablet
        assertEquals(WindowWidthClass.EXPANDED, windowWidthClassFor(840.dp))
        assertEquals(WindowWidthClass.EXPANDED, windowWidthClassFor(1280.dp))
    }
}
