package app.tgcompose.data.repository

import android.content.Context
import android.os.Build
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** TDLib error surfaced as an exception by the coroutine bridge. */
class TdException(val code: Int, override val message: String) :
    Exception("$code: $message")

/**
 * Real Telegram backend via TDLib.
 *
 * Native library + Java API come from Maven Central
 * `io.github.tdlib-android:core` (prebuilt libtdjni.so for
 * arm64-v8a/armeabi-v7a/x86/x86_64, official org.drinkless.tdlib
 * Client/TdApi classes). This class drives the auth state machine,
 * keeps chat/message state in StateFlows for the Compose UI, and
 * implements text-first messaging. Media download/upload, calls and
 * stories are not wired yet (media messages show as placeholders).
 *
 * api_id/api_hash are the user's own (my.telegram.org), entered
 * in-app and passed in here; they are never hardcoded.
 */
class TdlibTelegramRepository(
    context: Context,
    apiId: Int,
    apiHash: String,
) : TelegramRepository {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()

    @Volatile private var apiId: Int = apiId
    @Volatile private var apiHash: String = apiHash
    @Volatile private var runningApiId: Int = 0
    @Volatile private var client: Client? = null
    @Volatile private var ready: Boolean = false
    @Volatile private var restartAfterClose: Boolean = false
    @Volatile private var pendingPhone: String = ""
    @Volatile private var meId: Long = 0L

    override val isRealBackend: Boolean = true

    private val _authState = MutableStateFlow<AuthState>(AuthState.NeedsApiSetup())
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _chats = MutableStateFlow<List<Chat>>(emptyList())
    override val chats: StateFlow<List<Chat>> = _chats.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    override val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    // Call history / VoIP not wired yet.
    private val _calls = MutableStateFlow<List<CallRecord>>(emptyList())
    override val calls: StateFlow<List<CallRecord>> = _calls.asStateFlow()

    // Raw TDLib state, guarded by lock.
    private val tdChats = mutableMapOf<Long, TdApi.Chat>()
    private val tdUsers = mutableMapOf<Long, TdApi.User>()
    private val tdSupergroups = mutableMapOf<Long, TdApi.Supergroup>()
    private val tdBasicGroups = mutableMapOf<Long, TdApi.BasicGroup>()
    private val tdMessages = mutableMapOf<Long, MutableMap<Long, TdApi.Message>>()
    private val messageFlows = mutableMapOf<Long, MutableStateFlow<List<Message>>>()
    private val historyLoaded = mutableSetOf<Long>()
    private val historyLoading = mutableSetOf<Long>()
    private val typingTexts = mutableMapOf<Long, String>()
    private val typingJobs = mutableMapOf<Long, Job>()
    private val pinnedTexts = mutableMapOf<Long, String>()
    private val fetchingUsers = mutableSetOf<Long>()
    private var contactUserIds: List<Long> = emptyList()

    // ---- Stickers / GIF state ----
    private val _stickerPacks = MutableStateFlow<List<StickerPack>>(emptyList())
    override val stickerPacks: StateFlow<List<StickerPack>> = _stickerPacks.asStateFlow()
    private val _gifResults = MutableStateFlow<List<GifItem>>(emptyList())
    override val gifResults: StateFlow<List<GifItem>> = _gifResults.asStateFlow()
    private val _gifLoading = MutableStateFlow(false)
    override val gifLoading: StateFlow<Boolean> = _gifLoading.asStateFlow()

    /** Raw picker data (image paths resolved from [downloadedPaths]). */
    private var rawStickerPacks: List<StickerPack> = emptyList()
    private var rawGifResults: List<GifItem> = emptyList()
    private val downloadedPaths = mutableMapOf<Int, String>()
    private val downloadingFiles = mutableSetOf<Int>()
    private val downloadSemaphore = Semaphore(4)
    @Volatile private var stickerPacksLoading = false
    @Volatile private var stickerPacksLoaded = false
    @Volatile private var gifBotUserId: Long = 0L
    private var gifSearchJob: Job? = null

    init {
        start()
    }

    override fun setApiCredentials(apiId: Int, apiHash: String) {
        this.apiId = apiId
        this.apiHash = apiHash.trim()
        when {
            client == null -> start()
            runningApiId != 0 && runningApiId != apiId &&
                _authState.value is AuthState.LoggedOut ->
                _authState.value =
                    AuthState.LoggedOut("api_id/api_hash 已保存，重启 App 后生效")
            // Otherwise credentials are picked up when TDLib asks for
            // parameters, or are already in use for this session.
        }
    }

    private fun start() {
        synchronized(lock) {
            if (client != null) return
            if (apiId <= 0 || apiHash.isBlank()) {
                _authState.value = AuthState.NeedsApiSetup()
                return
            }
            runCatching { Client.execute(TdApi.SetLogVerbosityLevel(1)) }
            runningApiId = apiId
            client = Client.create(
                { update -> onUpdate(update) },
                { /* ignore handler exceptions */ },
                { /* ignore handler exceptions */ },
            )
        }
    }

    /** Coroutine bridge over Client.send; throws [TdException] on error. */
    private suspend fun <T : TdApi.Object> send(query: TdApi.Function<T>): T {
        val c = client ?: throw IllegalStateException("TDLib 未启动：请先填写 api_id/api_hash")
        return suspendCancellableCoroutine { cont ->
            c.send(query) { result ->
                if (result is TdApi.Error) {
                    cont.resumeWithException(TdException(result.code, result.message ?: ""))
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(result as T)
                }
            }
        }
    }

    private fun sendQuiet(query: TdApi.Function<*>) {
        scope.launch { runCatching { send(query) } }
    }

    // ------------------------------------------------------------------
    // Auth
    // ------------------------------------------------------------------

    override suspend fun submitPhoneNumber(phoneNumber: String) {
        pendingPhone = phoneNumber.replace(" ", "")
        try {
            send(TdApi.SetAuthenticationPhoneNumber(pendingPhone, null))
        } catch (e: TdException) {
            _authState.value = AuthState.LoggedOut(friendlyAuthError(e))
        }
    }

    override suspend fun submitCode(code: String) {
        try {
            send(TdApi.CheckAuthenticationCode(code.trim()))
        } catch (e: TdException) {
            _authState.value = AuthState.WaitingCode(pendingPhone, friendlyAuthError(e))
        }
    }

    override suspend fun submitPassword(password: String) {
        try {
            send(TdApi.CheckAuthenticationPassword(password))
        } catch (e: TdException) {
            _authState.value = AuthState.WaitingPassword(error = friendlyAuthError(e))
        }
    }

    override suspend fun submitRegistration(firstName: String, lastName: String) {
        try {
            send(TdApi.RegisterUser(firstName.trim(), lastName.trim(), false))
        } catch (e: TdException) {
            _authState.value = AuthState.WaitingRegistration(friendlyAuthError(e))
        }
    }

    override suspend fun logOut() {
        if (client == null) {
            _authState.value = AuthState.NeedsApiSetup()
            return
        }
        // TDLib closes the client after logout; recreate it for a
        // fresh login prompt (AuthorizationStateClosed handler).
        restartAfterClose = true
        runCatching { send(TdApi.LogOut()) }
            .onFailure { restartAfterClose = false }
    }

    private fun friendlyAuthError(e: TdException): String = when {
        e.message.contains("PHONE_NUMBER_INVALID") -> "手机号格式不正确，请检查区号和号码"
        e.message.contains("PHONE_CODE_INVALID") -> "验证码不正确"
        e.message.contains("PHONE_CODE_EXPIRED") -> "验证码已过期，请重新登录获取"
        e.message.contains("PASSWORD_HASH_INVALID") -> "两步验证密码不正确"
        e.message.contains("API_ID_INVALID") ||
            e.message.contains("API_HASH_INVALID") -> "api_id/api_hash 无效，请检查后重新填写"
        e.message.startsWith("FLOOD_WAIT") -> "操作太频繁，请稍后再试（${e.message}）"
        else -> "登录失败：${e.message}"
    }

    private fun onAuthorizationState(state: TdApi.AuthorizationState) {
        when (state) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> scope.launch {
                val dbDir = File(appContext.filesDir, "tdlib").apply { mkdirs() }
                val filesDir = File(appContext.filesDir, "tdlib-files").apply { mkdirs() }
                try {
                    send(
                        TdApi.SetTdlibParameters(
                            false, // useTestDc
                            dbDir.absolutePath,
                            filesDir.absolutePath,
                            null, // databaseEncryptionKey
                            true, // useFileDatabase
                            true, // useChatInfoDatabase
                            true, // useMessageDatabase
                            true, // useSecretChats
                            apiId,
                            apiHash,
                            Locale.getDefault().toLanguageTag().ifBlank { "en" },
                            Build.MODEL.orEmpty().ifBlank { "Android" },
                            "Android ${Build.VERSION.RELEASE.orEmpty()}",
                            "0.2.0",
                        )
                    )
                } catch (e: TdException) {
                    _authState.value = AuthState.NeedsApiSetup(friendlyAuthError(e))
                }
            }
            is TdApi.AuthorizationStateWaitPhoneNumber ->
                _authState.value = AuthState.LoggedOut()
            is TdApi.AuthorizationStateWaitCode -> {
                pendingPhone = state.codeInfo?.phoneNumber?.ifBlank { pendingPhone }
                    ?: pendingPhone
                _authState.value = AuthState.WaitingCode(pendingPhone)
            }
            is TdApi.AuthorizationStateWaitPassword ->
                _authState.value = AuthState.WaitingPassword(
                    hint = state.passwordHint?.ifBlank { null },
                )
            is TdApi.AuthorizationStateWaitRegistration ->
                _authState.value = AuthState.WaitingRegistration()
            is TdApi.AuthorizationStateWaitEmailAddress,
            is TdApi.AuthorizationStateWaitEmailCode,
            is TdApi.AuthorizationStateWaitOtherDeviceConfirmation ->
                _authState.value = AuthState.LoggedOut(
                    "该账号需要邮箱验证码/扫码确认，暂不支持；请先在官方客户端完成后再登录"
                )
            is TdApi.AuthorizationStateReady -> {
                ready = true
                scope.launch { onReady() }
            }
            is TdApi.AuthorizationStateLoggingOut,
            is TdApi.AuthorizationStateClosing -> Unit
            is TdApi.AuthorizationStateClosed -> {
                ready = false
                synchronized(lock) {
                    client = null
                    runningApiId = 0
                    tdChats.clear(); tdUsers.clear()
                    tdSupergroups.clear(); tdBasicGroups.clear()
                    tdMessages.clear(); historyLoaded.clear()
                    historyLoading.clear(); typingTexts.clear()
                    pinnedTexts.clear(); contactUserIds = emptyList()
                    rawStickerPacks = emptyList(); rawGifResults = emptyList()
                    downloadedPaths.clear(); downloadingFiles.clear()
                    stickerPacksLoaded = false; gifBotUserId = 0L
                    meId = 0L
                }
                _chats.value = emptyList()
                _contacts.value = emptyList()
                _stickerPacks.value = emptyList()
                _gifResults.value = emptyList()
                synchronized(lock) { messageFlows.values.forEach { it.value = emptyList() } }
                if (restartAfterClose) {
                    restartAfterClose = false
                    start()
                } else if (_authState.value !is AuthState.NeedsApiSetup) {
                    _authState.value = AuthState.LoggedOut()
                }
            }
            else -> Unit
        }
    }

    private suspend fun onReady() {
        runCatching {
            val me = send(TdApi.GetMe())
            synchronized(lock) {
                meId = me.id
                tdUsers[me.id] = me
            }
            _authState.value = AuthState.LoggedIn(
                CurrentUser(
                    id = me.id,
                    name = TdMappers.userName(me),
                    username = TdMappers.username(me.usernames),
                    phone = me.phoneNumber?.ifBlank { null }?.let { "+$it" },
                    bio = null,
                )
            )
            // Ensure Saved Messages chat exists.
            runCatching { send(TdApi.CreatePrivateChat(me.id, false)) }
        }
        loadChatList(TdApi.ChatListMain())
        loadChatList(TdApi.ChatListArchive())
        loadContacts()
    }

    private suspend fun loadChatList(list: TdApi.ChatList) {
        // LoadChats returns 404 once the whole list has been loaded;
        // chats themselves arrive via UpdateNewChat.
        repeat(30) {
            try {
                send(TdApi.LoadChats(list, 100))
            } catch (e: TdException) {
                return
            } catch (e: Exception) {
                return
            }
        }
    }

    private suspend fun loadContacts() {
        runCatching {
            val users = send(TdApi.GetContacts())
            synchronized(lock) {
                contactUserIds = users.userIds?.toList().orEmpty()
            }
            contactUserIds.forEach { fetchUser(it) }
            publishContacts()
        }
    }

    // ------------------------------------------------------------------
    // Updates
    // ------------------------------------------------------------------

    private fun onUpdate(update: TdApi.Object) {
        when (update) {
            is TdApi.UpdateAuthorizationState ->
                onAuthorizationState(update.authorizationState)
            is TdApi.UpdateNewChat -> {
                synchronized(lock) { tdChats[update.chat.id] = update.chat }
                ensureChatEntities(update.chat)
                publishChats()
            }
            is TdApi.UpdateChatTitle -> mutateChat(update.chatId) { it.title = update.title }
            is TdApi.UpdateChatLastMessage -> mutateChat(update.chatId) {
                it.lastMessage = update.lastMessage
                it.positions = update.positions
            }
            is TdApi.UpdateChatPosition -> mutateChat(update.chatId) { chat ->
                val rest = chat.positions.orEmpty()
                    .filter { pos -> pos.list.javaClass != update.position.list.javaClass }
                chat.positions = if (update.position.order == 0L) {
                    rest.toTypedArray()
                } else {
                    (rest + update.position).toTypedArray()
                }
            }
            is TdApi.UpdateChatReadInbox -> mutateChat(update.chatId) {
                it.lastReadInboxMessageId = update.lastReadInboxMessageId
                it.unreadCount = update.unreadCount
            }
            is TdApi.UpdateChatReadOutbox -> {
                mutateChat(update.chatId) {
                    it.lastReadOutboxMessageId = update.lastReadOutboxMessageId
                }
                publishMessages(update.chatId)
            }
            is TdApi.UpdateChatNotificationSettings -> mutateChat(update.chatId) {
                it.notificationSettings = update.notificationSettings
            }
            is TdApi.UpdateChatIsMarkedAsUnread -> mutateChat(update.chatId) {
                it.isMarkedAsUnread = update.isMarkedAsUnread
            }
            is TdApi.UpdateUser -> {
                synchronized(lock) { tdUsers[update.user.id] = update.user }
                publishChats(); publishContacts()
            }
            is TdApi.UpdateUserStatus -> {
                synchronized(lock) { tdUsers[update.userId]?.status = update.status }
                publishChats(); publishContacts()
            }
            is TdApi.UpdateSupergroup -> {
                synchronized(lock) {
                    tdSupergroups[update.supergroup.id] = update.supergroup
                }
                publishChats()
            }
            is TdApi.UpdateBasicGroup -> {
                synchronized(lock) {
                    tdBasicGroups[update.basicGroup.id] = update.basicGroup
                }
                publishChats()
            }
            is TdApi.UpdateNewMessage -> upsertMessage(update.message)
            is TdApi.UpdateMessageSendSucceeded -> {
                removeMessage(update.message.chatId, update.oldMessageId)
                upsertMessage(update.message)
            }
            is TdApi.UpdateMessageSendFailed -> {
                removeMessage(update.message.chatId, update.oldMessageId)
                upsertMessage(update.message)
            }
            is TdApi.UpdateMessageContent -> {
                synchronized(lock) {
                    tdMessages[update.chatId]?.get(update.messageId)?.content =
                        update.newContent
                }
                publishMessages(update.chatId)
            }
            is TdApi.UpdateMessageEdited -> {
                synchronized(lock) {
                    tdMessages[update.chatId]?.get(update.messageId)?.editDate =
                        update.editDate
                }
                publishMessages(update.chatId)
            }
            is TdApi.UpdateMessageInteractionInfo -> {
                synchronized(lock) {
                    tdMessages[update.chatId]?.get(update.messageId)?.interactionInfo =
                        update.interactionInfo
                }
                publishMessages(update.chatId)
            }
            is TdApi.UpdateDeleteMessages -> {
                if (update.isPermanent) {
                    synchronized(lock) {
                        update.messageIds?.forEach { tdMessages[update.chatId]?.remove(it) }
                    }
                    publishMessages(update.chatId)
                }
            }
            is TdApi.UpdateChatAction -> onChatAction(update)
            is TdApi.UpdateFile -> {
                val local = update.file.local
                if (local != null && local.isDownloadingCompleted &&
                    !local.path.isNullOrBlank()
                ) {
                    onFileDownloaded(update.file.id, local.path)
                }
            }
            else -> Unit
        }
    }

    private fun mutateChat(chatId: Long, block: (TdApi.Chat) -> Unit) {
        synchronized(lock) { tdChats[chatId]?.let(block) }
        publishChats()
    }

    private fun onChatAction(update: TdApi.UpdateChatAction) {
        val text = when (update.action) {
            is TdApi.ChatActionTyping -> "正在输入…"
            is TdApi.ChatActionRecordingVoiceNote -> "正在录制语音…"
            is TdApi.ChatActionUploadingPhoto -> "正在发送图片…"
            is TdApi.ChatActionUploadingVideo -> "正在发送视频…"
            is TdApi.ChatActionUploadingDocument -> "正在发送文件…"
            else -> null
        }
        synchronized(lock) {
            typingJobs.remove(update.chatId)?.cancel()
            if (text == null) {
                typingTexts.remove(update.chatId)
            } else {
                val sender = senderName(update.senderId)
                typingTexts[update.chatId] =
                    if (sender != null && tdChats[update.chatId]?.let {
                            it.type is TdApi.ChatTypeBasicGroup ||
                                it.type is TdApi.ChatTypeSupergroup
                        } == true
                    ) "$sender $text" else text
                typingJobs[update.chatId] = scope.launch {
                    delay(6_000)
                    synchronized(lock) { typingTexts.remove(update.chatId) }
                    publishChats()
                }
            }
        }
        publishChats()
    }

    /** Fetch user/supergroup/basic-group entities a chat refers to. */
    private fun ensureChatEntities(chat: TdApi.Chat) {
        when (val type = chat.type) {
            is TdApi.ChatTypePrivate -> fetchUser(type.userId)
            is TdApi.ChatTypeSecret -> fetchUser(type.userId)
            is TdApi.ChatTypeSupergroup -> {
                val known = synchronized(lock) { tdSupergroups.containsKey(type.supergroupId) }
                if (!known && ready) scope.launch {
                    runCatching {
                        val sg = send(TdApi.GetSupergroup(type.supergroupId))
                        synchronized(lock) { tdSupergroups[sg.id] = sg }
                        publishChats()
                    }
                }
            }
            is TdApi.ChatTypeBasicGroup -> {
                val known = synchronized(lock) { tdBasicGroups.containsKey(type.basicGroupId) }
                if (!known && ready) scope.launch {
                    runCatching {
                        val bg = send(TdApi.GetBasicGroup(type.basicGroupId))
                        synchronized(lock) { tdBasicGroups[bg.id] = bg }
                        publishChats()
                    }
                }
            }
            else -> Unit
        }
    }

    private fun fetchUser(userId: Long) {
        if (!ready || userId == 0L) return
        val shouldFetch = synchronized(lock) {
            !tdUsers.containsKey(userId) && fetchingUsers.add(userId)
        }
        if (!shouldFetch) return
        scope.launch {
            runCatching {
                val user = send(TdApi.GetUser(userId))
                synchronized(lock) { tdUsers[user.id] = user }
                publishChats(); publishContacts()
            }
            synchronized(lock) { fetchingUsers.remove(userId) }
        }
    }

    // ------------------------------------------------------------------
    // Mapping to UI models
    // ------------------------------------------------------------------

    private fun publishChats() {
        val mapped = synchronized(lock) {
            tdChats.values
                .filter { chat ->
                    !chat.positions.isNullOrEmpty() || chat.id == meId
                }
                .map { mapChat(it) }
        }
        _chats.value = mapped
    }

    private fun mapChat(chat: TdApi.Chat): Chat {
        val positions = chat.positions.orEmpty()
        val mainPos = positions.firstOrNull { it.list is TdApi.ChatListMain }
        val archivePos = positions.firstOrNull { it.list is TdApi.ChatListArchive }
        val archived = mainPos == null && archivePos != null
        val pos = mainPos ?: archivePos

        var type = ChatType.PRIVATE
        var username: String? = null
        var phone: String? = null
        var memberCount: Int? = null
        var verified = false
        var online = false
        when (val t = chat.type) {
            is TdApi.ChatTypePrivate -> {
                val user = tdUsers[t.userId]
                type = when {
                    t.userId == meId -> ChatType.SAVED
                    user?.type is TdApi.UserTypeBot -> ChatType.BOT
                    else -> ChatType.PRIVATE
                }
                username = TdMappers.username(user?.usernames)
                phone = user?.phoneNumber?.ifBlank { null }?.let { "+$it" }
                verified = user?.verificationStatus?.isVerified == true
                online = user?.status is TdApi.UserStatusOnline
            }
            is TdApi.ChatTypeSecret -> {
                val user = tdUsers[t.userId]
                username = TdMappers.username(user?.usernames)
                online = user?.status is TdApi.UserStatusOnline
            }
            is TdApi.ChatTypeBasicGroup -> {
                type = ChatType.GROUP
                memberCount = tdBasicGroups[t.basicGroupId]?.memberCount
            }
            is TdApi.ChatTypeSupergroup -> {
                type = if (t.isChannel) ChatType.CHANNEL else ChatType.GROUP
                val sg = tdSupergroups[t.supergroupId]
                username = TdMappers.username(sg?.usernames)
                memberCount = sg?.memberCount
                verified = sg?.verificationStatus?.isVerified == true
            }
            else -> Unit
        }

        val last = chat.lastMessage
        val lastText = last?.let { msg ->
            val body = TdMappers.contentText(msg.content)
            val sender = if (!msg.isOutgoing &&
                (type == ChatType.GROUP || type == ChatType.CHANNEL)
            ) senderName(msg.senderId) else null
            if (sender != null) "$sender: $body" else body
        }.orEmpty()

        val settings = chat.notificationSettings
        val muted = chat.defaultDisableNotification ||
            (settings != null && !settings.useDefaultMuteFor && settings.muteFor > 0)

        return Chat(
            id = chat.id,
            title = if (type == ChatType.SAVED) "收藏夹" else chat.title.orEmpty(),
            type = type,
            lastMessage = lastText,
            lastTime = last?.let { TdMappers.chatListTime(it.date) }.orEmpty(),
            unreadCount = if (chat.isMarkedAsUnread && chat.unreadCount == 0) {
                1
            } else {
                chat.unreadCount
            },
            pinned = pos?.isPinned == true,
            muted = muted,
            archived = archived,
            online = online,
            verified = verified,
            username = username,
            bio = null,
            phone = phone,
            memberCount = memberCount,
            typingText = typingTexts[chat.id],
            pinnedMessage = pinnedTexts[chat.id],
            order = pos?.order ?: 0L,
        )
    }

    private fun publishContacts() {
        val mapped = synchronized(lock) {
            contactUserIds.mapNotNull { id ->
                tdUsers[id]?.let { user ->
                    Contact(
                        id = user.id, // private chat id == user id in TDLib
                        name = TdMappers.userName(user),
                        username = TdMappers.username(user.usernames),
                        online = user.status is TdApi.UserStatusOnline,
                        lastSeen = TdMappers.lastSeen(user.status),
                        phone = user.phoneNumber?.ifBlank { null }?.let { "+$it" },
                    )
                }
            }
        }
        _contacts.value = mapped
    }

    private fun senderName(sender: TdApi.MessageSender?): String? = when (sender) {
        is TdApi.MessageSenderUser -> {
            fetchUser(sender.userId)
            synchronized(lock) { tdUsers[sender.userId] }?.let { TdMappers.userName(it) }
        }
        is TdApi.MessageSenderChat ->
            synchronized(lock) { tdChats[sender.chatId]?.title }
        else -> null
    }

    override fun chat(chatId: Long): Chat? =
        _chats.value.firstOrNull { it.id == chatId }

    override fun savedMessagesChatId(): Long? = meId.takeIf { it != 0L }

    // ------------------------------------------------------------------
    // Messages
    // ------------------------------------------------------------------

    override fun messages(chatId: Long): StateFlow<List<Message>> {
        val flow = synchronized(lock) {
            messageFlows.getOrPut(chatId) { MutableStateFlow(emptyList()) }
        }
        if (ready) scope.launch { loadHistory(chatId) }
        return flow.asStateFlow()
    }

    override fun openChat(chatId: Long) {
        if (!ready) return
        sendQuiet(TdApi.OpenChat(chatId))
        scope.launch {
            loadHistory(chatId)
            runCatching {
                val pinned = send(TdApi.GetChatPinnedMessage(chatId))
                synchronized(lock) {
                    pinnedTexts[chatId] = TdMappers.contentText(pinned.content)
                }
                publishChats()
            }
        }
    }

    override fun closeChat(chatId: Long) {
        if (ready) sendQuiet(TdApi.CloseChat(chatId))
    }

    private suspend fun loadHistory(chatId: Long) {
        val shouldLoad = synchronized(lock) {
            ready && chatId !in historyLoaded && historyLoading.add(chatId)
        }
        if (!shouldLoad) return
        try {
            // Chat may not be in the chat list yet (e.g. Saved Messages
            // or a contact tapped before their chat was loaded).
            val known = synchronized(lock) { tdChats.containsKey(chatId) }
            if (!known) {
                runCatching {
                    val chat = send(TdApi.GetChat(chatId))
                    synchronized(lock) { tdChats[chat.id] = chat }
                    ensureChatEntities(chat)
                    publishChats()
                }
            }
            var fromId = 0L
            repeat(4) {
                val result = runCatching {
                    send(TdApi.GetChatHistory(chatId, fromId, 0, 50, false))
                }.getOrNull() ?: return@repeat
                val batch = result.messages.orEmpty()
                if (batch.isEmpty()) return@repeat
                val newOnes = synchronized(lock) {
                    val map = tdMessages.getOrPut(chatId) { mutableMapOf() }
                    batch.count { msg -> map.put(msg.id, msg) == null }
                }
                publishMessages(chatId)
                fromId = batch.minOf { it.id }
                if (newOnes == 0) return@repeat
                val total = synchronized(lock) { tdMessages[chatId]?.size ?: 0 }
                if (total >= 50) return@repeat
            }
            synchronized(lock) { historyLoaded.add(chatId) }
        } finally {
            synchronized(lock) { historyLoading.remove(chatId) }
        }
    }

    private fun upsertMessage(message: TdApi.Message) {
        synchronized(lock) {
            tdMessages.getOrPut(message.chatId) { mutableMapOf() }[message.id] = message
        }
        publishMessages(message.chatId)
    }

    private fun removeMessage(chatId: Long, messageId: Long) {
        synchronized(lock) { tdMessages[chatId]?.remove(messageId) }
        publishMessages(chatId)
    }

    private fun publishMessages(chatId: Long) {
        val (flow, mapped) = synchronized(lock) {
            val f = messageFlows.getOrPut(chatId) { MutableStateFlow(emptyList()) }
            val lastReadOutbox = tdChats[chatId]?.lastReadOutboxMessageId ?: 0L
            val list = tdMessages[chatId].orEmpty().values
                .sortedBy { it.id }
                .map { mapMessage(it, lastReadOutbox) }
            f to list
        }
        flow.value = mapped
    }

    private fun mapMessage(msg: TdApi.Message, lastReadOutbox: Long): Message {
        val chatType = synchronized(lock) { tdChats[msg.chatId]?.type }
        val isGroup = chatType is TdApi.ChatTypeBasicGroup ||
            chatType is TdApi.ChatTypeSupergroup
        val reply = msg.replyTo as? TdApi.MessageReplyToMessage
        val replyText = reply?.let { r ->
            r.content?.let { TdMappers.contentText(it) }
                ?: synchronized(lock) { tdMessages[msg.chatId]?.get(r.messageId) }
                    ?.let { TdMappers.contentText(it.content) }
        }
        val reactions = msg.interactionInfo?.reactions?.reactions.orEmpty()
            .mapNotNull { reaction ->
                (reaction.type as? TdApi.ReactionTypeEmoji)?.emoji?.let { emoji ->
                    Reaction(emoji, reaction.totalCount, reaction.isChosen)
                }
            }
        return Message(
            id = msg.id,
            chatId = msg.chatId,
            text = TdMappers.contentText(msg.content),
            outgoing = msg.isOutgoing,
            time = TdMappers.messageTime(msg.date),
            dateLabel = TdMappers.dateLabel(msg.date),
            status = when {
                msg.sendingState is TdApi.MessageSendingStatePending ->
                    MessageStatus.SENDING
                msg.isOutgoing && msg.id > lastReadOutbox -> MessageStatus.SENT
                else -> MessageStatus.READ
            },
            senderName = if (isGroup && !msg.isOutgoing) {
                senderName(msg.senderId)
            } else {
                null
            },
            replyToText = replyText,
            replyToSender = null,
            reactions = reactions,
            edited = msg.editDate > 0,
            pinned = msg.isPinned,
            kind = when (msg.content) {
                is TdApi.MessageSticker -> MessageKind.STICKER
                is TdApi.MessageAnimation -> MessageKind.GIF
                else -> MessageKind.TEXT
            },
            mediaEmoji = (msg.content as? TdApi.MessageSticker)
                ?.sticker?.emoji?.ifBlank { null },
            mediaPath = mediaPathFor(msg.content),
            mediaLabel = (msg.content as? TdApi.MessageAnimation)?.let { anim ->
                anim.caption?.text?.ifBlank { null }
                    ?: anim.animation?.fileName?.ifBlank { null }
            },
        )
    }

    override suspend fun sendMessage(chatId: Long, text: String, replyTo: Message?) {
        val sent = send(
            TdApi.SendMessage(
                chatId,
                null, // topicId
                replyTo?.let {
                    TdApi.InputMessageReplyToMessage(it.id, null, 0, null)
                },
                null, // options
                null, // replyMarkup
                TdApi.InputMessageText(
                    TdApi.FormattedText(text, emptyArray()),
                    null, // linkPreviewOptions
                    true, // clearDraft
                ),
            )
        )
        // UpdateNewMessage also delivers it; upsert dedupes by id.
        upsertMessage(sent)
    }

    override suspend fun editMessage(chatId: Long, messageId: Long, newText: String) {
        send(
            TdApi.EditMessageText(
                chatId, messageId, null,
                TdApi.InputMessageText(
                    TdApi.FormattedText(newText, emptyArray()), null, false,
                ),
            )
        )
    }

    override suspend fun deleteMessage(chatId: Long, messageId: Long) {
        send(TdApi.DeleteMessages(chatId, longArrayOf(messageId), true))
        removeMessage(chatId, messageId)
    }

    override suspend fun toggleReaction(chatId: Long, messageId: Long, emoji: String) {
        val chosen = synchronized(lock) {
            tdMessages[chatId]?.get(messageId)
                ?.interactionInfo?.reactions?.reactions.orEmpty()
                .any {
                    it.isChosen &&
                        (it.type as? TdApi.ReactionTypeEmoji)?.emoji == emoji
                }
        }
        if (chosen) {
            send(
                TdApi.RemoveMessageReaction(
                    chatId, messageId, TdApi.ReactionTypeEmoji(emoji),
                )
            )
        } else {
            send(
                TdApi.AddMessageReaction(
                    chatId, messageId, TdApi.ReactionTypeEmoji(emoji),
                    false, true,
                )
            )
        }
    }

    override suspend fun markRead(chatId: Long) {
        if (!ready) return
        sendQuiet(TdApi.OpenChat(chatId))
        val lastId = synchronized(lock) {
            tdMessages[chatId]?.keys?.maxOrNull()
                ?: tdChats[chatId]?.lastMessage?.id
        } ?: return
        runCatching {
            send(TdApi.ViewMessages(chatId, longArrayOf(lastId), null, true))
        }
    }


    // ------------------------------------------------------------------
    // Stickers / GIF
    // ------------------------------------------------------------------

    /** Local path for a sticker/GIF image, downloading it if needed. */
    private fun mediaPathFor(content: TdApi.MessageContent?): String? = when (content) {
        is TdApi.MessageSticker -> content.sticker?.let { sticker ->
            requestDownload(stickerImageFile(sticker))
        }
        is TdApi.MessageAnimation ->
            requestDownload(content.animation?.thumbnail?.file)
        else -> null
    }

    /** Best displayable image file for a sticker (webp/png/jpeg only). */
    private fun stickerImageFile(sticker: TdApi.Sticker): TdApi.File? {
        val thumb = sticker.thumbnail
        if (thumb != null && thumb.format !is TdApi.ThumbnailFormatTgs &&
            thumb.format !is TdApi.ThumbnailFormatWebm &&
            thumb.format !is TdApi.ThumbnailFormatMpeg4 &&
            thumb.format !is TdApi.ThumbnailFormatGif
        ) {
            return thumb.file
        }
        // Animated .tgs/.webm stickers: only a static webp file renders.
        return if (sticker.format is TdApi.StickerFormatWebp) sticker.sticker else null
    }

    /**
     * Returns the local path if already downloaded; otherwise starts a
     * background download and returns null (UI refreshes on completion
     * via [onFileDownloaded]).
     */
    private fun requestDownload(file: TdApi.File?): String? {
        if (file == null || file.id == 0) return null
        val local = file.local
        if (local != null && local.isDownloadingCompleted &&
            !local.path.isNullOrBlank()
        ) {
            synchronized(lock) { downloadedPaths[file.id] = local.path }
            return local.path
        }
        val known = synchronized(lock) { downloadedPaths[file.id] }
        if (known != null) return known
        if (!ready) return null
        val shouldStart = synchronized(lock) { downloadingFiles.add(file.id) }
        if (shouldStart) {
            scope.launch {
                try {
                    val done = downloadSemaphore.withPermit {
                        send(TdApi.DownloadFile(file.id, 16, 0, 0, true))
                    }
                    val path = done.local?.path
                    if (!path.isNullOrBlank()) onFileDownloaded(file.id, path)
                } catch (e: Exception) {
                    // Leave placeholder; a later publish may retry.
                } finally {
                    synchronized(lock) { downloadingFiles.remove(file.id) }
                }
            }
        }
        return null
    }

    private fun onFileDownloaded(fileId: Int, path: String) {
        synchronized(lock) { downloadedPaths[fileId] = path }
        publishStickerPacks()
        publishGifResults()
        val chatIds = synchronized(lock) { messageFlows.keys.toList() }
        chatIds.forEach { publishMessages(it) }
    }

    private fun publishStickerPacks() {
        val packs = synchronized(lock) {
            rawStickerPacks.map { pack ->
                pack.copy(stickers = pack.stickers.map { item ->
                    item.copy(imagePath = downloadedPaths[item.thumbFileId])
                })
            }
        }
        _stickerPacks.value = packs
    }

    private fun publishGifResults() {
        val gifs = synchronized(lock) {
            rawGifResults.map { gif ->
                gif.copy(thumbnailPath = downloadedPaths[gif.thumbFileId])
            }
        }
        _gifResults.value = gifs
    }

    override fun loadStickerPacks() {
        if (!ready || stickerPacksLoaded || stickerPacksLoading) return
        stickerPacksLoading = true
        scope.launch {
            try {
                val packs = mutableListOf<StickerPack>()
                suspend fun addPack(
                    id: String, title: String, icon: String,
                    stickers: Array<TdApi.Sticker>?,
                ) {
                    val items = stickers.orEmpty().take(60).map { mapSticker(it) }
                    if (items.isEmpty()) return
                    packs.add(StickerPack(id, title, icon, items))
                    synchronized(lock) { rawStickerPacks = packs.toList() }
                    publishStickerPacks()
                }
                runCatching {
                    addPack("recent", "最近使用", "🕘",
                        send(TdApi.GetRecentStickers(false)).stickers)
                }
                runCatching {
                    addPack("favorites", "收藏", "⭐",
                        send(TdApi.GetFavoriteStickers()).stickers)
                }
                val installed = runCatching {
                    send(TdApi.GetInstalledStickerSets(TdApi.StickerTypeRegular()))
                }.getOrNull()
                for (info in installed?.sets.orEmpty().take(10)) {
                    val set = runCatching { send(TdApi.GetStickerSet(info.id)) }
                        .getOrNull() ?: continue
                    addPack(
                        id = "set-${set.id}",
                        title = set.title.orEmpty().ifBlank { "贴纸包" },
                        icon = set.stickers?.firstOrNull()?.emoji
                            ?.ifBlank { null } ?: "📦",
                        stickers = set.stickers,
                    )
                }
                stickerPacksLoaded = packs.isNotEmpty()
            } finally {
                stickerPacksLoading = false
            }
        }
    }

    private fun mapSticker(sticker: TdApi.Sticker): StickerItem {
        val imageFile = stickerImageFile(sticker)
        requestDownload(imageFile)
        return StickerItem(
            id = "${sticker.setId}-${sticker.id}",
            emoji = sticker.emoji.orEmpty().ifBlank { "🙂" },
            fileId = sticker.sticker?.id ?: 0,
            thumbFileId = imageFile?.id ?: 0,
            width = sticker.width.takeIf { it > 0 } ?: 512,
            height = sticker.height.takeIf { it > 0 } ?: 512,
        )
    }

    override suspend fun sendSticker(chatId: Long, sticker: StickerItem) {
        val sent = send(
            TdApi.SendMessage(
                chatId, null, null, null, null,
                TdApi.InputMessageSticker(
                    TdApi.InputSticker(
                        TdApi.InputFileId(sticker.fileId), null,
                        sticker.width, sticker.height,
                    ),
                    sticker.emoji,
                ),
            )
        )
        upsertMessage(sent)
    }

    override fun searchGifs(chatId: Long, query: String) {
        if (!ready) return
        gifSearchJob?.cancel()
        _gifLoading.value = true
        gifSearchJob = scope.launch {
            try {
                val results = searchGifsViaInlineBot(chatId, query)
                    .ifEmpty { searchSavedAnimations(query) }
                synchronized(lock) { rawGifResults = results }
                publishGifResults()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                synchronized(lock) { rawGifResults = emptyList() }
                publishGifResults()
            } finally {
                _gifLoading.value = false
            }
        }
    }

    /** Official route: inline query to the @gif bot. */
    private suspend fun searchGifsViaInlineBot(
        chatId: Long, query: String,
    ): List<GifItem> {
        if (gifBotUserId == 0L) {
            val botChat = send(TdApi.SearchPublicChat("gif"))
            gifBotUserId =
                (botChat.type as? TdApi.ChatTypePrivate)?.userId ?: 0L
            if (gifBotUserId == 0L) return emptyList()
        }
        val results = send(
            TdApi.GetInlineQueryResults(
                gifBotUserId, chatId, null, query.trim(), "",
            )
        )
        return results.results.orEmpty()
            .filterIsInstance<TdApi.InlineQueryResultAnimation>()
            .map { result ->
                val anim = result.animation
                requestDownload(anim?.thumbnail?.file)
                GifItem(
                    id = "inline-${result.id}",
                    title = result.title.orEmpty()
                        .ifBlank { anim?.fileName.orEmpty() }
                        .ifBlank { "GIF" },
                    thumbFileId = anim?.thumbnail?.file?.id ?: 0,
                    fileId = anim?.animation?.id ?: 0,
                    queryId = results.inlineQueryId,
                    resultId = result.id,
                    width = anim?.width ?: 320,
                    height = anim?.height ?: 240,
                    duration = anim?.duration ?: 0,
                )
            }
    }

    /** Fallback: the user's saved animations. */
    private suspend fun searchSavedAnimations(query: String): List<GifItem> {
        val saved = runCatching { send(TdApi.GetSavedAnimations()) }
            .getOrNull() ?: return emptyList()
        val q = query.trim()
        return saved.animations.orEmpty()
            .filter {
                q.isEmpty() ||
                    it.fileName.orEmpty().contains(q, ignoreCase = true)
            }
            .map { anim ->
                requestDownload(anim.thumbnail?.file)
                GifItem(
                    id = "saved-${anim.animation?.id ?: 0}",
                    title = anim.fileName.orEmpty().ifBlank { "GIF" },
                    thumbFileId = anim.thumbnail?.file?.id ?: 0,
                    fileId = anim.animation?.id ?: 0,
                    width = anim.width,
                    height = anim.height,
                    duration = anim.duration,
                )
            }
    }

    override suspend fun sendGif(chatId: Long, gif: GifItem) {
        val sent = if (gif.resultId != null && gif.queryId != 0L) {
            send(
                TdApi.SendInlineQueryResultMessage(
                    chatId, null, null, null,
                    gif.queryId, gif.resultId, true,
                )
            )
        } else {
            send(
                TdApi.SendMessage(
                    chatId, null, null, null, null,
                    TdApi.InputMessageAnimation(
                        TdApi.InputAnimation(
                            TdApi.InputFileId(gif.fileId), null,
                            intArrayOf(), gif.duration, gif.width, gif.height,
                        ),
                        TdApi.FormattedText("", emptyArray()),
                        false, false,
                    ),
                )
            )
        }
        upsertMessage(sent)
    }

    // ------------------------------------------------------------------
    // Chat actions
    // ------------------------------------------------------------------

    override suspend fun togglePin(chatId: Long) {
        val (pinned, archived) = synchronized(lock) {
            val positions = tdChats[chatId]?.positions.orEmpty()
            val main = positions.firstOrNull { it.list is TdApi.ChatListMain }
            val archive = positions.firstOrNull { it.list is TdApi.ChatListArchive }
            ((main ?: archive)?.isPinned == true) to (main == null && archive != null)
        }
        send(
            TdApi.ToggleChatIsPinned(
                if (archived) TdApi.ChatListArchive() else TdApi.ChatListMain(),
                chatId, !pinned,
            )
        )
    }

    override suspend fun toggleMute(chatId: Long) {
        val current = synchronized(lock) { tdChats[chatId]?.notificationSettings }
        val muted = current != null && !current.useDefaultMuteFor &&
            current.muteFor > 0
        val settings = if (current != null) {
            TdApi.ChatNotificationSettings(
                false, if (muted) 0 else Int.MAX_VALUE,
                current.useDefaultSound, current.soundId,
                current.useDefaultShowPreview, current.showPreview,
                current.useDefaultMuteStories, current.muteStories,
                current.useDefaultStorySound, current.storySoundId,
                current.useDefaultShowStoryPoster, current.showStoryPoster,
                current.useDefaultDisablePinnedMessageNotifications,
                current.disablePinnedMessageNotifications,
                current.useDefaultDisableMentionNotifications,
                current.disableMentionNotifications,
            )
        } else {
            TdApi.ChatNotificationSettings(
                false, Int.MAX_VALUE,
                true, 0, true, true, true, false,
                true, 0, true, true, true, false, true, false,
            )
        }
        send(TdApi.SetChatNotificationSettings(chatId, settings))
    }

    override suspend fun toggleArchive(chatId: Long) {
        val archived = synchronized(lock) {
            val positions = tdChats[chatId]?.positions.orEmpty()
            positions.none { it.list is TdApi.ChatListMain } &&
                positions.any { it.list is TdApi.ChatListArchive }
        }
        send(
            TdApi.AddChatToList(
                chatId,
                if (archived) TdApi.ChatListMain() else TdApi.ChatListArchive(),
            )
        )
    }
}

