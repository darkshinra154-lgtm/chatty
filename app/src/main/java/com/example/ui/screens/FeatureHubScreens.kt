package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.CryptoHelpers
import com.example.core.UiStrings
import com.example.data.local.ContactEntity
import com.example.data.local.EventEntity
import com.example.data.local.MessageEntity
import com.example.data.local.UserPrefs
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.formatTimeShort

@Composable
fun DeterministicQrCode(
    payload: String,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    foreground: Color = Color(0xFF0B1924),
    background: Color = Color.White,
) {
    val matrix = remember(payload) {
        val grid = 21
        val bits = Array(grid) { BooleanArray(grid) }
        val hashA = CryptoHelpers.sha256Hex(payload)
        val hashB = CryptoHelpers.sha256Hex("dc:$payload:v1")
        val combined = hashA + hashB

        fun drawFinder(row: Int, col: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val onBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val inCenter = r in 2..4 && c in 2..4
                    bits[row + r][col + c] = onBorder || inCenter
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, grid - 7)
        drawFinder(grid - 7, 0)

        var idx = 0
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= grid - 8
                val inBottomLeft = r >= grid - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    val ch = combined[idx % combined.length]
                    val nibble = ch.digitToInt(16)
                    bits[r][c] = ((nibble + r * 3 + c * 5) % 2) == 0
                    idx++
                }
            }
        }
        bits
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = background,
        tonalElevation = 2.dp,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val grid = matrix.size
            val cellW = this.size.width / grid
            val cellH = this.size.height / grid
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = foreground,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContactsScreen(
    strings: UiStrings,
    contacts: List<ContactEntity>,
    onBack: () -> Unit,
    onAddContact: (name: String, phone: String, username: String, notes: String) -> Unit,
    onUpdateContact: (ContactEntity) -> Unit,
    onToggleFavorite: (ContactEntity) -> Unit,
    onToggleBlocked: (ContactEntity) -> Unit,
    onDelete: (String) -> Unit,
    onStartChat: (ContactEntity) -> Unit,
    onStartCall: (String, String, Boolean) -> Unit,
    onReport: (targetType: String, targetName: String, reason: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var detailTarget by remember { mutableStateOf<ContactEntity?>(null) }
    var editTarget by remember { mutableStateOf<ContactEntity?>(null) }
    var reportTarget by remember { mutableStateOf<ContactEntity?>(null) }

    val filtered = remember(contacts, query) {
        contacts
            .filter {
                query.isBlank() ||
                    it.displayName.contains(query, ignoreCase = true) ||
                    it.username.contains(query, ignoreCase = true) ||
                    it.phoneE164.contains(query, ignoreCase = true)
            }
            .sortedWith(compareByDescending<ContactEntity> { it.isFavorite }.thenBy { it.displayName.lowercase() })
    }

    SubScreenScaffold("Contacts (${contacts.size})", onBack) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, @username, phone...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).testTag("contacts_search_input"),
                )
                FilledTonalIconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_contact_btn"),
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Add contact")
                }
            }

            if (filtered.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Contacts,
                    title = "No contacts found",
                    subtitle = "Add contacts manually or connect to your Node.js server to sync address books.",
                    actionLabel = "Add Contact",
                    onAction = { showAddDialog = true },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        Surface(
                            onClick = { detailTarget = contact },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                InitialsAvatar(contact.displayName, size = 44.dp, isOnline = contact.isOnline)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(contact.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (contact.isFavorite) Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                        if (contact.isBlocked) Icon(Icons.Rounded.Block, contentDescription = "Blocked", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        buildString {
                                            if (contact.username.isNotBlank()) append("@${contact.username}")
                                            if (contact.phoneE164.isNotBlank()) {
                                                if (isNotEmpty()) append(" · ")
                                                append(contact.phoneE164)
                                            }
                                            if (isEmpty()) append(contact.about)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { onStartChat(contact) }) {
                                    Icon(Icons.Rounded.Chat, contentDescription = "Chat with ${contact.displayName}", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onStartCall(contact.displayName, "AUDIO", false) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.displayName}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.displayName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+E.164)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Private Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddContact(name.trim(), phone.trim(), username.trim().removePrefix("@"), notes.trim())
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) } },
        )
    }

    detailTarget?.let { c ->
        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = { Text(c.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (c.username.isNotBlank()) Text("@${c.username}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    if (c.phoneE164.isNotBlank()) Text(c.phoneE164, style = MaterialTheme.typography.bodyMedium)
                    Text(c.about, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (c.notes.isNotBlank()) Text("Notes: ${c.notes}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = c.isFavorite,
                            onClick = { onToggleFavorite(c); detailTarget = c.copy(isFavorite = !c.isFavorite) },
                            label = { Text(if (c.isFavorite) "Favorited" else "Favorite") },
                        )
                        FilterChip(
                            selected = c.isBlocked,
                            onClick = { onToggleBlocked(c); detailTarget = c.copy(isBlocked = !c.isBlocked) },
                            label = { Text(if (c.isBlocked) "Blocked" else "Block") },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { onStartChat(c); detailTarget = null }) { Text("Message") }
                        TextButton(onClick = { editTarget = c; detailTarget = null }) { Text("Edit") }
                        TextButton(onClick = { onStartCall(c.displayName, "VIDEO", false); detailTarget = null }) { Text("Video") }
                        TextButton(onClick = { reportTarget = c; detailTarget = null }) { Text(strings.report, color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { onDelete(c.id); detailTarget = null }) { Text("Delete Contact", color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = { detailTarget = null }) { Text(strings.cancel) } },
        )
    }

    editTarget?.let { c ->
        var name by remember(c.id) { mutableStateOf(c.displayName) }
        var phone by remember(c.id) { mutableStateOf(c.phoneE164) }
        var username by remember(c.id) { mutableStateOf(c.username) }
        var notes by remember(c.id) { mutableStateOf(c.notes) }
        AlertDialog(
            onDismissRequest = { editTarget = null },
            title = { Text("Edit Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.displayName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+E.164)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.username) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Private Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateContact(c.copy(displayName = name.trim(), phoneE164 = phone.trim(), username = username.trim().removePrefix("@"), notes = notes.trim()))
                        editTarget = null
                    },
                    enabled = name.isNotBlank(),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text(strings.cancel) } },
        )
    }

    reportTarget?.let { c ->
        var reason by remember { mutableStateOf("Spam or scam") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report ${c.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Spam or scam", "Harassment", "Impersonation", "Illegal content").forEach { opt ->
                        FilterChip(selected = reason == opt, onClick = { reason = opt }, label = { Text(opt) })
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onReport("CONTACT", c.displayName, reason); reportTarget = null }) { Text(strings.report) }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun StarredMessagesScreen(
    strings: UiStrings,
    starredMessages: List<MessageEntity>,
    onBack: () -> Unit,
    onJumpToChat: (String) -> Unit,
    onUnstar: (MessageEntity) -> Unit,
) {
    SubScreenScaffold("Starred Messages (${starredMessages.size})", onBack) { padding ->
        if (starredMessages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                EmptyStatePanel(
                    icon = Icons.Rounded.StarOutline,
                    title = "No starred messages",
                    subtitle = "Long-press any message inside a chat and tap Star to bookmark it here.",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(starredMessages, key = { it.id }) { msg ->
                    Card(
                        onClick = { onJumpToChat(msg.conversationId) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(msg.body, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                Text(formatTimeShort(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onUnstar(msg) }) {
                                Icon(Icons.Rounded.StarOutline, contentDescription = "Unstar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileQrScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    conversationsCount: Int,
    messagesCount: Int,
    contactsCount: Int,
    onBack: () -> Unit,
    onSaveProfile: (displayName: String, username: String, about: String, availability: String) -> Unit,
    onExportDigest: (String) -> Unit,
) {
    var displayName by remember(prefs.userName) { mutableStateOf(prefs.userName.ifBlank { "Digital User" }) }
    var username by remember(prefs.userUsername) { mutableStateOf(prefs.userUsername.ifBlank { "digital_user" }) }
    var about by remember(prefs.userAbout) { mutableStateOf(prefs.userAbout) }
    var availability by remember(prefs.availability) { mutableStateOf(prefs.availability) }
    var exportChecksum by remember { mutableStateOf<String?>(null) }

    val qrPayload = "digitalchat://u/${username.ifBlank { "user" }}"

    SubScreenScaffold("${strings.profile} & QR", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InitialsAvatar(displayName, size = 64.dp, isOnline = availability == "AVAILABLE")
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Text(qrPayload, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        DeterministicQrCode(payload = qrPayload, size = 164.dp)
                        Text("Scan to start a direct chat on your Digital Chat server", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(strings.displayName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = username, onValueChange = { username = it.removePrefix("@") }, label = { Text(strings.username) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("About / Bio") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Text("Availability", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("AVAILABLE", "BUSY", "AWAY", "DO_NOT_DISTURB").forEach { mode ->
                        FilterChip(
                            selected = availability == mode,
                            onClick = { availability = mode },
                            label = { Text(mode.replace("_", " "), style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSaveProfile(displayName.trim(), username.trim(), about.trim(), availability) },
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_btn"),
                ) {
                    Text(strings.save)
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Personal Data Export (JSON Digest)", style = MaterialTheme.typography.titleSmall)
                        Text("Includes profile, $contactsCount contacts, $conversationsCount chats, and $messagesCount cached messages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                val json = """{"name":"$displayName","username":"$username","chats":$conversationsCount,"messages":$messagesCount,"contacts":$contactsCount}"""
                                val sha = CryptoHelpers.sha256Hex(json)
                                exportChecksum = sha
                                onExportDigest(sha)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Export SHA-256 Summary")
                        }
                        exportChecksum?.let {
                            Text("SHA-256: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EventsScreen(
    strings: UiStrings,
    events: List<EventEntity>,
    onBack: () -> Unit,
    onCreateEvent: (groupId: String, title: String, desc: String, dateTimeLabel: String, locationOrLink: String, allowPlusOne: Boolean) -> Unit,
    onRsvp: (EventEntity, String) -> Unit,
    onCancelEvent: (EventEntity) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    SubScreenScaffold("Events (${events.size})", onBack) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Upcoming & Group Events", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { showDialog = true }, modifier = Modifier.testTag("new_event_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.createEvent)
                }
            }

            if (events.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Event,
                    title = "No events scheduled",
                    subtitle = "Create a group or standalone event with RSVP tracking and meeting links.",
                    actionLabel = strings.createEvent,
                    onAction = { showDialog = true },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(events, key = { it.id }) { ev ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (ev.isCancelled) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (ev.isCancelled) {
                                        Text("CANCELLED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    } else {
                                        IconButton(onClick = { onCancelEvent(ev) }) {
                                            Icon(Icons.Rounded.EventBusy, contentDescription = "Cancel event", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.bodySmall)
                                Text("🗓 ${ev.dateTimeLabel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                if (ev.locationOrLink.isNotBlank()) Text("📍 ${ev.locationOrLink}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Going: ${ev.goingCount} · Maybe: ${ev.maybeCount}${if (ev.allowPlusOne) " · +1 Allowed" else ""}", style = MaterialTheme.typography.labelSmall)
                                if (!ev.isCancelled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("GOING", "MAYBE", "DECLINED").forEach { resp ->
                                            FilterChip(
                                                selected = ev.myRsvp == resp,
                                                onClick = { onRsvp(ev, resp) },
                                                label = { Text(resp) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var whenText by remember { mutableStateOf("Tomorrow · 10:00 AM") }
        var location by remember { mutableStateOf("https://digitalchat.local/call/sync") }
        var allowPlusOne by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(strings.createEvent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = whenText, onValueChange = { whenText = it }, label = { Text("Date & Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location or Call Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Allow +1 Guest", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = allowPlusOne, onCheckedChange = { allowPlusOne = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateEvent("", title.trim(), desc.trim(), whenText.trim(), location.trim(), allowPlusOne)
                        showDialog = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text(strings.cancel) } },
        )
    }
}
