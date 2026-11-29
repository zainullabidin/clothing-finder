package com.clothingfinder.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class LiveApiFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun djangoFixturesLoadAndDetailsOpen() {
        compose.waitUntilAtLeastOneExists(hasText("Fixture Cotton Shirt"), timeoutMillis = 30_000)
        compose.onNodeWithText("Fixture Cotton Shirt").assertIsDisplayed().performClick()
        compose.waitUntilAtLeastOneExists(hasText("Stock: NA"), timeoutMillis = 30_000)
        compose.onNodeWithText("Some source facts conflict.").assertIsDisplayed()
        compose.onNodeWithText("Fixture Lahore store").assertIsDisplayed()
    }

    @Test
    fun searchScreenQueriesLiveBackendFixtures() {
        compose.waitUntilAtLeastOneExists(hasText("Search"), timeoutMillis = 30_000)
        compose.onNodeWithText("Search").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Style description"), timeoutMillis = 10_000)
        compose.onNodeWithText("Style description").performTextInput("linen kurta")
        compose.onNodeWithText("Search").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Exact matches (1)"), timeoutMillis = 30_000)
        compose.onNodeWithText("Fixture Linen Kurta").assertIsDisplayed()
    }
}
