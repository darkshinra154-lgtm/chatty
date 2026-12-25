package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        StatusEntity::class,
        ChannelEntity::class,
        CommunityEntity::class,
        CallLogEntity::class,
        CatalogItemEntity::class,
        QuickReplyEntity::class,
        SecurityLogEntity::class,
        SavedAccountEntity::class,
        ContactEntity::class,
        GroupMemberEntity::class,
        PollEntity::class,
        EventEntity::class,
        OrderEntity::class,
        LabelEntity::class,
        BroadcastEntity::class,
        ReportEntity::class,
        ChannelPostEntity::class,
        LinkedDeviceEntity::class,
        PasskeyEntity::class,
        SupportAgentEntity::class,
        StickerEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class DigitalChatDatabase : RoomDatabase() {
    abstract fun dao(): DigitalChatDao

    companion object {
        @Volatile private var instance: DigitalChatDatabase? = null

        fun getInstance(context: Context): DigitalChatDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DigitalChatDatabase::class.java,
                    "digital_chat.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
