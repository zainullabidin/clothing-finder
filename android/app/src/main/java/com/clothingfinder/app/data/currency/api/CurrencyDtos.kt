package com.clothingfinder.app.data.currency.api

import com.clothingfinder.app.data.api.PriceDto
import com.google.gson.annotations.SerializedName

data class OutfitBudgetItemDto(
    @SerializedName("item_id") val itemId: String,
    @SerializedName("listing_id") val listingId: String,
    val name: String?,
    @SerializedName("original_price") val originalPrice: PriceDto?,
    @SerializedName("converted_pkr_amount") val convertedPkrAmount: String?,
    @SerializedName("exchange_rate") val exchangeRate: String?,
    @SerializedName("rate_date") val rateDate: String?,
    @SerializedName("conversion_status") val conversionStatus: String,
    @SerializedName("unavailable_reason") val unavailableReason: String?,
)

data class OutfitBudgetEvaluationDto(
    @SerializedName("outfit_id") val outfitId: String,
    @SerializedName("outfit_name") val outfitName: String,
    val provider: String,
    @SerializedName("target_currency") val targetCurrency: String,
    @SerializedName("is_complete") val isComplete: Boolean,
    @SerializedName("total_pkr") val totalPkr: String?,
    @SerializedName("budget_pkr") val budgetPkr: String?,
    @SerializedName("budget_status") val budgetStatus: String,
    @SerializedName("rate_dates") val rateDates: List<String> = emptyList(),
    @SerializedName("incomplete_reasons") val incompleteReasons: List<String> = emptyList(),
    val items: List<OutfitBudgetItemDto> = emptyList(),
)
