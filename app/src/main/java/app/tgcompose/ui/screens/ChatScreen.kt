package app.tgcompose.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.tgcompose.data.model.Chat
import app.tgcompose.data.model.ChatType
import app.tgcompose.data.model.GifItem
import app.tgcompose.data.model.MessageKind
import app.tgcompose.data.model.StickerItem
import app.tgcompose.data.model.StickerPack
import app.tgcompose.data.model.Message
import app.tgcompose.data.model.MessageStatus
import app.tgcompose.ui.components.Avatar
import app.tgcompose.ui.components.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

private enum class PanelTab(val label: String) { EMOJI("表情"), STICKER("贴纸"), GIF("GIF") }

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
    stickerPacks: List<StickerPack> = emptyList(),
    gifResults: List<GifItem> = emptyList(),
    gifLoading: Boolean = false,
    onLoadStickerPacks: () -> Unit = {},
    onSendSticker: (StickerItem) -> Unit = {},
    onSearchGifs: (String) -> Unit = {},
    onSendGif: (GifItem) -> Unit = {},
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
    var panelTab by remember { mutableStateOf<PanelTab?>(null) }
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
                    bottom = when { panelTab != null -> 392.dp; replyTo != null || editing != null -> 176.dp; else -> 104.dp },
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
            // Input bar: same shared glass material as the bottom nav bar
            // (Modifier.liquidGlass). All icon slots are a uniform 44dp with
            // 24dp icons on one bottom baseline; the text field is exactly
            // one slot tall when single-line and grows upward when multiline,
            // so icons never jump or misalign. Mic/send share one slot.
            Row(
                Modifier.fillMaxWidth()
                    .liquidGlass(hazeState, RoundedCornerShape(28.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                InputIconButton(
                    icon = Icons.Filled.EmojiEmotions,
                    description = "表情",
                    tint = if (panelTab != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { panelTab = if (panelTab == null) PanelTab.EMOJI else null },
                )
                BasicTextField(
                    value = input, onValueChange = { input = it },
                    modifier = Modifier.weight(1f)
                        .heightIn(min = InputSlotSize)
                        .padding(horizontal = 4.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 24.sp,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    maxLines = 5,
                    decorationBox = { innerTextField ->
                        Box(
                            Modifier.heightIn(min = InputSlotSize)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    "消息",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        lineHeight = 24.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                InputIconButton(
                    icon = Icons.Filled.AttachFile,
                    description = "附件",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { showAttach = true },
                )
                if (input.isBlank()) {
                    InputIconButton(
                        icon = Icons.Filled.Mic,
                        description = "语音",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = {
                            Toast.makeText(context, "按住录制语音（演示）", Toast.LENGTH_SHORT).show()
                        },
                    )
                } else {
                    InputIconButton(
                        icon = Icons.AutoMirrored.Filled.Send,
                        description = "发送",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            val e = editing
                            if (e != null) onEdit(e.id, input.trim()) else onSend(input, replyTo)
                            input = ""; replyTo = null; editing = null
                        },
                    )
                }
            }
            panelTab?.let { tab ->
                MediaPanel(
                    tab = tab,
                    onTabChange = { panelTab = it },
                    hazeState = hazeState,
                    onEmoji = { input += it },
                    stickerPacks = stickerPacks,
                    gifResults = gifResults,
                    gifLoading = gifLoading,
                    onLoadStickerPacks = onLoadStickerPacks,
                    onSendSticker = { onSendSticker(it); panelTab = null },
                    onSearchGifs = onSearchGifs,
                    onSendGif = { onSendGif(it); panelTab = null },
                )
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
                if (msg.outgoing && msg.kind == MessageKind.TEXT) {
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


/** Uniform touch-target size for every input-bar icon slot. */
private val InputSlotSize = 44.dp

/** One input-bar icon: fixed 44dp slot, 24dp icon, perfectly centered. */
@Composable
private fun InputIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(InputSlotSize)) {
        Icon(icon, contentDescription = description, tint = tint,
            modifier = Modifier.size(24.dp))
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
    if (message.kind != MessageKind.TEXT) {
        MediaMessage(message, maxBubbleWidth, showSender, onLongClick, onReactionClick)
        return
    }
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

// ---------------------------------------------------------------------
// Emoji / sticker / GIF panel (liquid glass) + media message rendering
// ---------------------------------------------------------------------

@Composable
private fun MediaPanel(
    tab: PanelTab,
    onTabChange: (PanelTab) -> Unit,
    hazeState: HazeState,
    onEmoji: (String) -> Unit,
    stickerPacks: List<StickerPack>,
    gifResults: List<GifItem>,
    gifLoading: Boolean,
    onLoadStickerPacks: () -> Unit,
    onSendSticker: (StickerItem) -> Unit,
    onSearchGifs: (String) -> Unit,
    onSendGif: (GifItem) -> Unit,
) {
    var selectedPack by remember { mutableStateOf(0) }
    var gifQuery by remember { mutableStateOf("") }

    LaunchedEffect(tab) {
        if (tab == PanelTab.STICKER) onLoadStickerPacks()
    }
    // Debounced GIF search (also fires once when the GIF tab opens).
    LaunchedEffect(tab, gifQuery) {
        if (tab == PanelTab.GIF) {
            kotlinx.coroutines.delay(400)
            onSearchGifs(gifQuery)
        }
    }

    Column(
        Modifier.fillMaxWidth()
            .padding(top = 8.dp)
            .height(300.dp)
            .liquidGlass(hazeState, RoundedCornerShape(28.dp), elevation = 10.dp)
            .padding(10.dp),
    ) {
        // Tab pills: 表情 / 贴纸 / GIF
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            PanelTab.entries.forEach { entry ->
                val selected = entry == tab
                Surface(
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clickable { onTabChange(entry) },
                ) {
                    Text(
                        entry.label,
                        Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        when (tab) {
            PanelTab.EMOJI -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 48.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(4.dp),
            ) {
                items(EmojiPanel) { emoji ->
                    Text(
                        emoji,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier
                            .clickable { onEmoji(emoji) }
                            .padding(8.dp),
                    )
                }
            }

            PanelTab.STICKER -> {
                if (stickerPacks.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "正在加载贴纸包…\n（真实模式显示你已添加的贴纸包）",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    val packIndex = selectedPack.coerceIn(0, stickerPacks.lastIndex)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                    ) {
                        items(stickerPacks.size) { index ->
                            val pack = stickerPacks[index]
                            val selected = index == packIndex
                            Surface(
                                shape = CircleShape,
                                color = if (selected)
                                    MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                                    .copy(alpha = 0.55f),
                                modifier = Modifier.clickable { selectedPack = index },
                            ) {
                                Text(
                                    "${pack.iconEmoji} ${pack.title}",
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 76.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(stickerPacks[packIndex].stickers, key = { it.id }) { sticker ->
                            Box(
                                Modifier.aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSendSticker(sticker) }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (sticker.imagePath != null) {
                                    LocalImage(
                                        sticker.imagePath,
                                        Modifier.fillMaxSize(),
                                        ContentScale.Fit,
                                    )
                                } else {
                                    Text(sticker.emoji, fontSize = 44.sp)
                                }
                            }
                        }
                    }
                }
            }

            PanelTab.GIF -> {
                TextField(
                    value = gifQuery, onValueChange = { gifQuery = it },
                    placeholder = { Text("搜索 GIF，如 猫 / 开心 / cat") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = if (gifQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { gifQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "清除")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor =
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        unfocusedContainerColor =
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                )
                Spacer(Modifier.height(8.dp))
                when {
                    gifLoading && gifResults.isEmpty() -> Box(
                        Modifier.fillMaxSize(), contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator(Modifier.size(28.dp)) }
                    gifResults.isEmpty() -> Box(
                        Modifier.fillMaxSize(), contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "没有找到 GIF，换个关键词试试",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(gifResults, key = { it.id }) { gif ->
                            GifTile(gif) { onSendGif(gif) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GifTile(gif: GifItem, onClick: () -> Unit) {
    Box(
        Modifier.aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        if (gif.thumbnailPath != null) {
            LocalImage(gif.thumbnailPath, Modifier.fillMaxSize(), ContentScale.Crop)
        } else {
            AnimatedGifPlaceholder(gif.emoji ?: "🎞️", gif.hueSeed, Modifier.fillMaxSize())
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.55f),
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
        ) {
            Text(
                "GIF",
                Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            gif.title,
            Modifier.align(Alignment.BottomStart).padding(8.dp),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Demo-mode animated GIF tile: moving gradient + bouncing emoji. */
@Composable
private fun AnimatedGifPlaceholder(emoji: String, hueSeed: Int, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "gifPlaceholder")
    val shift by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1600, easing = LinearEasing), RepeatMode.Reverse,
        ),
        label = "gifShift",
    )
    val base = Color.hsv(hueSeed.toFloat().mod(360f), 0.55f, 0.75f)
    val accent = Color.hsv((hueSeed + 70).toFloat().mod(360f), 0.65f, 0.9f)
    Box(
        modifier.background(
            Brush.linearGradient(
                colors = listOf(base, accent, base),
                start = androidx.compose.ui.geometry.Offset(shift * 300f, 0f),
                end = androidx.compose.ui.geometry.Offset(300f + shift * 300f, 300f),
            )
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, fontSize = (40 + shift * 10).sp)
    }
}

/** Decode a local image file (webp/png/jpeg) without an image library. */
@Composable
private fun LocalImage(path: String, modifier: Modifier, contentScale: ContentScale) {
    val bitmap = remember(path) {
        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("🖼️", fontSize = 32.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaMessage(
    message: Message,
    maxBubbleWidth: Dp,
    showSender: Boolean,
    onLongClick: () -> Unit,
    onReactionClick: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(horizontalAlignment = if (message.outgoing) Alignment.End else Alignment.Start) {
            if (showSender && message.senderName != null) {
                Text(
                    message.senderName, fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            when (message.kind) {
                MessageKind.STICKER -> Box(
                    Modifier.size(168.dp)
                        .combinedClickable(onClick = {}, onLongClick = onLongClick),
                    contentAlignment = Alignment.Center,
                ) {
                    if (message.mediaPath != null) {
                        LocalImage(message.mediaPath, Modifier.fillMaxSize(), ContentScale.Fit)
                    } else {
                        Text(message.mediaEmoji ?: "🙂", fontSize = 110.sp)
                    }
                }
                MessageKind.GIF -> Box(
                    Modifier.widthIn(max = min(maxBubbleWidth, 300.dp))
                        .width(260.dp)
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .combinedClickable(onClick = {}, onLongClick = onLongClick),
                ) {
                    if (message.mediaPath != null) {
                        LocalImage(message.mediaPath, Modifier.fillMaxSize(), ContentScale.Crop)
                    } else {
                        AnimatedGifPlaceholder(
                            message.mediaEmoji ?: "🎞️",
                            (message.id % 360).toInt(),
                            Modifier.fillMaxSize(),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    ) {
                        Text(
                            "GIF",
                            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    message.mediaLabel?.let { label ->
                        Text(
                            label,
                            Modifier.align(Alignment.BottomStart).padding(10.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                MessageKind.TEXT -> Unit
            }
            // Time + ticks pill under the media (official style).
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 3.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        message.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (message.outgoing) {
                        Spacer(Modifier.width(3.dp))
                        Icon(
                            if (message.status == MessageStatus.READ) Icons.Filled.DoneAll
                            else Icons.Filled.Done,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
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
                                color = if (reaction.chosenByMe)
                                    MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
