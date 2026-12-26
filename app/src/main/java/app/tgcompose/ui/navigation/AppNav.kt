package app.tgcompose.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

private val BottomTabs = listOf(
    Routes.CHATS to ("聊天" to Icons.AutoMirrored.Filled.Chat),
    Routes.CONTACTS to ("联系人" to Icons.Filled.Person),
    Routes.CALLS to ("通话" to Icons.Filled.Call),
    Routes.SETTINGS to ("设置" to Icons.Filled.Settings),
)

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
    val showBottomBar = BottomTabs.any { it.first == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    BottomTabs.forEach { (route, labelIcon) ->
                        val (label, icon) = labelIcon
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (route == Routes.CHATS && totalUnread > 0) {
                                    BadgedBox(badge = { Badge { Text(totalUnread.toString()) } }) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.CHATS,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.CHATS) {
                ChatListScreen(
                    chats = chats, archivedCount = archivedCount,
                    onOpenChat = { navController.navigate(Routes.chat(it)) },
                    onOpenSearch = { navController.navigate(Routes.SEARCH) },
                    onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                    onNewMessage = { navController.navigate(Routes.NEW_MESSAGE) },
                    onTogglePin = appViewModel::togglePin,
                    onToggleMute = appViewModel::toggleMute,
                    onToggleArchive = appViewModel::toggleArchive,
                )
            }
            composable(Routes.CONTACTS) {
                ContactsScreen(contacts = contacts,
                    onOpenChat = { navController.navigate(Routes.chat(it)) })
            }
            composable(Routes.CALLS) { CallsScreen(calls = calls) }
            composable(Routes.SETTINGS) {
                val mode by appViewModel.mode.collectAsState()
                SettingsScreen(
                    user = user, settings = settings,
                    onSettingsChange = onSettingsChange,
                    onOpenSaved = {
                        appViewModel.savedMessagesChatId()?.let { savedId ->
                            navController.navigate(Routes.chat(savedId))
                        }
                    },
                    onLogOut = appViewModel::logOut,
                    realMode = mode == BackendMode.REAL,
                    onSwitchMode = { real ->
                        appViewModel.switchMode(
                            if (real) BackendMode.REAL else BackendMode.DEMO
                        )
                    },
                    onSaveApi = appViewModel::saveApiCredentials,
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(chats = chats,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(Routes.chat(it)) })
            }
            composable(Routes.ARCHIVED) {
                ArchivedScreen(chats = chats,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(Routes.chat(it)) },
                    onToggleArchive = appViewModel::toggleArchive)
            }
            composable(Routes.NEW_MESSAGE) {
                NewMessageScreen(contacts = contacts,
                    onBack = { navController.popBackStack() },
                    onOpenChat = { navController.navigate(Routes.chat(it)) })
            }
            composable(
                Routes.CHAT,
                arguments = listOf(navArgument("chatId") { type = NavType.LongType }),
            ) { entry ->
                val chatId = entry.arguments?.getLong("chatId") ?: 0L
                val chatViewModel: ChatViewModel =
                    viewModel(factory = ChatViewModel.factory(chatId))
                val chat by chatViewModel.chat.collectAsState()
                val messages by chatViewModel.messages.collectAsState()
                ChatScreen(
                    chat = chat, messages = messages,
                    onBack = { navController.popBackStack() },
                    onOpenProfile = { navController.navigate(Routes.profile(chatId)) },
                    onSend = chatViewModel::send,
                    onEdit = chatViewModel::edit,
                    onDelete = chatViewModel::delete,
                    onReact = chatViewModel::react,
                    onToggleMute = chatViewModel::toggleMute,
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
    }
}
