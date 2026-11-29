package com.clothingfinder.app.data.outfit.api

import com.clothingfinder.app.data.api.ListingDto
import com.google.gson.annotations.SerializedName

data class OutfitItemDto(
    val id: String,
    val listing: ListingDto,
    val position: Int,
    @SerializedName("added_at") val addedAt: String,
)

data class OutfitDto(
    val id: String,
    val name: String,
    @SerializedName("item_count") val itemCount: Int,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    val items: List<OutfitItemDto> = emptyList(),
)

data class OutfitListResponseDto(
    val results: List<OutfitDto>,
)

data class CreateOutfitRequest(
    val name: String,
)

data class AddOutfitItemRequest(
    @SerializedName("listing_id") val listingId: String,
)

data class ReplaceOutfitItemRequest(
    @SerializedName("new_listing_id") val newListingId: String,
)
