package com.clothingfinder.app

import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.comparison.ComparisonRepository
import com.clothingfinder.app.data.comparison.ComparisonSelectionResult
import com.clothingfinder.app.data.comparison.api.ComparisonApi
import com.clothingfinder.app.data.comparison.api.ComparisonItemDto
import com.clothingfinder.app.data.comparison.api.ComparisonResponseDto
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.comparison.ComparisonUiState
import com.clothingfinder.app.ui.comparison.ComparisonViewModel
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ComparisonRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ComparisonRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(ComparisonApi::class.java)
        repository = ComparisonRepository(api, ConnectivityChecker { true })
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun enforcesMaxThreeItemsSupportsRemoveAndReplaceAndParsesUnavailableFields() = runTest {
        assertEquals(ComparisonSelectionResult.Added, repository.addListing("l-1"))
        assertEquals(ComparisonSelectionResult.AlreadySelected, repository.addListing("l-1"))
        assertEquals(ComparisonSelectionResult.Added, repository.addListing("l-2"))
        assertEquals(ComparisonSelectionResult.Added, repository.addListing("l-3"))
        assertEquals(ComparisonSelectionResult.LimitReached, repository.addListing("l-4"))
        assertEquals(listOf("l-1", "l-2", "l-3"), repository.selectedIds.value)

        assertEquals(ComparisonSelectionResult.Replaced, repository.replaceListing("l-2", "l-4"))
        assertEquals(listOf("l-1", "l-4", "l-3"), repository.selectedIds.value)

        repository.removeListing("l-4")
        assertEquals(listOf("l-1", "l-3"), repository.selectedIds.value)

        server.enqueue(
            MockResponse()
                .setBody(
                    """{"max_items":3,"count":2,"items":[{"id":"l-1","is_available":true,"image_url":"https://img/1.jpg","name":"Kurta","name_display":"Kurta","price":{"amount":"2500.00","currency":"PKR"},"price_display":"PKR 2500.00","available_sizes":["S","M"],"available_sizes_display":"S, M","stock":{"status":"IN_STOCK","display":"In Stock"},"retailer":"Sapphire","missing_fields":[]},{"id":"l-3","is_available":true,"image_url":"https://img/3.jpg","name":null,"name_display":"Unavailable","price":null,"price_display":"Unavailable","available_sizes":[],"available_sizes_display":"Unavailable","stock":{"status":"UNKNOWN","display":"NA"},"retailer":"Outfitters","missing_fields":["name","price","available_sizes"]}]}"""
                )
                .setHeader("Content-Type", "application/json")
        )
        val result = repository.fetchComparison()
        val request = server.takeRequest()
        assertEquals("/api/v1/listings/compare/", request.path)
        assertEquals("POST", request.method)
        assertEquals(2, result.count)
        assertEquals("PKR 2500.00", result.items[0].priceDisplay)
        assertEquals("Unavailable", result.items[1].priceDisplay)
        assertEquals("Unavailable", result.items[1].availableSizesDisplay)
        assertEquals("NA", result.items[1].stock.display)
    }

    @Test
    fun offlineFetchThrowsWithoutFabricatingComparison() = runTest {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(ComparisonApi::class.java)
        val offlineRepo = ComparisonRepository(api, ConnectivityChecker { false })
        offlineRepo.addListing("l-1")

        var thrown = false
        try {
            offlineRepo.fetchComparison()
        } catch (_: OfflineMutationUnsupportedException) {
            thrown = true
        }
        assertTrue(thrown)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ComparisonViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeComparisonApi(
        private val itemsById: Map<String, ComparisonItemDto>,
    ) : ComparisonApi {
        override suspend fun compare(
            request: com.clothingfinder.app.data.comparison.api.ComparisonRequestDto
        ): ComparisonResponseDto {
            val items = request.listingIds.mapNotNull { itemsById[it] }
            return ComparisonResponseDto(maxItems = 3, count = items.size, items = items)
        }
    }

    @Test
    fun transitionsEmptyContentRemoveReplaceAndClear() = runTest {
        val repo = ComparisonRepository(
            FakeComparisonApi(
                mapOf(
                    "l-1" to ComparisonItemDto(
                        id = "l-1",
                        name = "Kurta",
                        nameDisplay = "Kurta",
                        price = PriceDto("2500.00", "PKR"),
                        priceDisplay = "PKR 2500.00",
                        availableSizes = listOf("M"),
                        availableSizesDisplay = "M",
                        stock = StockDto("IN_STOCK", "In Stock"),
                        retailer = "Sapphire",
                    ),
                    "l-2" to ComparisonItemDto(
                        id = "l-2",
                        name = "Shirt",
                        nameDisplay = "Shirt",
                        price = null,
                        priceDisplay = "Unavailable",
                        availableSizes = emptyList(),
                        availableSizesDisplay = "Unavailable",
                        stock = StockDto("UNKNOWN", "NA"),
                        retailer = "Khaadi",
                    ),
                )
            )
        )

        val emptyVm = ComparisonViewModel(repo)
        advanceUntilIdle()
        assertTrue(emptyVm.state.value is ComparisonUiState.Empty)

        repo.addListing("l-1")
        repo.addListing("l-2")
        val vm = ComparisonViewModel(repo)
        advanceUntilIdle()
        val content = vm.state.value as ComparisonUiState.Content
        assertEquals(2, content.response.count)
        assertFalse(content.response.items[1].priceDisplay != "Unavailable")

        vm.removeItem("l-1")
        advanceUntilIdle()
        val afterRemove = vm.state.value as ComparisonUiState.Content
        assertEquals(listOf("l-2"), afterRemove.response.items.map { it.id })

        vm.clearAll()
        assertTrue(vm.state.value is ComparisonUiState.Empty)
    }
}
