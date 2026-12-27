package app.tgcompose.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.tgcompose.data.BackendMode
import app.tgcompose.data.model.AuthState
import app.tgcompose.data.model.CurrentUser
import app.tgcompose.ui.AppViewModel
import app.tgcompose.ui.ChatViewModel
import app.tgcompose.ui.components.GlassBarContentPadding
import app.tgcompose.ui.components.GlassTab
import app.tgcompose.ui.components.LiquidGlassBottomBar
import app.tgcompose.ui.components.WindowWidthClass
import app.tgcompose.ui.components.windowWidthClassFor
import app.tgcompose.ui.screens.ApiSetupScreen
import app.tgcompose.ui.screens.ArchivedScreen
import app.tgcompose.ui.screens.CallsScreen
import app.tgcompose.ui.screens.ChatListScreen
import app.tgcompose.ui.screens.ChatScreen
import app.tgcompose.ui.screens.CodeScreen
import app.tgcompose.ui.screens.ContactsScreen
import app.tgcompose.ui.screens.NewMessageScreen
import app.tgcompose.ui.screens.PasswordScreen
import app.tgcompose.ui.screens.PhoneScreen
import app.tgcompose.ui.screens.ProfileScreen
import app.tgcompose.ui.screens.RegisterScreen
import app.tgcompose.ui.screens.SearchScreen
import app.tgcompose.ui.screens.SettingsScreen
import app.tgcompose.ui.theme.AppSettings
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

object Routes {
    const val CHATS = "chats"
    const val CONTACTS = "contacts"
    const val CALLS = "calls"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val ARCHIVED = "archived"
    const val NEW_MESSAGE = "new_message"
    const val CHAT = "chat/{chatId}"
    const val PROFILE = "profile/{chatId}"
    fun chat(id: Long) = "chat/$id"
    fun profile(id: Long) = "profile/$id"
}

@Composable
fun AppRoot(
    settings: AppSettings,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit,
    appViewModel: AppViewModel = viewModel(),
) {
    val authState by appViewModel.authState.collectAsState()
    val mode by appViewModel.mode.collectAsState()
    val realMode = mode == BackendMode.REAL
    var showApiSetup by remember { mutableStateOf(false) }

    if (showApiSetup && authState !is AuthState.LoggedIn) {
        ApiSetupScreen(
            onSave = { apiId, apiHash ->
                appViewModel.saveApiCredentials(apiId, apiHash)
                showApiSetup = false
            },
            onUseDemo = {
                showApiSetup = false
                appViewModel.switchMode(BackendMode.DEMO)
            },
        )
        return
    }

    when (val state = authState) {
        is AuthState.NeedsApiSetup -> ApiSetupScreen(
            error = state.error,
            onSave = appViewModel::saveApiCredentials,
            onUseDemo = { appViewModel.switchMode(BackendMode.DEMO) },
        )
        is AuthState.LoggedOut -> PhoneScreen(
            onSubmit = appViewModel::submitPhone,
            error = state.error,
            realMode = realMode,
            onToggleMode = {
                appViewModel.switchMode(
                    if (realMode) BackendMode.DEMO else BackendMode.REAL
                )
            },
            onEditApi = { showApiSetup = true },
        )
        is AuthState.WaitingCode -> CodeScreen(
            phoneNumber = state.phoneNumber, onSubmit = appViewModel::submitCode,
            error = state.error, realMode = realMode,
        )
        is AuthState.WaitingPassword -> PasswordScreen(
            onSubmit = appViewModel::submitPassword,
            error = state.error, hint = state.hint, realMode = realMode,
        )
        is AuthState.WaitingRegistration -> RegisterScreen(
            onSubmit = appViewModel::submitRegistration,
            error = state.error,
        )
        is AuthState.LoggedIn -> MainNav(
            user = state.user, settings = settings,
            onSettingsChange = onSettingsChange, appViewModel = appViewModel,
        )
    }
}

