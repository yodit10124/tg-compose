package app.tgcompose

import android.content.Context
import app.tgcompose.data.ApiCredentialsStore
import app.tgcompose.data.BackendMode
import app.tgcompose.data.repository.FakeTelegramRepository
import app.tgcompose.data.repository.TdlibTelegramRepository
import app.tgcompose.data.repository.TelegramRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tiny manual DI container. Owns the demo backend and the real TDLib
 * backend and switches between them; the choice and the user's own
 * api_id/api_hash are persisted locally (never hardcoded/committed).
 *
 * Call [init] once from MainActivity before composing UI.
 */
object AppContainer {
    private lateinit var appContext: Context
    private lateinit var store: ApiCredentialsStore

    private val fakeRepository: TelegramRepository by lazy { FakeTelegramRepository() }
    private var tdlibRepository: TdlibTelegramRepository? = null

    private val _mode = MutableStateFlow(BackendMode.DEMO)
    val mode: StateFlow<BackendMode> = _mode.asStateFlow()

    private val _repository = MutableStateFlow<TelegramRepository>(fakeRepository)
    val repository: StateFlow<TelegramRepository> = _repository.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        store = ApiCredentialsStore(appContext)
        _mode.value = store.mode
        _repository.value = repositoryFor(store.mode)
    }

    private fun repositoryFor(mode: BackendMode): TelegramRepository = when (mode) {
        BackendMode.DEMO -> fakeRepository
        BackendMode.REAL -> tdlibRepository ?: TdlibTelegramRepository(
            context = appContext,
            apiId = store.apiId,
            apiHash = store.apiHash,
        ).also { tdlibRepository = it }
    }

    fun switchMode(mode: BackendMode) {
        store.mode = mode
        _mode.value = mode
        _repository.value = repositoryFor(mode)
    }

    /** Save the user's own credentials and hand them to the TDLib backend. */
    fun saveApiCredentials(apiId: Int, apiHash: String) {
        store.save(apiId, apiHash)
        // Make sure the real backend exists so it can start immediately.
        val repo = repositoryFor(BackendMode.REAL) as TdlibTelegramRepository
        repo.setApiCredentials(apiId, apiHash)
    }

    val savedApiId: Int get() = if (::store.isInitialized) store.apiId else 0
}
