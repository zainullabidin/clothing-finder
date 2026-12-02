package com.clothingfinder.app.data.wardrobe.api

import com.clothingfinder.app.data.api.ListingDto
import com.google.gson.annotations.SerializedName

data class FavouriteDto(
    val id: String,
    @SerializedName("listing_id") val listingId: String,
    @SerializedName("created_at") val createdAt: String,
    val listing: ListingDto,
)

data class FavouriteListResponseDto(
    val results: List<FavouriteDto>,
)

data class AddFavouriteRequest(
    @SerializedName("listing_id") val listingId: String,
)
