package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val ok: Boolean = false,
    val service: String = "",
    val realtime: String = "",
    val pushProvider: String = "",
)

@JsonClass(generateAdapter = true)
data class AuthProviderDto(
    val id: String,
    val displayName: String,
    val protocol: String,
    val enabled: Boolean,
    val configured: Boolean,
    val status: String,
    val missingKeys: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class ProvidersResponse(
    val ok: Boolean,
    val providers: List<AuthProviderDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val identifier: String,
    val password: String,
    val deviceName: String = "Android Device",
    val platform: String = "ANDROID",
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val displayName: String,
    val email: String? = null,
    val phoneE164: String? = null,
    val username: String? = null,
    val password: String,
    val acceptedTerms: Boolean = true,
    val deviceName: String = "Android Device",
    val platform: String = "ANDROID",
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null,
    val username: String? = null,
    val display_name: String? = null,
    val platform_role: String = "USER",
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val ok: Boolean,
    val user: AuthUserDto? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
)

@JsonClass(generateAdapter = true)
data class OtpRequestBody(
    val target: String,
    val channel: String,
)

@JsonClass(generateAdapter = true)
data class SendMessageRequest(
    val messageType: String = "TEXT",
    val body: String,
    val replyToMessageId: String? = null,
    val isViewOnce: Boolean = false,
    val clientIdempotencyKey: String,
)

@JsonClass(generateAdapter = true)
data class GenericOkResponse(
    val ok: Boolean = false,
    val message: String? = null,
    val available: Boolean? = null,
)

@JsonClass(generateAdapter = true)
data class UsernameCheckResponse(
    val ok: Boolean = false,
    val available: Boolean = false,
    val reason: String? = null,
)
