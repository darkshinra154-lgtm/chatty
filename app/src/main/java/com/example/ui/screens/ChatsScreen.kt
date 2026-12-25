package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.repository.ServerStatus
import com.example.ui.components.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    strings: UiStrings,
    conversations: List<ConversationEntity>,
    allMessages: List<MessageEntity>,
    drafts: Map<String, String>,
    selectedFilter: String,
    searchQuery: String,
    serverStatus: ServerStatus,
    compactDensity: Boolean,
    chatLockEnabled: Boolean,
    customFolderName: String,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    onCreateChat: (title: String, subtitle: String, isGroup: Boolean, isWork: Boolean) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onToggleArchive: (ConversationEntity) -> Unit,
    onToggleFavorite: (ConversationEntity) -> Unit,
    onToggleMute: (ConversationEntity) -> Unit,
    onToggleLock: (ConversationEntity) -> Unit,
    onMarkUnread: (ConversationEntity) -> Unit,
    onBulkArchive: (Set<String>) -> Unit,
    onBulkMute: (Set<String>) -> Unit,
    onBulkDelete: (Set<String>) -> Unit,
    onDelete: (String) -> Unit,
    onOpenServerSettings: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenStarred: () -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var searchScope by remember { mutableStateOf("ALL") } // ALL, TEXT, MEDIA, DOCS, LINKS, VOICE, STARRED
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var lockedUnlocked by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var lockPinInput by remember { mutableStateOf("") }
    var confirmBulkDelete by remember { mutableStateOf(false) }

    val inSelectionMode = selectedIds.isNotEmpty()

    val filtered = remember(conversations, selectedFilter, searchQuery, lockedUnlocked, chatLockEnabled) {
        conversations.filter { c ->
            val matchesFilter = when (selectedFilter) {
                "UNREAD" -> c.unreadCount > 0 && !c.isArchived
                "FAVORITES" -> c.isFavorite
                "GROUPS" -> c.type == "GROUP" && !c.isArchived
                "ARCHIVED" -> c.isArchived
                "WORK" -> c.isWork && !c.isArchived
                "CUSTOM" -> (c.isFavorite || c.isWork) && !c.isArchived
                "LOCKED" -> c.isLocked && (!chatLockEnabled || lockedUnlocked)
                else -> !c.isArchived && !c.isLocked
            }
            val matchesQuery = searchQuery.isBlank() ||
                c.title.contains(searchQuery, ignoreCase = true) ||
                c.lastMessagePreview.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val globalMessageHits = remember(allMessages, searchQuery, searchScope) {
        if (searchQuery.isBlank() && searchScope == "ALL") emptyList()
        else {
            allMessages.filter { m ->
                if (m.deletedForEveryone) return@filter false
                val matchesScope = when (searchScope) {
                    "TEXT" -> m.messageType == "TEXT"
                    "MEDIA" -> m.messageType == "IMAGE" || m.messageType == "VIDEO"
                    "DOCS" -> m.messageType == "DOCUMENT"
                    "LINKS" -> m.body.contains("http://", true) || m.body.contains("https://", true) || m.messageType == "LINK"
                    "VOICE" -> m.messageType == "VOICE"
                    "STARRED" -> m.isStarred
                    else -> true
                }
                val matchesQ = searchQuery.isBlank() ||
                    m.body.contains(searchQuery, ignoreCase = true) ||
                    m.senderName.contains(searchQuery, ignoreCase = true)
                matchesScope && matchesQ
            }.take(25)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (!inSelectionMode) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("new_chat_fab"),
                    icon = { Icon(Icons.Rounded.AddComment, contentDescription = strings.newChat) },
                    text = { Text(strings.newChat) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (inSelectionMode) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear selection")
                        }
                        Text("${selectedIds.size} selected", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onBulkMute(selectedIds); selectedIds = emptySet() }) {
                            Icon(Icons.Rounded.NotificationsOff, contentDescription = "Mute selected")
                        }
                        IconButton(onClick = { onBulkArchive(selectedIds); selectedIds = emptySet() }) {
                            Icon(Icons.Rounded.Archive, contentDescription = "Archive selected")
                        }
                        IconButton(onClick = { confirmBulkDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row {
                        IconButton(onClick = onOpenStarred) {
                            Icon(Icons.Rounded.StarOutline, contentDescription = "Starred messages")
                        }
                        IconButton(onClick = onOpenContacts) {
                            Icon(Icons.Rounded.Contacts, contentDescription = "Contacts")
                        }
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(Icons.Rounded.GroupAdd, contentDescription = strings.newGroup)
                        }
                        IconButton(onClick = onOpenServerSettings) {
                            Icon(Icons.Rounded.Dns, contentDescription = strings.serverConnection)
                        }
                    }
                }
            }

            ServerStatusBanner(
                status = serverStatus,
                connectedText = strings.connectedBanner,
                offlineText = strings.offlineBanner,
                onClick = onOpenServerSettings,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty() || searchScope != "ALL") {
                        IconButton(onClick = { onSearchChange(""); searchScope = "ALL" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("chat_search_input"),
            )

            if (searchQuery.isNotBlank() || searchScope != "ALL") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("ALL", "TEXT", "MEDIA", "DOCS", "LINKS", "VOICE", "STARRED").forEach { sc ->
                        FilterChip(
                            selected = searchScope == sc,
                            onClick = { searchScope = sc },
                            label = { Text(sc, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            val filters = listOf(
                "ALL" to strings.all,
                "UNREAD" to strings.unread,
                "FAVORITES" to strings.favorites,
                "GROUPS" to strings.groups,
                "WORK" to strings.work,
                "CUSTOM" to customFolderName,
                "ARCHIVED" to strings.archived,
                "LOCKED" to strings.locked,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = {
                            if (key == "LOCKED" && chatLockEnabled && !lockedUnlocked) {
                                showLockDialog = true
                            } else {
                                onFilterChange(key)
                            }
                        },
                        label = { Text(label) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
            ) {
                if (globalMessageHits.isNotEmpty()) {
                    item {
                        Text(
                            "Message Matches (${globalMessageHits.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    items(globalMessageHits, key = { "hit_${it.id}" }) { hit ->
                        val convTitle = conversations.firstOrNull { it.id == hit.conversationId }?.title ?: "Chat"
                        Surface(
                            onClick = { onOpenConversation(hit.conversationId) },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("$convTitle · ${hit.messageType}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(formatTimeShort(hit.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(hit.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    item { HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 16.dp)) }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Forum,
                            title = if (selectedFilter == "LOCKED" && chatLockEnabled && !lockedUnlocked) "Locked Folder Protected" else strings.noChatsYet,
                            subtitle = strings.startConversationTip,
                            actionLabel = strings.newChat,
                            onAction = { showCreateDialog = true },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { conv ->
                        val isSelected = conv.id in selectedIds
                        ConversationRow(
                            conv = conv,
                            draftText = drafts[conv.id],
                            compact = compactDensity,
                            isSelected = isSelected,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedIds = if (isSelected) selectedIds - conv.id else selectedIds + conv.id
                                } else {
                                    onOpenConversation(conv.id)
                                }
                            },
                            onLongClick = {
                                if (inSelectionMode) {
                                    selectedIds = if (isSelected) selectedIds - conv.id else selectedIds + conv.id
                                } else {
                                    actionTarget = conv
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateConversationDialog(
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, sub, isGroup, isWork ->
                onCreateChat(title, sub, isGroup, isWork)
                showCreateDialog = false
            },
        )
    }

    if (showLockDialog) {
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text("Unlock Locked Chats") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter any 4-digit passcode (demo local gate; pair with BiometricPrompt on physical devices).", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = lockPinInput,
                        onValueChange = { if (it.length <= 6) lockPinInput = it },
                        label = { Text("Passcode") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        lockedUnlocked = true
                        onFilterChange("LOCKED")
                        lockPinInput = ""
                        showLockDialog = false
                    },
                    enabled = lockPinInput.length >= 4,
                ) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { showLockDialog = false }) { Text(strings.cancel) } },
        )
    }

    if (confirmBulkDelete) {
        AlertDialog(
            onDismissRequest = { confirmBulkDelete = false },
            title = { Text("Delete ${selectedIds.size} Chats?") },
            text = { Text("This removes the selected conversations and their local cached messages.") },
            confirmButton = {
                Button(
                    onClick = {
                        onBulkDelete(selectedIds)
                        selectedIds = emptySet()
                        confirmBulkDelete = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmBulkDelete = false }) { Text(strings.cancel) } },
        )
    }

    actionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text(target.title) },
            text = {
                Column {
                    SettingsTile(Icons.Rounded.Checklist, "Select Multiple Chats", "Enable bulk actions", onClick = { selectedIds = setOf(target.id); actionTarget = null })
                    SettingsTile(Icons.Rounded.MarkChatUnread, "Mark as Unread", "", onClick = { onMarkUnread(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.PushPin, if (target.isPinned) "Unpin" else "Pin chat", "", onClick = { onTogglePin(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.Star, if (target.isFavorite) "Remove favorite" else "Add to favorites", "", onClick = { onToggleFavorite(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.Archive, if (target.isArchived) "Unarchive" else "Archive", "", onClick = { onToggleArchive(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.NotificationsOff, if (target.isMuted) "Unmute" else "Mute notifications", "", onClick = { onToggleMute(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.Lock, if (target.isLocked) "Unlock chat" else "Lock chat", "", onClick = { onToggleLock(target); actionTarget = null })
                    SettingsTile(Icons.Rounded.Delete, "Delete conversation", "", accent = MaterialTheme.colorScheme.error, onClick = { onDelete(target.id); actionTarget = null })
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTarget = null }) { Text(strings.cancel) }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conv: ConversationEntity,
    draftText: String?,
    compact: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (compact) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InitialsAvatar(
                name = conv.title,
                size = if (compact) 42.dp else 50.dp,
                hasStatusRing = conv.hasActiveStatus,
                isOnline = conv.isOnline,
                isGroup = conv.type == "GROUP",
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = conv.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (conv.isLocked) Icon(Icons.Rounded.Lock, contentDescription = "Locked", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.tertiary)
                        if (conv.isRestricted) Icon(Icons.Rounded.Shield, contentDescription = "Restricted", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        if (isSelected) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = formatTimeShort(conv.lastMessageTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (conv.unreadCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!draftText.isNullOrBlank()) {
                        Text("Draft: $draftText", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    } else {
                        MessageStatusTick(conv.lastMessageStatus)
                        Text(
                            text = conv.lastMessagePreview.ifBlank { conv.subtitle },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (conv.isMuted) Icon(Icons.Rounded.VolumeOff, contentDescription = "Muted", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (conv.isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    if (conv.unreadCount > 0) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                            Text(
                                "${conv.unreadCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateConversationDialog(
    strings: UiStrings,
    onDismiss: () -> Unit,
    onCreate: (String, String, Boolean, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var isGroup by remember { mutableStateOf(false) }
    var isWork by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGroup) strings.newGroup else strings.newChat) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isGroup, onClick = { isGroup = false }, label = { Text("Direct") })
                    FilterChip(selected = isGroup, onClick = { isGroup = true }, label = { Text("Group") })
                    FilterChip(selected = isWork, onClick = { isWork = !isWork }, label = { Text(strings.work) })
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGroup) "Group Name" else "Contact Name / @username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_chat_title_input"),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(if (isGroup) "Description" else "Phone / Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, subtitle, isGroup, isWork) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_chat_confirm_btn"),
            ) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
    )
}
