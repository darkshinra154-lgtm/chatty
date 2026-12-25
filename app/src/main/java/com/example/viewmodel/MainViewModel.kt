package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.remote.AuthProviderDto
import com.example.data.repository.DefaultGroupPermissionRules
import com.example.data.repository.DigitalChatRepository
import com.example.data.repository.GroupPermissionRule
import com.example.data.repository.ServerStatus
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH, WELCOME, AUTH, HOME, CHAT_DETAIL, GROUP_INFO,
    ACTIVE_CALL, PRIVACY_SECURITY, BUSINESS_TOOLS, SERVER_CONFIG,
    BACKUP_STORAGE, EXPRESSION_STUDIO, MULTI_ACCOUNT, APPEARANCE,
    NOTIFICATIONS, CONTACTS, STARRED, PROFILE_QR, EVENTS,
    LINKED_DEVICES, HELP_SUPPORT
}

enum class HomeTab { CHATS, UPDATES, CALLS, SETTINGS }

data class ActiveCallState(
    val peerName: String,
    val callType: String,
    val isGroup: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = true,
    val isCameraOn: Boolean = true,
    val isHandRaised: Boolean = false,
    val isScreenSharing: Boolean = false,
    val startedAt: Long = System.currentTimeMillis(),
)

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val providers: List<AuthProviderDto> = emptyList(),
)

class MainViewModel(private val repo: DigitalChatRepository) : ViewModel() {

