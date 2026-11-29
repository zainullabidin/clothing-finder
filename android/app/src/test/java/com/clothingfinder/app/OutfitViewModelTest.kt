package com.clothingfinder.app

import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.outfit.OutfitDataSource
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.outfit.api.OutfitItemDto
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.outfit.OutfitDetailState
import com.clothingfinder.app.ui.outfit.OutfitDetailViewModel
import com.clothingfinder.app.ui.outfit.OutfitListState
import com.clothingfinder.app.ui.outfit.OutfitListViewModel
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private fun vmSampleListing(id: String, name: String): ListingDto = ListingDto(
    id = id,
    name = name,
    imageUrl = "https://example.com/$id.jpg",
    price = PriceDto("2500.00", "PKR"),
    source = SourceDto("Test Store", "test.example.com"),
    stock = StockDto("IN_STOCK", "In Stock"),
    purchaseRoutes = emptyList(),
    missingFields = emptyList(),
    hasConflicts = false,
)

private class FakeOutfitDataSource(
    private val signedIn: Boolean = true,
    private val failMutations: Boolean = false,
) : OutfitDataSource {
    private val _outfits = MutableStateFlow<List<OutfitDto>>(emptyList())
    override val outfits: StateFlow<List<OutfitDto>> = _outfits

    override fun isSignedIn(): Boolean = signedIn

    override suspend fun loadOutfits(): List<OutfitDto> = _outfits.value

    override suspend fun getOutfit(outfitId: String): OutfitDto =
        _outfits.value.first { it.id == outfitId }

    override suspend fun createOutfit(name: String): OutfitDto {
        if (failMutations) throw OfflineMutationUnsupportedException("Offline")
        val dto = OutfitDto(
            id = "o-1",
            name = name,
            itemCount = 0,
            createdAt = "2026-11-28T10:00:00Z",
            updatedAt = "2026-11-28T10:00:00Z",
            items = emptyList(),
        )
        _outfits.value = listOf(dto) + _outfits.value
        return dto
    }

    override suspend fun deleteOutfit(outfitId: String) {
        if (failMutations) throw OfflineMutationUnsupportedException("Offline")
        _outfits.value = _outfits.value.filterNot { it.id == outfitId }
    }

    override suspend fun addItem(outfitId: String, listingId: String): OutfitDto {
        if (failMutations) throw OfflineMutationUnsupportedException("Offline")
        val current = _outfits.value.first { it.id == outfitId }
        val newItem = OutfitItemDto(
            id = "item-$listingId",
            listing = vmSampleListing(listingId, "Item $listingId"),
            position = current.items.size,
            addedAt = "2026-11-28T10:01:00Z",
        )
        val updated = current.copy(items = current.items + newItem, itemCount = current.items.size + 1)
        _outfits.value = _outfits.value.map { if (it.id == outfitId) updated else it }
        return updated
    }

    override suspend fun removeItem(outfitId: String, itemId: String) {
        if (failMutations) throw OfflineMutationUnsupportedException("Offline")
        val current = _outfits.value.first { it.id == outfitId }
        val remaining = current.items.filterNot { it.id == itemId }
        val updated = current.copy(items = remaining, itemCount = remaining.size)
        _outfits.value = _outfits.value.map { if (it.id == outfitId) updated else it }
    }

    override suspend fun replaceItem(outfitId: String, itemId: String, newListingId: String): OutfitDto {
        if (failMutations) throw OfflineMutationUnsupportedException("Offline")
        val current = _outfits.value.first { it.id == outfitId }
        val replaced = current.items.map { item ->
            if (item.id == itemId) {
                item.copy(id = "item-$newListingId", listing = vmSampleListing(newListingId, "Item $newListingId"))
            } else {
                item
            }
        }
        val updated = current.copy(items = replaced, itemCount = replaced.size)
        _outfits.value = _outfits.value.map { if (it.id == outfitId) updated else it }
        return updated
    }

    override fun clearSessionCache() {
        _outfits.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class OutfitViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun signedOutShowsSignedOutState() = runTest {
        val vm = OutfitListViewModel(FakeOutfitDataSource(signedIn = false))
        advanceUntilIdle()
        assertTrue(vm.state.value is OutfitListState.SignedOut)
    }

    @Test
    fun createOutfitTransitionsToContent() = runTest {
        val vm = OutfitListViewModel(FakeOutfitDataSource(signedIn = true))
        advanceUntilIdle()
        assertTrue(vm.state.value is OutfitListState.Empty)

        var createdId: String? = null
        vm.createOutfit("Festive") { createdId = it }
        advanceUntilIdle()

        assertEquals("o-1", createdId)
        val content = vm.state.value as OutfitListState.Content
        assertEquals(1, content.outfits.size)
        assertEquals("Festive", content.outfits.first().name)
    }

    @Test
    fun detailViewModelAddRemoveReplaceAndDelete() = runTest {
        val ds = FakeOutfitDataSource(signedIn = true)
        ds.createOutfit("Workwear")
        val vm = OutfitDetailViewModel("o-1", ds)
        advanceUntilIdle()

        vm.addItem("l-1")
        advanceUntilIdle()
        vm.addItem("l-2")
        advanceUntilIdle()
        var content = vm.state.value as OutfitDetailState.Content
        assertEquals(2, content.outfit.items.size)

        vm.replaceItem("item-l-1", "l-3")
        advanceUntilIdle()
        content = vm.state.value as OutfitDetailState.Content
        assertTrue(content.outfit.items.any { it.listing.id == "l-3" })
        assertTrue(content.outfit.items.any { it.listing.id == "l-2" })

        vm.removeItem("item-l-2")
        advanceUntilIdle()
        content = vm.state.value as OutfitDetailState.Content
        assertEquals(1, content.outfit.items.size)
        assertEquals("l-3", content.outfit.items.single().listing.id)

        var deleted = false
        vm.deleteOutfit { deleted = true }
        advanceUntilIdle()
        assertTrue(deleted)
    }

    @Test
    fun detailViewModelPreservesContentAndSetsErrorOnOfflineMutation() = runTest {
        val ds = FakeOutfitDataSource(signedIn = true, failMutations = false)
        ds.createOutfit("Offline Test")
        val offlineDs = object : OutfitDataSource by ds {
            override suspend fun addItem(outfitId: String, listingId: String): OutfitDto {
                throw OfflineMutationUnsupportedException("Cannot add items while offline.")
            }
        }
        val vm = OutfitDetailViewModel("o-1", offlineDs)
        advanceUntilIdle()

        vm.addItem("l-1")
        advanceUntilIdle()
        val content = vm.state.value as OutfitDetailState.Content
        assertEquals("Cannot add items while offline.", content.actionError)
        assertEquals(0, content.outfit.items.size)
    }
}
