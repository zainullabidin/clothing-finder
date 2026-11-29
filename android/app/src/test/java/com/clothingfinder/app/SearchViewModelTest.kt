package com.clothingfinder.app

import com.clothingfinder.app.data.search.SearchDataSource
import com.clothingfinder.app.data.search.api.ClarificationStatusDto
import com.clothingfinder.app.data.search.api.SearchConflictDto
import com.clothingfinder.app.data.search.api.SearchCriteriaDto
import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchRequestDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import com.clothingfinder.app.data.search.api.SearchSummaryDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.clothingfinder.app.ui.search.SearchUiState
import com.clothingfinder.app.ui.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun fakeSource(
        onSearch: (SearchRequestDto) -> SearchResponseDto = { req ->
            SearchResponseDto(
                criteria = SearchCriteriaDto(
                    predefinedStyle = req.predefinedStyle,
                    styleQuery = req.styleQuery,
                    occasion = req.occasion,
                    budgetPkr = req.budgetPkr,
                    city = req.city,
                ),
                matchStatus = "NO_RESULTS",
                explanation = "No suitable results are available for your selected criteria.",
                conflicts = emptyList(),
                clarification = ClarificationStatusDto(
                    enabled = false,
                    status = "provisional_disabled",
                    reason = "Pending client evidence",
                    interpretations = emptyList(),
                ),
                summary = SearchSummaryDto(
                    text = "No suitable clothing results are available.",
                    providerMode = "deterministic_mock",
                    isMocked = true,
                    clarificationActive = false,
                    limitations = emptyList(),
                ),
                exactMatches = emptyList(),
                closestAlternatives = emptyList(),
                totalExactMatches = 0,
                totalClosestAlternatives = 0,
                elapsedMs = 1,
            )
        },
    ) = object : SearchDataSource {
        override suspend fun options() = SearchOptionsDto(
            predefinedStyles = listOf("Casual", "Formal"),
            occasions = listOf("Everyday", "Office / Work"),
            clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate"),
        )

        override suspend fun search(request: SearchRequestDto) = onSearch(request)
    }

    @Test
    fun blankStyleTriggersValidationWithoutCallingApi() = runTest {
        var called = false
        val vm = SearchViewModel(
            dataSource = fakeSource { called = true; error("should not run") },
            connectivity = ConnectivityChecker { true },
        )
        advanceUntilIdle()
        vm.submitSearch()
        advanceUntilIdle()
        assertFalse(called)
        assertNotNull(vm.state.value.validationError)
        assertTrue(vm.state.value.resultState is SearchUiState.Idle)
    }

    @Test
    fun nonPositiveBudgetTriggersValidationWithoutCallingApi() = runTest {
        var called = false
        val vm = SearchViewModel(
            dataSource = fakeSource { called = true; error("should not run") },
            connectivity = ConnectivityChecker { true },
        )
        advanceUntilIdle()
        vm.updateStyleQuery("kurta")
        vm.updateBudgetText("0")
        vm.submitSearch()
        advanceUntilIdle()
        assertFalse(called)
        assertNotNull(vm.state.value.validationError)
    }

    @Test
    fun offlineSearchExplainsInternetRequiredWithoutCallingApi() = runTest {
        var called = false
        val vm = SearchViewModel(
            dataSource = fakeSource { called = true; error("should not run") },
            connectivity = ConnectivityChecker { false },
        )
        advanceUntilIdle()
        vm.selectPredefinedStyle("Casual")
        vm.submitSearch()
        advanceUntilIdle()
        assertFalse(called)
        assertEquals("Internet is required for a new clothing search.", vm.state.value.offlineError)
    }

    @Test
    fun successfulSearchPreservesEnteredCriteriaAndExposesMockSummaryAndDisabledFr02() = runTest {
        val vm = SearchViewModel(
            dataSource = fakeSource { req ->
                SearchResponseDto(
                    criteria = SearchCriteriaDto(req.predefinedStyle, req.styleQuery, req.occasion, req.budgetPkr, req.city),
                    matchStatus = "CLOSEST_ALTERNATIVES",
                    explanation = "No exact match was found.",
                    conflicts = listOf(
                        SearchConflictDto(
                            code = "BUDGET_CONFLICT",
                            conflictingFields = listOf("budget_pkr", "style"),
                            message = "Budget conflict",
                            suggestedActions = listOf("Clear budget"),
                        )
                    ),
                    clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate", emptyList()),
                    summary = SearchSummaryDto("Summary text", "deterministic_mock", true, false, emptyList()),
                    exactMatches = emptyList(),
                    closestAlternatives = emptyList(),
                    totalExactMatches = 0,
                    totalClosestAlternatives = 0,
                    elapsedMs = 3,
                )
            },
            connectivity = ConnectivityChecker { true },
        )
        advanceUntilIdle()
        vm.selectPredefinedStyle("Casual")
        vm.updateStyleQuery("linen kurta")
        vm.selectOccasion("Everyday")
        vm.updateBudgetText("1500")
        vm.updateCityText("Lahore")
        vm.submitSearch()
        advanceUntilIdle()

        val content = vm.state.value.resultState as SearchUiState.Content
        assertEquals("Casual", vm.state.value.input.predefinedStyle)
        assertEquals("linen kurta", vm.state.value.input.styleQuery)
        assertEquals("1500", vm.state.value.input.budgetText)
        assertEquals("Lahore", vm.state.value.input.cityText)
        assertFalse(content.response.clarification.enabled)
        assertTrue(content.response.summary.isMocked)

        // Conflict resolution happens only on explicit user action
        vm.clearBudgetForConflict()
        assertEquals("", vm.state.value.input.budgetText)
        assertNull(vm.state.value.validationError)
    }
}