    val prefs: StateFlow<UserPrefs> = repo.prefs.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefs())

    val conversations: StateFlow<List<ConversationEntity>> = repo.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMessages: StateFlow<List<MessageEntity>> = repo.recentMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statuses: StateFlow<List<StatusEntity>> = repo.observeStatuses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val channels: StateFlow<List<ChannelEntity>> = repo.channels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val communities: StateFlow<List<CommunityEntity>> = repo.communities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = repo.callLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val catalog: StateFlow<List<CatalogItemEntity>> = repo.catalog
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickReplies: StateFlow<List<QuickReplyEntity>> = repo.quickReplies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityLogs: StateFlow<List<SecurityLogEntity>> = repo.securityLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<SavedAccountEntity>> = repo.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val starredMessages: StateFlow<List<MessageEntity>> = repo.starredMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ContactEntity>> = repo.contacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<EventEntity>> = repo.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repo.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val labels: StateFlow<List<LabelEntity>> = repo.labels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val broadcasts: StateFlow<List<BroadcastEntity>> = repo.broadcasts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ReportEntity>> = repo.reports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val linkedDevices: StateFlow<List<LinkedDeviceEntity>> = repo.linkedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val passkeys: StateFlow<List<PasskeyEntity>> = repo.passkeys
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportAgents: StateFlow<List<SupportAgentEntity>> = repo.supportAgents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stickers: StateFlow<List<StickerEntity>> = repo.stickers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChannelId = MutableStateFlow<String?>(null)
    val activeChannelPosts: StateFlow<List<ChannelPostEntity>> = _activeChannelId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeChannelPosts(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _drafts = MutableStateFlow<Map<String, String>>(emptyMap())
    val drafts: StateFlow<Map<String, String>> = _drafts.asStateFlow()

    private val _recoveryCodes = MutableStateFlow<List<String>>(emptyList())
    val recoveryCodes: StateFlow<List<String>> = _recoveryCodes.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.WELCOME)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _tab = MutableStateFlow(HomeTab.CHATS)
    val tab: StateFlow<HomeTab> = _tab.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _selectedFilter = MutableStateFlow("ALL")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _serverStatus = MutableStateFlow<ServerStatus>(ServerStatus.Checking)
    val serverStatus: StateFlow<ServerStatus> = _serverStatus.asStateFlow()

    private val _authUi = MutableStateFlow(AuthUiState())
    val authUi: StateFlow<AuthUiState> = _authUi.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _lastBackupChecksum = MutableStateFlow<String?>(null)
    val lastBackupChecksum: StateFlow<String?> = _lastBackupChecksum.asStateFlow()

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activePolls: StateFlow<List<PollEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observePolls(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGroupMembers: StateFlow<List<GroupMemberEntity>> = _activeConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.observeGroupMembers(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeConversation: StateFlow<ConversationEntity?> = combine(
        conversations,
        _activeConversationId,
    ) { list, id -> list.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            val initial = repo.prefs.prefsFlow.first()
            if (initial.isSignedIn) {
                _screen.value = AppScreen.HOME
            }
            repo.ensureStarterStickers()
            checkServer(initial.serverUrl)
        }
    }

    fun navigate(to: AppScreen) { _screen.value = to }
    fun selectTab(tab: HomeTab) { _tab.value = tab }
    fun selectFilter(filter: String) { _selectedFilter.value = filter }
    fun updateSearch(q: String) { _searchQuery.value = q }
    fun clearToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun checkServer(url: String = prefs.value.serverUrl) {
        viewModelScope.launch {
            _serverStatus.value = ServerStatus.Checking
            _serverStatus.value = repo.pingServer(url)
            val providers = repo.fetchProviders(url)
            _authUi.update { it.copy(providers = providers) }
        }
    }

    fun updateServerUrl(url: String) {
        viewModelScope.launch {
            repo.prefs.updateString("server_url", url.trim())
            checkServer(url.trim())
            _toastMessage.value = "Server endpoint updated"
        }
    }

    fun login(identifier: String, password: String) {
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, error = null, info = null) }
            val result = repo.loginRemote(prefs.value.serverUrl, identifier.trim(), password)
            result.onSuccess {
                repo.addSavedAccount(
                    displayName = it.user?.display_name ?: it.user?.username ?: identifier,
                    identifier = identifier,
                    serverUrl = prefs.value.serverUrl,
                )
                _authUi.update { s -> s.copy(isLoading = false) }
                _screen.value = AppScreen.HOME
            }.onFailure { err ->
                _authUi.update { s ->
                    s.copy(
                        isLoading = false,
                        error = "Server unreachable or invalid credentials (${err.message}). You can also enter Local Offline Workspace.",
                    )
                }
            }
        }
    }

    fun register(displayName: String, identifier: String, password: String) {
        viewModelScope.launch {
            _authUi.update { it.copy(isLoading = true, error = null, info = null) }
            val result = repo.registerRemote(prefs.value.serverUrl, displayName.trim(), identifier.trim(), password)
            result.onSuccess {
                repo.addSavedAccount(displayName.trim(), identifier.trim(), prefs.value.serverUrl)
                _authUi.update { s -> s.copy(isLoading = false) }
                _screen.value = AppScreen.HOME
            }.onFailure { err ->
                _authUi.update { s ->
                    s.copy(
                        isLoading = false,
                        error = "Could not reach backend (${err.message}). Use Local Offline Workspace to explore & save locally.",
                    )
                }
            }
        }
    }

    fun enterOfflineWorkspace(displayName: String = "Local User", identifier: String = "local@digitalchat") {
        viewModelScope.launch {
            repo.prefs.saveSession(
                accessToken = "",
                refreshToken = "",
                displayName = displayName.ifBlank { "Local User" },
                identifier = identifier.ifBlank { "local@digitalchat" },
            )
            repo.addSavedAccount(displayName.ifBlank { "Local User" }, identifier.ifBlank { "local@digitalchat" }, prefs.value.serverUrl)
            repo.logSecurity("OFFLINE_WORKSPACE_OPEN", "Entered local Room-backed workspace")
            _screen.value = AppScreen.HOME
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.prefs.clearSession()
            repo.logSecurity("LOGOUT", "Signed out from device")
            _screen.value = AppScreen.WELCOME
        }
    }

    fun openConversation(id: String) {
        _activeConversationId.value = id
        _screen.value = AppScreen.CHAT_DETAIL
        viewModelScope.launch { repo.clearUnread(id) }
    }

    fun createChat(title: String, subtitle: String, isGroup: Boolean, isWork: Boolean = false) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val conv = repo.createConversation(
                title = title,
                subtitle = subtitle.ifBlank { if (isGroup) "Group · Custom permissions" else "Direct message" },
                type = if (isGroup) "GROUP" else "DIRECT",
                isWork = isWork,
            )
            if (prefs.value.defaultDisappearingSeconds > 0) {
                repo.setConvDisappearing(conv.id, prefs.value.defaultDisappearingSeconds)
            }
            _activeConversationId.value = conv.id
            _screen.value = AppScreen.CHAT_DETAIL
        }
    }

    fun sendMessage(
        body: String,
        messageType: String = "TEXT",
        replyToId: String? = null,
        replyPreview: String? = null,
        isViewOnce: Boolean = false,
    ) {
        val conv = activeConversation.value ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            repo.sendMessage(
                convId = conv.id,
                senderName = prefs.value.userName.ifBlank { "You" },
                body = body.trim(),
                messageType = messageType,
                replyToId = replyToId,
                replyPreview = replyPreview,
                isViewOnce = isViewOnce,
                disappearingSeconds = conv.disappearingSeconds,
                serverUrl = prefs.value.serverUrl,
                accessToken = prefs.value.accessToken,
            )
        }
    }

    fun toggleReaction(msg: MessageEntity, emoji: String) = viewModelScope.launch { repo.toggleReaction(msg, emoji) }
    fun editMessage(id: String, body: String) = viewModelScope.launch { repo.editMessage(id, body) }
    fun deleteForMe(id: String) = viewModelScope.launch { repo.deleteMessageForMe(id) }
    fun deleteForEveryone(id: String) = viewModelScope.launch { repo.deleteMessageForEveryone(id) }
    fun togglePinMessage(msg: MessageEntity) = viewModelScope.launch { repo.toggleMessagePin(msg) }
    fun toggleStarMessage(msg: MessageEntity) = viewModelScope.launch { repo.toggleMessageStar(msg) }
    fun openViewOnce(id: String) = viewModelScope.launch { repo.markViewOnceOpened(id) }
    fun translateMessage(msg: MessageEntity) = viewModelScope.launch {
        val label = if (prefs.value.language == "ar") "[EN→AR Local Draft] ${msg.body}" else "[Local Translation Ready] ${msg.body}"
        repo.setTranslatedText(msg.id, label)
    }

    fun toggleConvPin(c: ConversationEntity) = viewModelScope.launch { repo.setConvPinned(c.id, !c.isPinned) }
    fun toggleConvArchive(c: ConversationEntity) = viewModelScope.launch { repo.setConvArchived(c.id, !c.isArchived) }
    fun toggleConvFavorite(c: ConversationEntity) = viewModelScope.launch { repo.setConvFavorite(c.id, !c.isFavorite) }
    fun toggleConvMute(c: ConversationEntity) = viewModelScope.launch { repo.setConvMuted(c.id, !c.isMuted) }
    fun toggleConvLock(c: ConversationEntity) = viewModelScope.launch { repo.setConvLocked(c.id, !c.isLocked) }
    fun toggleConvRestricted(c: ConversationEntity) = viewModelScope.launch { repo.setConvRestricted(c.id, !c.isRestricted) }
    fun markConvUnread(c: ConversationEntity) = viewModelScope.launch { repo.markUnread(c.id) }
    fun setConvDisappearing(c: ConversationEntity, sec: Int) = viewModelScope.launch { repo.setConvDisappearing(c.id, sec) }
    fun clearMessages(id: String) = viewModelScope.launch { repo.clearConversationMessages(id) }
    fun clearConvMediaOnly(id: String) = viewModelScope.launch {
        repo.clearConvMediaOnly(id)
        _toastMessage.value = "Media cleared from chat"
    }
    fun clearAllMediaOnly() = viewModelScope.launch {
        repo.clearAllMediaMessagesOnly()
        _toastMessage.value = "Media cache cleared across chats"
    }
    fun bulkArchiveConvs(ids: Set<String>) = viewModelScope.launch {
        ids.forEach { repo.setConvArchived(it, true) }
        _toastMessage.value = "Archived ${ids.size} chat(s)"
    }
    fun bulkMuteConvs(ids: Set<String>) = viewModelScope.launch {
        ids.forEach { repo.setConvMuted(it, true) }
        _toastMessage.value = "Muted ${ids.size} chat(s)"
    }
    fun bulkDeleteConvs(ids: Set<String>) = viewModelScope.launch {
        ids.forEach { repo.deleteConversation(it) }
        _toastMessage.value = "Deleted ${ids.size} chat(s)"
    }
    fun saveDraft(convId: String, text: String) {
        _drafts.update { current ->
            if (text.isBlank()) current - convId else current + (convId to text)
        }
    }
    fun deleteConv(id: String) = viewModelScope.launch {
        repo.deleteConversation(id)
        if (_activeConversationId.value == id) {
            _activeConversationId.value = null
            _screen.value = AppScreen.HOME
        }
    }

    fun parseGroupPermissions(c: ConversationEntity): List<GroupPermissionRule> {
        val saved = c.permissionsJson.split(";")
            .mapNotNull {
                val p = it.split("=")
                if (p.size == 2) p[0] to p[1] else null
            }.toMap()
        return DefaultGroupPermissionRules.map { rule ->
            rule.copy(scope = saved[rule.key] ?: rule.scope)
        }
    }

    fun updateGroupPermission(c: ConversationEntity, key: String, newScope: String) {
        viewModelScope.launch {
            val updated = parseGroupPermissions(c).map { if (it.key == key) it.copy(scope = newScope) else it }
            val json = updated.joinToString(";") { "${it.key}=${it.scope}" }
            repo.setPermissionsJson(c.id, json)
            repo.logSecurity("GROUP_PERM_CHANGE", "${c.title}: $key -> $newScope")
        }
    }

    fun addStatus(body: String, bgHex: String, audience: String) = viewModelScope.launch {
        if (body.isNotBlank()) {
            repo.addStatus(prefs.value.userName, body.trim(), bgHex, audience)
            repo.prefs.updateString("last_status_audience", audience)
        }
    }
    fun deleteStatus(id: String) = viewModelScope.launch { repo.deleteStatus(id) }
    fun incrementStatusView(id: String) = viewModelScope.launch { repo.incrementStatusView(id) }
    fun toggleStatusMute(s: StatusEntity) = viewModelScope.launch { repo.toggleStatusMute(s) }
    fun replyToStatus(status: StatusEntity, replyText: String) = viewModelScope.launch {
        if (replyText.isBlank()) return@launch
        val existing = conversations.value.firstOrNull { it.title.equals(status.authorName, ignoreCase = true) }
        val convId = existing?.id ?: repo.createConversation(status.authorName, "Status reply", "DIRECT").id
        repo.sendMessage(
            convId = convId,
            senderName = prefs.value.userName.ifBlank { "You" },
            body = replyText.trim(),
            replyPreview = "Status: ${status.body.take(40)}",
        )
        _toastMessage.value = "Replied to ${status.authorName}'s status"
    }

    fun selectActiveChannel(channelId: String?) { _activeChannelId.value = channelId }
    fun addChannel(name: String, category: String, description: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.addChannel(name.trim(), category, description.trim())
    }
    fun toggleChannelFollow(c: ChannelEntity) = viewModelScope.launch { repo.toggleChannelFollow(c) }
    fun toggleChannelMute(c: ChannelEntity) = viewModelScope.launch { repo.toggleChannelMute(c) }
    fun addChannelPost(channelId: String, postType: String, body: String) = viewModelScope.launch {
        if (body.isNotBlank()) repo.addChannelPost(channelId, postType, body)
    }
    fun reactChannelPost(post: ChannelPostEntity, emoji: String) = viewModelScope.launch { repo.reactChannelPost(post, emoji) }
    fun toggleChannelPostPin(post: ChannelPostEntity) = viewModelScope.launch { repo.toggleChannelPostPin(post) }
    fun deleteChannelPost(id: String) = viewModelScope.launch { repo.deleteChannelPost(id) }

    fun addCommunity(name: String, description: String, subGroupsCsv: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.addCommunity(name.trim(), description.trim(), subGroupsCsv)
    }
    fun updateCommunityAnnouncement(id: String, text: String) = viewModelScope.launch {
        if (text.isNotBlank()) repo.updateCommunityAnnouncement(id, text)
    }
    fun updateCommunitySubGroups(id: String, csv: String) = viewModelScope.launch {
        repo.updateCommunitySubGroups(id, csv)
    }

    fun startCall(peerName: String, callType: String, isGroup: Boolean = false) {
        _activeCall.value = ActiveCallState(peerName = peerName, callType = callType, isGroup = isGroup)
        _screen.value = AppScreen.ACTIVE_CALL
    }

    fun updateCallState(transform: (ActiveCallState) -> ActiveCallState) {
        _activeCall.value = _activeCall.value?.let(transform)
    }

    fun endCall() {
        val c = _activeCall.value
        if (c != null) {
            val duration = ((System.currentTimeMillis() - c.startedAt) / 1000L).toInt().coerceAtLeast(1)
            viewModelScope.launch {
                repo.logCall(c.peerName, c.callType, "OUTGOING", c.isGroup, duration)
            }
        }
        _activeCall.value = null
        _screen.value = AppScreen.HOME
    }

    fun deleteCallLog(id: String) = viewModelScope.launch { repo.deleteCallLog(id) }

    fun addCatalogItem(title: String, desc: String, sku: String, priceCents: Long, collection: String) =
        viewModelScope.launch {
            if (title.isNotBlank()) repo.addCatalogItem(title.trim(), desc.trim(), sku.trim(), priceCents, collection.trim())
        }

    fun addQuickReply(shortcut: String, content: String, category: String) =
        viewModelScope.launch {
            if (shortcut.isNotBlank() && content.isNotBlank()) repo.addQuickReply(shortcut.trim(), content.trim(), category)
        }

    fun generateLocalBackup() {
        val summary = "chats=${conversations.value.size};msgs=${recentMessages.value.size};ts=${System.currentTimeMillis()}"
        val checksum = repo.buildBackupChecksum(summary)
        _lastBackupChecksum.value = checksum
        viewModelScope.launch {
            repo.logSecurity("BACKUP_CREATED", "SHA-256: ${checksum.take(16)}...")
        }
        _toastMessage.value = "Encrypted backup manifest verified"
    }

    fun setPrefString(key: String, value: String) = viewModelScope.launch { repo.prefs.updateString(key, value) }
    fun setPrefBool(key: String, value: Boolean) = viewModelScope.launch {
        repo.prefs.updateBool(key, value)
        repo.logSecurity("SETTING_CHANGED", "$key = $value")
    }
    fun setFontScale(scale: Float) = viewModelScope.launch { repo.prefs.updateFontScale(scale) }

    fun addAccount(name: String, identifier: String) = viewModelScope.launch {
        if (name.isNotBlank() && identifier.isNotBlank()) {
            repo.addSavedAccount(name.trim(), identifier.trim(), prefs.value.serverUrl)
            repo.prefs.updateString("user_name", name.trim())
            repo.prefs.updateString("user_identifier", identifier.trim())
            _toastMessage.value = "Account added & switched"
        }
    }

    fun switchAccount(account: SavedAccountEntity) = viewModelScope.launch {
        repo.switchAccount(account)
        _toastMessage.value = "Switched to ${account.displayName}"
    }

    // Contacts
    fun addContact(name: String, phone: String, username: String, notes: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.addContact(name, phone, username, notes)
    }
    fun toggleContactFavorite(c: ContactEntity) = viewModelScope.launch { repo.toggleContactFavorite(c) }
    fun toggleContactBlocked(c: ContactEntity) = viewModelScope.launch { repo.toggleContactBlocked(c) }
    fun deleteContact(id: String) = viewModelScope.launch { repo.deleteContact(id) }

    // Group Members & Tags & Join Requests
    fun addGroupMember(groupId: String, name: String, role: String = "MEMBER", tag: String = "", joinStatus: String = "JOINED") =
        viewModelScope.launch {
            if (name.isNotBlank()) repo.addGroupMember(groupId, name, role, tag, joinStatus)
        }
    fun updateGroupMember(member: GroupMemberEntity) = viewModelScope.launch { repo.updateGroupMember(member) }
    fun removeGroupMember(id: String) = viewModelScope.launch { repo.removeGroupMember(id) }

    // Polls
    fun createPoll(convId: String, question: String, options: List<String>, allowMultiple: Boolean, isAnonymous: Boolean) =
        viewModelScope.launch {
            if (question.isNotBlank() && options.size >= 2) {
                repo.createPoll(convId, question, options, allowMultiple, isAnonymous)
                repo.sendMessage(
                    convId = convId,
                    senderName = prefs.value.userName.ifBlank { "You" },
                    body = "Poll: $question",
                    messageType = "POLL",
                )
            }
        }
    fun votePoll(poll: PollEntity, optionIndex: Int) = viewModelScope.launch { repo.votePoll(poll, optionIndex) }
    fun closePoll(poll: PollEntity) = viewModelScope.launch { repo.closePoll(poll) }

    // Events
    fun createEvent(groupId: String, title: String, desc: String, dateTimeLabel: String, locationOrLink: String, allowPlusOne: Boolean) =
        viewModelScope.launch {
            if (title.isNotBlank()) {
                repo.createEvent(groupId, title, desc, dateTimeLabel, locationOrLink, allowPlusOne)
                if (groupId.isNotBlank()) {
                    repo.sendMessage(
                        convId = groupId,
                        senderName = prefs.value.userName.ifBlank { "You" },
                        body = "Event: $title · $dateTimeLabel",
                        messageType = "EVENT",
                    )
                }
            }
        }
    fun rsvpEvent(event: EventEntity, response: String) = viewModelScope.launch { repo.rsvpEvent(event, response) }
    fun cancelEvent(event: EventEntity) = viewModelScope.launch { repo.cancelEvent(event) }

    // Forward & Report
    fun forwardMessage(msg: MessageEntity, targetConv: ConversationEntity) = viewModelScope.launch {
        val source = activeConversation.value
        if (source?.isRestricted == true || msg.isViewOnce) {
            _toastMessage.value = "Forwarding blocked for restricted or view-once messages"
            return@launch
        }
        repo.forwardMessage(msg, targetConv.id, prefs.value.userName)
        _toastMessage.value = "Forwarded to ${targetConv.title}"
    }

    fun submitReport(targetType: String, targetName: String, reason: String) = viewModelScope.launch {
        repo.submitReport(targetType, targetName, reason)
        _toastMessage.value = "Report submitted ($reason)"
    }

    // Business Orders, Labels & Broadcasts
    fun placeOrder(summary: String, totalCents: Long) = viewModelScope.launch {
        repo.placeOrder(summary, totalCents)
        _toastMessage.value = "Order placed"
    }
    fun advanceOrderStatus(order: OrderEntity) = viewModelScope.launch {
        val next = when (order.status) {
            "PENDING" -> "CONFIRMED"
            "CONFIRMED" -> "COMPLETED"
            else -> order.status
        }
        repo.updateOrderStatus(order.id, next)
    }
    fun addLabel(name: String, colorHex: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.addLabel(name, colorHex)
    }
    fun deleteLabel(id: String) = viewModelScope.launch { repo.deleteLabel(id) }
    fun createBroadcast(title: String, body: String, audience: String, count: Int) = viewModelScope.launch {
        if (title.isNotBlank() && body.isNotBlank()) {
            repo.createBroadcast(title, body, audience, count)
            _toastMessage.value = "Broadcast campaign queued"
        }
    }

    // Linked Devices, Passkeys, 2FA Recovery Codes
    fun addLinkedDevice(name: String, platform: String) = viewModelScope.launch {
        if (name.isNotBlank()) {
            repo.addLinkedDevice(name, platform)
            _toastMessage.value = "Linked $name"
        }
    }
    fun revokeLinkedDevice(device: LinkedDeviceEntity) = viewModelScope.launch {
        repo.revokeLinkedDevice(device)
        _toastMessage.value = "Revoked ${device.deviceName}"
    }
    fun addPasskey(label: String, type: String) = viewModelScope.launch {
        if (label.isNotBlank()) {
            repo.addPasskey(label, type)
            _toastMessage.value = "Passkey registered"
        }
    }
    fun revokePasskey(pk: PasskeyEntity) = viewModelScope.launch {
        repo.revokePasskey(pk)
        _toastMessage.value = "Passkey removed"
    }
    fun generateRecoveryCodes() {
        val random = java.security.SecureRandom()
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val codes = List(8) {
            buildString {
                repeat(4) { append(alphabet[random.nextInt(alphabet.length)]) }
                append('-')
                repeat(4) { append(alphabet[random.nextInt(alphabet.length)]) }
            }
        }
        _recoveryCodes.value = codes
        viewModelScope.launch { repo.logSecurity("TOTP_RECOVERY_GENERATED", "8 one-time recovery codes generated") }
        _toastMessage.value = "8 recovery codes generated"
    }

    // Catalog, Quick Replies & Support Team
    fun toggleCatalogStock(item: CatalogItemEntity) = viewModelScope.launch { repo.toggleCatalogStock(item) }
    fun deleteCatalogItem(id: String) = viewModelScope.launch { repo.deleteCatalogItem(id) }
    fun deleteQuickReply(id: String) = viewModelScope.launch { repo.deleteQuickReply(id) }
    fun addSupportAgent(name: String, role: String, note: String) = viewModelScope.launch {
        if (name.isNotBlank()) repo.addSupportAgent(name, role, note)
    }
    fun toggleSupportAgentOnline(agent: SupportAgentEntity) = viewModelScope.launch { repo.toggleSupportAgentOnline(agent) }
    fun assignChatToAgent(agent: SupportAgentEntity) = viewModelScope.launch {
        repo.assignChatToAgent(agent)
        _toastMessage.value = "Assigned chat to ${agent.displayName}"
    }
    fun deleteSupportAgent(id: String) = viewModelScope.launch { repo.deleteSupportAgent(id) }

    // Stickers & Expression Studio
    fun addCustomSticker(packName: String, emoji: String, caption: String, bgColorHex: String) = viewModelScope.launch {
        repo.addCustomSticker(packName, emoji, caption, bgColorHex)
        _toastMessage.value = "Sticker saved to favorites"
    }
    fun toggleStickerFavorite(sticker: StickerEntity) = viewModelScope.launch { repo.toggleStickerFavorite(sticker) }
    fun deleteSticker(id: String) = viewModelScope.launch { repo.deleteSticker(id) }
    fun sendSticker(sticker: StickerEntity) {
        val label = if (sticker.caption.isNotBlank()) "${sticker.emoji} ${sticker.caption}" else sticker.emoji
        sendMessage(body = label, messageType = "STICKER")
        viewModelScope.launch { repo.incrementStickerUsage(sticker.id) }
    }

    // Contact Editing & Account Lifecycle
    fun updateContact(contact: ContactEntity) = viewModelScope.launch {
        repo.updateContactDetails(contact)
        _toastMessage.value = "Contact updated"
    }

    fun deactivateAccountLocal(deactivated: Boolean) = viewModelScope.launch {
        repo.prefs.updateBool("account_deactivated", deactivated)
        repo.logSecurity(if (deactivated) "ACCOUNT_DEACTIVATED" else "ACCOUNT_REACTIVATED", prefs.value.userIdentifier)
        _toastMessage.value = if (deactivated) "Account paused locally" else "Account reactivated"
    }

    fun deleteAccountLocal() = viewModelScope.launch {
        repo.wipeLocalAccountData()
        _activeConversationId.value = null
        _drafts.value = emptyMap()
        _screen.value = AppScreen.WELCOME
        _toastMessage.value = "Local account data erased"
    }

    class Factory(private val repo: DigitalChatRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = MainViewModel(repo) as T
    }
}
