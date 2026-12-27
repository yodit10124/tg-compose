package app.tgcompose.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.ChatFolder
import app.tgcompose.data.model.filterChats
import app.tgcompose.ui.components.Avatar
import app.tgcompose.ui.theme.LocalGlassTransparency

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    chats: List<Chat>,
    archivedCount: Int,
    onOpenChat: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenArchived: () -> Unit,
    onNewMessage: () -> Unit,
    onTogglePin: (Long) -> Unit,
    onToggleMute: (Long) -> Unit,
    onToggleArchive: (Long) -> Unit,
    bottomContentPadding: Dp = 16.dp,
    selectedChatId: Long? = null,
) {
    var folder by remember { mutableStateOf(ChatFolder.ALL) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // While searching, look across all chats (ignore folder tabs).
    val visible = filterChats(
        chats.filterNot { it.archived },
        if (searching) ChatFolder.ALL else folder,
        if (searching) query else "",
    )

    BackHandler(enabled = searching) {
        searching = false
        query = ""
    }

    Scaffold(
        topBar = {
            AnimatedSearchTopBar(
                searching = searching,
                query = query,
                onQueryChange = { query = it },
                onOpenSearch = { searching = true },
                onCloseSearch = { searching = false; query = "" },
                onOpenGlobalSearch = onOpenSearch,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewMessage,
                // Sit above the floating liquid-glass tab bar.
                modifier = Modifier.padding(bottom = bottomContentPadding - 16.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "新消息")
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            AnimatedVisibility(
                visible = !searching,
                enter = expandVertically(spring(stiffness = 420f)) + fadeIn(tween(200)),
                exit = shrinkVertically(spring(stiffness = 420f)) + fadeOut(tween(150)),
            ) {
                ScrollableTabRow(
                    selectedTabIndex = folder.ordinal,
                    edgePadding = 8.dp,
                ) {
                    ChatFolder.entries.forEach { f ->
                        Tab(
                            selected = folder == f,
                            onClick = { folder = f },
                            text = { Text(f.label) },
                        )
                    }
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding),
            ) {
                if (archivedCount > 0 && !searching) {
                    item(key = "archived") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickableSafe(onClick = onOpenArchived)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(52.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Archive, contentDescription = null)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("已归档对话", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "$archivedCount 个对话",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 80.dp))
                    }
                }
                items(visible, key = { it.id }) { chat ->
                    ChatRow(
                        chat = chat,
                        selected = chat.id == selectedChatId,
                        onClick = { onOpenChat(chat.id) },
                        onTogglePin = { onTogglePin(chat.id) },
                        onToggleMute = { onToggleMute(chat.id) },
                        onToggleArchive = { onToggleArchive(chat.id) },
                    )
                    HorizontalDivider(Modifier.padding(start = 80.dp))
                }
                if (visible.isEmpty()) {
                    item {
                        Text(
                            if (searching && query.isNotBlank()) "没有找到相关对话"
                            else "没有找到对话",
                            modifier = Modifier.padding(32.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatRow(
    chat: Chat,
    selected: Boolean = false,
    onClick: () -> Unit,
    onTogglePin: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else androidx.compose.ui.graphics.Color.Transparent
                )
                .combinedClickable(onClick = onClick, onLongClick = { menuOpen = true })
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(title = chat.title, type = chat.type, online = chat.online)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        chat.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.verified) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.CheckCircle, contentDescription = "已认证",
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp),
                        )
                    }
                    if (chat.muted) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.VolumeOff, contentDescription = "已静音",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        chat.lastTime, style = MaterialTheme.typography.bodySmall,
                        color = if (chat.unreadCount > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val preview = chat.typingText ?: chat.lastMessage
                    Text(
                        preview, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (chat.typingText != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (chat.pinned) {
                        Icon(
                            Icons.Filled.PushPin, contentDescription = "已置顶",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    if (chat.unreadCount > 0) {
                        Badge(
                            containerColor = if (chat.muted)
                                MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primary,
                            contentColor = if (chat.muted)
                                MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onPrimary,
                        ) { Text(chat.unreadCount.toString()) }
                    }
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (chat.pinned) "取消置顶" else "置顶") },
                onClick = { menuOpen = false; onTogglePin() },
            )
            DropdownMenuItem(
                text = { Text(if (chat.muted) "取消静音" else "静音") },
                onClick = { menuOpen = false; onToggleMute() },
            )
            DropdownMenuItem(
                text = { Text(if (chat.archived) "取消归档" else "归档") },
                onClick = { menuOpen = false; onToggleArchive() },
            )
        }
    }
}

/** Small helper so archived row doesn't need ExperimentalFoundationApi at call site. */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableSafe(onClick: () -> Unit): Modifier =
    combinedClickable(onClick = onClick)

/** Archived chats list (reuses ChatRow). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedScreen(
    chats: List<Chat>,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
    onToggleArchive: (Long) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("已归档对话") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            items(chats.filter { it.archived }, key = { it.id }) { chat ->
                ChatRow(chat = chat, onClick = { onOpenChat(chat.id) },
                    onToggleArchive = { onToggleArchive(chat.id) })
                HorizontalDivider(Modifier.padding(start = 80.dp))
            }
        }
    }
}

/** Global search across chats / contacts / messages (demo: chats + contacts). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    chats: List<Chat>,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    val results = if (query.isBlank()) emptyList()
    else chats.filter {
        it.title.contains(query, true) || it.lastMessage.contains(query, true) ||
            (it.username?.contains(query, true) == true)
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        placeholder = { Text("搜索对话、联系人、消息") },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "清除")
                                }
                            }
                        } else null,
                        singleLine = true, shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (query.isBlank()) {
                item {
                    Column(Modifier.padding(16.dp)) {
                        Text("最近搜索", fontWeight = FontWeight.SemiBold)
                        Text("玲奈 · 皇后大道東 · 开源日报",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(results, key = { it.id }) { chat ->
                ChatRow(chat = chat, onClick = { onOpenChat(chat.id) })
                HorizontalDivider(Modifier.padding(start = 80.dp))
            }
        }
    }
}

/** New message / new group / new channel entries. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMessageScreen(
    contacts: List<app.tgcompose.data.model.Contact>,
    onBack: () -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("新消息") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                EntryRow(Icons.Filled.Group, "新建群组", "创建多人聊天")
                EntryRow(Icons.Filled.Campaign, "新建频道", "向订阅者广播消息")
                EntryRow(Icons.Filled.Person, "新建私密聊天", "端到端加密（需 TDLib）")
                HorizontalDivider()
                Text("联系人", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(16.dp))
            }
            items(contacts, key = { it.id }) { contact ->
                Row(
                    Modifier.fillMaxWidth()
                        .combinedClickableSafe { onOpenChat(contact.id) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(title = contact.name, online = contact.online)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(contact.name, fontWeight = FontWeight.SemiBold)
                        Text(contact.lastSeen, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Top bar with a compact glass search button. Tapping it morphs the bar
 * into an animated search field expanding from the button side
 * (spring expand + fade); cancel/back collapses it back into the button.
 * Long-pressing the button opens the full global search screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AnimatedSearchTopBar(
    searching: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onOpenGlobalSearch: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    // Glass transparency off (default): solid opaque button/field, no alpha.
    val glass = LocalGlassTransparency.current
    LaunchedEffect(searching) {
        if (searching) {
            // Let the expand animation start, then pop the keyboard.
            kotlinx.coroutines.delay(120)
            runCatching { focusRequester.requestFocus() }
        }
    }
    Box(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = searching,
            transitionSpec = {
                if (targetState) {
                    (expandHorizontally(
                        expandFrom = Alignment.End,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                    ) + fadeIn(tween(220))) togetherWith
                        (shrinkHorizontally(
                            shrinkTowards = Alignment.End,
                            animationSpec = tween(180),
                        ) + fadeOut(tween(140)))
                } else {
                    (expandHorizontally(
                        expandFrom = Alignment.Start,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                    ) + fadeIn(tween(220))) togetherWith
                        (shrinkHorizontally(
                            shrinkTowards = Alignment.End,
                            animationSpec = spring(dampingRatio = 0.9f, stiffness = 480f),
                        ) + fadeOut(tween(140)))
                }
            },
            label = "searchBarMorph",
        ) { isSearching ->
            if (!isSearching) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "TG Compose",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Compact liquid-glass circle search button.
                    Box(
                        Modifier.size(44.dp)
                            .shadow(10.dp, CircleShape, clip = false)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                            .copy(alpha = if (glass) 0.75f else 1f),
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                            .copy(alpha = if (glass) 0.45f else 1f),
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (glass) 0.8f else 0.25f),
                                        Color.White.copy(alpha = if (glass) 0.15f else 0.05f),
                                    )
                                ),
                                CircleShape,
                            )
                            .combinedClickable(
                                onClick = onOpenSearch,
                                onLongClick = onOpenGlobalSearch,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "搜索",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCloseSearch) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "取消搜索",
                        )
                    }
                    TextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("搜索对话") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "清除")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = CircleShape,
                        colors = TextFieldDefaults.colors(
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedContainerColor = MaterialTheme.colorScheme
                                .surfaceContainerHigh.copy(alpha = if (glass) 0.7f else 1f),
                            unfocusedContainerColor = MaterialTheme.colorScheme
                                .surfaceContainerHigh.copy(alpha = if (glass) 0.7f else 1f),
                        ),
                        modifier = Modifier.weight(1f)
                            .height(48.dp)
                            .focusRequester(focusRequester),
                    )
                    Text(
                        "取消",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onCloseSearch() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}
