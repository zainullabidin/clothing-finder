package com.clothingfinder.app.data.auth.api

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface AuthApi {
    @POST("api/v1/auth/register/") suspend fun register(@Body request: EmailPasswordRequest): DetailDto
    @POST("api/v1/auth/login/") suspend fun login(@Body request: EmailPasswordRequest): TokenPairDto
    @POST("api/v1/auth/email/verify/") suspend fun verifyEmail(@Body request: TokenRequest): DetailDto
    @POST("api/v1/auth/email/resend/") suspend fun resendVerification(@Body request: EmailRequest): DetailDto
    @POST("api/v1/auth/password/recovery/") suspend fun passwordRecovery(@Body request: EmailRequest): DetailDto
    @POST("api/v1/auth/password/reset/") suspend fun passwordReset(@Body request: ResetPasswordRequest): DetailDto
    @POST("api/v1/auth/google/sign-in/") suspend fun googleSignIn(@Body request: GoogleTokenRequest): TokenPairDto
    @POST("api/v1/auth/google/link/") suspend fun linkGoogle(
        @Header("Authorization") authorization: String,
        @Body request: GoogleTokenRequest,
    ): UserDto
    @GET("api/v1/auth/me/") suspend fun profile(@Header("Authorization") authorization: String): UserDto
    @POST("api/v1/auth/logout/") suspend fun logout(
        @Header("Authorization") authorization: String,
        @Body request: RefreshRequest,
    )
    @DELETE("api/v1/auth/account/delete/") suspend fun deleteAccount(
        @Header("Authorization") authorization: String,
    )
}

