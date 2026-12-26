package app.tgcompose.data.model

enum class ChatType { PRIVATE, GROUP, CHANNEL, SAVED, BOT }

enum class MessageStatus { SENDING, SENT, READ }

data class Chat(
    val id: Long,
    val title: String,
    val type: ChatType,
    val lastMessage: String = "",
    val lastTime: String = "",
    val unreadCount: Int = 0,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val archived: Boolean = false,
    val online: Boolean = false,
    val verified: Boolean = false,
    val username: String? = null,
    val bio: String? = null,
    val phone: String? = null,
    val memberCount: Int? = null,
    val typingText: String? = null,
    val pinnedMessage: String? = null,
    /** TDLib chat-list order (higher = nearer top). 0 in demo data. */
    val order: Long = 0L,
)

data class Reaction(val emoji: String, val count: Int, val chosenByMe: Boolean = false)

data class Message(
    val id: Long,
    val chatId: Long,
    val text: String,
    val outgoing: Boolean,
    val time: String,
    val dateLabel: String = "今天",
    val status: MessageStatus = MessageStatus.READ,
    val senderName: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val reactions: List<Reaction> = emptyList(),
    val edited: Boolean = false,
    val pinned: Boolean = false,
)

data class Contact(
    val id: Long,
    val name: String,
    val username: String? = null,
    val online: Boolean = false,
    val lastSeen: String = "",
    val phone: String? = null,
)

data class CallRecord(
    val id: Long,
    val name: String,
    val time: String,
    val outgoing: Boolean,
    val missed: Boolean = false,
    val video: Boolean = false,
)

data class CurrentUser(
    val id: Long = 1L,
    val name: String = "我",
    val username: String? = "@me",
    val phone: String? = "+852 9000 0000",
    val bio: String? = "TG Compose 演示账号",
)

/** Login state machine. Mirrors TDLib's AuthorizationState* updates. */
sealed interface AuthState {
    /** Real mode but no api_id/api_hash entered yet. */
    data class NeedsApiSetup(val error: String? = null) : AuthState
    data class LoggedOut(val error: String? = null) : AuthState
    data class WaitingCode(val phoneNumber: String, val error: String? = null) : AuthState
    data class WaitingPassword(val error: String? = null, val hint: String? = null) : AuthState
    data class WaitingRegistration(val error: String? = null) : AuthState
    data class LoggedIn(val user: CurrentUser) : AuthState
}

enum class ChatFolder(val label: String) {
    ALL("全部"), PRIVATE("私聊"), GROUPS("群组"), CHANNELS("频道"), UNREAD("未读")
}

/** Pure folder filtering, unit-tested. */
fun filterChats(chats: List<Chat>, folder: ChatFolder, query: String): List<Chat> {
    val byFolder = when (folder) {
        ChatFolder.ALL -> chats
        ChatFolder.PRIVATE -> chats.filter { it.type == ChatType.PRIVATE || it.type == ChatType.SAVED || it.type == ChatType.BOT }
        ChatFolder.GROUPS -> chats.filter { it.type == ChatType.GROUP }
        ChatFolder.CHANNELS -> chats.filter { it.type == ChatType.CHANNEL }
        ChatFolder.UNREAD -> chats.filter { it.unreadCount > 0 }
    }
    val q = query.trim()
    val byQuery = if (q.isEmpty()) byFolder else byFolder.filter {
        it.title.contains(q, ignoreCase = true) ||
            (it.username?.contains(q, ignoreCase = true) == true) ||
            it.lastMessage.contains(q, ignoreCase = true)
    }
    return byQuery.sortedWith(
        compareByDescending<Chat> { it.pinned }
            .thenByDescending { it.order }
            .thenBy { it.id }
    )
}
