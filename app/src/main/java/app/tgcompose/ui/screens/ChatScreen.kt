package app.tgcompose.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.ChatType
import app.tgcompose.data.model.Message
import app.tgcompose.data.model.MessageStatus
import app.tgcompose.ui.components.Avatar
import app.tgcompose.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

private val QuickReactions = listOf("❤️", "👍", "🔥", "😂", "😮", "😢", "🙏")
private val EmojiPanel = listOf(
    "😀", "😂", "🥰", "😍", "😎", "🤔", "😅", "😭", "😡", "🥳",
    "👍", "👎", "👏", "🙏", "💪", "🔥", "❤️", "💔", "🎉", "🏮",
    "🐱", "🐶", "🍜", "☕", "🌙", "⭐", "🌈", "🍀", "💡", "📌",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chat: Chat?,
    messages: List<Message>,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onSend: (String, Message?) -> Unit,
    onEdit: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onReact: (Long, String) -> Unit,
    onToggleMute: () -> Unit,
    showBackButton: Boolean = true,
) {
    if (chat == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("对话不存在")
        }
        return
    }
    var input by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Message?>(null) }
    var editing by remember { mutableStateOf<Message?>(null) }
    var showAttach by remember { mutableStateOf(false) }
    var showEmoji by remember { mutableStateOf(false) }
    var menuMessage by remember { mutableStateOf<Message?>(null) }
    var topMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    // Backdrop-blur source for the floating glass input bar.
    val hazeState = remember { HazeState() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(
            messages.size + messages.map { it.dateLabel }.distinct().size - 1)
    }

    Scaffold(
        // Floating glass input bar handles navigation-bar / IME insets itself.
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                            }
                        }
                    },
                    title = {
                        Row(
                            Modifier.clickable { onOpenProfile() },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(title = chat.title, size = 40.dp, type = chat.type, online = chat.online)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f, fill = false)) {
                                Text(chat.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(
                                    subtitleOf(chat),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (chat.typingText != null || chat.online)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        if (chat.type == ChatType.PRIVATE) {
                            IconButton(onClick = {
                                Toast.makeText(context, "语音通话需接入 TDLib / VoIP", Toast.LENGTH_SHORT).show()
                            }) { Icon(Icons.Filled.Call, contentDescription = "通话") }
                        }
                        IconButton(onClick = {
                            Toast.makeText(context, "在对话中搜索（演示）", Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Filled.Search, contentDescription = "搜索") }
                        Box {
                            IconButton(onClick = { topMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(expanded = topMenu, onDismissRequest = { topMenu = false }) {
                                DropdownMenuItem(text = { Text("查看资料") },
                                    onClick = { topMenu = false; onOpenProfile() })
                                DropdownMenuItem(
                                    text = { Text(if (chat.muted) "取消静音" else "静音通知") },
                                    onClick = { topMenu = false; onToggleMute() })
                                DropdownMenuItem(text = { Text("清空历史记录") },
                                    onClick = { topMenu = false })
                            }
                        }
                    },
                )
                chat.pinnedMessage?.let { pinned ->
                    Row(
                        Modifier.fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(3.dp).height(32.dp)
                            .background(MaterialTheme.colorScheme.primary))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("置顶消息", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                            Text(pinned, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
    ) { padding ->
        // Chat wallpaper tint follows dynamic color scheme.
        Box(
            Modifier.padding(padding).fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
          BoxWithConstraints(Modifier.fillMaxSize()) {
            // Bubbles: max 78% of pane width, capped on tablets.
            val bubbleMaxWidth = min(maxWidth * 0.78f, 560.dp)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().haze(hazeState),
                // Extra bottom padding: messages scroll under the glass bar.
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp, top = 12.dp,
                    bottom = if (replyTo != null || editing != null) 176.dp else 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                var lastDate: String? = null
                // Group with date separators
                val rows = mutableListOf<Any>()
                for (m in messages) {
                    if (m.dateLabel != lastDate) { rows.add(m.dateLabel); lastDate = m.dateLabel }
                    rows.add(m)
                }
                items(rows, key = { if (it is Message) "m${it.id}" else "d$it" }) { row ->
                    when (row) {
                        is String -> DateSeparator(row)
                        is Message -> MessageBubble(
                            message = row,
                            maxBubbleWidth = bubbleMaxWidth,
                            showSender = chat.type == ChatType.GROUP && !row.outgoing,
                            onLongClick = { menuMessage = row },
                            onReactionClick = { emoji -> onReact(row.id, emoji) },
                        )
                    }
                }
                if (chat.typingText != null) {
                    item(key = "typing") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Text("● ● ●", Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

        Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 10.dp),
            ) {
            if (replyTo != null || editing != null) {
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .liquidGlass(hazeState, RoundedCornerShape(24.dp), elevation = 10.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (editing != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
                        contentDescription = null, modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (editing != null) "编辑消息"
                            else "回复 ${replyTo?.senderName ?: chat.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text((editing ?: replyTo)?.text ?: "", maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { replyTo = null; editing = null; input = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "取消")
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .liquidGlass(hazeState, RoundedCornerShape(28.dp))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(onClick = { showEmoji = !showEmoji }) {
                    Icon(Icons.Filled.EmojiEmotions, contentDescription = "表情")
                }
                TextField(
                    value = input, onValueChange = { input = it },
                    placeholder = { Text("消息") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                    ),
                    maxLines = 5,
                )
                IconButton(onClick = { showAttach = true }) {
                    Icon(Icons.Filled.AttachFile, contentDescription = "附件")
                }
                if (input.isBlank()) {
                    IconButton(onClick = {
                        Toast.makeText(context, "按住录制语音（演示）", Toast.LENGTH_SHORT).show()
                    }) { Icon(Icons.Filled.Mic, contentDescription = "语音") }
                } else {
                    IconButton(onClick = {
                        val e = editing
                        if (e != null) onEdit(e.id, input.trim()) else onSend(input, replyTo)
                        input = ""; replyTo = null; editing = null
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "发送",
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (showEmoji) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 48.dp),
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(200.dp)
                        .liquidGlass(hazeState, RoundedCornerShape(28.dp), elevation = 10.dp),
                    contentPadding = PaddingValues(8.dp),
                ) {
                    items(EmojiPanel) { emoji ->
                        Text(
                            emoji,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier
                                .clickable { input += emoji }
                                .padding(8.dp),
                        )
                    }
                }
            }
        }
    
          }
        }
    }

    if (showAttach) {
        ModalBottomSheet(
            onDismissRequest = { showAttach = false },
            sheetState = rememberModalBottomSheetState(),
        ) {
            Column(Modifier.padding(bottom = 32.dp)) {
                Text("发送附件", fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                AttachRow(Icons.Filled.Photo, "相册") { showAttach = false; toastDemo(context, "相册") }
                AttachRow(Icons.Filled.Description, "文件") { showAttach = false; toastDemo(context, "文件") }
                AttachRow(Icons.Filled.LocationOn, "位置") { showAttach = false; toastDemo(context, "位置") }
                AttachRow(Icons.Filled.Person, "联系人") { showAttach = false; toastDemo(context, "联系人") }
                AttachRow(Icons.Filled.Poll, "投票") { showAttach = false; toastDemo(context, "投票") }
            }
        }
    }

    menuMessage?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { menuMessage = null },
            sheetState = rememberModalBottomSheetState(),
        ) {
            Column(Modifier.padding(bottom = 32.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    QuickReactions.forEach { emoji ->
                        Text(
                            emoji, style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onReact(msg.id, emoji); menuMessage = null }
                                .padding(6.dp),
                        )
                    }
                }
                HorizontalDivider()
                AttachRow(Icons.AutoMirrored.Filled.Reply, "回复") {
                    replyTo = msg; editing = null; menuMessage = null
                }
                AttachRow(Icons.Filled.ContentCopy, "复制") {
                    clipboard.setText(AnnotatedString(msg.text)); menuMessage = null
                    Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                }
                AttachRow(Icons.Filled.Share, "转发") {
                    menuMessage = null; toastDemo(context, "转发")
                }
                if (msg.outgoing) {
                    AttachRow(Icons.Filled.Edit, "编辑") {
                        editing = msg; replyTo = null; input = msg.text; menuMessage = null
                    }
                }
                AttachRow(Icons.Filled.PushPin, "置顶") {
                    menuMessage = null; toastDemo(context, "置顶消息")
                }
                AttachRow(Icons.Filled.Delete, "删除") {
                    onDelete(msg.id); menuMessage = null
                }
            }
        }
    }
}

private fun toastDemo(context: android.content.Context, what: String) {
    Toast.makeText(context, "$what：演示模式，接入 TDLib 后可用", Toast.LENGTH_SHORT).show()
}

private fun subtitleOf(chat: Chat): String = when {
    chat.typingText != null -> chat.typingText
    chat.type == ChatType.SAVED -> "把消息发给自己"
    chat.type == ChatType.GROUP -> "${chat.memberCount ?: 0} 位成员"
    chat.type == ChatType.CHANNEL -> "${chat.memberCount ?: 0} 位订阅者"
    chat.type == ChatType.BOT -> "机器人"
    chat.online -> "在线"
    else -> "最后上线不久前"
}

@Composable
private fun DateSeparator(label: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
            Text(label, Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: Message,
    maxBubbleWidth: Dp = 300.dp,
    showSender: Boolean,
    onLongClick: () -> Unit,
    onReactionClick: (String) -> Unit,
) {
    val bubbleColor = if (message.outgoing) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (message.outgoing) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(horizontalAlignment = if (message.outgoing) Alignment.End else Alignment.Start) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp, topEnd = 18.dp,
                    bottomStart = if (message.outgoing) 18.dp else 4.dp,
                    bottomEnd = if (message.outgoing) 4.dp else 18.dp,
                ),
                color = bubbleColor,
                modifier = Modifier
                    .widthIn(max = maxBubbleWidth)
                    .combinedClickable(onClick = {}, onLongClick = onLongClick),
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (showSender && message.senderName != null) {
                        Text(message.senderName, fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(2.dp))
                    }
                    if (message.replyToText != null) {
                        Row(
                            Modifier.clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Box(Modifier.width(3.dp).height(28.dp)
                                .background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(message.replyToSender ?: "", fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary)
                                Text(message.replyToText, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(message.text, color = textColor,
                        style = MaterialTheme.typography.bodyLarge)
                    Row(
                        Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (message.edited) {
                            Text("已编辑 ", style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.6f))
                        }
                        Text(message.time, style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.6f))
                        if (message.outgoing) {
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                if (message.status == MessageStatus.READ) Icons.Filled.DoneAll
                                else Icons.Filled.Done,
                                contentDescription = if (message.status == MessageStatus.READ) "已读" else "已发送",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            if (message.reactions.isNotEmpty()) {
                Row(
                    Modifier.padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    message.reactions.forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = if (reaction.chosenByMe) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { onReactionClick(reaction.emoji) },
                        ) {
                            Text(
                                "${reaction.emoji} ${reaction.count}",
                                Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reaction.chosenByMe) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
