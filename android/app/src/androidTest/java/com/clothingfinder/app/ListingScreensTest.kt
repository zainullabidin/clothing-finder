package com.clothingfinder.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.clothingfinder.app.ui.listings.EmptyListings
import com.clothingfinder.app.ui.listings.ErrorListings
import org.junit.Rule
import org.junit.Test

class ListingScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test fun emptyStateIsTruthful() {
        compose.setContent { EmptyListings() }
        compose.onNodeWithText("No eligible clothing listings are available.").assertIsDisplayed()
    }

    @Test fun errorStateOffersRetry() {
        compose.setContent { ErrorListings(onRetry = {}) }
        compose.onNodeWithText("Could not load clothing listings.").assertIsDisplayed()
        compose.onNodeWithText("Retry").assertIsDisplayed()
    }
}
