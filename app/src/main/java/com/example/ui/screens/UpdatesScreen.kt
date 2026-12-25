package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.ChannelEntity
import com.example.data.local.ChannelPostEntity
import com.example.data.local.CommunityEntity
import com.example.data.local.StatusEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.formatTimeShort
import kotlinx.coroutines.delay

@Composable
fun UpdatesScreen(
    strings: UiStrings,
    statuses: List<StatusEntity>,
    channels: List<ChannelEntity>,
    channelPosts: List<ChannelPostEntity>,
    communities: List<CommunityEntity>,
    lastStatusAudience: String,
    onAddStatus: (body: String, bgHex: String, audience: String) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onViewStatus: (String) -> Unit,
    onMuteStatus: (StatusEntity) -> Unit,
    onReplyStatus: (StatusEntity, String) -> Unit,
    onAddChannel: (name: String, category: String, description: String) -> Unit,
    onSelectChannel: (String?) -> Unit,
    onToggleFollow: (ChannelEntity) -> Unit,
    onToggleChannelMute: (ChannelEntity) -> Unit,
    onAddChannelPost: (channelId: String, postType: String, body: String) -> Unit,
    onReactChannelPost: (ChannelPostEntity, String) -> Unit,
    onPinChannelPost: (ChannelPostEntity) -> Unit,
    onDeleteChannelPost: (String) -> Unit,
    onAddCommunity: (name: String, description: String, subGroups: String) -> Unit,
    onUpdateCommunityAnnouncement: (String, String) -> Unit,
    onUpdateCommunitySubGroups: (String, String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    var showStatusDialog by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }
    var showCommunityDialog by remember { mutableStateOf(false) }
    var viewingStatusIndex by remember { mutableStateOf<Int?>(null) }
    var activeChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var activeCommunity by remember { mutableStateOf<CommunityEntity?>(null) }

    val activeStatuses = remember(statuses) { statuses.filter { !it.isMuted } }
    val mutedStatuses = remember(statuses) { statuses.filter { it.isMuted } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.updates, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Row {
                    IconButton(onClick = { showStatusDialog = true }, modifier = Modifier.testTag("add_status_btn")) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.addStatus)
                    }
                    IconButton(onClick = { showChannelDialog = true }) {
                        Icon(Icons.Rounded.Campaign, contentDescription = "Create channel")
                    }
                }
            }
        }

        // 24h Statuses Reel
        item {
            Text(strings.statuses, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(8.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Card(
                        onClick = { showStatusDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.width(108.dp).height(148.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = strings.addStatus, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(strings.addStatus, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                items(activeStatuses.size, key = { activeStatuses[it].id }) { idx ->
                    val status = activeStatuses[idx]
                    val cardColor = parseHexColor(status.bgColorHex, MaterialTheme.colorScheme.primaryContainer)
                    Card(
                        onClick = {
                            viewingStatusIndex = idx
                            onViewStatus(status.id)
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        modifier = Modifier.width(116.dp).height(148.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(status.audience, style = MaterialTheme.typography.labelSmall, color = Color(0xFF00D9C0))
                            Text(status.body, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = Color.White)
                            Text("${status.authorName} · ${status.viewsCount}👁", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                }
            }
            if (mutedStatuses.isNotEmpty()) {
                Text(
                    "Muted (${mutedStatuses.size}): ${mutedStatuses.joinToString { it.authorName }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable {
                        onMuteStatus(mutedStatuses.first())
                        onShowToast("Unmuted ${mutedStatuses.first().authorName}")
                    },
                )
            }
        }

        // Channels Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.channels, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showChannelDialog = true }) { Text("+ Create") }
            }
        }
        if (channels.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Campaign,
                    title = "No channels yet",
                    subtitle = "Create public or private broadcast channels. Follower phone numbers stay hidden.",
                    actionLabel = "Create Channel",
                    onAction = { showChannelDialog = true },
                )
            }
        } else {
            items(channels, key = { it.id }) { ch ->
                Card(
                    onClick = {
                        activeChannel = ch
                        onSelectChannel(ch.id)
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InitialsAvatar(ch.name, size = 44.dp, isGroup = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ch.name, style = MaterialTheme.typography.titleSmall)
                                if (ch.isMuted) Icon(Icons.Rounded.VolumeOff, contentDescription = "Muted", modifier = Modifier.size(14.dp))
                            }
                            Text("${ch.category} · ${ch.followersCount} followers · Tap for feed & analytics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ch.latestPost.isNotBlank()) {
                                Text(ch.latestPost, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                        FilledTonalButton(onClick = { onToggleFollow(ch) }) {
                            Text(if (ch.isFollowing) "Following" else "Follow")
                        }
                    }
                }
            }
        }

        // Communities Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.communities, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showCommunityDialog = true }) { Text("+ Create") }
            }
        }
        if (communities.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Groups,
                    title = "No communities yet",
                    subtitle = "Organize Announcement Groups and topic sub-groups under one hub.",
                    actionLabel = "Create Community",
                    onAction = { showCommunityDialog = true },
                )
            }
        } else {
            items(communities, key = { it.id }) { comm ->
                Card(
                    onClick = { activeCommunity = comm },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(comm.name, style = MaterialTheme.typography.titleMedium)
                        Text(comm.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Sub-groups: ${comm.subGroupsCsv}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("📢 ${comm.latestAnnouncement}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    // Full interactive Status Viewer with progress bar, prev/next, pause, mute, reactions & private reply
    viewingStatusIndex?.let { startIdx ->
        val currentIdx = startIdx.coerceIn(0, (activeStatuses.size - 1).coerceAtLeast(0))
        val st = activeStatuses.getOrNull(currentIdx)
        if (st == null) {
            viewingStatusIndex = null
        } else {
            var paused by remember(st.id) { mutableStateOf(false) }
            var progress by remember(st.id) { mutableFloatStateOf(0f) }
            var replyText by remember(st.id) { mutableStateOf("") }
            val bg = parseHexColor(st.bgColorHex, Color(0xFF0B2938))

            LaunchedEffect(st.id, paused) {
                if (!paused) {
                    while (progress < 1f && !paused) {
                        delay(100)
                        progress = (progress + 0.02f).coerceAtMost(1f)
                    }
                    if (progress >= 1f && !paused) {
                        if (currentIdx + 1 < activeStatuses.size) {
                            viewingStatusIndex = currentIdx + 1
                            onViewStatus(activeStatuses[currentIdx + 1].id)
                        } else {
                            viewingStatusIndex = null
                        }
                    }
                }
            }

            AlertDialog(
                onDismissRequest = { viewingStatusIndex = null },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${st.authorName} · ${formatTimeShort(st.createdAt)}", style = MaterialTheme.typography.titleSmall)
                            Row {
                                IconButton(onClick = { paused = !paused }) {
                                    Icon(if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = "Pause/Resume")
                                }
                                if (!st.isMine) {
                                    IconButton(onClick = { onMuteStatus(st); viewingStatusIndex = null; onShowToast("Muted ${st.authorName}") }) {
                                        Icon(Icons.Rounded.VolumeOff, contentDescription = "Mute author")
                                    }
                                }
                            }
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(168.dp).clip(RoundedCornerShape(16.dp)).background(bg).padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(st.body, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Audience: ${st.audience} · Views: ${st.viewsCount}", style = MaterialTheme.typography.labelSmall)
                            Row {
                                if (currentIdx > 0) {
                                    TextButton(onClick = { viewingStatusIndex = currentIdx - 1 }) { Text("Prev") }
                                }
                                if (currentIdx + 1 < activeStatuses.size) {
                                    TextButton(onClick = {
                                        viewingStatusIndex = currentIdx + 1
                                        onViewStatus(activeStatuses[currentIdx + 1].id)
                                    }) { Text("Next") }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("❤️", "🔥", "👏", "😂").forEach { em ->
                                AssistChip(onClick = {
                                    onReplyStatus(st, "Reacted $em to your status")
                                    viewingStatusIndex = null
                                }, label = { Text(em) })
                            }
                        }
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            label = { Text("Reply privately...") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (replyText.isNotBlank()) {
                                            onReplyStatus(st, replyText)
                                            replyText = ""
                                            viewingStatusIndex = null
                                        }
                                    },
                                ) { Icon(Icons.Rounded.Send, contentDescription = "Send reply") }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { viewingStatusIndex = null }) { Text("Close") } },
                dismissButton = {
                    if (st.isMine) {
                        TextButton(onClick = { onDeleteStatus(st.id); viewingStatusIndex = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                    }
                },
            )
        }
    }

    // Channel Feed, Reactions & Analytics Dialog
    activeChannel?.let { ch ->
        var newPost by remember(ch.id) { mutableStateOf("") }
        var postType by remember(ch.id) { mutableStateOf("TEXT") }
        val totalViews = remember(channelPosts) { channelPosts.sumOf { it.viewsCount } }
        AlertDialog(
            onDismissRequest = { activeChannel = null; onSelectChannel(null) },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleMedium)
                        Text("${ch.followersCount} followers · ${channelPosts.size} posts · $totalViews views", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        onToggleChannelMute(ch)
                        activeChannel = ch.copy(isMuted = !ch.isMuted)
                    }) {
                        Icon(if (ch.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = "Mute channel")
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            DeterministicQrCode(payload = "digitalchat://ch/${ch.slug}", size = 64.dp)
                            Column {
                                Text("Channel Analytics & Share", style = MaterialTheme.typography.labelLarge)
                                Text("digitalchat://ch/${ch.slug}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text("Follower phones hidden by design", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TEXT", "LINK", "ANNOUNCEMENT").forEach { t ->
                            FilterChip(selected = postType == t, onClick = { postType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = newPost,
                        onValueChange = { newPost = it },
                        label = { Text("Publish post to followers...") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onAddChannelPost(ch.id, postType, newPost)
                            newPost = ""
                        },
                        enabled = newPost.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Publish Post") }
                    HorizontalDivider()
                    channelPosts.take(5).forEach { post ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${if (post.isPinned) "📌 " else ""}${post.postType} · ${post.viewsCount}👁", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Row {
                                        IconButton(onClick = { onPinChannelPost(post) }) { Icon(Icons.Rounded.PushPin, contentDescription = "Pin post", modifier = Modifier.size(16.dp)) }
                                        IconButton(onClick = { onDeleteChannelPost(post.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete post", modifier = Modifier.size(16.dp)) }
                                    }
                                }
                                Text(post.body, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("👍", "❤️", "🔥").forEach { em ->
                                        AssistChip(onClick = { onReactChannelPost(post, em) }, label = { Text(em) })
                                    }
                                    if (post.reactionsCsv.isNotBlank()) {
                                        Text(post.reactionsCsv.replace(":", " "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeChannel = null; onSelectChannel(null) }) { Text("Close") } },
        )
    }

    // Community Hub Dialog
    activeCommunity?.let { comm ->
        var announcement by remember(comm.id) { mutableStateOf("") }
        var newSub by remember(comm.id) { mutableStateOf("") }
        val subs = remember(comm.subGroupsCsv) { comm.subGroupsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() } }
        AlertDialog(
            onDismissRequest = { activeCommunity = null },
            title = { Text(comm.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(comm.description, style = MaterialTheme.typography.bodySmall)
                    Text("📢 ${comm.latestAnnouncement}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("New Announcement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onUpdateCommunityAnnouncement(comm.id, announcement)
                            activeCommunity = comm.copy(latestAnnouncement = announcement.trim())
                            announcement = ""
                            onShowToast("Announcement broadcasted")
                        },
                        enabled = announcement.isNotBlank(),
                    ) { Text("Broadcast Announcement") }
                    HorizontalDivider()
                    Text("Sub-Groups (${subs.size})", style = MaterialTheme.typography.titleSmall)
                    subs.forEach { sg ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("• $sg", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = {
                                val next = subs.filter { it != sg }.joinToString(",")
                                onUpdateCommunitySubGroups(comm.id, next)
                                activeCommunity = comm.copy(subGroupsCsv = next)
                            }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = newSub, onValueChange = { newSub = it }, label = { Text("Add sub-group") }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = {
                            val next = (subs + newSub.trim()).joinToString(",")
                            onUpdateCommunitySubGroups(comm.id, next)
                            activeCommunity = comm.copy(subGroupsCsv = next)
                            newSub = ""
                        }, enabled = newSub.isNotBlank()) { Text("Add") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeCommunity = null }) { Text("Close") } },
        )
    }

    if (showStatusDialog) {
        var text by remember { mutableStateOf("") }
        var audience by remember(lastStatusAudience) { mutableStateOf(lastStatusAudience) }
        var bgHex by remember { mutableStateOf("#0B2938") }
        val colors = listOf("#0B2938", "#104B3E", "#3B1C47", "#5A1F2A", "#1C2E4A")
        AlertDialog(
            onDismissRequest = { showStatusDialog = false },
            title = { Text(strings.addStatus) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Status text") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { hex ->
                            Surface(
                                onClick = { bgHex = hex },
                                shape = CircleShape,
                                color = parseHexColor(hex, Color(0xFF0B2938)),
                                modifier = Modifier.minimumInteractiveComponentSize().size(32.dp),
                                border = if (bgHex == hex) androidx.compose.foundation.BorderStroke(2.dp, Color.White) else null,
                            ) {}
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CONTACTS", "EXCEPT", "ONLY").forEach { a ->
                            FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a) })
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { onAddStatus(text, bgHex, audience); showStatusDialog = false }, enabled = text.isNotBlank()) { Text("Post") } },
            dismissButton = { TextButton(onClick = { showStatusDialog = false }) { Text(strings.cancel) } },
        )
    }

    if (showChannelDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("TECH") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChannelDialog = false },
            title = { Text("Create Channel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAddChannel(name, category, desc); showChannelDialog = false }, enabled = name.isNotBlank()) { Text(strings.save) } },
            dismissButton = { TextButton(onClick = { showChannelDialog = false }) { Text(strings.cancel) } },
        )
    }

    if (showCommunityDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var subs by remember { mutableStateOf("Announcements,General,Support") }
        AlertDialog(
            onDismissRequest = { showCommunityDialog = false },
            title = { Text("Create Community") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Community Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subs, onValueChange = { subs = it }, label = { Text("Sub-groups (comma separated)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { Button(onClick = { onAddCommunity(name, desc, subs); showCommunityDialog = false }, enabled = name.isNotBlank()) { Text(strings.save) } },
            dismissButton = { TextButton(onClick = { showCommunityDialog = false }) { Text(strings.cancel) } },
        )
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)
