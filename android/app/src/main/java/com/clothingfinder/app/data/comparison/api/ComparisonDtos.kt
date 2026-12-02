package com.clothingfinder.app.data.comparison.api

import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.api.PurchaseRouteDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.google.gson.annotations.SerializedName

data class ComparisonRequestDto(
    @SerializedName("listing_ids") val listingIds: List<String>,
)

data class ComparisonItemDto(
    val id: String,
    @SerializedName("is_available") val isAvailable: Boolean = true,
    @SerializedName("unavailable_reason") val unavailableReason: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    val name: String? = null,
    @SerializedName("name_display") val nameDisplay: String = "Unavailable",
    val price: PriceDto? = null,
    @SerializedName("price_display") val priceDisplay: String = "Unavailable",
    @SerializedName("available_sizes") val availableSizes: List<String> = emptyList(),
    @SerializedName("available_sizes_display") val availableSizesDisplay: String = "Unavailable",
    val stock: StockDto = StockDto("UNKNOWN", "NA"),
    val retailer: String = "Unavailable",
    val source: SourceDto? = null,
    @SerializedName("purchase_routes") val purchaseRoutes: List<PurchaseRouteDto> = emptyList(),
    @SerializedName("has_conflicts") val hasConflicts: Boolean = false,
    @SerializedName("missing_fields") val missingFields: List<String> = emptyList(),
)

data class ComparisonResponseDto(
    @SerializedName("max_items") val maxItems: Int = 3,
    val count: Int = 0,
    val items: List<ComparisonItemDto> = emptyList(),
)