@Composable
private fun MainNav(
    user: CurrentUser,
    settings: AppSettings,
    onSettingsChange: ((AppSettings) -> AppSettings) -> Unit,
    appViewModel: AppViewModel,
) {
    val navController = rememberNavController()
    val chats by appViewModel.chats.collectAsState()
    val contacts by appViewModel.contacts.collectAsState()
    val calls by appViewModel.calls.collectAsState()
    val archivedCount by appViewModel.archivedCount.collectAsState()
    val totalUnread by appViewModel.totalUnread.collectAsState()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val tabs = listOf(
        GlassTab(Routes.CHATS, "聊天", Icons.AutoMirrored.Filled.Chat, badge = totalUnread),
        GlassTab(Routes.CONTACTS, "联系人", Icons.Filled.Person),
        GlassTab(Routes.CALLS, "通话", Icons.Filled.Call),
        GlassTab(Routes.SETTINGS, "设置", Icons.Filled.Settings),
    )
    val showBottomBar = tabs.any { it.route == currentRoute }
    // Backdrop-blur source: page content scrolls under the floating glass bar.
    val hazeState = remember { HazeState() }
    // Two-pane (medium/expanded) selected chat; unused on compact phones.
    var selectedChatId by remember { mutableStateOf<Long?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val widthClass = windowWidthClassFor(maxWidth)
        val twoPane = widthClass != WindowWidthClass.COMPACT
        val listPaneWidth = if (widthClass == WindowWidthClass.EXPANDED) 400.dp else 360.dp

        // Open a chat: detail pane side-by-side on wide screens,
        // full-screen navigation on phones.
        fun openChat(chatId: Long) {
            if (twoPane) {
                selectedChatId = chatId
                if (currentRoute != Routes.CHATS) {
                    navController.navigate(Routes.CHATS) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            } else {
                navController.navigate(Routes.chat(chatId))
            }
        }

        Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.CHATS,
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState),
            ) {
                composable(Routes.CHATS) {
                    if (twoPane) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(listPaneWidth).fillMaxHeight()) {
                                ChatListScreen(
                                    chats = chats, archivedCount = archivedCount,
                                    onOpenChat = { selectedChatId = it },
                                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                    onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                                    onNewMessage = { navController.navigate(Routes.NEW_MESSAGE) },
                                    onTogglePin = appViewModel::togglePin,
                                    onToggleMute = appViewModel::toggleMute,
                                    onToggleArchive = appViewModel::toggleArchive,
                                    bottomContentPadding = GlassBarContentPadding,
                                    selectedChatId = selectedChatId,
                                )
                            }
                            VerticalDivider()
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                val selected = selectedChatId
                                if (selected == null) {
                                    EmptyDetailPane()
                                } else {
                                    ChatDetailPane(
                                        chatId = selected,
                                        showBackButton = false,
                                        onBack = { selectedChatId = null },
                                        onOpenProfile = {
                                            navController.navigate(Routes.profile(selected))
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        ChatListScreen(
                            chats = chats, archivedCount = archivedCount,
                            onOpenChat = { navController.navigate(Routes.chat(it)) },
                            onOpenSearch = { navController.navigate(Routes.SEARCH) },
                            onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                            onNewMessage = { navController.navigate(Routes.NEW_MESSAGE) },
                            onTogglePin = appViewModel::togglePin,
                            onToggleMute = appViewModel::toggleMute,
                            onToggleArchive = appViewModel::toggleArchive,
                            bottomContentPadding = GlassBarContentPadding,
                        )
                    }
                }
                composable(Routes.CONTACTS) {
                    ContactsScreen(
                        contacts = contacts,
                        onOpenChat = { openChat(it) },
                        bottomContentPadding = GlassBarContentPadding,
                    )
                }
                composable(Routes.CALLS) {
                    CallsScreen(calls = calls, bottomContentPadding = GlassBarContentPadding)
                }
                composable(Routes.SETTINGS) {
                    val mode by appViewModel.mode.collectAsState()
                    SettingsScreen(
                        user = user, settings = settings,
                        onSettingsChange = onSettingsChange,
                        onOpenSaved = {
                            appViewModel.savedMessagesChatId()?.let { openChat(it) }
                        },
                        onLogOut = appViewModel::logOut,
                        realMode = mode == BackendMode.REAL,
                        onSwitchMode = { real ->
                            appViewModel.switchMode(
                                if (real) BackendMode.REAL else BackendMode.DEMO
                            )
                        },
                        onSaveApi = appViewModel::saveApiCredentials,
                        bottomContentPadding = GlassBarContentPadding,
                    )
                }
                composable(Routes.SEARCH) {
                    SearchScreen(chats = chats,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { openChat(it) })
                }
                composable(Routes.ARCHIVED) {
                    ArchivedScreen(chats = chats,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { openChat(it) },
                        onToggleArchive = appViewModel::toggleArchive)
                }
                composable(Routes.NEW_MESSAGE) {
                    NewMessageScreen(contacts = contacts,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { openChat(it) })
                }
                composable(
                    Routes.CHAT,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                ) { entry ->
                    val chatId = entry.arguments?.getLong("chatId") ?: 0L
                    ChatDetailPane(
                        chatId = chatId,
                        showBackButton = true,
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { navController.navigate(Routes.profile(chatId)) },
                    )
                }
                composable(
                    Routes.PROFILE,
                    arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
                ) { entry ->
                    val chatId = entry.arguments?.getLong("chatId") ?: 0L
                    ProfileScreen(
                        chat = chats.firstOrNull { it.id == chatId },
                        members = contacts,
                        onBack = { navController.popBackStack() },
                        onToggleMute = { appViewModel.toggleMute(chatId) },
                    )
                }
            }

            // Floating liquid-glass tab bar, detached from the screen edges;
            // list content scrolls underneath the frosted glass.
            if (showBottomBar) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LiquidGlassBottomBar(
                        tabs = tabs,
                        selectedRoute = currentRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        hazeState = hazeState,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatDetailPane(
    chatId: Long,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val chatViewModel: ChatViewModel = viewModel(
        key = "chat-$chatId",
        factory = ChatViewModel.factory(chatId),
    )
    val chat by chatViewModel.chat.collectAsState()
    val messages by chatViewModel.messages.collectAsState()
    val stickerPacks by chatViewModel.stickerPacks.collectAsState()
    val gifResults by chatViewModel.gifResults.collectAsState()
    val gifLoading by chatViewModel.gifLoading.collectAsState()
    ChatScreen(
        chat = chat, messages = messages,
        onBack = onBack,
        onOpenProfile = onOpenProfile,
        onSend = chatViewModel::send,
        onEdit = chatViewModel::edit,
        onDelete = chatViewModel::delete,
        onReact = chatViewModel::react,
        onToggleMute = chatViewModel::toggleMute,
        stickerPacks = stickerPacks,
        gifResults = gifResults,
        gifLoading = gifLoading,
        onLoadStickerPacks = chatViewModel::loadStickerPacks,
        onSendSticker = chatViewModel::sendSticker,
        onSearchGifs = chatViewModel::searchGifs,
        onSendGif = chatViewModel::sendGif,
        showBackButton = showBackButton,
    )
}

@Composable
private fun EmptyDetailPane() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "选择一个对话",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
