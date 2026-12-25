package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiStrings
import com.example.data.local.*
import com.example.data.remote.AuthProviderDto
import com.example.data.repository.ServerStatus
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.SettingsTile
import com.example.ui.components.formatTimeShort
import com.example.viewmodel.AppScreen

@Composable
fun SettingsScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    onNavigate: (AppScreen) -> Unit,
    onLogout: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp),
    ) {
        item {
            Text(
                strings.settings,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
            Card(
                onClick = { onNavigate(AppScreen.PROFILE_QR) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    InitialsAvatar(prefs.userName.ifBlank { "DC" }, size = 54.dp, isOnline = true)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prefs.userName.ifBlank { "Digital User" }, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (prefs.userUsername.isNotBlank()) "@${prefs.userUsername} · ${prefs.availability}" else prefs.userIdentifier.ifBlank { "local@digitalchat" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onNavigate(AppScreen.PROFILE_QR) }) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "My QR Code", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onNavigate(AppScreen.MULTI_ACCOUNT) }) {
                        Icon(Icons.Rounded.SwitchAccount, contentDescription = strings.multiAccount)
                    }
                }
            }
        }

        item {
            SettingsTile(Icons.Rounded.Contacts, "Contacts Directory", "Search, favorites, block & report contacts", onClick = { onNavigate(AppScreen.CONTACTS) })
            SettingsTile(Icons.Rounded.Star, "Starred Messages", "Bookmarked messages across all chats", onClick = { onNavigate(AppScreen.STARRED) })
            SettingsTile(Icons.Rounded.Event, "Events & RSVPs", "Upcoming meetings, reminders & call links", onClick = { onNavigate(AppScreen.EVENTS) })
            SettingsTile(Icons.Rounded.QrCode2, "${strings.profile} & QR Code", "Username, bio, availability & JSON export", onClick = { onNavigate(AppScreen.PROFILE_QR) })
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp, horizontal = 16.dp))
            SettingsTile(Icons.Rounded.Dns, strings.serverConnection, prefs.serverUrl, onClick = { onNavigate(AppScreen.SERVER_CONFIG) })
            SettingsTile(Icons.Rounded.Lock, "${strings.privacy} & ${strings.security}", "Visibility, Read Receipts, 2FA, Chat Lock, Logs & Reports", onClick = { onNavigate(AppScreen.PRIVACY_SECURITY) })
            SettingsTile(Icons.Rounded.Notifications, strings.notifications, "Zero-FCM: Local + WebSocket + UnifiedPush adapter", onClick = { onNavigate(AppScreen.NOTIFICATIONS) })
            SettingsTile(Icons.Rounded.Palette, "${strings.appearance} & ${strings.language}", "${prefs.themeMode} · ${if (prefs.language == "ar") "العربية (RTL)" else "English (LTR)"}", onClick = { onNavigate(AppScreen.APPEARANCE) })
            SettingsTile(Icons.Rounded.Storefront, strings.businessTools, "Profile, Catalog, Cart, Orders, Labels & Broadcasts", onClick = { onNavigate(AppScreen.BUSINESS_TOOLS) })
            SettingsTile(Icons.Rounded.Devices, "${strings.linkedDevices}, Passkeys & 2FA", "QR pairing, WebAuthn passkeys & recovery codes", onClick = { onNavigate(AppScreen.LINKED_DEVICES) })
            SettingsTile(Icons.Rounded.Backup, strings.backupRestore, "SHA-256 manifest, media breakdown & auto-backup", onClick = { onNavigate(AppScreen.BACKUP_STORAGE) })
            SettingsTile(Icons.Rounded.EmojiEmotions, strings.expressionStudio, "Stickers, GIFs, Avatar studio & AI tools", onClick = { onNavigate(AppScreen.EXPRESSION_STUDIO) })
            SettingsTile(Icons.Rounded.SwitchAccount, strings.multiAccount, "Manage isolated accounts on this device", onClick = { onNavigate(AppScreen.MULTI_ACCOUNT) })
            SettingsTile(Icons.Rounded.HelpOutline, "Help, Policies & Support", "FAQ, privacy summary & bug report form", onClick = { onNavigate(AppScreen.HELP_SUPPORT) })
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))
            SettingsTile(Icons.Rounded.Logout, strings.logout, "Clear active session from device", accent = MaterialTheme.colorScheme.error, onClick = onLogout)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenScaffold(title: String, onBack: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    BackHandler { onBack() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        content = content,
    )
}

