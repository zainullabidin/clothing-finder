package com.clothingfinder.app

import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.FavouriteDataSource
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.listings.ListingDetailViewModel
import com.clothingfinder.app.ui.listings.ListingListViewModel
import com.clothingfinder.app.ui.wardrobe.FavouritesState
import com.clothingfinder.app.ui.wardrobe.FavouritesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeFavouriteDataSource(
    var signedIn: Boolean = true,
    var failRemove: Boolean = false,
) : FavouriteDataSource {
    private val _favourites = MutableStateFlow<List<FavouriteDto>>(emptyList())
    override val favourites: StateFlow<List<FavouriteDto>> = _favourites.asStateFlow()

    var initial: List<FavouriteDto> = emptyList()

    override fun isSignedIn(): Boolean = signedIn

    override suspend fun refresh(): List<FavouriteDto> {
        if (!signedIn) throw AuthenticationRequiredException("Sign in required.")
        _favourites.value = initial
        return initial
    }

    override suspend fun addFavourite(listingId: String): FavouriteDto {
        if (!signedIn) throw AuthenticationRequiredException("Sign in required.")
        val fav = FavouriteDto("fav-$listingId", listingId, "2026-11-27T12:00:00Z", sampleDto(listingId))
        _favourites.value = listOf(fav) + _favourites.value
        return fav
    }

    override suspend fun removeFavourite(favouriteId: String) {
        if (!signedIn) throw AuthenticationRequiredException("Sign in required.")
        if (failRemove) error("Network failure")
        _favourites.value = _favourites.value.filterNot { it.id == favouriteId }
    }

    override suspend fun toggleFavourite(listingId: String) {
        val existing = _favourites.value.firstOrNull { it.listingId == listingId }
        if (existing != null) removeFavourite(existing.id) else addFavourite(listingId)
    }

    override fun clearSessionCache() {
        _favourites.value = emptyList()
    }
}

private fun sampleDto(id: String = "listing-1") = ListingDto(
    id = id,
    name = "Linen Kurta",
    imageUrl = "https://images.example.pk/kurta.jpg",
    price = null,
    source = SourceDto("Fixture", "fixture.example.pk"),
    stock = StockDto("IN_STOCK", "In Stock"),
    purchaseRoutes = emptyList(),
    missingFields = emptyList(),
    hasConflicts = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FavouritesViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun signedOutUserSeesSignedOutState() = runTest {
        val vm = FavouritesViewModel(FakeFavouriteDataSource(signedIn = false))
        advanceUntilIdle()
        assertTrue(vm.state.value is FavouritesState.SignedOut)
    }

    @Test
    fun emptyFavouritesBecomesEmptyState() = runTest {
        val vm = FavouritesViewModel(FakeFavouriteDataSource(signedIn = true))
        advanceUntilIdle()
        assertTrue(vm.state.value is FavouritesState.Empty)
    }

    @Test
    fun removeFailurePreservesContentAndSurfacesActionError() = runTest {
        val source = FakeFavouriteDataSource(signedIn = true, failRemove = true).apply {
            initial = listOf(FavouriteDto("fav-1", "listing-1", "2026-11-27T12:00:00Z", sampleDto()))
        }
        val vm = FavouritesViewModel(source)
        advanceUntilIdle()
        assertTrue(vm.state.value is FavouritesState.Content)

        vm.remove("fav-1")
        advanceUntilIdle()
        val content = vm.state.value as FavouritesState.Content
        assertEquals(1, content.favourites.size)
        assertEquals("Network failure", content.actionError)
    }

    @Test
    fun listingAndDetailViewModelsShareFavouriteStateAndRejectGuests() = runTest {
        val favSource = FakeFavouriteDataSource(signedIn = true)
        val listingSource = object : ListingDataSource {
            override suspend fun listings(): List<ListingDto> = listOf(sampleDto("listing-1"))
            override suspend fun listing(id: String): ListingDto = sampleDto(id)
        }
        val listVm = ListingListViewModel(listingSource, favSource)
        val detailVm = ListingDetailViewModel("listing-1", listingSource, favSource)
        advanceUntilIdle()

        listVm.toggleFavourite("listing-1")
        advanceUntilIdle()
        assertTrue("listing-1" in listVm.favouritedIds.value)
        assertTrue(detailVm.isFavourited.value)

        detailVm.toggleFavourite()
        advanceUntilIdle()
        assertFalse("listing-1" in listVm.favouritedIds.value)
        assertFalse(detailVm.isFavourited.value)

        favSource.signedIn = false
        listVm.toggleFavourite("listing-1")
        advanceUntilIdle()
        assertEquals("Sign in required.", listVm.favouriteError.value)
    }
}
