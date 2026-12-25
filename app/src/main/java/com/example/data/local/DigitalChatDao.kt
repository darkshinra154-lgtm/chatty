package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DigitalChatDao {
    @Query("SELECT * FROM conversations ORDER BY isPinned DESC, lastMessageTime DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE conversations SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE conversations SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE conversations SET isMuted = :muted WHERE id = :id")
    suspend fun setMuted(id: String, muted: Boolean)

    @Query("UPDATE conversations SET isLocked = :locked WHERE id = :id")
    suspend fun setLocked(id: String, locked: Boolean)

    @Query("UPDATE conversations SET isRestricted = :restricted WHERE id = :id")
    suspend fun setRestricted(id: String, restricted: Boolean)

    @Query("UPDATE conversations SET disappearingSeconds = :seconds WHERE id = :id")
    suspend fun setDisappearing(id: String, seconds: Int)

    @Query("UPDATE conversations SET permissionsJson = :json WHERE id = :id")
    suspend fun setPermissionsJson(id: String, json: String)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE id = :id")
    suspend fun clearUnread(id: String)

    @Query("UPDATE conversations SET unreadCount = :count WHERE id = :id")
    suspend fun setUnreadCount(id: String, count: Int)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY createdAt ASC")
    fun observeMessages(convId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY createdAt DESC LIMIT 100")
    fun observeRecentMessages(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("UPDATE messages SET body = :body, isEdited = 1 WHERE id = :id")
    suspend fun editMessage(id: String, body: String)

    @Query("UPDATE messages SET deletedForEveryone = 1, body = 'This message was deleted' WHERE id = :id")
    suspend fun deleteMessageForEveryone(id: String)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessageForMe(id: String)

    @Query("UPDATE messages SET isPinned = :pinned WHERE id = :id")
    suspend fun setMessagePinned(id: String, pinned: Boolean)

    @Query("UPDATE messages SET isStarred = :starred WHERE id = :id")
    suspend fun setMessageStarred(id: String, starred: Boolean)

    @Query("UPDATE messages SET reactionsCsv = :reactions WHERE id = :id")
    suspend fun setMessageReactions(id: String, reactions: String)

    @Query("UPDATE messages SET viewOnceOpened = 1 WHERE id = :id")
    suspend fun markViewOnceOpened(id: String)

    @Query("UPDATE messages SET translatedText = :translated WHERE id = :id")
    suspend fun setTranslatedText(id: String, translated: String)

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateMessageStatus(id: String, status: String)

    @Query("DELETE FROM messages WHERE conversationId = :convId")
    suspend fun clearConversationMessages(convId: String)

    @Query("SELECT * FROM statuses WHERE expiresAt > :now ORDER BY createdAt DESC")
    fun observeStatuses(now: Long): Flow<List<StatusEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatus(status: StatusEntity)

    @Query("DELETE FROM statuses WHERE id = :id")
    suspend fun deleteStatus(id: String)

    @Query("UPDATE statuses SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementStatusView(id: String)

    @Query("UPDATE statuses SET isMuted = :muted WHERE id = :id")
    suspend fun setStatusMuted(id: String, muted: Boolean)

    @Query("DELETE FROM messages WHERE messageType IN ('IMAGE','VIDEO','DOCUMENT','VOICE')")
    suspend fun clearMediaMessagesOnly()

    @Query("DELETE FROM messages WHERE conversationId = :convId AND messageType IN ('IMAGE','VIDEO','DOCUMENT','VOICE')")
    suspend fun clearConvMediaOnly(convId: String)

    @Query("SELECT * FROM channels ORDER BY isFollowing DESC, followersCount DESC")
    fun observeChannels(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET isFollowing = :following, followersCount = followersCount + :delta WHERE id = :id")
    suspend fun toggleChannelFollow(id: String, following: Boolean, delta: Int)

    @Query("UPDATE channels SET isMuted = :muted WHERE id = :id")
    suspend fun setChannelMuted(id: String, muted: Boolean)

    @Query("UPDATE channels SET latestPost = :post, latestPostViews = latestPostViews + 1 WHERE id = :id")
    suspend fun updateChannelLatestPost(id: String, post: String)

    @Query("SELECT * FROM communities ORDER BY name ASC")
    fun observeCommunities(): Flow<List<CommunityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCommunity(community: CommunityEntity)

    @Query("UPDATE communities SET latestAnnouncement = :announcement WHERE id = :id")
    suspend fun updateCommunityAnnouncement(id: String, announcement: String)

    @Query("UPDATE communities SET subGroupsCsv = :subGroups WHERE id = :id")
    suspend fun updateCommunitySubGroups(id: String, subGroups: String)

    @Query("SELECT * FROM call_logs ORDER BY timestamp DESC")
    fun observeCallLogs(): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCallLog(log: CallLogEntity)

    @Query("DELETE FROM call_logs WHERE id = :id")
    suspend fun deleteCallLog(id: String)

    @Query("SELECT * FROM catalog_items ORDER BY title ASC")
    fun observeCatalog(): Flow<List<CatalogItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogItem(item: CatalogItemEntity)

    @Query("DELETE FROM catalog_items WHERE id = :id")
    suspend fun deleteCatalogItem(id: String)

    @Query("UPDATE catalog_items SET inStock = :inStock WHERE id = :id")
    suspend fun setCatalogStock(id: String, inStock: Boolean)

    @Query("SELECT * FROM quick_replies ORDER BY shortcut ASC")
    fun observeQuickReplies(): Flow<List<QuickReplyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuickReply(reply: QuickReplyEntity)

    @Query("DELETE FROM quick_replies WHERE id = :id")
    suspend fun deleteQuickReply(id: String)

    @Query("SELECT * FROM security_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeSecurityLogs(): Flow<List<SecurityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityLog(log: SecurityLogEntity)

    @Query("SELECT * FROM saved_accounts ORDER BY isActive DESC, displayName ASC")
    fun observeAccounts(): Flow<List<SavedAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: SavedAccountEntity)

    @Query("UPDATE saved_accounts SET isActive = (id = :id)")
    suspend fun setActiveAccount(id: String)

    @Query("SELECT * FROM messages WHERE isStarred = 1 ORDER BY createdAt DESC")
    fun observeStarredMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM contacts ORDER BY isFavorite DESC, displayName ASC")
    fun observeContacts(): Flow<List<ContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: ContactEntity)

    @Query("UPDATE contacts SET isFavorite = :fav WHERE id = :id")
    suspend fun setContactFavorite(id: String, fav: Boolean)

    @Query("UPDATE contacts SET isBlocked = :blocked WHERE id = :id")
    suspend fun setContactBlocked(id: String, blocked: Boolean)

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContact(id: String)

    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY joinStatus DESC, role ASC, displayName ASC")
    fun observeGroupMembers(groupId: String): Flow<List<GroupMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroupMember(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE id = :id")
    suspend fun deleteGroupMember(id: String)

    @Query("SELECT * FROM polls WHERE conversationId = :convId ORDER BY createdAt DESC")
    fun observePolls(convId: String): Flow<List<PollEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPoll(poll: PollEntity)

    @Query("SELECT * FROM events ORDER BY isCancelled ASC, createdAt DESC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: EventEntity)

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Query("UPDATE orders SET status = :status WHERE id = :id")
    suspend fun updateOrderStatus(id: String, status: String)

    @Query("SELECT * FROM customer_labels ORDER BY name ASC")
    fun observeLabels(): Flow<List<LabelEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabel(label: LabelEntity)

    @Query("DELETE FROM customer_labels WHERE id = :id")
    suspend fun deleteLabel(id: String)

    @Query("SELECT * FROM broadcasts ORDER BY createdAt DESC")
    fun observeBroadcasts(): Flow<List<BroadcastEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBroadcast(broadcast: BroadcastEntity)

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: ReportEntity)

    @Query("SELECT * FROM channel_posts WHERE channelId = :channelId ORDER BY isPinned DESC, createdAt DESC")
    fun observeChannelPosts(channelId: String): Flow<List<ChannelPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannelPost(post: ChannelPostEntity)

    @Query("UPDATE channel_posts SET isPinned = :pinned WHERE id = :id")
    suspend fun setChannelPostPinned(id: String, pinned: Boolean)

    @Query("UPDATE channel_posts SET reactionsCsv = :reactions WHERE id = :id")
    suspend fun setChannelPostReactions(id: String, reactions: String)

    @Query("UPDATE channel_posts SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementChannelPostView(id: String)

    @Query("DELETE FROM channel_posts WHERE id = :id")
    suspend fun deleteChannelPost(id: String)

    @Query("SELECT * FROM linked_devices ORDER BY isCurrent DESC, lastActiveAt DESC")
    fun observeLinkedDevices(): Flow<List<LinkedDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLinkedDevice(device: LinkedDeviceEntity)

    @Query("DELETE FROM linked_devices WHERE id = :id")
    suspend fun deleteLinkedDevice(id: String)

    @Query("SELECT * FROM passkeys ORDER BY createdAt DESC")
    fun observePasskeys(): Flow<List<PasskeyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPasskey(passkey: PasskeyEntity)

    @Query("DELETE FROM passkeys WHERE id = :id")
    suspend fun deletePasskey(id: String)

    @Query("SELECT * FROM support_agents ORDER BY isOnline DESC, displayName ASC")
    fun observeSupportAgents(): Flow<List<SupportAgentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupportAgent(agent: SupportAgentEntity)

    @Query("DELETE FROM support_agents WHERE id = :id")
    suspend fun deleteSupportAgent(id: String)

    @Query("SELECT * FROM stickers ORDER BY isFavorite DESC, usageCount DESC, createdAt DESC")
    fun observeStickers(): Flow<List<StickerEntity>>

    @Query("SELECT COUNT(*) FROM stickers")
    suspend fun countStickers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSticker(sticker: StickerEntity)

    @Query("UPDATE stickers SET isFavorite = :favorite WHERE id = :id")
    suspend fun setStickerFavorite(id: String, favorite: Boolean)

    @Query("UPDATE stickers SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementStickerUsage(id: String)

    @Query("DELETE FROM stickers WHERE id = :id")
    suspend fun deleteSticker(id: String)

    @Query("DELETE FROM messages")
    suspend fun wipeMessages()

    @Query("DELETE FROM conversations")
    suspend fun wipeConversations()

    @Query("DELETE FROM contacts")
    suspend fun wipeContacts()
}
