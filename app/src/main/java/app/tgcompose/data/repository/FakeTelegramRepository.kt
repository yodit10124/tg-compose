package app.tgcompose.data.repository

import app.tgcompose.data.model.AuthState
import app.tgcompose.data.model.CallRecord
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.ChatType
import app.tgcompose.data.model.Contact
import app.tgcompose.data.model.CurrentUser
import app.tgcompose.data.model.GifItem
import app.tgcompose.data.model.MessageKind
import app.tgcompose.data.model.Message
import app.tgcompose.data.model.MessageStatus
import app.tgcompose.data.model.Reaction
import app.tgcompose.data.model.StickerItem
import app.tgcompose.data.model.StickerPack
import app.tgcompose.data.model.filterDemoGifs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-memory demo backend. Every screen is usable: sending a message in a
 * private chat triggers a typing indicator and an auto-reply, reactions /
 * pin / mute / archive / edit / delete all mutate state.
 *
 * Swap this for [TdlibTelegramRepository] to talk to real Telegram.
 */
class FakeTelegramRepository : TelegramRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var nextMessageId = 10_000L

    private val _authState = MutableStateFlow<AuthState>(AuthState.LoggedOut())
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val initialChats = listOf(
        Chat(1, "收藏夹", ChatType.SAVED, "把重要的东西发到这里", "置顶", pinned = true),
        Chat(2, "玲奈", ChatType.PRIVATE, "暖橙灯笼今晚也亮着哦 🏮", "23:12", unreadCount = 2,
            online = true, username = "@reina_demo", bio = "银发，提着小提灯", phone = "+852 9123 4567"),
        Chat(3, "皇后大道東", ChatType.GROUP, "阿明: 今晚去邊度食飯？", "22:48", unreadCount = 12,
            memberCount = 128, username = "@queensroad_demo",
            pinnedMessage = "群規：友善交流，唔好洗版 📌"),
        Chat(4, "Yuusei Chat", ChatType.GROUP, "管理員已清理廣告訊息", "21:05", unreadCount = 0,
            memberCount = 2048, muted = true),
        Chat(5, "Telegram 新闻", ChatType.CHANNEL, "Stories 现已支持……", "20:30", unreadCount = 3,
            verified = true, username = "@telegram_demo", memberCount = 9_800_000),
        Chat(6, "妈妈", ChatType.PRIVATE, "记得饮汤啊", "19:44", online = false,
            phone = "+852 9876 5432", bio = "❤️"),
        Chat(7, "工作群 · 产品组", ChatType.GROUP, "小林: 新版 UI 稿已上传", "18:20", unreadCount = 5,
            memberCount = 23, typingText = "小林 正在输入…"),
        Chat(8, "BotFather", ChatType.BOT, "Done! Congratulations on your new bot.", "昨天",
            verified = true, username = "@BotFather"),
        Chat(9, "阿杰", ChatType.PRIVATE, "个服务器搞掂未？", "昨天", online = true,
            username = "@ajie_demo"),
        Chat(10, "开源日报", ChatType.CHANNEL, "Kotlin 2.0 与 Compose 最新动态", "星期二",
            unreadCount = 21, muted = true, memberCount = 56_000),
        Chat(11, "旧同事群", ChatType.GROUP, "好久不见", "12月1日", archived = true, memberCount = 9),
        Chat(12, "广告推送", ChatType.CHANNEL, "限时优惠……", "11月28日", archived = true, muted = true),
        Chat(21, "小林", ChatType.PRIVATE, "UI 稿我看过了 👍", "星期一", username = "@xiaolin_demo"),
        Chat(22, "阿明", ChatType.PRIVATE, "得閒飲茶", "星期日", username = "@aming_demo"),
        Chat(23, "Sara", ChatType.PRIVATE, "See you tomorrow!", "星期六", online = true, username = "@sara_demo"),
        Chat(24, "大卫", ChatType.PRIVATE, "好的，下周见", "上星期"),
    )
    private val _chats = MutableStateFlow(initialChats)
    override val chats: StateFlow<List<Chat>> = _chats.asStateFlow()

    private val _contacts = MutableStateFlow(
        listOf(
            Contact(2, "玲奈", "@reina_demo", online = true, lastSeen = "在线"),
            Contact(6, "妈妈", null, online = false, lastSeen = "最后上线 1 小时前"),
            Contact(9, "阿杰", "@ajie_demo", online = true, lastSeen = "在线"),
            Contact(21, "小林", "@xiaolin_demo", online = false, lastSeen = "最后上线 昨天"),
            Contact(22, "阿明", "@aming_demo", online = false, lastSeen = "最后上线 30 分钟前"),
            Contact(23, "Sara", "@sara_demo", online = true, lastSeen = "在线"),
            Contact(24, "大卫", null, online = false, lastSeen = "最后上线 上星期"),
        )
    )
    override val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _calls = MutableStateFlow(
        listOf(
            CallRecord(1, "玲奈", "今天 21:03", outgoing = false, video = true),
            CallRecord(2, "妈妈", "今天 12:30", outgoing = true),
            CallRecord(3, "阿杰", "昨天 23:41", outgoing = false, missed = true),
            CallRecord(4, "小林", "星期一 10:15", outgoing = true, video = true),
        )
    )
    override val calls: StateFlow<List<CallRecord>> = _calls.asStateFlow()

    private val messageFlows = mutableMapOf<Long, MutableStateFlow<List<Message>>>()

    private fun seedMessages(chatId: Long): List<Message> = when (chatId) {
        1L -> listOf(
            Message(101, 1, "📌 待办：把 TG Compose 的 TDLib 接上", true, "09:00", "昨天"),
            Message(102, 1, "https://my.telegram.org 申请自己的 api_id", true, "09:01", "昨天"),
            Message(103, 1, "动态取色记得在设置里打开 🎨", true, "22:00"),
        )
        2L -> listOf(
            Message(201, 2, "晚上好呀，今天过得怎么样？", false, "22:58", "今天"),
            Message(202, 2, "在做一个第三方 TG 客户端，Material 3 动态取色那种", true, "23:02"),
            Message(203, 2, "哇，会跟着系统壁纸变颜色吗？", false, "23:03",
                reactions = listOf(Reaction("❤️", 1, chosenByMe = true))),
            Message(204, 2, "对，Android 12+ 用 dynamicLightColorScheme", true, "23:05",
                replyToText = "哇，会跟着系统壁纸变颜色吗？", replyToSender = "玲奈"),
            Message(205, 2, "暖橙灯笼今晚也亮着哦 🏮", false, "23:12"),
            Message(206, 2, "[贴纸] 🐱", false, "23:12",
                kind = MessageKind.STICKER, mediaEmoji = "🐱"),
        )
        3L -> listOf(
            Message(301, 3, "大家早晨 ☀️", false, "09:12", "今天", senderName = "阿明"),
            Message(302, 3, "今日天氣唔錯", false, "09:15", "今天", senderName = "Sara",
                reactions = listOf(Reaction("👍", 3), Reaction("🔥", 1))),
            Message(303, 3, "今晚去邊度食飯？", false, "22:48", "今天", senderName = "阿明"),
        )
        5L -> listOf(
            Message(501, 5, "Stories 现已支持转发与互动贴纸。", false, "20:30", "今天",
                reactions = listOf(Reaction("❤️", 1200), Reaction("👍", 843), Reaction("🔥", 512))),
        )
        else -> listOf(
            Message(chatId * 100 + 1, chatId, "你好，这是演示消息。接入 TDLib 后这里会显示真实聊天记录。",
                false, "12:00", "今天",
                senderName = if (chat(chatId)?.type == ChatType.GROUP) "群成员" else null)
        )
    }

    override fun messages(chatId: Long): StateFlow<List<Message>> =
        messageFlows.getOrPut(chatId) { MutableStateFlow(seedMessages(chatId)) }.asStateFlow()

    override fun chat(chatId: Long): Chat? = _chats.value.firstOrNull { it.id == chatId }

    // ---- Auth: demo accepts anything. Real flow lives in TDLib repo. ----
    override suspend fun submitPhoneNumber(phoneNumber: String) {
        delay(400)
        _authState.value = AuthState.WaitingCode(phoneNumber)
    }

    override suspend fun submitCode(code: String) {
        delay(400)
        // Demo: code "00000" simulates an account with 2FA enabled.
        _authState.value = if (code == "00000") AuthState.WaitingPassword()
        else AuthState.LoggedIn(CurrentUser())
    }

    override suspend fun submitPassword(password: String) {
        delay(400)
        _authState.value = AuthState.LoggedIn(CurrentUser())
    }

    override suspend fun logOut() {
        _authState.value = AuthState.LoggedOut()
    }

    // ---- Messaging ----
    override suspend fun sendMessage(chatId: Long, text: String, replyTo: Message?) {
        val flow = messageFlows.getOrPut(chatId) { MutableStateFlow(seedMessages(chatId)) }
        val msg = Message(
            id = nextMessageId++, chatId = chatId, text = text, outgoing = true,
            time = nowTime(), status = MessageStatus.SENT,
            replyToText = replyTo?.text,
            replyToSender = replyTo?.senderName ?: if (replyTo?.outgoing == true) "我" else chat(chatId)?.title,
        )
        flow.update { it + msg }
        updateChat(chatId) { it.copy(lastMessage = text, lastTime = msg.time) }
        simulateReply(chatId)
    }

    private fun simulateReply(chatId: Long) {
        val chat = chat(chatId) ?: return
        if (chat.type != ChatType.PRIVATE && chat.type != ChatType.BOT) return
        scope.launch {
            delay(700)
            updateChat(chatId) { it.copy(typingText = "正在输入…") }
            delay(1400)
            updateChat(chatId) { it.copy(typingText = null) }
            val replies = listOf(
                "收到！演示模式下我会自动回复 😊",
                "这个 UI 是 Material 3 动态取色哦",
                "接入 TDLib 之后就能和真人聊天啦",
                "👍",
            )
            val text = replies.random()
            val flow = messageFlows.getOrPut(chatId) { MutableStateFlow(seedMessages(chatId)) }
            flow.update {
                it.map { m -> if (m.outgoing) m.copy(status = MessageStatus.READ) else m } +
                    Message(nextMessageId++, chatId, text, false, nowTime())
            }
            updateChat(chatId) { it.copy(lastMessage = text, lastTime = nowTime()) }
        }
    }


    // ---- Stickers / GIF (demo packs: big-emoji tiles) ----
    private fun demoPack(id: String, title: String, icon: String, emojis: List<String>) =
        StickerPack(id, title, icon, emojis.mapIndexed { i, e -> StickerItem("$id-$i", e) })

    private val _stickerPacks = MutableStateFlow(
        listOf(
            demoPack("cats", "猫猫", "🐱", listOf(
                "🐱", "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾", "🐈", "🐾")),
            demoPack("mood", "心情", "🥰", listOf(
                "🥰", "😂", "🤣", "😍", "🤩", "😎", "🥳", "😭", "😱", "🤔", "🫠", "🥹")),
            demoPack("daily", "日常", "🏮", listOf(
                "🏮", "☕", "🍜", "🎉", "🔥", "❤️", "👍", "🙏", "💪", "🌙", "⭐", "🍀")),
        )
    )
    override val stickerPacks: StateFlow<List<StickerPack>> = _stickerPacks.asStateFlow()

    private val demoGifs = listOf(
        GifItem("gif-cat", "猫猫跳舞", "🐱", hueSeed = 20,
            keywords = listOf("cat", "猫", "跳舞", "dance")),
        GifItem("gif-laugh", "笑到打滚", "🤣", hueSeed = 45,
            keywords = listOf("laugh", "笑", "哈哈", "funny")),
        GifItem("gif-heart", "比心", "❤️", hueSeed = 350,
            keywords = listOf("love", "爱", "心", "heart")),
        GifItem("gif-party", "开派对啦", "🎉", hueSeed = 280,
            keywords = listOf("party", "派对", "庆祝", "happy")),
        GifItem("gif-fire", "燃起来", "🔥", hueSeed = 15,
            keywords = listOf("fire", "火", "燃", "hot")),
        GifItem("gif-sleep", "晚安好梦", "🌙", hueSeed = 240,
            keywords = listOf("sleep", "晚安", "睡", "night")),
        GifItem("gif-food", "干饭时间", "🍜", hueSeed = 35,
            keywords = listOf("food", "吃", "饭", "饿")),
        GifItem("gif-clap", "鼓掌", "👏", hueSeed = 160,
            keywords = listOf("clap", "鼓掌", "赞", "good")),
        GifItem("gif-rain", "下雨天", "🌧️", hueSeed = 210,
            keywords = listOf("rain", "雨", "天气")),
        GifItem("gif-star", "闪闪发光", "⭐", hueSeed = 55,
            keywords = listOf("star", "星", "闪")),
    )
    private val _gifResults = MutableStateFlow(demoGifs)
    override val gifResults: StateFlow<List<GifItem>> = _gifResults.asStateFlow()
    private val _gifLoading = MutableStateFlow(false)
    override val gifLoading: StateFlow<Boolean> = _gifLoading.asStateFlow()

    override fun searchGifs(chatId: Long, query: String) {
        _gifResults.value = filterDemoGifs(demoGifs, query)
    }

    override suspend fun sendSticker(chatId: Long, sticker: StickerItem) {
        appendMediaMessage(
            chatId,
            text = "[贴纸] ${sticker.emoji}",
            kind = MessageKind.STICKER,
            mediaEmoji = sticker.emoji,
            mediaPath = sticker.imagePath,
        )
    }

    override suspend fun sendGif(chatId: Long, gif: GifItem) {
        appendMediaMessage(
            chatId,
            text = "[GIF] ${gif.title}",
            kind = MessageKind.GIF,
            mediaEmoji = gif.emoji,
            mediaPath = gif.thumbnailPath,
            mediaLabel = gif.title,
        )
    }

    private fun appendMediaMessage(
        chatId: Long, text: String, kind: MessageKind,
        mediaEmoji: String?, mediaPath: String?, mediaLabel: String? = null,
    ) {
        val flow = messageFlows.getOrPut(chatId) { MutableStateFlow(seedMessages(chatId)) }
        val msg = Message(
            id = nextMessageId++, chatId = chatId, text = text, outgoing = true,
            time = nowTime(), status = MessageStatus.SENT,
            kind = kind, mediaEmoji = mediaEmoji,
            mediaPath = mediaPath, mediaLabel = mediaLabel,
        )
        flow.update { it + msg }
        updateChat(chatId) { it.copy(lastMessage = text, lastTime = msg.time) }
        simulateReply(chatId)
    }

    override suspend fun editMessage(chatId: Long, messageId: Long, newText: String) {
        messageFlows[chatId]?.update { list ->
            list.map { if (it.id == messageId) it.copy(text = newText, edited = true) else it }
        }
    }

    override suspend fun deleteMessage(chatId: Long, messageId: Long) {
        messageFlows[chatId]?.update { list -> list.filterNot { it.id == messageId } }
    }

    override suspend fun toggleReaction(chatId: Long, messageId: Long, emoji: String) {
        messageFlows[chatId]?.update { list ->
            list.map { msg ->
                if (msg.id != messageId) msg else {
                    val existing = msg.reactions.firstOrNull { it.emoji == emoji }
                    val newReactions = when {
                        existing == null -> msg.reactions + Reaction(emoji, 1, chosenByMe = true)
                        existing.chosenByMe && existing.count <= 1 ->
                            msg.reactions.filterNot { it.emoji == emoji }
                        existing.chosenByMe -> msg.reactions.map {
                            if (it.emoji == emoji) it.copy(count = it.count - 1, chosenByMe = false) else it
                        }
                        else -> msg.reactions.map {
                            if (it.emoji == emoji) it.copy(count = it.count + 1, chosenByMe = true) else it
                        }
                    }
                    msg.copy(reactions = newReactions)
                }
            }
        }
    }

    override suspend fun markRead(chatId: Long) {
        updateChat(chatId) { it.copy(unreadCount = 0) }
    }

    override suspend fun togglePin(chatId: Long) =
        updateChat(chatId) { it.copy(pinned = !it.pinned) }

    override suspend fun toggleMute(chatId: Long) =
        updateChat(chatId) { it.copy(muted = !it.muted) }

    override suspend fun toggleArchive(chatId: Long) =
        updateChat(chatId) { it.copy(archived = !it.archived) }

    private fun updateChat(chatId: Long, transform: (Chat) -> Chat) {
        _chats.update { list -> list.map { if (it.id == chatId) transform(it) else it } }
    }

    private fun nowTime(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
