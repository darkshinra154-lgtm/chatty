package com.example.data.repository

import com.example.core.CryptoHelpers
import com.example.data.local.*
import com.example.data.remote.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed class ServerStatus {
    data object Checking : ServerStatus()
    data class Connected(val service: String, val realtime: String) : ServerStatus()
    data class Offline(val reason: String) : ServerStatus()
}

data class GroupPermissionRule(
    val key: String,
    val labelEn: String,
    val labelAr: String,
    val scope: String, // ALL, MODERATORS, ADMINS, OWNER, NOBODY
)

val DefaultGroupPermissionRules = listOf(
    GroupPermissionRule("send_messages", "Send messages", "إرسال الرسائل", "ALL"),
    GroupPermissionRule("send_images", "Send images", "إرسال الصور", "ALL"),
    GroupPermissionRule("send_videos", "Send videos", "إرسال الفيديو", "ALL"),
    GroupPermissionRule("send_documents", "Send documents", "إرسال المستندات", "ALL"),
    GroupPermissionRule("send_links", "Send links", "إرسال الروابط", "ALL"),
    GroupPermissionRule("send_stickers", "Send stickers & GIFs", "إرسال الملصقات", "ALL"),
    GroupPermissionRule("send_polls", "Create polls", "إنشاء الاستطلاعات", "ALL"),
    GroupPermissionRule("create_events", "Create events", "إنشاء الأحداث", "ALL"),
    GroupPermissionRule("pin_messages", "Pin messages", "تثبيت الرسائل", "ADMINS"),
    GroupPermissionRule("delete_others_messages", "Delete others' messages", "حذف رسائل الآخرين", "MODERATORS"),
    GroupPermissionRule("edit_info", "Edit group info", "تعديل معلومات المجموعة", "ADMINS"),
    GroupPermissionRule("change_avatar", "Change group avatar", "تغيير صورة المجموعة", "ADMINS"),
    GroupPermissionRule("change_name", "Change group name", "تغيير اسم المجموعة", "ADMINS"),
    GroupPermissionRule("change_description", "Change description", "تغيير الوصف", "ADMINS"),
    GroupPermissionRule("add_members", "Add members", "إضافة أعضاء", "ALL"),
    GroupPermissionRule("remove_members", "Remove members", "إزالة أعضاء", "ADMINS"),
    GroupPermissionRule("create_invites", "Create invite links", "إنشاء روابط الدعوة", "ADMINS"),
    GroupPermissionRule("share_invite_link", "Share invite links", "مشاركة رابط الدعوة", "ALL"),
    GroupPermissionRule("approve_join_requests", "Approve join requests", "الموافقة على طلبات الانضمام", "ADMINS"),
    GroupPermissionRule("assign_admins", "Assign admins", "تعيين المديرين", "OWNER"),
    GroupPermissionRule("remove_admins", "Remove admins", "إزالة مدير", "OWNER"),
    GroupPermissionRule("change_permissions", "Change permissions", "تغيير الصلاحيات", "OWNER"),
    GroupPermissionRule("send_announcements", "Send announcements", "إرسال الإعلانات", "ADMINS"),
    GroupPermissionRule("use_mention_all", "Use @all mention", "استخدام @all", "ADMINS"),
    GroupPermissionRule("share_history_new_members", "Share history to new members", "مشاركة السجل للأعضاء الجدد", "ADMINS"),
    GroupPermissionRule("start_group_calls", "Start group calls", "بدء المكالمات الجماعية", "ALL"),
)

