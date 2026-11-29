package com.clothingfinder.app.data.report.api

import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface ReportApi {
    @POST("api/v1/listings/{listingId}/report/")
    suspend fun submitReport(
        @Header("Authorization") authorization: String,
        @Path("listingId") listingId: String,
        @Body request: ListingReportRequest,
    ): ListingReportResponseDto
}
