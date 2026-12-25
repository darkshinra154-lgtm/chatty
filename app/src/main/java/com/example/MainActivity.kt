package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.stringsFor
import com.example.ui.screens.*
import com.example.ui.theme.DigitalChatTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.HomeTab
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DigitalChatApp
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.repository))
            DigitalChatRoot(vm)
        }
    }
}

@Composable
fun DigitalChatRoot(vm: MainViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val screen by vm.screen.collectAsStateWithLifecycle()
    val tab by vm.tab.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val activeConv by vm.activeConversation.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val recentMessages by vm.recentMessages.collectAsStateWithLifecycle()
    val selectedFilter by vm.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val serverStatus by vm.serverStatus.collectAsStateWithLifecycle()
    val authUi by vm.authUi.collectAsStateWithLifecycle()
    val statuses by vm.statuses.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    val communities by vm.communities.collectAsStateWithLifecycle()
    val callLogs by vm.callLogs.collectAsStateWithLifecycle()
    val activeCall by vm.activeCall.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val quickReplies by vm.quickReplies.collectAsStateWithLifecycle()
    val securityLogs by vm.securityLogs.collectAsStateWithLifecycle()
    val accounts by vm.accounts.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val starredMessages by vm.starredMessages.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val labels by vm.labels.collectAsStateWithLifecycle()
    val broadcasts by vm.broadcasts.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val activePolls by vm.activePolls.collectAsStateWithLifecycle()
    val activeGroupMembers by vm.activeGroupMembers.collectAsStateWithLifecycle()
    val linkedDevices by vm.linkedDevices.collectAsStateWithLifecycle()
    val passkeys by vm.passkeys.collectAsStateWithLifecycle()
    val supportAgents by vm.supportAgents.collectAsStateWithLifecycle()
    val stickers by vm.stickers.collectAsStateWithLifecycle()
    val activeChannelPosts by vm.activeChannelPosts.collectAsStateWithLifecycle()
    val drafts by vm.drafts.collectAsStateWithLifecycle()
    val recoveryCodes by vm.recoveryCodes.collectAsStateWithLifecycle()
    val backupChecksum by vm.lastBackupChecksum.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        if (toast != null) {
            snackbarHostState.showSnackbar(toast!!)
            vm.clearToast()
        }
    }

    DigitalChatTheme(
        themeMode = prefs.themeMode,
        languageCode = prefs.language,
        fontScale = prefs.fontScale,
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            when (screen) {
                AppScreen.SPLASH, AppScreen.WELCOME -> WelcomeScreen(
                    strings = strings,
                    languageCode = prefs.language,
                    onToggleLanguage = { vm.setPrefString("language", if (prefs.language == "ar") "en" else "ar") },
                    onGetStarted = { vm.navigate(AppScreen.AUTH) },
                    onContinueOffline = { vm.enterOfflineWorkspace() },
                )

                AppScreen.AUTH -> AuthScreen(
                    strings = strings,
                    serverUrl = prefs.serverUrl,
                    authUi = authUi,
                    onBack = { vm.navigate(AppScreen.WELCOME) },
                    onLogin = vm::login,
                    onRegister = vm::register,
                    onContinueOffline = { name, id -> vm.enterOfflineWorkspace(name, id) },
                    onUpdateServerUrl = vm::updateServerUrl,
                )

                AppScreen.HOME -> BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWide = maxWidth >= 700.dp
                    val navItems = listOf(
                        Triple(HomeTab.CHATS, strings.chats, Pair(Icons.Rounded.Forum, Icons.Outlined.Forum)),
                        Triple(HomeTab.UPDATES, strings.updates, Pair(Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges)),
                        Triple(HomeTab.CALLS, strings.calls, Pair(Icons.Rounded.Call, Icons.Outlined.Call)),
                        Triple(HomeTab.SETTINGS, strings.settings, Pair(Icons.Rounded.Settings, Icons.Outlined.Settings)),
                    )

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!isWide) {
                                NavigationBar {
                                    navItems.forEach { (itemTab, label, icons) ->
                                        NavigationBarItem(
                                            selected = tab == itemTab,
                                            onClick = { vm.selectTab(itemTab) },
                                            icon = { Icon(if (tab == itemTab) icons.first else icons.second, contentDescription = label) },
                                            label = { Text(label) },
                                        )
                                    }
                                }
                            }
                        },
                        contentWindowInsets = WindowInsets.safeDrawing,
                    ) { padding ->
                        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                            if (isWide) {
                                NavigationRail {
                                    navItems.forEach { (itemTab, label, icons) ->
                                        NavigationRailItem(
                                            selected = tab == itemTab,
                                            onClick = { vm.selectTab(itemTab) },
                                            icon = { Icon(if (tab == itemTab) icons.first else icons.second, contentDescription = label) },
                                            label = { Text(label) },
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (tab) {
                                    HomeTab.CHATS -> ChatsScreen(
                                        strings = strings,
                                        conversations = conversations,
                                        allMessages = recentMessages,
                                        drafts = drafts,
                                        selectedFilter = selectedFilter,
                                        searchQuery = searchQuery,
                                        serverStatus = serverStatus,
                                        compactDensity = prefs.compactDensity,
                                        chatLockEnabled = prefs.chatLockEnabled,
                                        customFolderName = prefs.customFolderName,
                                        onFilterChange = vm::selectFilter,
                                        onSearchChange = vm::updateSearch,
                                        onOpenConversation = vm::openConversation,
                                        onCreateChat = vm::createChat,
                                        onTogglePin = vm::toggleConvPin,
                                        onToggleArchive = vm::toggleConvArchive,
                                        onToggleFavorite = vm::toggleConvFavorite,
                                        onToggleMute = vm::toggleConvMute,
                                        onToggleLock = vm::toggleConvLock,
                                        onMarkUnread = vm::markConvUnread,
                                        onBulkArchive = vm::bulkArchiveConvs,
                                        onBulkMute = vm::bulkMuteConvs,
                                        onBulkDelete = vm::bulkDeleteConvs,
                                        onDelete = vm::deleteConv,
                                        onOpenServerSettings = { vm.navigate(AppScreen.SERVER_CONFIG) },
                                        onOpenContacts = { vm.navigate(AppScreen.CONTACTS) },
                                        onOpenStarred = { vm.navigate(AppScreen.STARRED) },
                                    )

                                    HomeTab.UPDATES -> UpdatesScreen(
                                        strings = strings,
                                        statuses = statuses,
                                        channels = channels,
                                        channelPosts = activeChannelPosts,
                                        communities = communities,
                                        lastStatusAudience = prefs.lastStatusAudience,
                                        onAddStatus = vm::addStatus,
                                        onDeleteStatus = vm::deleteStatus,
                                        onViewStatus = vm::incrementStatusView,
                                        onMuteStatus = vm::toggleStatusMute,
                                        onReplyStatus = vm::replyToStatus,
                                        onAddChannel = vm::addChannel,
                                        onSelectChannel = vm::selectActiveChannel,
                                        onToggleFollow = vm::toggleChannelFollow,
                                        onToggleChannelMute = vm::toggleChannelMute,
                                        onAddChannelPost = vm::addChannelPost,
                                        onReactChannelPost = vm::reactChannelPost,
                                        onPinChannelPost = vm::toggleChannelPostPin,
                                        onDeleteChannelPost = vm::deleteChannelPost,
                                        onAddCommunity = vm::addCommunity,
                                        onUpdateCommunityAnnouncement = vm::updateCommunityAnnouncement,
                                        onUpdateCommunitySubGroups = vm::updateCommunitySubGroups,
                                        onShowToast = vm::showToast,
                                    )

                                    HomeTab.CALLS -> CallsScreen(
                                        strings = strings,
                                        callLogs = callLogs,
                                        onStartCall = vm::startCall,
                                        onDeleteLog = vm::deleteCallLog,
                                        onShowToast = vm::showToast,
                                    )

                                    HomeTab.SETTINGS -> SettingsScreen(
                                        strings = strings,
                                        prefs = prefs,
                                        onNavigate = vm::navigate,
                                        onLogout = vm::logout,
                                    )
                                }
                            }
                        }
                    }
                }

                AppScreen.CHAT_DETAIL -> activeConv?.let { conv ->
                    ChatDetailScreen(
                        strings = strings,
                        conversation = conv,
                        messages = activeMessages,
                        polls = activePolls,
                        allConversations = conversations,
                        quickReplies = quickReplies,
                        stickers = stickers,
                        initialDraft = drafts[conv.id].orEmpty(),
                        wallpaperStyle = prefs.chatWallpaper,
                        aiFeaturesEnabled = prefs.aiFeaturesEnabled,
                        onSendSticker = vm::sendSticker,
                        onDraftChange = { text -> vm.saveDraft(conv.id, text) },
                        onBack = { vm.navigate(AppScreen.HOME) },
                        onOpenGroupInfo = { vm.navigate(AppScreen.GROUP_INFO) },
                        onStartCall = vm::startCall,
                        onSend = vm::sendMessage,
                        onReact = vm::toggleReaction,
                        onEdit = vm::editMessage,
                        onDeleteMe = vm::deleteForMe,
                        onDeleteAll = vm::deleteForEveryone,
                        onPin = vm::togglePinMessage,
                        onStar = vm::toggleStarMessage,
                        onOpenViewOnce = vm::openViewOnce,
                        onTranslate = vm::translateMessage,
                        onForward = vm::forwardMessage,
                        onReport = vm::submitReport,
                        onCreatePoll = { q, opts, mult, anon -> vm.createPoll(conv.id, q, opts, mult, anon) },
                        onVotePoll = vm::votePoll,
                        onClosePoll = vm::closePoll,
                        onCreateEvent = { title, desc, dt, loc, plus -> vm.createEvent(conv.id, title, desc, dt, loc, plus) },
                        onSetDisappearing = { vm.setConvDisappearing(conv, it) },
                        onToggleRestricted = { vm.toggleConvRestricted(conv) },
                        onClearChat = { vm.clearMessages(conv.id) },
                        onClearMediaOnly = { vm.clearConvMediaOnly(conv.id) },
                        onShowToast = vm::showToast,
                    )
                } ?: vm.navigate(AppScreen.HOME)

                AppScreen.GROUP_INFO -> activeConv?.let { conv ->
                    GroupInfoScreen(
                        strings = strings,
                        languageCode = prefs.language,
                        conversation = conv,
                        permissions = vm.parseGroupPermissions(conv),
                        members = activeGroupMembers,
                        onBack = { vm.navigate(AppScreen.CHAT_DETAIL) },
                        onUpdatePermission = { k, s -> vm.updateGroupPermission(conv, k, s) },
                        onAddMember = { name, role, tag -> vm.addGroupMember(conv.id, name, role, tag) },
                        onUpdateMember = vm::updateGroupMember,
                        onRemoveMember = vm::removeGroupMember,
                    )
                } ?: vm.navigate(AppScreen.HOME)

                AppScreen.ACTIVE_CALL -> activeCall?.let { call ->
                    ActiveCallScreen(call = call, onUpdate = vm::updateCallState, onEnd = vm::endCall)
                } ?: vm.navigate(AppScreen.HOME)

                AppScreen.PRIVACY_SECURITY -> PrivacySecurityScreen(
                    strings = strings,
                    prefs = prefs,
                    logs = securityLogs,
                    reports = reports,
                    contacts = contacts,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onToggleBool = vm::setPrefBool,
                    onUpdateString = vm::setPrefString,
                    onUnblockContact = vm::toggleContactBlocked,
                    onExportAccountDigest = {
                        val payload = "user=${prefs.userIdentifier};name=${prefs.userName};chats=${conversations.size};msgs=${recentMessages.size};contacts=${contacts.size}"
                        val sha = com.example.core.CryptoHelpers.sha256Hex(payload)
                        vm.showToast("Export SHA-256 ready: ${sha.take(12)}...")
                    },
                    onToggleDeactivate = vm::deactivateAccountLocal,
                    onDeleteAccountLocal = vm::deleteAccountLocal,
                )

                AppScreen.SERVER_CONFIG -> ServerConfigScreen(
                    strings = strings,
                    serverUrl = prefs.serverUrl,
                    status = serverStatus,
                    providers = authUi.providers,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSaveUrl = vm::updateServerUrl,
                    onPing = { vm.checkServer() },
                )

                AppScreen.APPEARANCE -> AppearanceLanguageScreen(
                    strings = strings,
                    prefs = prefs,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSetTheme = { vm.setPrefString("theme_mode", it) },
                    onSetLanguage = { vm.setPrefString("language", it) },
                    onSetFontScale = vm::setFontScale,
                    onSetPrefString = vm::setPrefString,
                    onSetPrefBool = vm::setPrefBool,
                )

                AppScreen.NOTIFICATIONS -> NotificationsScreen(
                    strings = strings,
                    prefs = prefs,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onToggleBool = vm::setPrefBool,
                    onUpdateString = vm::setPrefString,
                    onShowToast = vm::showToast,
                )

                AppScreen.BUSINESS_TOOLS -> BusinessToolsScreen(
                    strings = strings,
                    prefs = prefs,
                    catalog = catalog,
                    quickReplies = quickReplies,
                    orders = orders,
                    labels = labels,
                    broadcasts = broadcasts,
                    supportAgents = supportAgents,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSaveBusinessProfile = { n, c, h ->
                        vm.setPrefString("biz_name", n)
                        vm.setPrefString("biz_category", c)
                        vm.setPrefString("biz_hours", h)
                        vm.showToast("Business profile saved")
                    },
                    onSaveAutoReplies = { gEn, gMsg, aEn, aMsg ->
                        vm.setPrefBool("greeting_enabled", gEn)
                        vm.setPrefString("greeting_msg", gMsg)
                        vm.setPrefBool("away_enabled", aEn)
                        vm.setPrefString("away_msg", aMsg)
                        vm.showToast("Auto-replies saved")
                    },
                    onAddItem = vm::addCatalogItem,
                    onToggleCatalogStock = vm::toggleCatalogStock,
                    onDeleteCatalogItem = vm::deleteCatalogItem,
                    onAddQuickReply = vm::addQuickReply,
                    onDeleteQuickReply = vm::deleteQuickReply,
                    onPlaceOrder = vm::placeOrder,
                    onAdvanceOrder = vm::advanceOrderStatus,
                    onAddLabel = vm::addLabel,
                    onDeleteLabel = vm::deleteLabel,
                    onCreateBroadcast = vm::createBroadcast,
                    onAddAgent = vm::addSupportAgent,
                    onToggleAgentOnline = vm::toggleSupportAgentOnline,
                    onAssignAgent = vm::assignChatToAgent,
                    onDeleteAgent = vm::deleteSupportAgent,
                )

                AppScreen.BACKUP_STORAGE -> BackupStorageScreen(
                    strings = strings,
                    conversationsCount = conversations.size,
                    messagesCount = recentMessages.size,
                    recentMessages = recentMessages,
                    autoBackupSchedule = prefs.autoBackupSchedule,
                    checksum = backupChecksum,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onCreateBackup = vm::generateLocalBackup,
                    onSetAutoBackup = { vm.setPrefString("auto_backup_schedule", it) },
                    onClearAllMedia = vm::clearAllMediaOnly,
                )

                AppScreen.MULTI_ACCOUNT -> MultiAccountScreen(
                    strings = strings,
                    accounts = accounts,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onAdd = vm::addAccount,
                    onSwitch = vm::switchAccount,
                )

                AppScreen.EXPRESSION_STUDIO -> ExpressionStudioScreen(
                    strings = strings,
                    prefs = prefs,
                    stickers = stickers,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onAddCustomSticker = vm::addCustomSticker,
                    onToggleFavorite = vm::toggleStickerFavorite,
                    onDeleteSticker = vm::deleteSticker,
                    onSaveAvatar = { style, bgHex ->
                        vm.setPrefString("avatar_style", style)
                        vm.setPrefString("avatar_bg_hex", bgHex)
                        vm.showToast("Avatar style saved")
                    },
                    onShowToast = vm::showToast,
                )

                AppScreen.CONTACTS -> ContactsScreen(
                    strings = strings,
                    contacts = contacts,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onAddContact = vm::addContact,
                    onUpdateContact = vm::updateContact,
                    onToggleFavorite = vm::toggleContactFavorite,
                    onToggleBlocked = vm::toggleContactBlocked,
                    onDelete = vm::deleteContact,
                    onStartChat = { c ->
                        val existing = conversations.firstOrNull { it.type == "DIRECT" && it.title.equals(c.displayName, ignoreCase = true) }
                        if (existing != null) vm.openConversation(existing.id)
                        else vm.createChat(c.displayName, c.phoneE164.ifBlank { "@${c.username}" }, isGroup = false)
                    },
                    onStartCall = vm::startCall,
                    onReport = vm::submitReport,
                )

                AppScreen.STARRED -> StarredMessagesScreen(
                    strings = strings,
                    starredMessages = starredMessages,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onJumpToChat = vm::openConversation,
                    onUnstar = vm::toggleStarMessage,
                )

                AppScreen.PROFILE_QR -> ProfileQrScreen(
                    strings = strings,
                    prefs = prefs,
                    conversationsCount = conversations.size,
                    messagesCount = recentMessages.size,
                    contactsCount = contacts.size,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSaveProfile = { name, user, about, avail ->
                        vm.setPrefString("user_name", name)
                        vm.setPrefString("user_username", user)
                        vm.setPrefString("user_about", about)
                        vm.setPrefString("availability", avail)
                        vm.showToast("Profile updated")
                    },
                    onExportDigest = { sha ->
                        vm.showToast("Export SHA-256 ready: ${sha.take(12)}...")
                    },
                )

                AppScreen.EVENTS -> EventsScreen(
                    strings = strings,
                    events = events,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onCreateEvent = vm::createEvent,
                    onRsvp = vm::rsvpEvent,
                    onCancelEvent = vm::cancelEvent,
                )

                AppScreen.LINKED_DEVICES -> LinkedDevicesScreen(
                    strings = strings,
                    devices = linkedDevices,
                    passkeys = passkeys,
                    recoveryCodes = recoveryCodes,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onAddDevice = vm::addLinkedDevice,
                    onRevokeDevice = vm::revokeLinkedDevice,
                    onAddPasskey = vm::addPasskey,
                    onRevokePasskey = vm::revokePasskey,
                    onGenerateRecoveryCodes = vm::generateRecoveryCodes,
                )

                AppScreen.HELP_SUPPORT -> HelpSupportScreen(
                    strings = strings,
                    onBack = { vm.navigate(AppScreen.HOME) },
                    onSubmitBugReport = { subject, details ->
                        vm.submitReport("BUG_REPORT", subject, details)
                    },
                )
            }
        }
    }
}