class DigitalChatRepository(
    private val dao: DigitalChatDao,
    val prefs: SessionPreferences,
) {
    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val recentMessages: Flow<List<MessageEntity>> = dao.observeRecentMessages()
    val channels: Flow<List<ChannelEntity>> = dao.observeChannels()
    val communities: Flow<List<CommunityEntity>> = dao.observeCommunities()
    val callLogs: Flow<List<CallLogEntity>> = dao.observeCallLogs()
    val catalog: Flow<List<CatalogItemEntity>> = dao.observeCatalog()
    val quickReplies: Flow<List<QuickReplyEntity>> = dao.observeQuickReplies()
    val securityLogs: Flow<List<SecurityLogEntity>> = dao.observeSecurityLogs()
    val accounts: Flow<List<SavedAccountEntity>> = dao.observeAccounts()
    val starredMessages: Flow<List<MessageEntity>> = dao.observeStarredMessages()
    val contacts: Flow<List<ContactEntity>> = dao.observeContacts()
    val events: Flow<List<EventEntity>> = dao.observeEvents()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val labels: Flow<List<LabelEntity>> = dao.observeLabels()
    val broadcasts: Flow<List<BroadcastEntity>> = dao.observeBroadcasts()
    val reports: Flow<List<ReportEntity>> = dao.observeReports()
    val linkedDevices: Flow<List<LinkedDeviceEntity>> = dao.observeLinkedDevices()
    val passkeys: Flow<List<PasskeyEntity>> = dao.observePasskeys()
    val supportAgents: Flow<List<SupportAgentEntity>> = dao.observeSupportAgents()
    val stickers: Flow<List<StickerEntity>> = dao.observeStickers()

    fun observeMessages(convId: String): Flow<List<MessageEntity>> = dao.observeMessages(convId)
    fun observeStatuses(): Flow<List<StatusEntity>> = dao.observeStatuses(System.currentTimeMillis())
    fun observeGroupMembers(groupId: String): Flow<List<GroupMemberEntity>> = dao.observeGroupMembers(groupId)
    fun observePolls(convId: String): Flow<List<PollEntity>> = dao.observePolls(convId)
    fun observeChannelPosts(channelId: String): Flow<List<ChannelPostEntity>> = dao.observeChannelPosts(channelId)

    suspend fun pingServer(serverUrl: String): ServerStatus {
        return try {
            val api = NetworkModule.createApi(serverUrl)
            val res = api.health()
            if (res.ok) ServerStatus.Connected(res.service, res.realtime)
            else ServerStatus.Offline("Database or storage not ready")
        } catch (e: Exception) {
            ServerStatus.Offline(e.message ?: "Unreachable")
        }
    }

    suspend fun fetchProviders(serverUrl: String): List<AuthProviderDto> {
        return try {
            NetworkModule.createApi(serverUrl).getProviders().providers
        } catch (_: Exception) {
            listOf(
                AuthProviderDto("local", "Email / Phone / Username", "LOCAL", true, true, "LOCAL_ONLY"),
                AuthProviderDto("google", "Google OAuth 2.0", "OAUTH2", false, false, "NOT_CONFIGURED", listOf("clientId", "clientSecret")),
                AuthProviderDto("github", "GitHub OAuth", "OAUTH2", false, false, "NOT_CONFIGURED", listOf("clientId", "clientSecret")),
                AuthProviderDto("apple", "Apple Sign-In", "OIDC", false, false, "NOT_CONFIGURED", listOf("teamId", "keyId")),
                AuthProviderDto("oidc", "Generic OpenID Connect", "OIDC", false, false, "NOT_CONFIGURED", listOf("issuer", "clientId")),
            )
        }
    }

    suspend fun loginRemote(serverUrl: String, identifier: String, password: String): Result<AuthResponse> {
        return try {
            val res = NetworkModule.createApi(serverUrl).login(LoginRequest(identifier, password))
            if (res.ok && res.accessToken != null) {
                prefs.saveSession(
                    accessToken = res.accessToken,
                    refreshToken = res.refreshToken ?: "",
                    displayName = res.user?.display_name ?: res.user?.username ?: identifier,
                    identifier = identifier,
                )
                logSecurity("LOGIN_REMOTE_OK", "Signed in to $serverUrl")
                Result.success(res)
            } else {
                Result.failure(IllegalStateException("Invalid response from server"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerRemote(
        serverUrl: String,
        displayName: String,
        identifier: String,
        password: String,
    ): Result<AuthResponse> {
        return try {
            val isEmail = identifier.contains("@")
            val isPhone = identifier.startsWith("+")
            val req = RegisterRequest(
                displayName = displayName,
                email = if (isEmail) identifier else null,
                phoneE164 = if (isPhone) identifier else null,
                username = if (!isEmail && !isPhone) identifier else null,
                password = password,
            )
            val res = NetworkModule.createApi(serverUrl).register(req)
            if (res.ok && res.accessToken != null) {
                prefs.saveSession(
                    accessToken = res.accessToken,
                    refreshToken = res.refreshToken ?: "",
                    displayName = displayName,
                    identifier = identifier,
                )
                logSecurity("REGISTER_REMOTE_OK", "Account created on $serverUrl")
                Result.success(res)
            } else {
                Result.failure(IllegalStateException("Registration failed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createConversation(
        title: String,
        subtitle: String,
        type: String,
        isWork: Boolean = false,
    ): ConversationEntity {
        val id = UUID.randomUUID().toString()
        val entity = ConversationEntity(
            id = id,
            title = title.trim(),
            subtitle = subtitle.trim(),
            type = type,
            lastMessagePreview = if (type == "GROUP") "Group created · 26 permissions active" else "Conversation started",
            isWork = isWork,
            memberCount = if (type == "GROUP") 3 else 2,
            inviteCode = if (type == "GROUP") "dc-${id.take(8)}" else "",
            permissionsJson = DefaultGroupPermissionRules.joinToString(";") { "${it.key}=${it.scope}" },
        )
        dao.upsertConversation(entity)
        return entity
    }

    suspend fun sendMessage(
        convId: String,
        senderName: String,
        body: String,
        messageType: String = "TEXT",
        replyToId: String? = null,
        replyPreview: String? = null,
        isViewOnce: Boolean = false,
        disappearingSeconds: Int = 0,
        serverUrl: String = "",
        accessToken: String = "",
    ): MessageEntity {
        val id = UUID.randomUUID().toString()
        val idempotency = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val msg = MessageEntity(
            id = id,
            conversationId = convId,
            clientIdempotencyKey = idempotency,
            senderId = "me",
            senderName = senderName.ifBlank { "You" },
            isOutgoing = true,
            messageType = messageType,
            body = body,
            status = "PENDING",
            replyToId = replyToId,
            replyPreview = replyPreview,
            isViewOnce = isViewOnce,
            createdAt = now,
            expiresAt = if (disappearingSeconds > 0) now + disappearingSeconds * 1000L else null,
        )
        dao.upsertMessage(msg)

        // Attempt live sync to Node.js backend if authenticated
        if (accessToken.isNotBlank() && serverUrl.isNotBlank()) {
            runCatching {
                NetworkModule.createApi(serverUrl).sendMessage(
                    bearer = "Bearer $accessToken",
                    conversationId = convId,
                    body = SendMessageRequest(
                        messageType = messageType,
                        body = body,
                        replyToMessageId = replyToId,
                        isViewOnce = isViewOnce,
                        clientIdempotencyKey = idempotency,
                    ),
                )
            }.onSuccess {
                dao.updateMessageStatus(id, "SENT")
            }.onFailure {
                dao.updateMessageStatus(id, "PENDING")
            }
        }
        return msg
    }

    suspend fun toggleReaction(msg: MessageEntity, emoji: String) {
        val map = msg.reactionsCsv
            .split(",")
            .mapNotNull {
                val p = it.split(":")
                if (p.size == 2) p[0] to (p[1].toIntOrNull() ?: 1) else null
            }
            .toMap()
            .toMutableMap()
        if (map.containsKey(emoji)) {
            val next = (map[emoji] ?: 1) - 1
            if (next <= 0) map.remove(emoji) else map[emoji] = next
        } else {
            map[emoji] = 1
        }
        val serialized = map.entries.joinToString(",") { "${it.key}:${it.value}" }
        dao.setMessageReactions(msg.id, serialized)
    }

    suspend fun editMessage(id: String, newBody: String) = dao.editMessage(id, newBody)
    suspend fun deleteMessageForMe(id: String) = dao.deleteMessageForMe(id)
    suspend fun deleteMessageForEveryone(id: String) = dao.deleteMessageForEveryone(id)
    suspend fun toggleMessagePin(msg: MessageEntity) = dao.setMessagePinned(msg.id, !msg.isPinned)
    suspend fun toggleMessageStar(msg: MessageEntity) = dao.setMessageStarred(msg.id, !msg.isStarred)
    suspend fun markViewOnceOpened(id: String) = dao.markViewOnceOpened(id)
    suspend fun setTranslatedText(id: String, text: String) = dao.setTranslatedText(id, text)

    suspend fun setConvPinned(id: String, v: Boolean) = dao.setPinned(id, v)
    suspend fun setConvArchived(id: String, v: Boolean) = dao.setArchived(id, v)
    suspend fun setConvFavorite(id: String, v: Boolean) = dao.setFavorite(id, v)
    suspend fun setConvMuted(id: String, v: Boolean) = dao.setMuted(id, v)
    suspend fun setConvLocked(id: String, v: Boolean) = dao.setLocked(id, v)
    suspend fun setConvRestricted(id: String, v: Boolean) = dao.setRestricted(id, v)
    suspend fun setConvDisappearing(id: String, s: Int) = dao.setDisappearing(id, s)
    suspend fun setPermissionsJson(id: String, json: String) = dao.setPermissionsJson(id, json)
    suspend fun clearUnread(id: String) = dao.clearUnread(id)
    suspend fun markUnread(id: String) = dao.setUnreadCount(id, 1)
    suspend fun clearConversationMessages(id: String) = dao.clearConversationMessages(id)
    suspend fun clearConvMediaOnly(id: String) = dao.clearConvMediaOnly(id)
    suspend fun clearAllMediaMessagesOnly() = dao.clearMediaMessagesOnly()
    suspend fun deleteConversation(id: String) = dao.deleteConversation(id)

    suspend fun addStatus(author: String, body: String, bgHex: String, audience: String) {
        dao.upsertStatus(
            StatusEntity(
                id = UUID.randomUUID().toString(),
                authorName = author.ifBlank { "You" },
                isMine = true,
                body = body,
                bgColorHex = bgHex,
                audience = audience,
            ),
        )
    }

    suspend fun deleteStatus(id: String) = dao.deleteStatus(id)

    suspend fun addChannel(name: String, category: String, description: String) {
        dao.upsertChannel(
            ChannelEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'),
                category = category,
                description = description,
                followersCount = 1,
                isFollowing = true,
                latestPost = "Channel created on Digital Chat.",
                latestPostViews = 1,
            ),
        )
    }

    suspend fun toggleChannelFollow(channel: ChannelEntity) {
        val next = !channel.isFollowing
        dao.toggleChannelFollow(channel.id, next, if (next) 1 else -1)
    }

    suspend fun addCommunity(name: String, description: String, subGroupsCsv: String) {
        dao.upsertCommunity(
            CommunityEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                description = description,
                memberCount = 1,
                subGroupsCsv = subGroupsCsv.ifBlank { "Announcements,General" },
                latestAnnouncement = "Welcome to $name!",
            ),
        )
    }

    suspend fun logCall(peerName: String, callType: String, direction: String, isGroup: Boolean, durationSec: Int) {
        dao.upsertCallLog(
            CallLogEntity(
                id = UUID.randomUUID().toString(),
                peerName = peerName,
                callType = callType,
                direction = direction,
                isGroup = isGroup,
                durationSeconds = durationSec,
            ),
        )
    }

    suspend fun deleteCallLog(id: String) = dao.deleteCallLog(id)

    suspend fun addCatalogItem(title: String, desc: String, sku: String, priceCents: Long, collection: String) {
        dao.upsertCatalogItem(
            CatalogItemEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                description = desc,
                sku = sku.ifBlank { "SKU-${System.currentTimeMillis() % 10000}" },
                collection = collection.ifBlank { "General" },
                priceCents = priceCents,
            ),
        )
    }

    suspend fun addQuickReply(shortcut: String, content: String, category: String) {
        dao.upsertQuickReply(
            QuickReplyEntity(
                id = UUID.randomUUID().toString(),
                shortcut = if (shortcut.startsWith("/")) shortcut else "/$shortcut",
                category = category,
                content = content,
            ),
        )
    }

    suspend fun logSecurity(eventType: String, details: String) {
        dao.insertSecurityLog(
            SecurityLogEntity(
                id = UUID.randomUUID().toString(),
                eventType = eventType,
                details = details,
            ),
        )
    }

    suspend fun addSavedAccount(displayName: String, identifier: String, serverUrl: String) {
        val id = UUID.randomUUID().toString()
        dao.upsertAccount(
            SavedAccountEntity(
                id = id,
                displayName = displayName,
                identifier = identifier,
                username = identifier.substringBefore("@"),
                about = "Using Digital Chat",
                serverUrl = serverUrl,
                isActive = true,
            ),
        )
        dao.setActiveAccount(id)
    }

    suspend fun switchAccount(account: SavedAccountEntity) {
        dao.setActiveAccount(account.id)
        prefs.updateString("user_name", account.displayName)
        prefs.updateString("user_identifier", account.identifier)
        prefs.updateString("server_url", account.serverUrl)
    }

    fun buildBackupChecksum(summary: String): String = CryptoHelpers.sha256Hex(summary)

    // --- Contacts & Blocking ---
    suspend fun addContact(name: String, phone: String, username: String, notes: String) {
        dao.upsertContact(
            ContactEntity(
                id = UUID.randomUUID().toString(),
                displayName = name.trim(),
                phoneE164 = phone.trim(),
                username = username.trim().removePrefix("@"),
                notes = notes.trim(),
            ),
        )
    }

    suspend fun toggleContactFavorite(c: ContactEntity) = dao.setContactFavorite(c.id, !c.isFavorite)
    suspend fun toggleContactBlocked(c: ContactEntity) {
        dao.setContactBlocked(c.id, !c.isBlocked)
        logSecurity(if (!c.isBlocked) "CONTACT_BLOCKED" else "CONTACT_UNBLOCKED", c.displayName)
    }
    suspend fun deleteContact(id: String) = dao.deleteContact(id)

    // --- Group Members & Tags & Join Requests ---
    suspend fun addGroupMember(groupId: String, name: String, role: String = "MEMBER", tag: String = "", joinStatus: String = "JOINED") {
        dao.upsertGroupMember(
            GroupMemberEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                displayName = name.trim(),
                role = role,
                customTag = tag.trim(),
                joinStatus = joinStatus,
            ),
        )
    }

    suspend fun updateGroupMember(member: GroupMemberEntity) = dao.upsertGroupMember(member)
    suspend fun removeGroupMember(id: String) = dao.deleteGroupMember(id)

    // --- Interactive Polls ---
    suspend fun createPoll(convId: String, question: String, options: List<String>, allowMultiple: Boolean, isAnonymous: Boolean): PollEntity {
        val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }
        val poll = PollEntity(
            id = UUID.randomUUID().toString(),
            conversationId = convId,
            question = question.trim(),
            optionsCsv = cleanOpts.joinToString("|"),
            votesCsv = List(cleanOpts.size) { "0" }.joinToString("|"),
            allowMultiple = allowMultiple,
            isAnonymous = isAnonymous,
        )
        dao.upsertPoll(poll)
        return poll
    }

    suspend fun votePoll(poll: PollEntity, optionIndex: Int) {
        if (poll.isClosed) return
        val votes = poll.votesCsv.split("|").map { it.toIntOrNull() ?: 0 }.toMutableList()
        if (optionIndex !in votes.indices) return
        val selected = poll.mySelectionsCsv.split(",").mapNotNull { it.toIntOrNull() }.toMutableSet()
        if (selected.contains(optionIndex)) {
            selected.remove(optionIndex)
            votes[optionIndex] = (votes[optionIndex] - 1).coerceAtLeast(0)
        } else {
            if (!poll.allowMultiple) {
                selected.forEach { old -> if (old in votes.indices) votes[old] = (votes[old] - 1).coerceAtLeast(0) }
                selected.clear()
            }
            selected.add(optionIndex)
            votes[optionIndex] = votes[optionIndex] + 1
        }
        dao.upsertPoll(
            poll.copy(
                votesCsv = votes.joinToString("|"),
                mySelectionsCsv = selected.sorted().joinToString(","),
            ),
        )
    }

    suspend fun closePoll(poll: PollEntity) = dao.upsertPoll(poll.copy(isClosed = true))

    // --- Events & RSVP ---
    suspend fun createEvent(groupId: String, title: String, desc: String, dateTimeLabel: String, locationOrLink: String, allowPlusOne: Boolean) {
        dao.upsertEvent(
            EventEntity(
                id = UUID.randomUUID().toString(),
                groupId = groupId,
                title = title.trim(),
                description = desc.trim(),
                dateTimeLabel = dateTimeLabel.trim(),
                locationOrLink = locationOrLink.trim(),
                allowPlusOne = allowPlusOne,
            ),
        )
    }

    suspend fun rsvpEvent(event: EventEntity, response: String) {
        val old = event.myRsvp
        var going = event.goingCount
        var maybe = event.maybeCount
        if (old == "GOING") going = (going - 1).coerceAtLeast(0)
        if (old == "MAYBE") maybe = (maybe - 1).coerceAtLeast(0)
        if (response == "GOING") going++
        if (response == "MAYBE") maybe++
        dao.upsertEvent(event.copy(myRsvp = response, goingCount = going, maybeCount = maybe))
    }

    suspend fun cancelEvent(event: EventEntity) = dao.upsertEvent(event.copy(isCancelled = true))

    // --- Forward Message ---
    suspend fun forwardMessage(source: MessageEntity, targetConvId: String, senderName: String): Boolean {
        val copy = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = targetConvId,
            clientIdempotencyKey = UUID.randomUUID().toString(),
            senderId = "me",
            senderName = senderName.ifBlank { "You" },
            isOutgoing = true,
            messageType = source.messageType,
            body = source.body,
            status = "PENDING",
            forwardedFrom = source.senderName,
        )
        dao.upsertMessage(copy)
        return true
    }

    // --- Business Orders, Labels, Broadcasts & Reports ---
    suspend fun placeOrder(summary: String, totalCents: Long) {
        dao.upsertOrder(
            OrderEntity(
                id = UUID.randomUUID().toString(),
                summary = summary,
                totalCents = totalCents,
            ),
        )
    }

    suspend fun updateOrderStatus(id: String, status: String) = dao.updateOrderStatus(id, status)

    suspend fun addLabel(name: String, colorHex: String) {
        dao.upsertLabel(LabelEntity(id = UUID.randomUUID().toString(), name = name.trim(), colorHex = colorHex))
    }

    suspend fun deleteLabel(id: String) = dao.deleteLabel(id)

    suspend fun createBroadcast(title: String, body: String, audienceLabel: String, recipientCount: Int) {
        dao.upsertBroadcast(
            BroadcastEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                body = body.trim(),
                audienceLabel = audienceLabel,
                recipientCount = recipientCount,
            ),
        )
    }

    suspend fun submitReport(targetType: String, targetName: String, reason: String) {
        dao.upsertReport(
            ReportEntity(
                id = UUID.randomUUID().toString(),
                targetType = targetType,
                targetName = targetName,
                reason = reason,
            ),
        )
        logSecurity("REPORT_SUBMITTED", "$targetType: $targetName ($reason)")
    }

    // --- Status Viewer, Mute & Views ---
    suspend fun incrementStatusView(id: String) = dao.incrementStatusView(id)
    suspend fun toggleStatusMute(s: StatusEntity) = dao.setStatusMuted(s.id, !s.isMuted)

    // --- Channels Feed, Reactions, Pin, Mute ---
    suspend fun toggleChannelMute(ch: ChannelEntity) = dao.setChannelMuted(ch.id, !ch.isMuted)
    suspend fun addChannelPost(channelId: String, postType: String, body: String) {
        val post = ChannelPostEntity(
            id = UUID.randomUUID().toString(),
            channelId = channelId,
            postType = postType,
            body = body.trim(),
        )
        dao.upsertChannelPost(post)
        dao.updateChannelLatestPost(channelId, body.trim())
    }
    suspend fun toggleChannelPostPin(post: ChannelPostEntity) = dao.setChannelPostPinned(post.id, !post.isPinned)
    suspend fun reactChannelPost(post: ChannelPostEntity, emoji: String) {
        val map = post.reactionsCsv.split(",").mapNotNull {
            val p = it.split(":")
            if (p.size == 2) p[0] to (p[1].toIntOrNull() ?: 1) else null
        }.toMap().toMutableMap()
        if (map.containsKey(emoji)) {
            val next = (map[emoji] ?: 1) - 1
            if (next <= 0) map.remove(emoji) else map[emoji] = next
        } else {
            map[emoji] = 1
        }
        dao.setChannelPostReactions(post.id, map.entries.joinToString(",") { "${it.key}:${it.value}" })
    }
    suspend fun deleteChannelPost(id: String) = dao.deleteChannelPost(id)

    // --- Communities Management ---
    suspend fun updateCommunityAnnouncement(id: String, announcement: String) =
        dao.updateCommunityAnnouncement(id, announcement.trim())
    suspend fun updateCommunitySubGroups(id: String, subGroupsCsv: String) =
        dao.updateCommunitySubGroups(id, subGroupsCsv.trim())

    // --- Linked Devices & Passkeys ---
    suspend fun addLinkedDevice(name: String, platform: String, locationLabel: String = "QR Paired Session") {
        dao.upsertLinkedDevice(
            LinkedDeviceEntity(
                id = UUID.randomUUID().toString(),
                deviceName = name.trim(),
                platform = platform,
                locationLabel = locationLabel,
                isCurrent = false,
            ),
        )
        logSecurity("DEVICE_LINKED", "$name ($platform)")
    }
    suspend fun revokeLinkedDevice(device: LinkedDeviceEntity) {
        dao.deleteLinkedDevice(device.id)
        logSecurity("DEVICE_REVOKED", "${device.deviceName} (${device.platform})")
    }

    suspend fun addPasskey(label: String, authenticatorType: String) {
        val hash = CryptoHelpers.sha256Hex("$label:${System.currentTimeMillis()}").take(16)
        dao.upsertPasskey(
            PasskeyEntity(
                id = UUID.randomUUID().toString(),
                label = label.trim(),
                authenticatorType = authenticatorType,
                fingerprintHash = hash,
            ),
        )
        logSecurity("PASSKEY_ADDED", label.trim())
    }
    suspend fun revokePasskey(passkey: PasskeyEntity) {
        dao.deletePasskey(passkey.id)
        logSecurity("PASSKEY_REVOKED", passkey.label)
    }

    // --- Catalog Stock/Delete & Quick Reply Delete & Support Team ---
    suspend fun toggleCatalogStock(item: CatalogItemEntity) = dao.setCatalogStock(item.id, !item.inStock)
    suspend fun deleteCatalogItem(id: String) = dao.deleteCatalogItem(id)
    suspend fun deleteQuickReply(id: String) = dao.deleteQuickReply(id)

    suspend fun addSupportAgent(displayName: String, role: String, internalNote: String) {
        dao.upsertSupportAgent(
            SupportAgentEntity(
                id = UUID.randomUUID().toString(),
                displayName = displayName.trim(),
                role = role,
                internalNote = internalNote.trim(),
            ),
        )
    }
    suspend fun toggleSupportAgentOnline(agent: SupportAgentEntity) =
        dao.upsertSupportAgent(agent.copy(isOnline = !agent.isOnline))
    suspend fun assignChatToAgent(agent: SupportAgentEntity) =
        dao.upsertSupportAgent(agent.copy(assignedChatsCount = agent.assignedChatsCount + 1))
    suspend fun deleteSupportAgent(id: String) = dao.deleteSupportAgent(id)

    // --- Stickers & Expression Studio ---
    suspend fun ensureStarterStickers() {
        if (dao.countStickers() > 0) return
        val starter = listOf(
            StickerEntity("st_1", "Essentials", "🚀", "Ship it!", "#00B8A9", isFavorite = true),
            StickerEntity("st_2", "Essentials", "🤝", "Agreed", "#2563EB", isFavorite = true),
            StickerEntity("st_3", "Essentials", "🔥", "Awesome", "#E11D48"),
            StickerEntity("st_4", "Work", "✅", "Done!", "#059669"),
            StickerEntity("st_5", "Work", "☕", "Break?", "#D97706"),
            StickerEntity("st_6", "Work", "📅", "Let's sync", "#7C3AED"),
            StickerEntity("st_7", "Greetings", "👋", "Salam!", "#00897B", isFavorite = true),
            StickerEntity("st_8", "Greetings", "🎉", "Congrats!", "#DB2777"),
            StickerEntity("st_9", "Reactions", "🛡️", "Secured", "#0F766E"),
            StickerEntity("st_10", "Reactions", "⚡", "Fast!", "#0284C7"),
        )
        starter.forEach { dao.upsertSticker(it) }
    }

    suspend fun addCustomSticker(packName: String, emoji: String, caption: String, bgColorHex: String) {
        dao.upsertSticker(
            StickerEntity(
                id = UUID.randomUUID().toString(),
                packName = packName.ifBlank { "Custom" },
                emoji = emoji.trim().ifBlank { "⭐" },
                caption = caption.trim(),
                bgColorHex = bgColorHex.ifBlank { "#00B8A9" },
                isFavorite = true,
                isCustom = true,
            ),
        )
    }

    suspend fun toggleStickerFavorite(sticker: StickerEntity) = dao.setStickerFavorite(sticker.id, !sticker.isFavorite)
    suspend fun incrementStickerUsage(id: String) = dao.incrementStickerUsage(id)
    suspend fun deleteSticker(id: String) = dao.deleteSticker(id)

    suspend fun updateContactDetails(contact: ContactEntity) {
        dao.upsertContact(contact)
        logSecurity("CONTACT_UPDATED", contact.displayName)
    }

    suspend fun wipeLocalAccountData() {
        dao.wipeMessages()
        dao.wipeConversations()
        dao.wipeContacts()
        prefs.clearSession()
        logSecurity("ACCOUNT_DELETED_LOCAL", "Cleared local chats, messages, contacts, and session")
    }
}
