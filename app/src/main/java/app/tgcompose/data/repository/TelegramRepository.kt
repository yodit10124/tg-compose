package app.tgcompose.data.repository

import app.tgcompose.data.model.AuthState
import app.tgcompose.data.model.CallRecord
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.Contact
import app.tgcompose.data.model.GifItem
import app.tgcompose.data.model.Message
import app.tgcompose.data.model.StickerItem
import app.tgcompose.data.model.StickerPack
import kotlinx.coroutines.flow.StateFlow

/**
 * Backend abstraction for the whole UI.
 *
 * Two implementations:
 *  - [FakeTelegramRepository]: rich in-memory demo data, app is fully
 *    navigable out of the box.
 *  - [TdlibTelegramRepository]: real Telegram via TDLib
 *    (io.github.tdlib-android:core). Needs the user's own
 *    api_id/api_hash, entered in-app and stored locally only.
 *
 * [app.tgcompose.AppContainer] owns both and switches between them.
 */
interface TelegramRepository {
    val authState: StateFlow<AuthState>
    val chats: StateFlow<List<Chat>>
    val contacts: StateFlow<List<Contact>>
    val calls: StateFlow<List<CallRecord>>

    /** True for the real TDLib backend, false for demo data. */
    val isRealBackend: Boolean get() = false

    /** Messages of one chat, oldest first. */
    fun messages(chatId: Long): StateFlow<List<Message>>

    fun chat(chatId: Long): Chat?

    /** Chat id of Saved Messages, if known yet. */
    fun savedMessagesChatId(): Long? = 1L

    // ---- Auth (mirrors TDLib AuthorizationState flow) ----
    suspend fun submitPhoneNumber(phoneNumber: String)
    suspend fun submitCode(code: String)
    suspend fun submitPassword(password: String)
    suspend fun submitRegistration(firstName: String, lastName: String) {}
    suspend fun logOut()

    /** Real backend only: provide the user's own api_id/api_hash. */
    fun setApiCredentials(apiId: Int, apiHash: String) {}

    // ---- Chat open/close (history loading, read receipts) ----
    fun openChat(chatId: Long) {}
    fun closeChat(chatId: Long) {}

    // ---- Messaging ----
    suspend fun sendMessage(chatId: Long, text: String, replyTo: Message? = null)
    suspend fun editMessage(chatId: Long, messageId: Long, newText: String)
    suspend fun deleteMessage(chatId: Long, messageId: Long)
    suspend fun toggleReaction(chatId: Long, messageId: Long, emoji: String)
    suspend fun markRead(chatId: Long)

    // ---- Stickers / GIF ----
    /** Sticker packs for the picker (recent/favorites first in real mode). */
    val stickerPacks: StateFlow<List<StickerPack>>
    val gifResults: StateFlow<List<GifItem>>
    val gifLoading: StateFlow<Boolean>

    /** Trigger loading sticker packs (real mode fetches from TDLib). */
    fun loadStickerPacks() {}

    /** Search GIFs (real mode: @gif inline bot; demo: keyword filter). */
    fun searchGifs(chatId: Long, query: String) {}

    suspend fun sendSticker(chatId: Long, sticker: StickerItem) {}
    suspend fun sendGif(chatId: Long, gif: GifItem) {}

    // ---- Chat actions ----
    suspend fun togglePin(chatId: Long)
    suspend fun toggleMute(chatId: Long)
    suspend fun toggleArchive(chatId: Long)
}
