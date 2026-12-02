package com.clothingfinder.app.data.search.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface SearchApi {
    @GET("api/v1/search/options/")
    suspend fun options(): SearchOptionsDto

    @POST("api/v1/search/")
    suspend fun search(@Body request: SearchRequestDto): SearchResponseDto

    @GET("api/v1/guidance/colour/")
    suspend fun colourGuidance(
        @Query("colour") colour: String? = null,
        @Query("skin_tone") skinTone: String? = null,
    ): ColourGuidanceResponseDto
}
