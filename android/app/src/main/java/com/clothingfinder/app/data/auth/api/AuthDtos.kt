package com.clothingfinder.app.data.auth.api

import com.google.gson.annotations.SerializedName

data class UserDto(
    val id: String,
    val email: String,
    @SerializedName("is_email_verified") val isEmailVerified: Boolean,
    @SerializedName("google_linked") val googleLinked: Boolean,
)

data class TokenPairDto(val access: String, val refresh: String, val user: UserDto)
data class EmailPasswordRequest(val email: String, val password: String)
data class EmailRequest(val email: String)
data class TokenRequest(val token: String)
data class ResetPasswordRequest(val token: String, @SerializedName("new_password") val newPassword: String)
data class RefreshRequest(val refresh: String)
data class GoogleTokenRequest(@SerializedName("id_token") val idToken: String)
data class DetailDto(val detail: String)
