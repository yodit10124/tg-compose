package app.tgcompose.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.tgcompose.AppContainer
import app.tgcompose.data.BackendMode
import app.tgcompose.data.model.AuthState
import app.tgcompose.data.model.CallRecord
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.Contact
import app.tgcompose.data.model.GifItem
import app.tgcompose.data.model.Message
import app.tgcompose.data.model.StickerItem
import app.tgcompose.data.model.StickerPack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Observes whichever backend [AppContainer] currently exposes
 * (demo data or real TDLib), so switching mode rebinds the whole UI.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel : ViewModel() {
    private val repo get() = AppContainer.repository.value

    val mode: StateFlow<BackendMode> = AppContainer.mode

    val authState: StateFlow<AuthState> = AppContainer.repository
        .flatMapLatest { it.authState }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.authState.value)

    val chats: StateFlow<List<Chat>> = AppContainer.repository
        .flatMapLatest { it.chats }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.chats.value)

    val contacts: StateFlow<List<Contact>> = AppContainer.repository
        .flatMapLatest { it.contacts }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.contacts.value)

    val calls: StateFlow<List<CallRecord>> = AppContainer.repository
        .flatMapLatest { it.calls }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.calls.value)

    val archivedCount: StateFlow<Int> = chats
        .map { list -> list.count { it.archived } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val totalUnread: StateFlow<Int> = chats
        .map { list -> list.filterNot { it.archived }.sumOf { it.unreadCount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun switchMode(mode: BackendMode) = AppContainer.switchMode(mode)

    fun saveApiCredentials(apiId: Int, apiHash: String) =
        AppContainer.saveApiCredentials(apiId, apiHash)

    fun savedMessagesChatId(): Long? = repo.savedMessagesChatId()

    fun submitPhone(phone: String) =
        viewModelScope.launch { runCatching { repo.submitPhoneNumber(phone) } }

    fun submitCode(code: String) =
        viewModelScope.launch { runCatching { repo.submitCode(code) } }

    fun submitPassword(password: String) =
        viewModelScope.launch { runCatching { repo.submitPassword(password) } }

    fun submitRegistration(firstName: String, lastName: String) =
        viewModelScope.launch { runCatching { repo.submitRegistration(firstName, lastName) } }

    fun logOut() = viewModelScope.launch { runCatching { repo.logOut() } }
    fun togglePin(chatId: Long) =
        viewModelScope.launch { runCatching { repo.togglePin(chatId) } }

    fun toggleMute(chatId: Long) =
        viewModelScope.launch { runCatching { repo.toggleMute(chatId) } }

    fun toggleArchive(chatId: Long) =
        viewModelScope.launch { runCatching { repo.toggleArchive(chatId) } }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(private val chatId: Long) : ViewModel() {
    private val repo get() = AppContainer.repository.value

    val messages: StateFlow<List<Message>> = AppContainer.repository
        .flatMapLatest { it.messages(chatId) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.messages(chatId).value)

    val stickerPacks: StateFlow<List<StickerPack>> = AppContainer.repository
        .flatMapLatest { it.stickerPacks }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.stickerPacks.value)

    val gifResults: StateFlow<List<GifItem>> = AppContainer.repository
        .flatMapLatest { it.gifResults }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.gifResults.value)

    val gifLoading: StateFlow<Boolean> = AppContainer.repository
        .flatMapLatest { it.gifLoading }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.gifLoading.value)

    val chat: StateFlow<Chat?> = AppContainer.repository
        .flatMapLatest { it.chats }
        .map { list -> list.firstOrNull { it.id == chatId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.chat(chatId))

    init {
        repo.openChat(chatId)
        viewModelScope.launch { runCatching { repo.markRead(chatId) } }
    }

    override fun onCleared() {
        repo.closeChat(chatId)
        super.onCleared()
    }

    fun send(text: String, replyTo: Message? = null) {
        if (text.isBlank()) return
        viewModelScope.launch { runCatching { repo.sendMessage(chatId, text.trim(), replyTo) } }
    }

    fun edit(messageId: Long, newText: String) =
        viewModelScope.launch { runCatching { repo.editMessage(chatId, messageId, newText) } }

    fun delete(messageId: Long) =
        viewModelScope.launch { runCatching { repo.deleteMessage(chatId, messageId) } }

    fun react(messageId: Long, emoji: String) =
        viewModelScope.launch { runCatching { repo.toggleReaction(chatId, messageId, emoji) } }

    fun toggleMute() =
        viewModelScope.launch { runCatching { repo.toggleMute(chatId) } }

    fun loadStickerPacks() = repo.loadStickerPacks()

    fun searchGifs(query: String) = repo.searchGifs(chatId, query)

    fun sendSticker(sticker: StickerItem) =
        viewModelScope.launch { runCatching { repo.sendSticker(chatId, sticker) } }

    fun sendGif(gif: GifItem) =
        viewModelScope.launch { runCatching { repo.sendGif(chatId, gif) } }

    companion object {
        fun factory(chatId: Long): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    ChatViewModel(chatId) as T
            }
    }
}
