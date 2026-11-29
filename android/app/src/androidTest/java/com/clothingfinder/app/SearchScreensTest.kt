package com.clothingfinder.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.search.api.ClarificationStatusDto
import com.clothingfinder.app.data.search.api.SearchConflictDto
import com.clothingfinder.app.data.search.api.SearchCriteriaDto
import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import com.clothingfinder.app.data.search.api.SearchSummaryDto
import com.clothingfinder.app.ui.search.SearchInputState
import com.clothingfinder.app.ui.search.SearchScreenContent
import com.clothingfinder.app.ui.search.SearchScreenState
import com.clothingfinder.app.ui.search.SearchUiState
import org.junit.Rule
import org.junit.Test

class SearchScreensTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun displaysOfflineMessageAndValidationMessageTruthfully() {
        compose.setContent {
            SearchScreenContent(
                state = SearchScreenState(
                    input = SearchInputState(),
                    options = SearchOptionsDto(
                        predefinedStyles = listOf("Casual"),
                        occasions = listOf("Everyday"),
                        clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate"),
                    ),
                    validationError = "Select a predefined style or enter a style description.",
                    offlineError = "Internet is required for a new clothing search.",
                    resultState = SearchUiState.Idle,
                ),
                onBack = {},
                onSelectPredefinedStyle = {},
                onStyleQueryChange = {},
                onSelectOccasion = {},
                onBudgetChange = {},
                onCityChange = {},
                onSubmitSearch = {},
                onClearCriteria = {},
                onClearBudget = {},
                onClearOccasion = {},
                onClearPredefinedStyle = {},
                onListingSelected = {},
            )
        }
        compose.onNodeWithText("Select a predefined style or enter a style description.").assertIsDisplayed()
        compose.onNodeWithText("Internet is required for a new clothing search.").assertIsDisplayed()
    }

    @Test
    fun displaysClosestAlternativeLabelConflictAndSummary() {
        val alt = ListingDto(
            id = "id-1",
            name = "Fixture Linen Kurta",
            imageUrl = "http://127.0.0.1:8000/api/v1/fixture-images/linen-kurta.png",
            price = PriceDto("2499.00", "PKR"),
            source = SourceDto("Fixture Retailer", "fixture.invalid"),
            stock = StockDto("IN_STOCK", "In Stock"),
            purchaseRoutes = emptyList(),
            missingFields = listOf("description"),
            hasConflicts = false,
            matchLabel = "Closest alternative",
            unmetCriteria = listOf("Exceeds budget PKR 1500.00"),
        )
        val response = SearchResponseDto(
            criteria = SearchCriteriaDto("Casual", "linen kurta", null, "1500.00", null),
            matchStatus = "CLOSEST_ALTERNATIVES",
            explanation = "No exact match was found for your selected criteria.",
            conflicts = listOf(
                SearchConflictDto(
                    code = "BUDGET_CONFLICT",
                    conflictingFields = listOf("budget_pkr", "style"),
                    message = "Matching items start at PKR 2499.00, which conflicts with your budget of PKR 1500.00.",
                    suggestedActions = listOf("Increase or clear budget"),
                )
            ),
            clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate"),
            summary = SearchSummaryDto(
                text = "No exact match was found for 'Casual / linen kurta'.",
                providerMode = "deterministic_mock",
                isMocked = true,
                clarificationActive = false,
                limitations = listOf("Deterministic development summary"),
            ),
            exactMatches = emptyList(),
            closestAlternatives = listOf(alt),
            totalExactMatches = 0,
            totalClosestAlternatives = 1,
            elapsedMs = 4,
        )
        compose.setContent {
            SearchScreenContent(
                state = SearchScreenState(
                    input = SearchInputState(predefinedStyle = "Casual", styleQuery = "linen kurta", budgetText = "1500"),
                    options = SearchOptionsDto(
                        predefinedStyles = listOf("Casual"),
                        occasions = listOf("Everyday"),
                        clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate"),
                    ),
                    resultState = SearchUiState.Content(response),
                ),
                onBack = {},
                onSelectPredefinedStyle = {},
                onStyleQueryChange = {},
                onSelectOccasion = {},
                onBudgetChange = {},
                onCityChange = {},
                onSubmitSearch = {},
                onClearCriteria = {},
                onClearBudget = {},
                onClearOccasion = {},
                onClearPredefinedStyle = {},
                onListingSelected = {},
            )
        }
        compose.onNodeWithText("Closest alternative").assertIsDisplayed()
        compose.onNodeWithText("Does not satisfy: Exceeds budget PKR 1500.00").assertIsDisplayed()
        compose.onNodeWithText("Clear budget").assertIsDisplayed()
        compose.onNodeWithText("No exact match was found for 'Casual / linen kurta'.").assertIsDisplayed()
    }
}
