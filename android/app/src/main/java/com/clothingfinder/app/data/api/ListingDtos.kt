package com.clothingfinder.app.data.api

import com.google.gson.annotations.SerializedName

data class ListingPageDto(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<ListingDto>,
)

data class ListingDto(
    val id: String,
    val name: String?,
    @SerializedName("image_url") val imageUrl: String,
    val price: PriceDto?,
    val source: SourceDto,
    val stock: StockDto,
    @SerializedName("purchase_routes") val purchaseRoutes: List<PurchaseRouteDto>,
    @SerializedName("missing_fields") val missingFields: List<String>,
    @SerializedName("has_conflicts") val hasConflicts: Boolean,
    val description: String? = null,
    @SerializedName("last_updated_date") val lastUpdatedDate: String? = null,
    @SerializedName("available_sizes") val availableSizes: List<String>? = null,
    @SerializedName("available_sizes_display") val availableSizesDisplay: String? = null,
    @SerializedName("match_label") val matchLabel: String? = null,
    @SerializedName("unmet_criteria") val unmetCriteria: List<String>? = null,
)

data class PriceDto(val amount: String, val currency: String)
data class SourceDto(val name: String, val domain: String)
data class StockDto(val status: String, val display: String)

data class PurchaseRouteDto(
    val kind: String,
    val label: String,
    val url: String?,
    @SerializedName("location_text") val locationText: String?,
    @SerializedName("external_maps_url") val externalMapsUrl: String?,
)