/** Pure TdApi -> display-string mapping. Unit-tested on the JVM. */
internal object TdMappers {

    fun userName(user: TdApi.User): String =
        listOf(user.firstName.orEmpty(), user.lastName.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { "已注销账号" }

    fun username(usernames: TdApi.Usernames?): String? =
        usernames?.activeUsernames?.firstOrNull { it.isNotBlank() }
            ?.let { "@$it" }

    fun lastSeen(status: TdApi.UserStatus?): String = when (status) {
        is TdApi.UserStatusOnline -> "在线"
        is TdApi.UserStatusOffline ->
            if (status.wasOnline > 0) {
                "最后上线 ${chatListTime(status.wasOnline)}"
            } else {
                "离线"
            }
        is TdApi.UserStatusRecently -> "最近在线"
        is TdApi.UserStatusLastWeek -> "上周在线"
        is TdApi.UserStatusLastMonth -> "上月在线"
        else -> ""
    }

    private fun withCaption(label: String, caption: TdApi.FormattedText?): String {
        val text = caption?.text.orEmpty()
        return if (text.isBlank()) label else "$label $text"
    }

    fun contentText(content: TdApi.MessageContent?): String = when (content) {
        null -> ""
        is TdApi.MessageText -> content.text?.text.orEmpty()
        is TdApi.MessagePhoto -> withCaption("[图片]", content.caption)
        is TdApi.MessageVideo -> withCaption("[视频]", content.caption)
        is TdApi.MessageAnimation -> withCaption("[GIF]", content.caption)
        is TdApi.MessageDocument -> withCaption(
            "[文件] ${content.document?.fileName.orEmpty()}".trim(), content.caption,
        )
        is TdApi.MessageAudio -> withCaption(
            listOf("[音频]", content.audio?.title.orEmpty())
                .filter { it.isNotBlank() }.joinToString(" "),
            content.caption,
        )
        is TdApi.MessageVoiceNote -> withCaption("[语音]", content.caption)
        is TdApi.MessageVideoNote -> "[视频消息]"
        is TdApi.MessageSticker ->
            "[贴纸] ${content.sticker?.emoji.orEmpty()}".trim()
        is TdApi.MessageAnimatedEmoji -> content.emoji.orEmpty()
        is TdApi.MessageDice -> "${content.emoji.orEmpty()} ${content.value}".trim()
        is TdApi.MessageLocation -> "[位置]"
        is TdApi.MessageVenue -> "[地点] ${content.venue?.title.orEmpty()}".trim()
        is TdApi.MessageContact -> "[联系人] " + listOf(
            content.contact?.firstName.orEmpty(),
            content.contact?.lastName.orEmpty(),
        ).filter { it.isNotBlank() }.joinToString(" ")
        is TdApi.MessagePoll ->
            "[投票] ${content.poll?.question?.text.orEmpty()}".trim()
        is TdApi.MessageCall ->
            if (content.isVideo) "[视频通话]" else "[语音通话]"
        is TdApi.MessageChatChangeTitle -> "群名改为「${content.title.orEmpty()}」"
        is TdApi.MessageChatAddMembers -> "有新成员加入"
        is TdApi.MessageChatDeleteMember -> "有成员离开"
        is TdApi.MessageChatJoinByLink -> "通过邀请链接加入"
        is TdApi.MessageChatJoinByRequest -> "通过申请加入"
        is TdApi.MessagePinMessage -> "置顶了一条消息"
        is TdApi.MessageScreenshotTaken -> "截屏了"
        is TdApi.MessageBasicGroupChatCreate,
        is TdApi.MessageSupergroupChatCreate -> "群组已创建"
        is TdApi.MessageChatChangePhoto -> "更换了群头像"
        is TdApi.MessageChatDeletePhoto -> "删除了群头像"
        is TdApi.MessageCustomServiceAction -> content.text.orEmpty()
        is TdApi.MessageUnsupported -> "[不支持的消息]"
        else -> "[消息]"
    }

    fun messageTime(unixSeconds: Int): String =
        SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date(unixSeconds * 1000L))

    fun dateLabel(unixSeconds: Int): String {
        val cal = Calendar.getInstance().apply { timeInMillis = unixSeconds * 1000L }
        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        fun sameDay(a: Calendar, b: Calendar) =
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        return when {
            sameDay(cal, today) -> "今天"
            sameDay(cal, yesterday) -> "昨天"
            cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                SimpleDateFormat("M月d日", Locale.getDefault()).format(cal.time)
            else ->
                SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(cal.time)
        }
    }

    fun chatListTime(unixSeconds: Int): String {
        val label = dateLabel(unixSeconds)
        return if (label == "今天") messageTime(unixSeconds) else label
    }
}
