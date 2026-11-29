package com.clothingfinder.app

import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.currency.CurrencyBudgetDataSource
import com.clothingfinder.app.data.currency.CurrencyBudgetRepository
import com.clothingfinder.app.data.currency.api.CurrencyApi
import com.clothingfinder.app.data.currency.api.OutfitBudgetEvaluationDto
import com.clothingfinder.app.data.currency.api.OutfitBudgetItemDto
import com.clothingfinder.app.data.outfit.OutfitDataSource
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.outfit.BudgetEvaluationState
import com.clothingfinder.app.ui.outfit.OutfitDetailState
import com.clothingfinder.app.ui.outfit.OutfitDetailViewModel
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody

private class CurrencyTestSessionStore(
    private var session: AuthSession? = AuthSession("u-1", "acc-1", "ref-1"),
) : AuthSessionStore {
    override fun save(session: AuthSession) { this.session = session }
    override fun load(): AuthSession? = session
    override fun clear() { session = null }
}

private class FakeCurrencyApi(
    private val response: OutfitBudgetEvaluationDto? = null,
    private val error: Throwable? = null,
) : CurrencyApi {
    var lastBudgetQuery: String? = null
    override suspend fun evaluateBudget(
        authorization: String,
        outfitId: String,
        budgetPkr: String?,
    ): OutfitBudgetEvaluationDto {
        lastBudgetQuery = budgetPkr
        error?.let { throw it }
        return requireNotNull(response)
    }
}

private fun sampleCompleteEvaluation(budgetStatus: String = "WITHIN_BUDGET") =
    OutfitBudgetEvaluationDto(
        outfitId = "o-1",
        outfitName = "Eid Look",
        provider = "Frankfurter v2",
        targetCurrency = "PKR",
        isComplete = true,
        totalPkr = "8500.00",
        budgetPkr = "10000.00",
        budgetStatus = budgetStatus,
        rateDates = listOf("2026-11-27"),
        incompleteReasons = emptyList(),
        items = listOf(
            OutfitBudgetItemDto(
                itemId = "i-1",
                listingId = "l-1",
                name = "Kurta",
                originalPrice = PriceDto("2900.00", "PKR"),
                convertedPkrAmount = "2900.00",
                exchangeRate = "1",
                rateDate = null,
                conversionStatus = "NATIVE_PKR",
                unavailableReason = null,
            ),
            OutfitBudgetItemDto(
                itemId = "i-2",
                listingId = "l-2",
                name = "Jacket",
                originalPrice = PriceDto("20.00", "USD"),
                convertedPkrAmount = "5600.00",
                exchangeRate = "280.00",
                rateDate = "2026-11-27",
                conversionStatus = "CONVERTED",
                unavailableReason = null,
            ),
        ),
    )

private fun sampleIncompleteEvaluation() = OutfitBudgetEvaluationDto(
    outfitId = "o-1",
    outfitName = "Eid Look",
    provider = "Frankfurter v2",
    targetCurrency = "PKR",
    isComplete = false,
    totalPkr = null,
    budgetPkr = "10000.00",
    budgetStatus = "UNAVAILABLE",
    rateDates = emptyList(),
    incompleteReasons = listOf("Currency conversion unavailable for EUR to PKR."),
    items = listOf(
        OutfitBudgetItemDto(
            itemId = "i-1",
            listingId = "l-1",
            name = "Top",
            originalPrice = PriceDto("30.00", "EUR"),
            convertedPkrAmount = null,
            exchangeRate = null,
            rateDate = null,
            conversionStatus = "CONVERSION_FAILED",
            unavailableReason = "Currency conversion unavailable for EUR to PKR.",
        ),
    ),
)

class CurrencyBudgetRepositoryTest {
    @Test
    fun evaluatesMixedCurrencyAndPassesNormalizedBudget() = runTest {
        val api = FakeCurrencyApi(response = sampleCompleteEvaluation())
        val repo = CurrencyBudgetRepository(api, CurrencyTestSessionStore(), ConnectivityChecker { true })

        val result = repo.evaluateBudget("o-1", " 10000 ")
        assertEquals("10000", api.lastBudgetQuery)
        assertTrue(result.isComplete)
        assertEquals("8500.00", result.totalPkr)
        assertEquals("WITHIN_BUDGET", result.budgetStatus)
        assertEquals(listOf("2026-11-27"), result.rateDates)
    }

