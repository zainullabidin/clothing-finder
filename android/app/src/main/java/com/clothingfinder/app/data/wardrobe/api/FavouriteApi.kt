package com.clothingfinder.app.data.wardrobe.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface FavouriteApi {
    @GET("api/v1/favourites/")
    suspend fun favourites(@Header("Authorization") authorization: String): FavouriteListResponseDto

    @POST("api/v1/favourites/")
    suspend fun addFavourite(
        @Header("Authorization") authorization: String,
        @Body request: AddFavouriteRequest,
    ): FavouriteDto

    @DELETE("api/v1/favourites/{id}/")
    suspend fun removeFavourite(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): Response<Unit>
}
