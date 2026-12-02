package com.clothingfinder.app.data.report.api

import com.google.gson.annotations.SerializedName

data class ListingReportRequest(
    val details: String,
)

data class ListingReportResponseDto(
    val id: String,
    @SerializedName("listing_id") val listingId: String,
    @SerializedName("listing_name") val listingName: String?,
    val details: String,
    @SerializedName("created_at") val createdAt: String,
    val message: String,
)
