package com.clothingfinder.app.data.search.api

import com.clothingfinder.app.data.api.ListingDto
import com.google.gson.annotations.SerializedName

data class ClarificationStatusDto(
    val enabled: Boolean,
    val status: String,
    val reason: String,
    val interpretations: List<String> = emptyList(),
)

data class SearchOptionsDto(
    @SerializedName("predefined_styles") val predefinedStyles: List<String>,
    val occasions: List<String>,
    val clarification: ClarificationStatusDto,
    @SerializedName("colour_options") val colourOptions: List<String> = emptyList(),
    @SerializedName("skin_tone_options") val skinToneOptions: List<String> = emptyList(),
)

data class GuidanceAdvisoryDto(
    val kind: String,
    val selected: String,
    val advice: String,
)

data class ColourGuidanceResponseDto(
    val colour: String? = null,
    @SerializedName("skin_tone") val skinTone: String? = null,
    @SerializedName("has_guidance") val hasGuidance: Boolean = false,
    @SerializedName("advisory_note") val advisoryNote: String =
        "Optional styling advice only. Guidance does not filter search results or change your criteria.",
    val advisories: List<GuidanceAdvisoryDto> = emptyList(),
    @SerializedName("summary_text") val summaryText: String? = null,
)

data class SearchRequestDto(
    @SerializedName("predefined_style") val predefinedStyle: String? = null,
    @SerializedName("style_query") val styleQuery: String? = null,
    val occasion: String? = null,
    @SerializedName("budget_pkr") val budgetPkr: String? = null,
    val city: String? = null,
    val page: Int = 1,
    @SerializedName("page_size") val pageSize: Int = 20,
)

data class SearchCriteriaDto(
    @SerializedName("predefined_style") val predefinedStyle: String?,
    @SerializedName("style_query") val styleQuery: String?,
    val occasion: String?,
    @SerializedName("budget_pkr") val budgetPkr: String?,
    val city: String?,
)

data class SearchConflictDto(
    val code: String,
    @SerializedName("conflicting_fields") val conflictingFields: List<String>,
    val message: String,
    @SerializedName("suggested_actions") val suggestedActions: List<String>,
)

data class SearchSummaryDto(
    val text: String,
    @SerializedName("provider_mode") val providerMode: String,
    @SerializedName("is_mocked") val isMocked: Boolean,
    @SerializedName("clarification_active") val clarificationActive: Boolean = false,
    val limitations: List<String> = emptyList(),
)

data class SearchResponseDto(
    val criteria: SearchCriteriaDto,
    @SerializedName("match_status") val matchStatus: String,
    val explanation: String,
    val conflicts: List<SearchConflictDto>,
    val clarification: ClarificationStatusDto,
    val summary: SearchSummaryDto,
    @SerializedName("exact_matches") val exactMatches: List<ListingDto>,
    @SerializedName("closest_alternatives") val closestAlternatives: List<ListingDto>,
    @SerializedName("total_exact_matches") val totalExactMatches: Int,
    @SerializedName("total_closest_alternatives") val totalClosestAlternatives: Int,
    @SerializedName("elapsed_ms") val elapsedMs: Int,
)
