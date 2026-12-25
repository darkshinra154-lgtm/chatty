package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "digital_chat_prefs")

data class UserPrefs(
    val serverUrl: String = BuildConfig.DEFAULT_SERVER_URL,
    val language: String = "en",
    val themeMode: String = "DARK",
    val fontScale: Float = 1.0f,
    val accessToken: String = "",
    val refreshToken: String = "",
    val isSignedIn: Boolean = false,
    val userName: String = "",
    val userIdentifier: String = "",
    val readReceipts: Boolean = true,
    val silenceUnknownCallers: Boolean = false,
    val scamAlerts: Boolean = true,
    val twoFactorEnabled: Boolean = false,
    val chatLockEnabled: Boolean = false,
    val aiFeaturesEnabled: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val notifMessages: Boolean = true,
    val notifGroups: Boolean = true,
    val notifMentionAll: Boolean = true,
    val notifCalls: Boolean = true,
    val notifPreview: Boolean = true,
    val lastSeenVisibility: String = "CONTACTS",
    val photoVisibility: String = "EVERYONE",
    val statusVisibility: String = "CONTACTS",
    val groupAddVisibility: String = "EVERYONE",
    val userUsername: String = "",
    val userAbout: String = "Hey there! I am using Digital Chat.",
    val availability: String = "AVAILABLE",
    val businessName: String = "",
    val businessCategory: String = "General",
    val businessHours: String = "Mon–Fri 09:00–18:00",
    val greetingMessage: String = "Welcome! How can we help you today?",
    val awayMessage: String = "We are away right now and will reply soon.",
    val greetingEnabled: Boolean = false,
    val awayEnabled: Boolean = false,
    val autoBackupSchedule: String = "OFF", // OFF, DAILY, WEEKLY, MONTHLY
    val lastStatusAudience: String = "CONTACTS",
    val chatWallpaper: String = "DEFAULT", // DEFAULT, OCEAN, EMERALD, MINIMAL
    val compactDensity: Boolean = false,
    val reducedMotion: Boolean = false,
    val defaultDisappearingSeconds: Int = 0,
    val customFolderName: String = "VIP",
    val dndEnabled: Boolean = false,
    val dndStartHour: String = "22:00",
    val dndEndHour: String = "07:00",
    val notifSound: String = "DEFAULT", // DEFAULT, CHIME, PULSE, SILENT
    val notifVibration: String = "SHORT", // SHORT, LONG, OFF
    val notifStatuses: Boolean = true,
    val notifChannels: Boolean = true,
    val unifiedPushEndpoint: String = "",
    val avatarStyle: String = "INITIALS", // INITIALS, RING, BADGE, MONO
    val avatarBgHex: String = "#00B8A9",
    val accountDeactivated: Boolean = false,
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_IDENTIFIER = stringPreferencesKey("user_identifier")
        val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
        val SILENCE_UNKNOWN = booleanPreferencesKey("silence_unknown_callers")
        val SCAM_ALERTS = booleanPreferencesKey("scam_alerts")
        val TWO_FACTOR = booleanPreferencesKey("two_factor_enabled")
        val CHAT_LOCK = booleanPreferencesKey("chat_lock_enabled")
        val AI_ENABLED = booleanPreferencesKey("ai_features_enabled")
        val DATA_SAVER = booleanPreferencesKey("data_saver_enabled")
        val NOTIF_MESSAGES = booleanPreferencesKey("notif_messages")
        val NOTIF_GROUPS = booleanPreferencesKey("notif_groups")
        val NOTIF_ALL = booleanPreferencesKey("notif_mention_all")
        val NOTIF_CALLS = booleanPreferencesKey("notif_calls")
        val NOTIF_PREVIEW = booleanPreferencesKey("notif_preview")
        val LAST_SEEN_VIS = stringPreferencesKey("last_seen_vis")
        val PHOTO_VIS = stringPreferencesKey("photo_vis")
        val STATUS_VIS = stringPreferencesKey("status_vis")
        val GROUP_ADD_VIS = stringPreferencesKey("group_add_vis")
        val USER_USERNAME = stringPreferencesKey("user_username")
        val USER_ABOUT = stringPreferencesKey("user_about")
        val AVAILABILITY = stringPreferencesKey("availability")
        val BIZ_NAME = stringPreferencesKey("biz_name")
        val BIZ_CATEGORY = stringPreferencesKey("biz_category")
        val BIZ_HOURS = stringPreferencesKey("biz_hours")
        val GREETING_MSG = stringPreferencesKey("greeting_msg")
        val AWAY_MSG = stringPreferencesKey("away_msg")
        val GREETING_EN = booleanPreferencesKey("greeting_enabled")
        val AWAY_EN = booleanPreferencesKey("away_enabled")
        val AUTO_BACKUP = stringPreferencesKey("auto_backup_schedule")
        val LAST_STATUS_AUD = stringPreferencesKey("last_status_audience")
        val CHAT_WALLPAPER = stringPreferencesKey("chat_wallpaper")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val CUSTOM_FOLDER = stringPreferencesKey("custom_folder_name")
        val DEFAULT_DISAPPEARING = stringPreferencesKey("default_disappearing_seconds")
        val DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        val DND_START = stringPreferencesKey("dnd_start_hour")
        val DND_END = stringPreferencesKey("dnd_end_hour")
        val NOTIF_SOUND = stringPreferencesKey("notif_sound")
        val NOTIF_VIBRATION = stringPreferencesKey("notif_vibration")
        val NOTIF_STATUSES = booleanPreferencesKey("notif_statuses")
        val NOTIF_CHANNELS = booleanPreferencesKey("notif_channels")
        val UNIFIED_PUSH = stringPreferencesKey("unified_push_endpoint")
        val AVATAR_STYLE = stringPreferencesKey("avatar_style")
        val AVATAR_BG = stringPreferencesKey("avatar_bg_hex")
        val ACCOUNT_DEACTIVATED = booleanPreferencesKey("account_deactivated")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            serverUrl = p[Keys.SERVER_URL] ?: BuildConfig.DEFAULT_SERVER_URL,
            language = p[Keys.LANGUAGE] ?: "en",
            themeMode = p[Keys.THEME] ?: "DARK",
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            accessToken = p[Keys.ACCESS_TOKEN] ?: "",
            refreshToken = p[Keys.REFRESH_TOKEN] ?: "",
            isSignedIn = p[Keys.SIGNED_IN] ?: false,
            userName = p[Keys.USER_NAME] ?: "",
            userIdentifier = p[Keys.USER_IDENTIFIER] ?: "",
            readReceipts = p[Keys.READ_RECEIPTS] ?: true,
            silenceUnknownCallers = p[Keys.SILENCE_UNKNOWN] ?: false,
            scamAlerts = p[Keys.SCAM_ALERTS] ?: true,
            twoFactorEnabled = p[Keys.TWO_FACTOR] ?: false,
            chatLockEnabled = p[Keys.CHAT_LOCK] ?: false,
            aiFeaturesEnabled = p[Keys.AI_ENABLED] ?: false,
            dataSaverEnabled = p[Keys.DATA_SAVER] ?: false,
            notifMessages = p[Keys.NOTIF_MESSAGES] ?: true,
            notifGroups = p[Keys.NOTIF_GROUPS] ?: true,
            notifMentionAll = p[Keys.NOTIF_ALL] ?: true,
            notifCalls = p[Keys.NOTIF_CALLS] ?: true,
            notifPreview = p[Keys.NOTIF_PREVIEW] ?: true,
            lastSeenVisibility = p[Keys.LAST_SEEN_VIS] ?: "CONTACTS",
            photoVisibility = p[Keys.PHOTO_VIS] ?: "EVERYONE",
            statusVisibility = p[Keys.STATUS_VIS] ?: "CONTACTS",
            groupAddVisibility = p[Keys.GROUP_ADD_VIS] ?: "EVERYONE",
            userUsername = p[Keys.USER_USERNAME] ?: "",
            userAbout = p[Keys.USER_ABOUT] ?: "Hey there! I am using Digital Chat.",
            availability = p[Keys.AVAILABILITY] ?: "AVAILABLE",
            businessName = p[Keys.BIZ_NAME] ?: "",
            businessCategory = p[Keys.BIZ_CATEGORY] ?: "General",
            businessHours = p[Keys.BIZ_HOURS] ?: "Mon–Fri 09:00–18:00",
            greetingMessage = p[Keys.GREETING_MSG] ?: "Welcome! How can we help you today?",
            awayMessage = p[Keys.AWAY_MSG] ?: "We are away right now and will reply soon.",
            greetingEnabled = p[Keys.GREETING_EN] ?: false,
            awayEnabled = p[Keys.AWAY_EN] ?: false,
            autoBackupSchedule = p[Keys.AUTO_BACKUP] ?: "OFF",
            lastStatusAudience = p[Keys.LAST_STATUS_AUD] ?: "CONTACTS",
            chatWallpaper = p[Keys.CHAT_WALLPAPER] ?: "DEFAULT",
            compactDensity = p[Keys.COMPACT_DENSITY] ?: false,
            reducedMotion = p[Keys.REDUCED_MOTION] ?: false,
            defaultDisappearingSeconds = p[Keys.DEFAULT_DISAPPEARING]?.toIntOrNull() ?: 0,
            customFolderName = p[Keys.CUSTOM_FOLDER] ?: "VIP",
            dndEnabled = p[Keys.DND_ENABLED] ?: false,
            dndStartHour = p[Keys.DND_START] ?: "22:00",
            dndEndHour = p[Keys.DND_END] ?: "07:00",
            notifSound = p[Keys.NOTIF_SOUND] ?: "DEFAULT",
            notifVibration = p[Keys.NOTIF_VIBRATION] ?: "SHORT",
            notifStatuses = p[Keys.NOTIF_STATUSES] ?: true,
            notifChannels = p[Keys.NOTIF_CHANNELS] ?: true,
            unifiedPushEndpoint = p[Keys.UNIFIED_PUSH] ?: "",
            avatarStyle = p[Keys.AVATAR_STYLE] ?: "INITIALS",
            avatarBgHex = p[Keys.AVATAR_BG] ?: "#00B8A9",
            accountDeactivated = p[Keys.ACCOUNT_DEACTIVATED] ?: false,
        )
    }

    suspend fun updateString(key: String, value: String) {
        context.dataStore.edit { p ->
            when (key) {
                "server_url" -> p[Keys.SERVER_URL] = value
                "language" -> p[Keys.LANGUAGE] = value
                "theme_mode" -> p[Keys.THEME] = value
                "user_name" -> p[Keys.USER_NAME] = value
                "user_identifier" -> p[Keys.USER_IDENTIFIER] = value
                "last_seen_vis" -> p[Keys.LAST_SEEN_VIS] = value
                "photo_vis" -> p[Keys.PHOTO_VIS] = value
                "status_vis" -> p[Keys.STATUS_VIS] = value
                "group_add_vis" -> p[Keys.GROUP_ADD_VIS] = value
                "user_username" -> p[Keys.USER_USERNAME] = value
                "user_about" -> p[Keys.USER_ABOUT] = value
                "availability" -> p[Keys.AVAILABILITY] = value
                "biz_name" -> p[Keys.BIZ_NAME] = value
                "biz_category" -> p[Keys.BIZ_CATEGORY] = value
                "biz_hours" -> p[Keys.BIZ_HOURS] = value
                "greeting_msg" -> p[Keys.GREETING_MSG] = value
                "away_msg" -> p[Keys.AWAY_MSG] = value
                "auto_backup_schedule" -> p[Keys.AUTO_BACKUP] = value
                "last_status_audience" -> p[Keys.LAST_STATUS_AUD] = value
                "chat_wallpaper" -> p[Keys.CHAT_WALLPAPER] = value
                "custom_folder_name" -> p[Keys.CUSTOM_FOLDER] = value
                "default_disappearing_seconds" -> p[Keys.DEFAULT_DISAPPEARING] = value
                "dnd_start_hour" -> p[Keys.DND_START] = value
                "dnd_end_hour" -> p[Keys.DND_END] = value
                "notif_sound" -> p[Keys.NOTIF_SOUND] = value
                "notif_vibration" -> p[Keys.NOTIF_VIBRATION] = value
                "unified_push_endpoint" -> p[Keys.UNIFIED_PUSH] = value
                "avatar_style" -> p[Keys.AVATAR_STYLE] = value
                "avatar_bg_hex" -> p[Keys.AVATAR_BG] = value
            }
        }
    }

    suspend fun updateBool(key: String, value: Boolean) {
        context.dataStore.edit { p ->
            when (key) {
                "read_receipts" -> p[Keys.READ_RECEIPTS] = value
                "silence_unknown_callers" -> p[Keys.SILENCE_UNKNOWN] = value
                "scam_alerts" -> p[Keys.SCAM_ALERTS] = value
                "two_factor_enabled" -> p[Keys.TWO_FACTOR] = value
                "chat_lock_enabled" -> p[Keys.CHAT_LOCK] = value
                "ai_features_enabled" -> p[Keys.AI_ENABLED] = value
                "data_saver_enabled" -> p[Keys.DATA_SAVER] = value
                "notif_messages" -> p[Keys.NOTIF_MESSAGES] = value
                "notif_groups" -> p[Keys.NOTIF_GROUPS] = value
                "notif_mention_all" -> p[Keys.NOTIF_ALL] = value
                "notif_calls" -> p[Keys.NOTIF_CALLS] = value
                "notif_preview" -> p[Keys.NOTIF_PREVIEW] = value
                "greeting_enabled" -> p[Keys.GREETING_EN] = value
                "away_enabled" -> p[Keys.AWAY_EN] = value
                "compact_density" -> p[Keys.COMPACT_DENSITY] = value
                "reduced_motion" -> p[Keys.REDUCED_MOTION] = value
                "dnd_enabled" -> p[Keys.DND_ENABLED] = value
                "notif_statuses" -> p[Keys.NOTIF_STATUSES] = value
                "notif_channels" -> p[Keys.NOTIF_CHANNELS] = value
                "account_deactivated" -> p[Keys.ACCOUNT_DEACTIVATED] = value
            }
        }
    }

    suspend fun updateFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale }
    }

    suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        displayName: String,
        identifier: String,
    ) {
        context.dataStore.edit {
            it[Keys.ACCESS_TOKEN] = accessToken
            it[Keys.REFRESH_TOKEN] = refreshToken
            it[Keys.USER_NAME] = displayName
            it[Keys.USER_IDENTIFIER] = identifier
            it[Keys.SIGNED_IN] = true
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it[Keys.ACCESS_TOKEN] = ""
            it[Keys.REFRESH_TOKEN] = ""
            it[Keys.SIGNED_IN] = false
        }
    }
}