    @Test
    fun offlineAndSignedOutRejectedWithoutFabricatingRates() = runTest {
        val offlineRepo = CurrencyBudgetRepository(
            FakeCurrencyApi(response = sampleCompleteEvaluation()),
            CurrencyTestSessionStore(),
            ConnectivityChecker { false },
        )
        var offlineThrown = false
        try {
            offlineRepo.evaluateBudget("o-1", "5000")
        } catch (_: OfflineMutationUnsupportedException) {
            offlineThrown = true
        }
        assertTrue(offlineThrown)

        val signedOutRepo = CurrencyBudgetRepository(
            FakeCurrencyApi(response = sampleCompleteEvaluation()),
            CurrencyTestSessionStore(session = null),
            ConnectivityChecker { true },
        )
        var authThrown = false
        try {
            signedOutRepo.evaluateBudget("o-1", "5000")
        } catch (_: AuthenticationRequiredException) {
            authThrown = true
        }
        assertTrue(authThrown)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyBudgetViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun outfitSource(): OutfitDataSource = object : OutfitDataSource {
        private val dto = OutfitDto("o-1", "Eid Look", 1, "2026-11-28", "2026-11-28", emptyList())
        override val outfits: StateFlow<List<OutfitDto>> = MutableStateFlow(listOf(dto))
        override fun isSignedIn(): Boolean = true
        override suspend fun loadOutfits(): List<OutfitDto> = listOf(dto)
        override suspend fun getOutfit(outfitId: String): OutfitDto = dto
        override suspend fun createOutfit(name: String): OutfitDto = dto
        override suspend fun deleteOutfit(outfitId: String) {}
        override suspend fun addItem(outfitId: String, listingId: String): OutfitDto = dto
        override suspend fun removeItem(outfitId: String, itemId: String) {}
        override suspend fun replaceItem(outfitId: String, itemId: String, newListingId: String): OutfitDto = dto
        override fun clearSessionCache() {}
    }

    @Test
    fun evaluateBudgetTransitionsThroughLoadedCompleteAndIncompleteStates() = runTest {
        // Use a call counter to distinguish first (complete) and second (incomplete) evaluation.
        // A literal non-numeric budget string cannot be used because the ViewModel now validates
        // the budget locally and rejects non-decimal inputs before calling the data source.
        var callCount = 0
        val vm = OutfitDetailViewModel(
            outfitId = "o-1",
            source = outfitSource(),
            currencySource = object : CurrencyBudgetDataSource {
                override suspend fun evaluateBudget(outfitId: String, budgetPkr: String?): OutfitBudgetEvaluationDto =
                    if (callCount++ == 0) sampleCompleteEvaluation() else sampleIncompleteEvaluation()
            },
        )
        advanceUntilIdle()

        vm.evaluateBudget("10000")
        advanceUntilIdle()
        val loaded = (vm.state.value as OutfitDetailState.Content).budgetState as BudgetEvaluationState.Loaded
        assertTrue(loaded.evaluation.isComplete)
        assertEquals("WITHIN_BUDGET", loaded.evaluation.budgetStatus)

        vm.evaluateBudget("5000")
        advanceUntilIdle()
        val incomplete = (vm.state.value as OutfitDetailState.Content).budgetState as BudgetEvaluationState.Loaded
        assertFalse(incomplete.evaluation.isComplete)
        assertNull(incomplete.evaluation.totalPkr)
        assertEquals("UNAVAILABLE", incomplete.evaluation.budgetStatus)
    }

    @Test
    fun networkFailureSetsBudgetErrorState() = runTest {
        val vm = OutfitDetailViewModel(
            outfitId = "o-1",
            source = outfitSource(),
            currencySource = object : CurrencyBudgetDataSource {
                override suspend fun evaluateBudget(outfitId: String, budgetPkr: String?): OutfitBudgetEvaluationDto {
                    throw IOException("Provider unreachable")
                }
            },
        )
        advanceUntilIdle()

        vm.evaluateBudget("10000")
        advanceUntilIdle()
        val err = (vm.state.value as OutfitDetailState.Content).budgetState as BudgetEvaluationState.Error
        assertEquals("Provider unreachable", err.message)
    }

    @Test
    fun invalidBudgetRejectedLocallyWithoutCallingApi() = runTest {
        var called = false
        val vm = OutfitDetailViewModel(
            outfitId = "o-1",
            source = outfitSource(),
            currencySource = object : CurrencyBudgetDataSource {
                override suspend fun evaluateBudget(outfitId: String, budgetPkr: String?): OutfitBudgetEvaluationDto {
                    called = true
                    return sampleCompleteEvaluation()
                }
            },
        )
        advanceUntilIdle()

        vm.evaluateBudget("-100")
        advanceUntilIdle()
        assertFalse(called)
        val err = (vm.state.value as OutfitDetailState.Content).budgetState as BudgetEvaluationState.Error
        assertEquals("Enter a valid non-negative budget in PKR.", err.message)
    }

    @Test
    fun http401FromCurrencyApiMapsToAuthenticationRequired() = runTest {
        val error401 = retrofit2.HttpException(
            retrofit2.Response.error<OutfitBudgetEvaluationDto>(
                401,
                "{}".toResponseBody(null),
            )
        )
        val repo = CurrencyBudgetRepository(
            FakeCurrencyApi(error = error401),
            CurrencyTestSessionStore(),
            ConnectivityChecker { true },
        )
        var authThrown = false
        try {
            repo.evaluateBudget("o-1", "1000")
        } catch (_: AuthenticationRequiredException) {
            authThrown = true
        }
        assertTrue(authThrown)
    }
}
