package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val type: String = "DIRECT", // DIRECT, GROUP, COMMUNITY_ANNOUNCEMENT
    val lastMessagePreview: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val lastMessageStatus: String = "SENT",
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isFavorite: Boolean = false,
    val isMuted: Boolean = false,
    val isLocked: Boolean = false,
    val isWork: Boolean = false,
    val isRestricted: Boolean = false,
    val disappearingSeconds: Int = 0,
    val hasActiveStatus: Boolean = false,
    val isOnline: Boolean = false,
    val memberCount: Int = 2,
    val myRole: String = "OWNER", // OWNER, ADMIN, MODERATOR, MEMBER, RESTRICTED
    val inviteCode: String = "",
    val permissionsJson: String = "",
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val clientIdempotencyKey: String,
    val senderId: String,
    val senderName: String,
    val isOutgoing: Boolean,
    val messageType: String = "TEXT", // TEXT, VOICE, IMAGE, VIDEO, DOCUMENT, POLL, EVENT, PRODUCT_CARD, LINK, SYSTEM, ENCRYPTED
    val body: String,
    val status: String = "PENDING", // PENDING, SENDING, SENT, DELIVERED, READ, PLAYED, FAILED
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val reactionsCsv: String = "", // e.g., "👍:2,❤️:1"
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val isViewOnce: Boolean = false,
    val viewOnceOpened: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val forwardedFrom: String? = null,
    val translatedText: String? = null,
    val metadataJson: String = "{}",
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
)

@Entity(tableName = "statuses")
data class StatusEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val isMine: Boolean,
    val statusType: String = "TEXT",
    val body: String,
    val bgColorHex: String = "#0B2938",
    val audience: String = "CONTACTS", // CONTACTS, EXCEPT, ONLY
    val viewsCount: Int = 0,
    val isMuted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86_400_000L,
)

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val slug: String,
    val category: String,
    val description: String,
    val followersCount: Int,
    val isVerified: Boolean = false,
    val isFollowing: Boolean = false,
    val isMuted: Boolean = false,
    val latestPost: String = "",
    val latestPostViews: Int = 0,
)

@Entity(tableName = "communities")
data class CommunityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val memberCount: Int,
    val subGroupsCsv: String,
    val latestAnnouncement: String,
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey val id: String,
    val peerName: String,
    val callType: String, // AUDIO, VIDEO
    val direction: String, // OUTGOING, INCOMING, MISSED
    val isGroup: Boolean = false,
    val durationSeconds: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val sku: String,
    val collection: String,
    val priceCents: Long,
    val currency: String = "USD",
    val inStock: Boolean = true,
)

@Entity(tableName = "quick_replies")
data class QuickReplyEntity(
    @PrimaryKey val id: String,
    val shortcut: String,
    val category: String,
    val content: String,
)

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
    @PrimaryKey val id: String,
    val eventType: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_accounts")
data class SavedAccountEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val identifier: String,
    val username: String,
    val about: String,
    val serverUrl: String,
    val isActive: Boolean = false,
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val phoneE164: String = "",
    val username: String = "",
    val about: String = "Using Digital Chat",
    val isFavorite: Boolean = false,
    val isBlocked: Boolean = false,
    val isOnline: Boolean = false,
    val notes: String = "",
)

@Entity(tableName = "group_members")
data class GroupMemberEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val displayName: String,
    val role: String = "MEMBER", // OWNER, ADMIN, MODERATOR, MEMBER, RESTRICTED
    val customTag: String = "",
    val isMuted: Boolean = false,
    val warningsCount: Int = 0,
    val joinStatus: String = "JOINED", // JOINED, PENDING
)

@Entity(tableName = "polls")
data class PollEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val question: String,
    val optionsCsv: String, // "Thu|Fri|Mon"
    val votesCsv: String,   // "2|5|1"
    val mySelectionsCsv: String = "", // "1"
    val allowMultiple: Boolean = false,
    val isAnonymous: Boolean = false,
    val isClosed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val title: String,
    val description: String,
    val dateTimeLabel: String,
    val locationOrLink: String,
    val allowPlusOne: Boolean = false,
    val myRsvp: String = "GOING", // GOING, MAYBE, DECLINED
    val goingCount: Int = 1,
    val maybeCount: Int = 0,
    val isCancelled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val summary: String,
    val totalCents: Long,
    val currency: String = "USD",
    val status: String = "PENDING", // PENDING, CONFIRMED, COMPLETED, CANCELLED
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "customer_labels")
data class LabelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "#00D9C0",
)

@Entity(tableName = "broadcasts")
data class BroadcastEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val audienceLabel: String,
    val recipientCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val targetName: String,
    val reason: String,
    val status: String = "QUEUED_LOCAL",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "channel_posts")
data class ChannelPostEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val postType: String = "TEXT", // TEXT, POLL, LINK, ANNOUNCEMENT
    val body: String,
    val viewsCount: Int = 1,
    val reactionsCsv: String = "",
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "linked_devices")
data class LinkedDeviceEntity(
    @PrimaryKey val id: String,
    val deviceName: String,
    val platform: String = "Web", // Web, Desktop, Android Tablet, Linux CLI
    val locationLabel: String = "Local Session",
    val isCurrent: Boolean = false,
    val lastActiveAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "passkeys")
data class PasskeyEntity(
    @PrimaryKey val id: String,
    val label: String,
    val authenticatorType: String = "Platform Biometric",
    val fingerprintHash: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "support_agents")
data class SupportAgentEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val role: String = "AGENT", // SUPERVISOR, AGENT
    val isOnline: Boolean = true,
    val assignedChatsCount: Int = 0,
    val internalNote: String = "",
)

@Entity(tableName = "stickers")
data class StickerEntity(
    @PrimaryKey val id: String,
    val packName: String = "Essentials",
    val emoji: String,
    val caption: String = "",
    val bgColorHex: String = "#00D9C0",
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val usageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)
