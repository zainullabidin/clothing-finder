package com.clothingfinder.app.data.sizeprofile.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH

interface SizeProfileApi {
    @GET("api/v1/auth/size-profile/")
    suspend fun getProfile(@Header("Authorization") authorization: String): SizeProfileDto

    @PATCH("api/v1/auth/size-profile/")
    suspend fun updateProfile(
        @Header("Authorization") authorization: String,
        @Body payload: Map<String, @JvmSuppressWildcards String?>,
    ): SizeProfileDto
}
