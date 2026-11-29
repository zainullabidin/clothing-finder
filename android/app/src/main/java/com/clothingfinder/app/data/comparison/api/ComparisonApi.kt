package com.clothingfinder.app.data.comparison.api

import retrofit2.http.Body
import retrofit2.http.POST

interface ComparisonApi {
    @POST("api/v1/listings/compare/")
    suspend fun compare(@Body request: ComparisonRequestDto): ComparisonResponseDto
}
