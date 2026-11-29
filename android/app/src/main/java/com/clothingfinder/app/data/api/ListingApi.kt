package com.clothingfinder.app.data.api

import retrofit2.http.GET
import retrofit2.http.Path

interface ListingApi {
    @GET("api/v1/listings/")
    suspend fun listings(): ListingPageDto

    @GET("api/v1/listings/{id}/")
    suspend fun listing(@Path("id") id: String): ListingDto
}
