package com.example.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface DigitalChatApi {
    @GET("health")
    suspend fun health(): HealthResponse

    @GET("api/v1/auth/providers")
    suspend fun getProviders(): ProvidersResponse

    @GET("api/v1/auth/username/check")
    suspend fun checkUsername(@Query("u") username: String): UsernameCheckResponse

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/v1/auth/otp/request")
    suspend fun requestOtp(@Body body: OtpRequestBody): GenericOkResponse

    @POST("api/v1/conversations/{id}/messages")
    suspend fun sendMessage(
        @Header("Authorization") bearer: String,
        @Path("id") conversationId: String,
        @Body body: SendMessageRequest,
    ): GenericOkResponse
}
