package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ScamDetector
import com.example.core.UiStrings
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PollEntity
import com.example.data.local.QuickReplyEntity
import com.example.data.local.StickerEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.MessageStatusTick
import com.example.ui.components.SettingsTile
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.IncomingBubbleDark
import com.example.ui.theme.OutgoingBubbleDark
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    strings: UiStrings,
    conversation: ConversationEntity,
    messages: List<MessageEntity>,
    polls: List<PollEntity>,
    allConversations: List<ConversationEntity>,
    quickReplies: List<QuickReplyEntity>,
    stickers: List<StickerEntity>,
    initialDraft: String,
    wallpaperStyle: String,
    aiFeaturesEnabled: Boolean,
    onSendSticker: (StickerEntity) -> Unit,
    onDraftChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenGroupInfo: () -> Unit,
    onStartCall: (String, String, Boolean) -> Unit,
    onSend: (body: String, type: String, replyToId: String?, replyPreview: String?, viewOnce: Boolean) -> Unit,
    onReact: (MessageEntity, String) -> Unit,
    onEdit: (String, String) -> Unit,
    onDeleteMe: (String) -> Unit,
    onDeleteAll: (String) -> Unit,
    onPin: (MessageEntity) -> Unit,
    onStar: (MessageEntity) -> Unit,
    onOpenViewOnce: (String) -> Unit,
    onTranslate: (MessageEntity) -> Unit,
    onForward: (MessageEntity, ConversationEntity) -> Unit,
    onReport: (targetType: String, targetName: String, reason: String) -> Unit,
    onCreatePoll: (question: String, options: List<String>, allowMultiple: Boolean, isAnonymous: Boolean) -> Unit,
    onVotePoll: (PollEntity, Int) -> Unit,
    onClosePoll: (PollEntity) -> Unit,
    onCreateEvent: (title: String, desc: String, dateTimeLabel: String, locationOrLink: String, allowPlusOne: Boolean) -> Unit,
    onSetDisappearing: (Int) -> Unit,
    onToggleRestricted: () -> Unit,
    onClearChat: () -> Unit,
    onClearMediaOnly: () -> Unit,
    onShowToast: (String) -> Unit,
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    var draft by remember(conversation.id) { mutableStateOf(initialDraft) }
    var replyTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var editTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var menuTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var forwardTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var reportTarget by remember { mutableStateOf<MessageEntity?>(null) }
    var selectedMessageIds by remember { mutableStateOf(setOf<String>()) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showInChatSearch by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var showSharedMedia by remember { mutableStateOf(false) }
    var showCreatePoll by remember { mutableStateOf(false) }
    var showCreateEvent by remember { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }
    var showStickerPicker by remember { mutableStateOf(false) }
    var showFormattingBar by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var confirmClearChat by remember { mutableStateOf(false) }
    var viewOnceMode by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val inMultiSelect = selectedMessageIds.isNotEmpty()
    val pinnedMessage = remember(messages) { messages.lastOrNull { it.isPinned && !it.deletedForEveryone } }
    val visibleMessages = remember(messages, inChatQuery) {
        if (inChatQuery.isBlank()) messages
        else messages.filter { it.body.contains(inChatQuery, ignoreCase = true) || it.senderName.contains(inChatQuery, ignoreCase = true) }
    }
    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_chat_bg_dark_1798238688856) else null

    val wallpaperOverlay = when (wallpaperStyle) {
        "OCEAN" -> Color(0xFF0A2438).copy(alpha = 0.55f)
        "EMERALD" -> Color(0xFF072922).copy(alpha = 0.55f)
        "MINIMAL" -> MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
        else -> Color.Transparent
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordSeconds = 0
            while (isRecordingVoice) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    LaunchedEffect(visibleMessages.size, polls.size) {
        val total = visibleMessages.size + polls.size
        if (total > 0 && inChatQuery.isBlank()) listState.animateScrollToItem(total - 1)
    }

    Scaffold(
        topBar = {
            if (inMultiSelect) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    navigationIcon = {
                        IconButton(onClick = { selectedMessageIds = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                        }
                    },
                    title = { Text("${selectedMessageIds.size} selected") },
                    actions = {
                        IconButton(onClick = {
                            val combined = messages.filter { it.id in selectedMessageIds && !it.deletedForEveryone }.joinToString("\n") { it.body }
                            if (combined.isNotBlank()) {
                                clipboard.setText(AnnotatedString(combined))
                                onShowToast("Copied ${selectedMessageIds.size} message(s)")
                            }
                            selectedMessageIds = emptySet()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy selected")
                        }
                        IconButton(onClick = {
                            selectedMessageIds.forEach { onDeleteMe(it) }
                            onShowToast("Deleted ${selectedMessageIds.size} message(s)")
                            selectedMessageIds = emptySet()
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error)
                        }
                    },
                )
            } else {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InitialsAvatar(conversation.title, size = 38.dp, isGroup = conversation.type == "GROUP")
                            Column(modifier = Modifier.weight(1f)) {
                                Text(conversation.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = buildString {
                                        append(if (conversation.type == "GROUP") "${conversation.memberCount} members" else "Offline-ready local sync")
                                        if (conversation.disappearingSeconds > 0) append(" · ⏱")
                                        if (conversation.isRestricted) append(" · 🔒")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        if (aiFeaturesEnabled && !conversation.isRestricted) {
                            IconButton(onClick = { showAiDialog = true }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Assistant", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = { showInChatSearch = !showInChatSearch; if (!showInChatSearch) inChatQuery = "" }) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search in chat")
                        }
                        IconButton(onClick = { onStartCall(conversation.title, "AUDIO", conversation.type == "GROUP") }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Voice call")
                        }
                        IconButton(onClick = { onStartCall(conversation.title, "VIDEO", conversation.type == "GROUP") }) {
                            Icon(Icons.Rounded.Videocam, contentDescription = "Video call")
                        }
                        Box {
                            IconButton(onClick = { showOptionsMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(expanded = showOptionsMenu, onDismissRequest = { showOptionsMenu = false }) {
                                if (conversation.type == "GROUP") {
                                    DropdownMenuItem(
                                        text = { Text(strings.groupPermissions) },
                                        leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null) },
                                        onClick = { showOptionsMenu = false; onOpenGroupInfo() },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Shared Media, Docs & Links") },
                                    leadingIcon = { Icon(Icons.Rounded.PermMedia, null) },
                                    onClick = { showOptionsMenu = false; showSharedMedia = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Formatting Toolbar") },
                                    leadingIcon = { Icon(Icons.Rounded.FormatBold, null) },
                                    onClick = { showOptionsMenu = false; showFormattingBar = !showFormattingBar },
                                )
                                DropdownMenuItem(
                                    text = { Text("Quick Replies (/)") },
                                    leadingIcon = { Icon(Icons.Rounded.Bolt, null) },
                                    onClick = { showOptionsMenu = false; showQuickReplies = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("${strings.disappearing}: ${if (conversation.disappearingSeconds == 0) "Off" else "${conversation.disappearingSeconds}s"}") },
                                    leadingIcon = { Icon(Icons.Rounded.Timer, null) },
                                    onClick = {
                                        showOptionsMenu = false
                                        onSetDisappearing(if (conversation.disappearingSeconds == 0) 86_400 else 0)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (conversation.isRestricted) "Disable Restricted Mode" else strings.restrictedChat) },
                                    leadingIcon = { Icon(Icons.Rounded.Shield, null) },
                                    onClick = { showOptionsMenu = false; onToggleRestricted() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear Media Only") },
                                    leadingIcon = { Icon(Icons.Rounded.CleaningServices, null) },
                                    onClick = { showOptionsMenu = false; onClearMediaOnly() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Clear Chat History") },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                                    onClick = { showOptionsMenu = false; confirmClearChat = true },
                                )
                            }
                        }
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AsyncImage(
                model = R.drawable.img_chat_bg_dark_1798238688856,
                contentDescription = null,
                placeholder = previewBg,
                error = previewBg,
                contentScale = ContentScale.Crop,
                alpha = if (wallpaperStyle == "MINIMAL") 0.08f else 0.25f,
                modifier = Modifier.fillMaxSize(),
            )
            if (wallpaperOverlay != Color.Transparent) {
                Box(modifier = Modifier.fillMaxSize().background(wallpaperOverlay))
            }

            Column(modifier = Modifier.fillMaxSize()) {
                if (showInChatSearch) {
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = inChatQuery,
                            onValueChange = { inChatQuery = it },
                            placeholder = { Text("Search messages in this chat...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, null) },
                            trailingIcon = {
                                IconButton(onClick = { inChatQuery = ""; showInChatSearch = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close search")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (conversation.isRestricted) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("Restricted Chat: Export, forwarding & AI disabled.", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                pinnedMessage?.let { pin ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(pin.body, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (visibleMessages.isEmpty() && polls.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = if (inChatQuery.isNotBlank()) "No matches for \"$inChatQuery\"" else strings.noMessagesYet,
                            subtitle = "Messages queue locally in Room and sync automatically when connected to Node.js.",
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (inChatQuery.isBlank()) {
                            items(polls, key = { "poll_${it.id}" }) { poll ->
                                PollCard(
                                    poll = poll,
                                    onVote = { idx -> onVotePoll(poll, idx) },
                                    onClose = { onClosePoll(poll) },
                                )
                            }
                        }
                        items(visibleMessages, key = { it.id }) { msg ->
                            val isSelected = msg.id in selectedMessageIds
                            MessageBubble(
                                msg = msg,
                                strings = strings,
                                isGroup = conversation.type == "GROUP",
                                isSelected = isSelected,
                                onClick = {
                                    if (inMultiSelect) {
                                        selectedMessageIds = if (isSelected) selectedMessageIds - msg.id else selectedMessageIds + msg.id
                                    } else if (msg.isViewOnce && !msg.viewOnceOpened) {
                                        onOpenViewOnce(msg.id)
                                    }
                                },
                                onLongClick = {
                                    if (inMultiSelect) {
                                        selectedMessageIds = if (isSelected) selectedMessageIds - msg.id else selectedMessageIds + msg.id
                                    } else {
                                        menuTarget = msg
                                    }
                                },
                            )
                        }
                    }
                }

                if (showFormattingBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "*B*" to "*bold*",
                            "_I_" to "_italic_",
                            "~S~" to "~strike~",
                            "`M`" to "`code`",
                            "> Q" to "> quote",
                            "• List" to "• item",
                        ).forEach { (label, snippet) ->
                            AssistChip(
                                onClick = {
                                    val next = if (draft.isBlank()) snippet else "$draft $snippet"
                                    draft = next
                                    onDraftChange(next)
                                },
                                label = { Text(label, fontWeight = FontWeight.Bold) },
                            )
                        }
                        AssistChip(
                            onClick = { showQuickReplies = true },
                            label = { Text("/ Replies") },
                        )
                    }
                }

                val stripText = editTarget?.let { "Editing: ${it.body}" } ?: replyTarget?.let { "Replying to ${it.senderName}: ${it.body}" }
                if (stripText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stripText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { replyTarget = null; editTarget = null; draft = ""; onDraftChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isRecordingVoice) {
                            IconButton(onClick = { isRecordingVoice = false; recordSeconds = 0 }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Cancel recording", tint = MaterialTheme.colorScheme.error)
                            }
                            Text(
                                "Recording 0:${recordSeconds.toString().padStart(2, '0')} · tap stop to send",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            )
                            IconButton(
                                onClick = {
                                    val durationLabel = "0:${recordSeconds.coerceAtLeast(1).toString().padStart(2, '0')}"
                                    onSend("Voice message ($durationLabel)", "VOICE", replyTarget?.id, replyTarget?.body, false)
                                    replyTarget = null
                                    isRecordingVoice = false
                                    recordSeconds = 0
                                },
                                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send voice", tint = MaterialTheme.colorScheme.onPrimary)
                            }
                        } else {
                            IconButton(onClick = { showAttachSheet = true }) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = "Attach")
                            }
                            IconButton(onClick = { viewOnceMode = !viewOnceMode }) {
                                Icon(
                                    Icons.Rounded.LooksOne,
                                    contentDescription = strings.viewOnce,
                                    tint = if (viewOnceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedTextField(
                                value = draft,
                                onValueChange = {
                                    draft = it
                                    onDraftChange(it)
                                    if (it == "/" && quickReplies.isNotEmpty()) showQuickReplies = true
                                },
                                placeholder = { Text(strings.typeMessage) },
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 4,
                                modifier = Modifier.weight(1f).testTag("message_composer_input"),
                            )
                            if (draft.isBlank()) {
                                IconButton(
                                    onClick = { isRecordingVoice = true },
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Record voice", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        val editing = editTarget
                                        if (editing != null) {
                                            onEdit(editing.id, draft)
                                            editTarget = null
                                        } else {
                                            onSend(draft, "TEXT", replyTarget?.id, replyTarget?.body, viewOnceMode)
                                            replyTarget = null
                                            viewOnceMode = false
                                        }
                                        draft = ""
                                        onDraftChange("")
                                    },
                                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).testTag("send_message_btn"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.send, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSharedMedia) {
        var tab by remember { mutableStateOf("MEDIA") }
        val filteredMedia = remember(messages, tab) {
            messages.filter { m ->
                if (m.deletedForEveryone) return@filter false
                when (tab) {
                    "MEDIA" -> m.messageType == "IMAGE" || m.messageType == "VIDEO"
                    "DOCS" -> m.messageType == "DOCUMENT" || m.messageType == "VOICE"
                    else -> m.body.contains("http://", true) || m.body.contains("https://", true) || m.messageType == "LINK"
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showSharedMedia = false },
            title = { Text("Shared Media, Docs & Links") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("MEDIA", "DOCS", "LINKS").forEach { t ->
                            FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t) })
                        }
                    }
                    if (filteredMedia.isEmpty()) {
                        Text("No $tab shared in this conversation yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        filteredMedia.take(10).forEach { m ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${m.senderName} · ${m.messageType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(m.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSharedMedia = false }) { Text(strings.cancel) } },
        )
    }

    if (confirmClearChat) {
        AlertDialog(
            onDismissRequest = { confirmClearChat = false },
            title = { Text("Clear Chat History?") },
            text = { Text("This deletes all local messages inside ${conversation.title}.") },
            confirmButton = {
                Button(
                    onClick = { onClearChat(); confirmClearChat = false; onShowToast("Chat cleared") },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirmClearChat = false }) { Text(strings.cancel) } },
        )
    }

    if (showAttachSheet) {
        AlertDialog(
            onDismissRequest = { showAttachSheet = false },
            title = { Text("Send Rich Message") },
            text = {
                Column {
                    SettingsTile(Icons.Rounded.Image, "Photo (HD)", "Attach image with caption", onClick = {
                        onSend("Photo attachment (HD)", "IMAGE", null, null, viewOnceMode); showAttachSheet = false
                    })
                    SettingsTile(Icons.Rounded.Poll, strings.createPoll, "Multi-choice / anonymous group poll", onClick = {
                        showAttachSheet = false; showCreatePoll = true
                    })
                    SettingsTile(Icons.Rounded.Event, strings.createEvent, "Meeting with RSVP & reminder", onClick = {
                        showAttachSheet = false; showCreateEvent = true
                    })
                    SettingsTile(Icons.Rounded.Bolt, "Quick Reply Template (/)", "Insert saved business template", onClick = {
                        showAttachSheet = false; showQuickReplies = true
                    })
                    SettingsTile(Icons.Rounded.Storefront, "Product Card", "Share from Business Catalog", onClick = {
                        onSend("Product: Digital Chat Pro Plan — $19.00", "PRODUCT_CARD", null, null, false); showAttachSheet = false
                    })
                    SettingsTile(Icons.Rounded.Description, "Document / PDF", "Encrypted file attachment", onClick = {
                        onSend("Document: DigitalChat_Spec.pdf (1.4 MB)", "DOCUMENT", null, null, false); showAttachSheet = false
                    })
                    SettingsTile(Icons.Rounded.EmojiEmotions, "Sticker Picker", "Send starter or custom stickers", onClick = {
                        showAttachSheet = false; showStickerPicker = true
                    })
                    SettingsTile(Icons.Rounded.LocationOn, "Location Pin", "Share current coordinates", onClick = {
                        onSend("Location shared · Tap to open map", "LOCATION", null, null, false); showAttachSheet = false
                    })
                }
            },
            confirmButton = { TextButton(onClick = { showAttachSheet = false }) { Text(strings.cancel) } },
        )
    }

    if (showStickerPicker) {
        AlertDialog(
            onDismissRequest = { showStickerPicker = false },
            title = { Text("Send Sticker") },
            text = {
                if (stickers.isEmpty()) {
                    Text("No stickers yet. Open Expression Studio in Settings to create custom stickers.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        stickers.chunked(3).take(5).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { s ->
                                    Surface(
                                        onClick = {
                                            onSendSticker(s)
                                            showStickerPicker = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(s.emoji, style = MaterialTheme.typography.headlineSmall)
                                            if (s.caption.isNotBlank()) {
                                                Text(s.caption, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStickerPicker = false }) { Text(strings.cancel) } },
        )
    }

    if (showCreatePoll) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        var allowMultiple by remember { mutableStateOf(false) }
        var isAnonymous by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreatePoll = false },
            title = { Text(strings.createPoll) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Poll Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow multiple answers", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Anonymous votes", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
                    }
                }
            },
            confirmButton = {
                val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotBlank() }
                Button(
                    onClick = {
                        onCreatePoll(question.trim(), opts, allowMultiple, isAnonymous)
                        showCreatePoll = false
                    },
                    enabled = question.isNotBlank() && opts.size >= 2,
                ) { Text("Post Poll") }
            },
            dismissButton = { TextButton(onClick = { showCreatePoll = false }) { Text(strings.cancel) } },
        )
    }

    if (showCreateEvent) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var whenText by remember { mutableStateOf("Tomorrow · 10:00 AM") }
        var location by remember { mutableStateOf("https://digitalchat.local/call/room") }
        var allowPlusOne by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreateEvent = false },
            title = { Text(strings.createEvent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = whenText, onValueChange = { whenText = it }, label = { Text("Date & Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location or Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow +1 guest", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowPlusOne, onCheckedChange = { allowPlusOne = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateEvent(title.trim(), desc.trim(), whenText.trim(), location.trim(), allowPlusOne)
                        showCreateEvent = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateEvent = false }) { Text(strings.cancel) } },
        )
    }

    if (showQuickReplies) {
        AlertDialog(
            onDismissRequest = { showQuickReplies = false },
            title = { Text("Quick Replies (/)") },
            text = {
                if (quickReplies.isEmpty()) {
                    Text("No quick replies saved yet. Create templates inside Settings → Business Tools.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickReplies.forEach { qr ->
                            Surface(
                                onClick = {
                                    val next = qr.content.replace("{{name}}", conversation.title)
                                    draft = next
                                    onDraftChange(next)
                                    showQuickReplies = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(qr.shortcut, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(qr.content, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQuickReplies = false }) { Text(strings.cancel) } },
        )
    }

    if (showAiDialog) {
        val lastMsgs = remember(messages) { messages.takeLast(5).filter { !it.deletedForEveryone } }
        val summaryDraft = remember(lastMsgs) {
            if (lastMsgs.isEmpty()) "No recent messages to summarize."
            else lastMsgs.joinToString("\n") { "• ${it.senderName}: ${it.body.take(80)}" }
        }
        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text("Opt-in Local AI Draft Assistant") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("On-device digest preview (no chat text sent to external clouds):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(summaryDraft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val next = "Summary of recent points:\n$summaryDraft"
                    draft = next
                    onDraftChange(next)
                    showAiDialog = false
                    onShowToast("Draft inserted into composer")
                }) { Text("Insert Draft") }
            },
            dismissButton = { TextButton(onClick = { showAiDialog = false }) { Text(strings.cancel) } },
        )
    }

    menuTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { menuTarget = null },
            title = { Text("Message Actions") },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        listOf("👍", "❤️", "😂", "🔥", "👏").forEach { emoji ->
                            AssistChip(onClick = { onReact(target, emoji); menuTarget = null }, label = { Text(emoji) })
                        }
                    }
                    SettingsTile(Icons.Rounded.Reply, strings.reply, "", onClick = { replyTarget = target; menuTarget = null })
                    if (!target.deletedForEveryone) {
                        SettingsTile(Icons.Rounded.ContentCopy, "Copy Text", "", onClick = {
                            clipboard.setText(AnnotatedString(target.body))
                            onShowToast("Copied to clipboard")
                            menuTarget = null
                        })
                        SettingsTile(Icons.Rounded.Checklist, "Select Multiple", "Bulk copy or delete", onClick = {
                            selectedMessageIds = setOf(target.id)
                            menuTarget = null
                        })
                    }
                    if (target.isOutgoing && !target.deletedForEveryone) {
                        SettingsTile(Icons.Rounded.Edit, strings.edit, "", onClick = { editTarget = target; draft = target.body; menuTarget = null })
                    }
                    SettingsTile(Icons.Rounded.PushPin, if (target.isPinned) "Unpin" else strings.pin, "", onClick = { onPin(target); menuTarget = null })
                    SettingsTile(Icons.Rounded.Star, if (target.isStarred) "Unstar" else strings.star, "", onClick = { onStar(target); menuTarget = null })
                    if (!conversation.isRestricted && !target.isViewOnce && !target.deletedForEveryone) {
                        SettingsTile(Icons.Rounded.Forward, strings.forward, "Choose destination chat", onClick = { forwardTarget = target; menuTarget = null })
                    }
                    if (!conversation.isRestricted) {
                        SettingsTile(Icons.Rounded.Translate, strings.translate, "On-device / opt-in adapter", onClick = { onTranslate(target); menuTarget = null })
                    }
                    if (!target.isOutgoing) {
                        SettingsTile(Icons.Rounded.Flag, strings.report, "Queue moderation report", accent = MaterialTheme.colorScheme.error, onClick = { reportTarget = target; menuTarget = null })
                    }
                    SettingsTile(Icons.Rounded.DeleteOutline, strings.deleteForMe, "", onClick = { onDeleteMe(target.id); menuTarget = null })
                    if (target.isOutgoing && !target.deletedForEveryone) {
                        SettingsTile(Icons.Rounded.DeleteForever, strings.deleteForEveryone, "", accent = MaterialTheme.colorScheme.error, onClick = { onDeleteAll(target.id); menuTarget = null })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { menuTarget = null }) { Text(strings.cancel) } },
        )
    }

    forwardTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            title = { Text("Forward Message To...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val candidates = allConversations.filter { it.id != conversation.id }
                    if (candidates.isEmpty()) {
                        Text("Create another chat first to forward messages.")
                    } else {
                        candidates.take(8).forEach { dest ->
                            Surface(
                                onClick = { onForward(target, dest); forwardTarget = null },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(dest.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { forwardTarget = null }) { Text(strings.cancel) } },
        )
    }

    reportTarget?.let { target ->
        var reason by remember { mutableStateOf("Spam or scam") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    listOf("Spam or scam", "Harassment", "Misinformation", "Unsafe link").forEach { opt ->
                        FilterChip(selected = reason == opt, onClick = { reason = opt }, label = { Text(opt) })
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onReport("MESSAGE", target.senderName, reason); reportTarget = null }) { Text(strings.report) }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text(strings.cancel) } },
        )
    }
}

private fun formatRichText(raw: String): AnnotatedString = buildAnnotatedString {
    val lines = raw.split("\n")
    lines.forEachIndexed { lineIdx, line ->
        if (lineIdx > 0) append("\n")
        val isQuote = line.startsWith("> ")
        val content = if (isQuote) "│ " + line.removePrefix("> ") else line
        var i = 0
        while (i < content.length) {
            val ch = content[i]
            val end = if (ch == '*' || ch == '_' || ch == '~' || ch == '`') content.indexOf(ch, i + 1) else -1
            if (end > i + 1) {
                val segment = content.substring(i + 1, end)
                val style = when (ch) {
                    '*' -> SpanStyle(fontWeight = FontWeight.Bold)
                    '_' -> SpanStyle(fontStyle = FontStyle.Italic)
                    '~' -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                    '`' -> SpanStyle(fontFamily = FontFamily.Monospace, background = Color.Black.copy(alpha = 0.35f))
                    else -> SpanStyle()
                }
                val startPos = length
                append(segment)
                addStyle(style, startPos, length)
                i = end + 1
            } else {
                val startPos = length
                append(ch)
                if (isQuote && i < 2) addStyle(SpanStyle(color = Color(0xFF00D9C0), fontWeight = FontWeight.Bold), startPos, length)
                i++
            }
        }
    }
    val built = this.toAnnotatedString().text
    val mentionRegex = Regex("@[A-Za-z0-9_]+")
    mentionRegex.findAll(built).forEach { m ->
        val isAll = m.value.equals("@all", ignoreCase = true)
        addStyle(
            SpanStyle(
                color = if (isAll) Color(0xFFFBBF24) else Color(0xFF00D9C0),
                fontWeight = FontWeight.Bold,
            ),
            m.range.first,
            m.range.last + 1,
        )
    }
}

@Composable
private fun PollCard(
    poll: PollEntity,
    onVote: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val options = remember(poll.optionsCsv) { poll.optionsCsv.split("|").filter { it.isNotBlank() } }
    val votes = remember(poll.votesCsv, options.size) {
        val parsed = poll.votesCsv.split("|").mapNotNull { it.toIntOrNull() }
        List(options.size) { idx -> parsed.getOrElse(idx) { 0 } }
    }
    val selected = remember(poll.mySelectionsCsv) {
        poll.mySelectionsCsv.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    }
    val totalVotes = votes.sum().coerceAtLeast(1)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(poll.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                if (!poll.isClosed) {
                    TextButton(onClick = onClose) { Text("Close") }
                } else {
                    Text("CLOSED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Text(
                buildString {
                    append(if (poll.allowMultiple) "Multiple choice" else "Single choice")
                    if (poll.isAnonymous) append(" · Anonymous")
                    append(" · ${votes.sum()} votes")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            options.forEachIndexed { idx, label ->
                val count = votes.getOrElse(idx) { 0 }
                val ratio = count.toFloat() / totalVotes.toFloat()
                val isSelected = idx in selected
                Surface(
                    onClick = { if (!poll.isClosed) onVote(idx) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (isSelected) "✓ $label" else label, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            Text("${(ratio * 100).toInt()}% ($count)", style = MaterialTheme.typography.labelSmall)
                        }
                        LinearProgressIndicator(
                            progress = { if (votes.sum() == 0) 0f else ratio },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceMessagePlayer(label: String) {
    var playing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val speeds = listOf(1.0f, 1.5f, 2.0f)
    var speedIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(playing, speedIdx) {
        if (playing) {
            while (playing && progress < 1f) {
                delay((120 / speeds[speedIdx]).toLong())
                progress = (progress + 0.04f).coerceAtMost(1f)
            }
            if (progress >= 1f) {
                playing = false
                progress = 0f
            }
        }
    }

    val bars = remember { listOf(10, 18, 12, 24, 16, 22, 10, 15, 20, 12, 18, 14) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(onClick = { playing = !playing }) {
            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause voice", tint = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            bars.forEachIndexed { idx, h ->
                val filled = idx.toFloat() / bars.size <= progress
                Box(
                    Modifier
                        .width(3.dp)
                        .height(h.dp)
                        .clip(CircleShape)
                        .background(if (filled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f)),
                )
            }
        }
        Surface(
            onClick = { speedIdx = (speedIdx + 1) % speeds.size },
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.16f),
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Text(
                "${speeds[speedIdx]}x",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Text(label.substringAfter("(").substringBefore(")").ifBlank { "0:12" }, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    msg: MessageEntity,
    strings: UiStrings,
    isGroup: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val scamReason = remember(msg.body) { ScamDetector.analyze(msg.body) }
    val alignment = if (msg.isOutgoing) Alignment.End else Alignment.Start
    val bubbleColor = when {
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        msg.isOutgoing -> OutgoingBubbleDark
        else -> IncomingBubbleDark
    }
    val formattedBody = remember(msg.body) { formatRichText(msg.body) }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (msg.isOutgoing) 18.dp else 4.dp,
                bottomEnd = if (msg.isOutgoing) 4.dp else 18.dp,
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isGroup && !msg.isOutgoing) {
                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                if (msg.forwardedFrom != null) {
                    Text("↪ Forwarded", style = MaterialTheme.typography.labelSmall, fontStyle = FontStyle.Italic, color = Color.White.copy(alpha = 0.72f))
                }
                if (msg.replyPreview != null) {
                    Surface(color = Color.Black.copy(alpha = 0.22f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            msg.replyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                when {
                    msg.deletedForEveryone -> Text(msg.body, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    msg.isViewOnce && msg.viewOnceOpened -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Opened view-once media", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    msg.isViewOnce -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LooksOne, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("View-once message (tap to open)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    msg.messageType == "VOICE" -> VoiceMessagePlayer(msg.body)
                    msg.messageType == "STICKER" -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(msg.body.substringBefore(" "), style = MaterialTheme.typography.displayMedium)
                        val cap = msg.body.substringAfter(" ", "")
                        if (cap.isNotBlank()) {
                            Text(cap, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    msg.messageType == "PRODUCT_CARD" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    msg.messageType == "DOCUMENT" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                    msg.messageType == "LOCATION" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFFF87171))
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                    msg.messageType == "EVENT" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                    msg.messageType == "IMAGE" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                    else -> Text(formattedBody, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                }

                msg.translatedText?.let { tr ->
                    Text(tr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                }

                if (scamReason != null) {
                    Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                        Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                            Text(strings.scamWarning, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (msg.isStarred) Icon(Icons.Rounded.Star, contentDescription = "Starred", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(12.dp))
                    if (msg.isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                    if (msg.isEdited) Text("Edited", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    Text(formatTimeShort(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    if (msg.isOutgoing) MessageStatusTick(msg.status, tintOverride = if (msg.status == "READ") MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f))
                }
            }
        }

        if (msg.reactionsCsv.isNotBlank()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                msg.reactionsCsv.split(",").filter { it.contains(":") }.forEach { entry ->
                    val parts = entry.split(":")
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text("${parts[0]} ${parts[1]}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}
