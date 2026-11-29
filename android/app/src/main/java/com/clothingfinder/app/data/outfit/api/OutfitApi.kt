package com.clothingfinder.app.data.outfit.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface OutfitApi {
    @GET("api/v1/outfit/")
    suspend fun listOutfits(
        @Header("Authorization") authorization: String,
    ): OutfitListResponseDto

    @GET("api/v1/outfit/{id}/")
    suspend fun getOutfit(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): OutfitDto

    @POST("api/v1/outfit/")
    suspend fun createOutfit(
        @Header("Authorization") authorization: String,
        @Body request: CreateOutfitRequest,
    ): OutfitDto

    @DELETE("api/v1/outfit/{id}/")
    suspend fun deleteOutfit(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): Response<Unit>

    @POST("api/v1/outfit/{outfitId}/items/")
    suspend fun addItem(
        @Header("Authorization") authorization: String,
        @Path("outfitId") outfitId: String,
        @Body request: AddOutfitItemRequest,
    ): OutfitDto

    @DELETE("api/v1/outfit/{outfitId}/items/{itemId}/")
    suspend fun removeItem(
        @Header("Authorization") authorization: String,
        @Path("outfitId") outfitId: String,
        @Path("itemId") itemId: String,
    ): Response<Unit>

    @PATCH("api/v1/outfit/{outfitId}/items/{itemId}/replace/")
    suspend fun replaceItem(
        @Header("Authorization") authorization: String,
        @Path("outfitId") outfitId: String,
        @Path("itemId") itemId: String,
        @Body request: ReplaceOutfitItemRequest,
    ): OutfitDto
}
