package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.CallLogEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.GroupMemberEntity
import com.example.data.repository.GroupPermissionRule
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.viewmodel.ActiveCallState
import java.util.UUID

@Composable
fun CallsScreen(
    strings: UiStrings,
    callLogs: List<CallLogEntity>,
    onStartCall: (String, String, Boolean) -> Unit,
    onDeleteLog: (String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    var showCallDialog by remember { mutableStateOf(false) }
    var showWaitingRoom by remember { mutableStateOf(false) }
    var generatedLink by remember { mutableStateOf<String?>(null) }
    var logFilter by remember { mutableStateOf("ALL") }
    var guestName by remember { mutableStateOf("Guest #1") }

    val filteredLogs = remember(callLogs, logFilter) {
        callLogs.filter { l ->
            when (logFilter) {
                "MISSED" -> l.direction == "MISSED"
                "VIDEO" -> l.callType == "VIDEO"
                "AUDIO" -> l.callType == "AUDIO"
                "GROUP" -> l.isGroup
                else -> true
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(strings.calls, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Row {
                    IconButton(onClick = { showWaitingRoom = true }) {
                        Icon(Icons.Rounded.MeetingRoom, contentDescription = "Waiting room")
                    }
                    IconButton(onClick = { showCallDialog = true }) {
                        Icon(Icons.Rounded.AddIcCall, contentDescription = "New call")
                    }
                }
            }
        }

        item {
            Card(
                onClick = {
                    generatedLink = "https://digitalchat.local/call/${UUID.randomUUID().toString().take(8)}"
                    showWaitingRoom = true
                    onShowToast("WebRTC Call Link generated (waiting room enabled)")
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = strings.callLinks, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.callLinks, style = MaterialTheme.typography.titleSmall)
                        Text(
                            generatedLink ?: "Create shareable WebRTC link with host approval & guest waiting room",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("ALL", "MISSED", "VIDEO", "AUDIO", "GROUP").forEach { f ->
                    FilterChip(
                        selected = logFilter == f,
                        onClick = { logFilter = f },
                        label = { Text(f, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Call,
                    title = "No call history",
                    subtitle = "1:1 & group calls use WebRTC signaling via Node.js + self-hosted coturn STUN/TURN.",
                    actionLabel = "Start Test Call UI",
                    onAction = { showCallDialog = true },
                )
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                Surface(modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InitialsAvatar(log.peerName, size = 44.dp, isGroup = log.isGroup)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.peerName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${log.direction} · ${log.callType} · ${log.durationSeconds}s · ${formatTimeShort(log.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onStartCall(log.peerName, log.callType, log.isGroup) }) {
                            Icon(if (log.callType == "VIDEO") Icons.Rounded.Videocam else Icons.Rounded.Call, contentDescription = "Redial", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showWaitingRoom) {
        val link = generatedLink ?: "https://digitalchat.local/call/room-demo"
        AlertDialog(
            onDismissRequest = { showWaitingRoom = false },
            title = { Text("Call Link & Waiting Room") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeterministicQrCode(payload = link, size = 128.dp)
                    Text(link, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = guestName, onValueChange = { guestName = it }, label = { Text("Guest display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Host approval prevents unknown guests from joining until admitted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    showWaitingRoom = false
                    onStartCall(guestName.ifBlank { "Guest Call" }, "VIDEO", true)
                }) { Text("Admit & Join") }
            },
            dismissButton = { TextButton(onClick = { showWaitingRoom = false }) { Text(strings.cancel) } },
        )
    }

    if (showCallDialog) {
        var peer by remember { mutableStateOf("") }
        var isVideo by remember { mutableStateOf(true) }
        var isGroup by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCallDialog = false },
            title = { Text("Start WebRTC Call") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = peer, onValueChange = { peer = it }, label = { Text("Contact or Group Name") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isVideo, onClick = { isVideo = true }, label = { Text("Video") })
                        FilterChip(selected = !isVideo, onClick = { isVideo = false }, label = { Text("Audio") })
                        FilterChip(selected = isGroup, onClick = { isGroup = !isGroup }, label = { Text("Group") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStartCall(peer.ifBlank { "Team Call" }, if (isVideo) "VIDEO" else "AUDIO", isGroup)
                    showCallDialog = false
                }) { Text("Call") }
            },
            dismissButton = { TextButton(onClick = { showCallDialog = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun ActiveCallScreen(
    call: ActiveCallState,
    onUpdate: ((ActiveCallState) -> ActiveCallState) -> Unit,
    onEnd: () -> Unit,
) {
    BackHandler { onEnd() }
    var elapsedSec by remember(call.startedAt) { mutableIntStateOf(0) }
    var frontCamera by remember { mutableStateOf(true) }
    var reactionBurst by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(call.startedAt) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - call.startedAt) / 1000L).toInt().coerceAtLeast(0)
            kotlinx.coroutines.delay(1000)
        }
    }

    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timerLabel = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A1624), Color(0xFF050B12))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)) {
                Text(
                    "WebRTC Signaling Ready · ${call.callType} · $timerLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
            InitialsAvatar(call.peerName, size = 104.dp, isGroup = call.isGroup)
            Spacer(Modifier.height(18.dp))
            Text(call.peerName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(
                buildString {
                    if (call.isScreenSharing) append("Screen sharing active · ")
                    if (call.isHandRaised) append("✋ Hand raised · ")
                    append(if (frontCamera) "Front cam" else "Rear cam")
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            reactionBurst?.let { emoji ->
                Spacer(Modifier.height(14.dp))
                Text(emoji, style = MaterialTheme.typography.displayMedium)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("👏", "❤️", "👍", "😂", "🔥").forEach { em ->
                    AssistChip(onClick = { reactionBurst = em }, label = { Text(em) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CallControlBtn(
                    icon = if (call.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    label = "Mute",
                    active = call.isMuted,
                    onClick = { onUpdate { it.copy(isMuted = !it.isMuted) } },
                )
                CallControlBtn(
                    icon = if (call.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    label = "Cam",
                    active = !call.isCameraOn,
                    onClick = { onUpdate { it.copy(isCameraOn = !it.isCameraOn) } },
                )
                CallControlBtn(
                    icon = Icons.Rounded.FlipCameraAndroid,
                    label = "Flip",
                    active = !frontCamera,
                    onClick = { frontCamera = !frontCamera },
                )
                CallControlBtn(
                    icon = Icons.Rounded.VolumeUp,
                    label = "Speaker",
                    active = call.isSpeaker,
                    onClick = { onUpdate { it.copy(isSpeaker = !it.isSpeaker) } },
                )
                CallControlBtn(
                    icon = Icons.Rounded.ScreenShare,
                    label = "Share",
                    active = call.isScreenSharing,
                    onClick = { onUpdate { it.copy(isScreenSharing = !it.isScreenSharing) } },
                )
                CallControlBtn(
                    icon = Icons.Rounded.PanTool,
                    label = "Raise",
                    active = call.isHandRaised,
                    onClick = { onUpdate { it.copy(isHandRaised = !it.isHandRaised) } },
                )
            }
            FloatingActionButton(
                onClick = onEnd,
                containerColor = CoralDanger,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(64.dp),
            ) {
                Icon(Icons.Rounded.CallEnd, contentDescription = "End call", modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun CallControlBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)),
        ) {
            Icon(icon, contentDescription = label, tint = if (active) Color(0xFF04201C) else Color.White)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoScreen(
    strings: UiStrings,
    languageCode: String,
    conversation: ConversationEntity,
    permissions: List<GroupPermissionRule>,
    members: List<GroupMemberEntity>,
    onBack: () -> Unit,
    onUpdatePermission: (String, String) -> Unit,
    onAddMember: (name: String, role: String, tag: String) -> Unit,
    onUpdateMember: (GroupMemberEntity) -> Unit,
    onRemoveMember: (String) -> Unit,
) {
    BackHandler { onBack() }
    val scopes = listOf("ALL", "MODERATORS", "ADMINS", "OWNER", "NOBODY")
    val roles = listOf("OWNER", "ADMIN", "MODERATOR", "MEMBER", "RESTRICTED")
    var showAddMember by remember { mutableStateOf(false) }
    var tagTarget by remember { mutableStateOf<GroupMemberEntity?>(null) }

    val joinedMembers = remember(members) { members.filter { it.joinStatus == "JOINED" } }
    val pendingMembers = remember(members) { members.filter { it.joinStatus == "PENDING" } }
    val inviteUrl = "https://digitalchat.local/join/${conversation.inviteCode.ifBlank { conversation.id.take(8) }}"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.groupPermissions) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddMember = true }) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Add member")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(conversation.title, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Role: ${conversation.myRole} · Members: ${joinedMembers.size.coerceAtLeast(conversation.memberCount)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text("${strings.inviteLink}:\n$inviteUrl", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Every rule below is mirrored and enforced on the Node.js PostgreSQL backend API.",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                            )
                        }
                        DeterministicQrCode(payload = inviteUrl, size = 96.dp)
                    }
                }
            }

            if (pendingMembers.isNotEmpty()) {
                item {
                    Text("Pending Join Requests (${pendingMembers.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                }
                items(pendingMembers, key = { it.id }) { req ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InitialsAvatar(req.displayName, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("Requested to join", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onUpdateMember(req.copy(joinStatus = "JOINED")) }) {
                                Text("Approve", color = EmeraldSuccess)
                            }
                            TextButton(onClick = { onRemoveMember(req.id) }) {
                                Text("Reject", color = CoralDanger)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Members & Tags (${joinedMembers.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddMember = true }) { Text("+ Add Member") }
                }
            }

            if (joinedMembers.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text("No member records yet. Tap + Add Member to assign roles and custom member tags.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                    }
                }
            } else {
                items(joinedMembers, key = { it.id }) { member ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            InitialsAvatar(member.displayName, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (member.customTag.isNotBlank()) "Tag: ${member.customTag}" else "Tap tag icon to assign label",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (member.customTag.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            val nextRole = roles[(roles.indexOf(member.role) + 1) % roles.size]
                            FilterChip(
                                selected = member.role != "MEMBER",
                                onClick = { onUpdateMember(member.copy(role = nextRole)) },
                                label = { Text(member.role, style = MaterialTheme.typography.labelSmall) },
                            )
                            IconButton(onClick = { tagTarget = member }) {
                                Icon(Icons.Rounded.Label, contentDescription = "Edit tag")
                            }
                            IconButton(onClick = { onRemoveMember(member.id) }) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove member", tint = CoralDanger)
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(strings.groupPermissions, style = MaterialTheme.typography.titleMedium)
            }

            items(permissions, key = { it.key }) { rule ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (languageCode == "ar") rule.labelAr else rule.labelEn,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        val nextScope = scopes[(scopes.indexOf(rule.scope) + 1) % scopes.size]
                        FilterChip(
                            selected = rule.scope != "ALL",
                            onClick = { onUpdatePermission(rule.key, nextScope) },
                            label = { Text(rule.scope, fontWeight = FontWeight.SemiBold) },
                        )
                    }
                }
            }
        }
    }

    if (showAddMember) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("MEMBER") }
        var tag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text("Add Group Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Member Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Member Tag (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ADMIN", "MODERATOR", "MEMBER").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onAddMember(name.trim(), role, tag.trim()); showAddMember = false }, enabled = name.isNotBlank()) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text(strings.cancel) } },
        )
    }

    tagTarget?.let { m ->
        var tag by remember(m.id) { mutableStateOf(m.customTag) }
        AlertDialog(
            onDismissRequest = { tagTarget = null },
            title = { Text("Member Tag · ${m.displayName}") },
            text = {
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("e.g. Lead Engineer, Design") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { onUpdateMember(m.copy(customTag = tag.trim())); tagTarget = null }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { tagTarget = null }) { Text(strings.cancel) } },
        )
    }
}