@Composable
fun PrivacySecurityScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    logs: List<SecurityLogEntity>,
    reports: List<ReportEntity>,
    contacts: List<ContactEntity>,
    onBack: () -> Unit,
    onToggleBool: (String, Boolean) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onUnblockContact: (ContactEntity) -> Unit,
    onExportAccountDigest: () -> Unit,
    onToggleDeactivate: (Boolean) -> Unit,
    onDeleteAccountLocal: () -> Unit,
) {
    val visOpts = listOf("EVERYONE", "CONTACTS", "NOBODY")
    val blockedContacts = remember(contacts) { contacts.filter { it.isBlocked } }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    SubScreenScaffold("${strings.privacy} & ${strings.security}", onBack) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ToggleRow("Read Receipts", "Show blue/teal double checkmarks", prefs.readReceipts) { onToggleBool("read_receipts", it) }
                ToggleRow("Silence Unknown Callers", "Send unknown callers straight to call log", prefs.silenceUnknownCallers) { onToggleBool("silence_unknown_callers", it) }
                ToggleRow("Local Scam & Phishing Alerts", "Warn on suspicious links locally", prefs.scamAlerts) { onToggleBool("scam_alerts", it) }
                ToggleRow("Two-Step Verification (TOTP)", "Protect new sign-ins with authenticator", prefs.twoFactorEnabled) { onToggleBool("two_factor_enabled", it) }
                ToggleRow("Biometric Chat Lock", "Require device unlock for locked chats", prefs.chatLockEnabled) { onToggleBool("chat_lock_enabled", it) }
                ToggleRow("Opt-in AI Assistants", "Disabled by default for private chats", prefs.aiFeaturesEnabled) { onToggleBool("ai_features_enabled", it) }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text("Visibility Controls", style = MaterialTheme.typography.titleMedium)
                VisibilityRow("Last Seen", prefs.lastSeenVisibility, visOpts) { onUpdateString("last_seen_vis", it) }
                VisibilityRow("Profile Photo", prefs.photoVisibility, visOpts) { onUpdateString("photo_vis", it) }
                VisibilityRow("Status Updates", prefs.statusVisibility, visOpts) { onUpdateString("status_vis", it) }
                VisibilityRow("Who Can Add to Groups", prefs.groupAddVisibility, visOpts) { onUpdateString("group_add_vis", it) }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text("Default Disappearing Timer (New Chats)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to "Off", 86400 to "24h", 604800 to "7d", 7776000 to "90d").forEach { (sec, label) ->
                        FilterChip(
                            selected = prefs.defaultDisappearingSeconds == sec,
                            onClick = { onUpdateString("default_disappearing_seconds", sec.toString()) },
                            label = { Text(label) },
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Account Lifecycle & Data", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = onExportAccountDigest, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Export Personal Data Digest (SHA-256)")
                        }
                        ToggleRow(
                            if (prefs.accountDeactivated) "Account Paused Locally" else "Temporarily Pause Account",
                            "Marks account deactivated on this device",
                            prefs.accountDeactivated,
                        ) { onToggleDeactivate(it) }
                        Button(
                            onClick = { confirmDeleteAccount = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().testTag("delete_account_btn"),
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Local Account Data")
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Blocked Users (${blockedContacts.size})", style = MaterialTheme.typography.titleMedium)
            }
            if (blockedContacts.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text("No blocked contacts.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(blockedContacts, key = { it.id }) { bc ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bc.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(bc.phoneE164.ifBlank { "@${bc.username}" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { onUnblockContact(bc) }) { Text("Unblock") }
                        }
                    }
                }
            }
            if (reports.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Submitted Moderation Reports (${reports.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(reports, key = { it.id }) { rep ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${rep.targetType}: ${rep.targetName} · ${rep.status}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                            Text("${rep.reason} · ${formatTimeShort(rep.createdAt)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Recent Security & Audit Logs", style = MaterialTheme.typography.titleMedium)
            }
            items(logs, key = { it.id }) { l ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(l.eventType, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${l.details} · ${formatTimeShort(l.timestamp)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (confirmDeleteAccount) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            title = { Text("Delete Local Account Data?") },
            text = { Text("This wipes local chats, messages, and contacts cached in Room and signs you out. Remote server deletion requires calling DELETE /api/v1/account when connected.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAccount = false
                        onDeleteAccountLocal()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAccount = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
private fun VisibilityRow(label: String, current: String, options: List<String>, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { opt ->
                FilterChip(
                    selected = current == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
    }
}

@Composable
fun ServerConfigScreen(
    strings: UiStrings,
    serverUrl: String,
    status: ServerStatus,
    providers: List<AuthProviderDto>,
    onBack: () -> Unit,
    onSaveUrl: (String) -> Unit,
    onPing: () -> Unit,
) {
    var urlInput by remember(serverUrl) { mutableStateOf(serverUrl) }
    SubScreenScaffold(strings.serverConnection, onBack) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Node.js Backend URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onSaveUrl(urlInput) }) { Text("Save & Connect") }
                    OutlinedButton(onClick = onPing) { Text("Test /health") }
                }
            }
            item {
                val statusText = when (status) {
                    is ServerStatus.Connected -> "Connected (${status.service} · realtime: ${status.realtime})"
                    is ServerStatus.Checking -> "Checking server..."
                    is ServerStatus.Offline -> "Offline (${status.reason})"
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Text(statusText, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item { Text("Passport.js Providers Status", style = MaterialTheme.typography.titleMedium) }
            items(providers, key = { it.id }) { p ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(if (p.missingKeys.isNotEmpty()) "Missing: ${p.missingKeys.joinToString(", ")}" else p.protocol, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(p.status, style = MaterialTheme.typography.labelSmall, color = if (p.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceLanguageScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    onBack: () -> Unit,
    onSetTheme: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetPrefString: (String, String) -> Unit,
    onSetPrefBool: (String, Boolean) -> Unit,
) {
    var folderInput by remember(prefs.customFolderName) { mutableStateOf(prefs.customFolderName) }
    SubScreenScaffold("${strings.appearance} & ${strings.language}", onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DARK", "LIGHT", "SYSTEM").forEach { mode ->
                        FilterChip(selected = prefs.themeMode == mode, onClick = { onSetTheme(mode) }, label = { Text(mode) })
                    }
                }
            }
            item {
                Text("Language & Direction (RTL / LTR)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.language == "en",
                        onClick = { onSetLanguage("en") },
                        label = { Text("English (LTR)") },
                        modifier = Modifier.testTag("lang_en_chip"),
                    )
                    FilterChip(
                        selected = prefs.language == "ar",
                        onClick = { onSetLanguage("ar") },
                        label = { Text("العربية (RTL)") },
                        modifier = Modifier.testTag("lang_ar_chip"),
                    )
                }
            }
            item {
                Text("Chat Wallpaper", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DEFAULT", "OCEAN", "EMERALD", "MINIMAL").forEach { wp ->
                        FilterChip(
                            selected = prefs.chatWallpaper == wp,
                            onClick = { onSetPrefString("chat_wallpaper", wp) },
                            label = { Text(wp, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
            item {
                Text("Font Scale: ${"%.2f".format(prefs.fontScale)}x", style = MaterialTheme.typography.titleMedium)
                Slider(value = prefs.fontScale, onValueChange = onSetFontScale, valueRange = 0.85f..1.3f)
            }
            item {
                ToggleRow("Compact Chat Density", "Fit more conversations on screen", prefs.compactDensity) {
                    onSetPrefBool("compact_density", it)
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Reduced Motion", "Minimize subtle animations for accessibility", prefs.reducedMotion) {
                    onSetPrefBool("reduced_motion", it)
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Custom Chat Folder", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = folderInput,
                        onValueChange = { folderInput = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { onSetPrefString("custom_folder_name", folderInput.trim().ifBlank { "VIP" }) },
                        enabled = folderInput.isNotBlank(),
                    ) { Text(strings.save) }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    onBack: () -> Unit,
    onToggleBool: (String, Boolean) -> Unit,
    onUpdateString: (String, String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    var pushUrl by remember(prefs.unifiedPushEndpoint) { mutableStateOf(prefs.unifiedPushEndpoint) }
    SubScreenScaffold(strings.notifications, onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text("Independent Zero-FCM Push Engine (WebSocket + Android Local + UnifiedPush adapter)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                ToggleRow("Direct Messages", "Instant alerts for 1:1 chats", prefs.notifMessages) { onToggleBool("notif_messages", it) }
                ToggleRow("Group Messages", "Standard group activity", prefs.notifGroups) { onToggleBool("notif_groups", it) }
                ToggleRow("@all Mentions", "Separate priority toggle for @all", prefs.notifMentionAll) { onToggleBool("notif_mention_all", it) }
                ToggleRow("Incoming Calls", "Full-screen WebRTC ring alert", prefs.notifCalls) { onToggleBool("notif_calls", it) }
                ToggleRow("Status Reactions & Replies", "Notify when contacts engage with statuses", prefs.notifStatuses) { onToggleBool("notif_statuses", it) }
                ToggleRow("Channel Posts", "Updates from followed channels", prefs.notifChannels) { onToggleBool("notif_channels", it) }
                ToggleRow("Lock Screen Previews", "Hide message text when disabled", prefs.notifPreview) { onToggleBool("notif_preview", it) }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                ToggleRow("Do Not Disturb (Quiet Hours)", "Silence non-call notifications on schedule", prefs.dndEnabled) { onToggleBool("dnd_enabled", it) }
                if (prefs.dndEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Text("Start Hour", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("21:00", "22:00", "23:00", "00:00").forEach { hr ->
                            FilterChip(selected = prefs.dndStartHour == hr, onClick = { onUpdateString("dnd_start_hour", hr) }, label = { Text(hr) })
                        }
                    }
                    Text("End Hour", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("06:00", "07:00", "08:00", "09:00").forEach { hr ->
                            FilterChip(selected = prefs.dndEndHour == hr, onClick = { onUpdateString("dnd_end_hour", hr) }, label = { Text(hr) })
                        }
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text("Notification Tone", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DEFAULT", "CHIME", "PULSE", "SILENT").forEach { s ->
                        FilterChip(selected = prefs.notifSound == s, onClick = { onUpdateString("notif_sound", s) }, label = { Text(s, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Vibration Pattern", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SHORT", "LONG", "OFF").forEach { v ->
                        FilterChip(selected = prefs.notifVibration == v, onClick = { onUpdateString("notif_vibration", v) }, label = { Text(v, style = MaterialTheme.typography.labelSmall) })
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Text("UnifiedPush Distributor Endpoint (Zero-FCM)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = pushUrl,
                    onValueChange = { pushUrl = it },
                    label = { Text("https://distributor.example/UP?token=...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("unified_push_input"),
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    onUpdateString("unified_push_endpoint", pushUrl.trim())
                    onShowToast(if (pushUrl.isBlank()) "Cleared UnifiedPush endpoint" else "UnifiedPush endpoint saved")
                }) { Text(strings.save) }
            }
        }
    }
}

@Composable
fun BusinessToolsScreen(
    strings: UiStrings,
    prefs: UserPrefs,
    catalog: List<CatalogItemEntity>,
    quickReplies: List<QuickReplyEntity>,
    orders: List<OrderEntity>,
    labels: List<LabelEntity>,
    broadcasts: List<BroadcastEntity>,
    supportAgents: List<SupportAgentEntity>,
    onBack: () -> Unit,
    onSaveBusinessProfile: (name: String, category: String, hours: String) -> Unit,
    onSaveAutoReplies: (greetingEnabled: Boolean, greetingMsg: String, awayEnabled: Boolean, awayMsg: String) -> Unit,
    onAddItem: (title: String, desc: String, sku: String, priceCents: Long, collection: String) -> Unit,
    onToggleCatalogStock: (CatalogItemEntity) -> Unit,
    onDeleteCatalogItem: (String) -> Unit,
    onAddQuickReply: (shortcut: String, content: String, category: String) -> Unit,
    onDeleteQuickReply: (String) -> Unit,
    onPlaceOrder: (summary: String, totalCents: Long) -> Unit,
    onAdvanceOrder: (OrderEntity) -> Unit,
    onAddLabel: (name: String, colorHex: String) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onCreateBroadcast: (title: String, body: String, audience: String, count: Int) -> Unit,
    onAddAgent: (name: String, role: String, note: String) -> Unit,
    onToggleAgentOnline: (SupportAgentEntity) -> Unit,
    onAssignAgent: (SupportAgentEntity) -> Unit,
    onDeleteAgent: (String) -> Unit,
) {
    var bizName by remember(prefs.businessName) { mutableStateOf(prefs.businessName) }
    var bizCat by remember(prefs.businessCategory) { mutableStateOf(prefs.businessCategory) }
    var bizHours by remember(prefs.businessHours) { mutableStateOf(prefs.businessHours) }
    var greetingEnabled by remember(prefs.greetingEnabled) { mutableStateOf(prefs.greetingEnabled) }
    var greetingMsg by remember(prefs.greetingMessage) { mutableStateOf(prefs.greetingMessage) }
    var awayEnabled by remember(prefs.awayEnabled) { mutableStateOf(prefs.awayEnabled) }
    var awayMsg by remember(prefs.awayMessage) { mutableStateOf(prefs.awayMessage) }

    var title by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("19.99") }
    var shortcut by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("") }
    var labelName by remember { mutableStateOf("") }
    var bcastTitle by remember { mutableStateOf("") }
    var bcastBody by remember { mutableStateOf("") }
    var bcastAudience by remember { mutableStateOf("Opt-in Customers") }
    var agentName by remember { mutableStateOf("") }
    var agentRole by remember { mutableStateOf("AGENT") }
    var agentNote by remember { mutableStateOf("") }

    val cartQuantities = remember { mutableStateMapOf<String, Int>() }
    val cartLines = remember(catalog, cartQuantities.toMap()) {
        cartQuantities.entries.mapNotNull { (id, qty) ->
            val item = catalog.firstOrNull { it.id == id }
            if (item != null && qty > 0) item to qty else null
        }
    }
    val cartTotalCents = cartLines.sumOf { (item, qty) -> item.priceCents * qty }
    val cartTotalCount = cartLines.sumOf { it.second }

    SubScreenScaffold(strings.businessTools, onBack) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Text("Business Profile", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bizCat, onValueChange = { bizCat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bizHours, onValueChange = { bizHours = it }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = { onSaveBusinessProfile(bizName.trim(), bizCat.trim(), bizHours.trim()) }) { Text("Save Profile") }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }

            item { Text("Catalog & Shopping Cart", style = MaterialTheme.typography.titleMedium) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Title") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("USD") }, modifier = Modifier.width(96.dp))
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    val cents = ((price.toDoubleOrNull() ?: 0.0) * 100).toLong()
                    onAddItem(title, "Added from Business Studio", "", cents, "Featured")
                    title = ""
                }, enabled = title.isNotBlank()) { Text("Add to Catalog") }
            }
            items(catalog, key = { it.id }) { item ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "SKU: ${item.sku.ifBlank { "N/A" }} · $${"%.2f".format(item.priceCents / 100.0)} · ${if (item.inStock) "In Stock" else "Out of Stock"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.inStock) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                            IconButton(onClick = { onToggleCatalogStock(item) }) {
                                Icon(
                                    if (item.inStock) Icons.Rounded.Inventory2 else Icons.Rounded.RemoveShoppingCart,
                                    contentDescription = "Toggle stock",
                                )
                            }
                            IconButton(onClick = {
                                cartQuantities.remove(item.id)
                                onDeleteCatalogItem(item.id)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product")
                            }
                        }
                        if (item.inStock) {
                            val qty = cartQuantities[item.id] ?: 0
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (qty > 0) {
                                    FilledTonalIconButton(onClick = {
                                        if (qty <= 1) cartQuantities.remove(item.id) else cartQuantities[item.id] = qty - 1
                                    }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                                    }
                                    Text("$qty in cart", style = MaterialTheme.typography.labelLarge)
                                    FilledTonalIconButton(onClick = { cartQuantities[item.id] = qty + 1 }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                                    }
                                } else {
                                    FilledTonalButton(onClick = { cartQuantities[item.id] = 1 }) { Text("+ Cart") }
                                }
                            }
                        }
                    }
                }
            }
            if (cartLines.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cart: $cartTotalCount item(s)", style = MaterialTheme.typography.titleSmall)
                                Text("Total: $${"%.2f".format(cartTotalCents / 100.0)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = {
                                val summary = cartLines.joinToString(", ") { (item, qty) -> "${qty}x ${item.title}" }
                                onPlaceOrder(summary, cartTotalCents)
                                cartQuantities.clear()
                            }) { Text("Place Order") }
                        }
                    }
                }
            }

            if (orders.isNotEmpty()) {
                item { Text("Orders (${orders.size})", style = MaterialTheme.typography.titleMedium) }
                items(orders, key = { it.id }) { ord ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ord.summary, style = MaterialTheme.typography.titleSmall)
                                Text("$${"%.2f".format(ord.totalCents / 100.0)} · ${ord.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (ord.status != "COMPLETED") {
                                TextButton(onClick = { onAdvanceOrder(ord) }) { Text("Advance") }
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Greeting & Away Auto-Replies", style = MaterialTheme.typography.titleMedium)
                ToggleRow("Greeting Message", "Auto-send to new customers", greetingEnabled) { greetingEnabled = it }
                OutlinedTextField(value = greetingMsg, onValueChange = { greetingMsg = it }, label = { Text("Greeting Text") }, modifier = Modifier.fillMaxWidth())
                ToggleRow("Away Message", "Send outside business hours", awayEnabled) { awayEnabled = it }
                OutlinedTextField(value = awayMsg, onValueChange = { awayMsg = it }, label = { Text("Away Text") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onSaveAutoReplies(greetingEnabled, greetingMsg.trim(), awayEnabled, awayMsg.trim()) }) { Text("Save Auto-Replies") }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Quick Replies (/)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = shortcut, onValueChange = { shortcut = it }, label = { Text("Shortcut (e.g. /welcome)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Reply template (supports {{name}})") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onAddQuickReply(shortcut, replyText, "GENERAL"); shortcut = ""; replyText = "" }, enabled = shortcut.isNotBlank() && replyText.isNotBlank()) { Text("Save Quick Reply") }
            }
            items(quickReplies, key = { it.id }) { qr ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(qr.shortcut, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(qr.content, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteQuickReply(qr.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete quick reply")
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Customer Labels (${labels.size})", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = labelName, onValueChange = { labelName = it }, label = { Text("New Label (e.g. VIP Lead)") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = { onAddLabel(labelName.trim(), "#00D9C0"); labelName = "" }, enabled = labelName.isNotBlank()) { Text("Add") }
                }
            }
            items(labels, key = { it.id }) { lbl ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Label, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(lbl.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteLabel(lbl.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete label")
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Broadcast Campaigns (Opt-in Only)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = bcastTitle, onValueChange = { bcastTitle = it }, label = { Text("Campaign Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bcastBody, onValueChange = { bcastBody = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bcastAudience, onValueChange = { bcastAudience = it }, label = { Text("Audience Segment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onCreateBroadcast(bcastTitle.trim(), bcastBody.trim(), bcastAudience.trim(), 0)
                        bcastTitle = ""; bcastBody = ""
                    },
                    enabled = bcastTitle.isNotBlank() && bcastBody.isNotBlank(),
                ) { Text("Queue Broadcast") }
            }
            items(broadcasts, key = { it.id }) { bc ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(bc.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(bc.body, style = MaterialTheme.typography.bodySmall)
                        Text("Audience: ${bc.audienceLabel} · ${formatTimeShort(bc.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Support Team Agents & Internal Notes (${supportAgents.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = agentName, onValueChange = { agentName = it }, label = { Text("Agent Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AGENT", "SUPERVISOR").forEach { r ->
                        FilterChip(selected = agentRole == r, onClick = { agentRole = r }, label = { Text(r) })
                    }
                }
                OutlinedTextField(value = agentNote, onValueChange = { agentNote = it }, label = { Text("Internal Handoff Note (optional)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAddAgent(agentName.trim(), agentRole, agentNote.trim())
                        agentName = ""; agentNote = ""
                    },
                    enabled = agentName.isNotBlank(),
                ) { Text("Add Support Agent") }
            }
            items(supportAgents, key = { it.id }) { agent ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            InitialsAvatar(agent.displayName, size = 36.dp, isOnline = agent.isOnline)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agent.displayName, style = MaterialTheme.typography.titleSmall)
                                Text("${agent.role} · ${if (agent.isOnline) "Online" else "Offline"} · ${agent.assignedChatsCount} assigned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onToggleAgentOnline(agent) }) {
                                Icon(if (agent.isOnline) Icons.Rounded.ToggleOn else Icons.Rounded.ToggleOff, contentDescription = "Toggle availability")
                            }
                            IconButton(onClick = { onDeleteAgent(agent.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove agent")
                            }
                        }
                        if (agent.internalNote.isNotBlank()) {
                            Text("Note: ${agent.internalNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onAssignAgent(agent) }) { Text("Assign Next Open Chat") }
                    }
                }
            }
        }
    }
}

@Composable
fun BackupStorageScreen(
    strings: UiStrings,
    conversationsCount: Int,
    messagesCount: Int,
    recentMessages: List<MessageEntity>,
    autoBackupSchedule: String,
    checksum: String?,
    onBack: () -> Unit,
    onCreateBackup: () -> Unit,
    onSetAutoBackup: (String) -> Unit,
    onClearAllMedia: () -> Unit,
) {
    val breakdown = remember(recentMessages) {
        val active = recentMessages.filter { !it.deletedForEveryone }
        listOf(
            "TEXT" to active.count { it.messageType == "TEXT" },
            "IMAGE" to active.count { it.messageType == "IMAGE" },
            "VIDEO" to active.count { it.messageType == "VIDEO" },
            "VOICE" to active.count { it.messageType == "VOICE" },
            "DOCUMENT" to active.count { it.messageType == "DOCUMENT" },
        )
    }
    val mediaCount = remember(breakdown) { breakdown.filter { it.first != "TEXT" }.sumOf { it.second } }

    SubScreenScaffold(strings.backupRestore, onBack) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Local Storage Summary", style = MaterialTheme.typography.titleMedium)
                        Text("Conversations: $conversationsCount")
                        Text("Messages cached in Room v3: $messagesCount")
                        Text("Broad storage permissions: None (uses Android Photo Picker)")
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Message & Media Breakdown", style = MaterialTheme.typography.titleMedium)
                        breakdown.forEach { (type, count) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(type, style = MaterialTheme.typography.bodyMedium)
                                Text("$count item(s)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(onClick = onClearAllMedia, enabled = mediaCount > 0, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Clear Media Only ($mediaCount)")
                        }
                    }
                }
            }
            item {
                Text("Auto-Backup Schedule", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("OFF", "DAILY", "WEEKLY", "MONTHLY").forEach { sched ->
                        FilterChip(
                            selected = autoBackupSchedule == sched,
                            onClick = { onSetAutoBackup(sched) },
                            label = { Text(sched, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
            item {
                Button(onClick = onCreateBackup, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generate SHA-256 Backup Manifest")
                }
            }
            checksum?.let {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text("Verified SHA-256:\n$it", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun MultiAccountScreen(
    strings: UiStrings,
    accounts: List<SavedAccountEntity>,
    onBack: () -> Unit,
    onAdd: (String, String) -> Unit,
    onSwitch: (SavedAccountEntity) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var idInput by remember { mutableStateOf("") }
    SubScreenScaffold(strings.multiAccount, onBack) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(accounts, key = { it.id }) { acc ->
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InitialsAvatar(acc.displayName, size = 40.dp, isOnline = acc.isActive)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(acc.identifier, style = MaterialTheme.typography.bodySmall)
                        }
                        if (acc.isActive) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        else TextButton(onClick = { onSwitch(acc) }) { Text("Switch") }
                    }
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.displayName) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = idInput, onValueChange = { idInput = it }, label = { Text(strings.emailOrPhone) }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onAdd(name, idInput); name = ""; idInput = "" }, enabled = name.isNotBlank() && idInput.isNotBlank()) { Text("Add Account") }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
