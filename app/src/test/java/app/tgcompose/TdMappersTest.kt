package app.tgcompose

import app.tgcompose.data.repository.TdMappers
import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TdMappersTest {

    @Test
    fun textContent() {
        val content = TdApi.MessageText(
            TdApi.FormattedText("你好", emptyArray()), null, null,
        )
        assertEquals("你好", TdMappers.contentText(content))
    }

    @Test
    fun photoWithCaption() {
        val content = TdApi.MessagePhoto()
        content.caption = TdApi.FormattedText("风景", emptyArray())
        assertEquals("[图片] 风景", TdMappers.contentText(content))
    }

    @Test
    fun stickerAndUnsupported() {
        val sticker = TdApi.MessageSticker()
        sticker.sticker = TdApi.Sticker().apply { emoji = "🐱" }
        assertEquals("[贴纸] 🐱", TdMappers.contentText(sticker))
        assertEquals("[不支持的消息]", TdMappers.contentText(TdApi.MessageUnsupported()))
        assertEquals("", TdMappers.contentText(null))
    }

    @Test
    fun usernameAndUserName() {
        val usernames = TdApi.Usernames(
            arrayOf("uty_demo"), emptyArray(), "uty_demo", emptyArray(), "",
        )
        assertEquals("@uty_demo", TdMappers.username(usernames))
        assertNull(TdMappers.username(null))

        val user = TdApi.User().apply {
            firstName = "小"
            lastName = "明"
        }
        assertEquals("小 明", TdMappers.userName(user))
    }

    @Test
    fun todayLabel() {
        val nowSeconds = (System.currentTimeMillis() / 1000).toInt()
        assertEquals("今天", TdMappers.dateLabel(nowSeconds))
        assertEquals(
            TdMappers.messageTime(nowSeconds),
            TdMappers.chatListTime(nowSeconds),
        )
    }
}
