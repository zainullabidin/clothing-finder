package com.clothingfinder.app

import com.clothingfinder.app.data.ListingBatch
import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.ListingDetailResult
import com.clothingfinder.app.data.ListingRepository
import com.clothingfinder.app.data.OfflineNoCacheException
import com.clothingfinder.app.data.api.ListingApi
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.local.PendingFavouriteOp
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.FavouriteBatch
import com.clothingfinder.app.data.wardrobe.FavouriteDataSource
import com.clothingfinder.app.data.wardrobe.FavouriteRepository
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.listings.ListingDetailState
import com.clothingfinder.app.ui.listings.ListingDetailViewModel
import com.clothingfinder.app.ui.listings.ListingListState
import com.clothingfinder.app.ui.listings.ListingListViewModel
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.clothingfinder.app.ui.wardrobe.FavouritesState
import com.clothingfinder.app.ui.wardrobe.FavouritesViewModel
import com.google.gson.GsonBuilder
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

private class InMemoryCacheStore : OfflineCacheStore {
    private val listingsByAccount = mutableMapOf<String, LinkedHashMap<String, ListingDto>>()
    private val favouritesByAccount = mutableMapOf<String, List<FavouriteDto>>()
    var failWrites = false
    var failReads = false

    override fun saveListings(accountId: String, listings: List<ListingDto>) {
        if (failWrites) error("disk full")
        val map = listingsByAccount.getOrPut(accountId) { linkedMapOf() }
        for (item in listings) {
            val prev = map[item.id]
            map[item.id] = if (prev != null) {
                item.copy(
                    description = item.description ?: prev.description,
                    lastUpdatedDate = item.lastUpdatedDate ?: prev.lastUpdatedDate,
                )
            } else {
                item
            }
        }
    }

    override fun saveListingDetail(accountId: String, listing: ListingDto) {
        if (failWrites) error("disk full")
        val map = listingsByAccount.getOrPut(accountId) { linkedMapOf() }
        map[listing.id] = listing
    }

    override fun getListings(accountId: String): List<ListingDto> {
        if (failReads) return emptyList()
        return listingsByAccount[accountId]?.values?.toList() ?: emptyList()
    }

    override fun getListing(accountId: String, listingId: String): ListingDto? {
        if (failReads) return null
        return listingsByAccount[accountId]?.get(listingId)
    }

    override fun saveFavourites(accountId: String, favourites: List<FavouriteDto>) {
        if (failWrites) error("disk full")
        favouritesByAccount[accountId] = favourites
        saveListings(accountId, favourites.map { it.listing })
    }

    override fun getFavourites(accountId: String): List<FavouriteDto> {
        if (failReads) return emptyList()
        return favouritesByAccount[accountId] ?: emptyList()
    }

    override fun clearAccount(accountId: String) {
        listingsByAccount.remove(accountId)
        favouritesByAccount.remove(accountId)
        pendingByAccount.remove(accountId)
    }

    private val pendingByAccount = mutableMapOf<String, LinkedHashMap<String, PendingFavouriteOp>>()

    override fun enqueuePendingFavouriteOp(op: PendingFavouriteOp) {
        val map = pendingByAccount.getOrPut(op.accountId) { linkedMapOf() }
        map[op.listingId] = op
    }

    override fun getPendingFavouriteOps(accountId: String): List<PendingFavouriteOp> =
        pendingByAccount[accountId]?.values?.sortedBy { it.createdAtMs } ?: emptyList()

    override fun removePendingFavouriteOp(accountId: String, listingId: String) {
        pendingByAccount[accountId]?.remove(listingId)
    }

    override fun recordPendingFavouriteOpFailure(accountId: String, listingId: String, error: String) {
        val map = pendingByAccount[accountId] ?: return
        val existing = map[listingId] ?: return
        map[listingId] = existing.copy(retryCount = existing.retryCount + 1, lastError = error)
    }
}

private class MutableSessionStore(var current: AuthSession? = null) : AuthSessionStore {
    override fun load(): AuthSession? = current
    override fun save(session: AuthSession) { current = session }
    override fun clear() { current = null }
}

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineAccessTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var server: MockWebServer
    private lateinit var sessions: MutableSessionStore
    private lateinit var cache: InMemoryCacheStore
    private var online = true
    private val connectivity = ConnectivityChecker { online }
    private lateinit var listingRepo: ListingRepository
    private lateinit var favRepo: FavouriteRepository

    private val listingJson = """
        {
          "id": "listing-1",
          "name": "Linen Kurta",
          "image_url": "https://images.example.pk/kurta.jpg",
          "price": {"amount": "2499.00", "currency": "PKR"},
          "source": {"name": "Fixture Retailer", "domain": "fixture.example.pk"},
          "stock": {"status": "IN_STOCK", "display": "In Stock"},
          "purchase_routes": [],
          "missing_fields": [],
          "has_conflicts": false,
          "description": "Breathable summer kurta",
          "last_updated_date": "20 Nov 2026"
        }
    """.trimIndent()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        server = MockWebServer()
        server.start()
        sessions = MutableSessionStore(AuthSession("account-A", "token-A", "refresh-A"))
        cache = InMemoryCacheStore()
        online = true
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
        listingRepo = ListingRepository(retrofit.create(ListingApi::class.java), sessions, connectivity, cache)
        favRepo = FavouriteRepository(retrofit.create(FavouriteApi::class.java), sessions, connectivity, cache)
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    @Test
    fun signedInUserCanReadCachedListingsAndFavouritesOfflineAndRestoreOnline() = runTest {
        server.enqueue(
            MockResponse()
                .setBody("""{"count":1,"next":null,"previous":null,"results":[$listingJson]}""")
                .setHeader("Content-Type", "application/json")
        )
        server.enqueue(
            MockResponse()
                .setBody("""{"results":[{"id":"fav-1","listing_id":"listing-1","created_at":"2026-11-27T12:00:00Z","listing":$listingJson}]}""")
                .setHeader("Content-Type", "application/json")
        )

        val onlineListings = listingRepo.listingsWithSource()
        val onlineFavs = favRepo.refreshWithSource()
        assertFalse(onlineListings.fromCache)
        assertFalse(onlineFavs.fromCache)
        assertEquals(2, server.requestCount)

        // Disconnect internet -> reads from local cache without network requests
        online = false
        val offlineListings = listingRepo.listingsWithSource()
        val offlineDetail = listingRepo.listingWithSource("listing-1")
        val offlineFavs = favRepo.refreshWithSource()
        assertTrue(offlineListings.fromCache)
        assertTrue(offlineDetail.fromCache)
        assertTrue(offlineFavs.fromCache)
        assertEquals("20 Nov 2026", offlineDetail.listing.lastUpdatedDate)
        assertEquals("fav-1", offlineFavs.favourites.single().id)
        assertEquals(2, server.requestCount)

        // Offline favourite removal updates local view immediately and queues sync (S-08)
        favRepo.removeFavourite("fav-1")
        assertTrue(favRepo.favourites.value.isEmpty())
        assertEquals(1, favRepo.syncStatus.value.pendingCount)

        // Reconnect -> restores online API access
        online = true
        server.enqueue(
            MockResponse()
                .setBody("""{"count":1,"next":null,"previous":null,"results":[$listingJson]}""")
                .setHeader("Content-Type", "application/json")
        )
        val restored = listingRepo.listingsWithSource()
        assertFalse(restored.fromCache)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun logoutBlocksCachedAccessAndReauthenticationRestoresOnlyMatchingAccount() = runTest {
        server.enqueue(
            MockResponse()
                .setBody("""{"results":[{"id":"fav-A","listing_id":"listing-1","created_at":"2026-11-27T12:00:00Z","listing":$listingJson}]}""")
                .setHeader("Content-Type", "application/json")
        )
        favRepo.refreshWithSource()
        assertEquals(1, favRepo.favourites.value.size)

        // Logout clears session and in-memory cache, and blocks offline reads
        sessions.clear()
        favRepo.clearSessionCache()
        online = false
        assertTrue(favRepo.favourites.value.isEmpty())
        val favErr = runCatching { favRepo.refreshWithSource() }.exceptionOrNull()
        val listErr = runCatching { listingRepo.listingsWithSource() }.exceptionOrNull()
        assertTrue(favErr is AuthenticationRequiredException)
        assertTrue(listErr is OfflineNoCacheException)

        // Different account (Account B) must not see Account A's cached data
        sessions.save(AuthSession("account-B", "token-B", "refresh-B"))
        val accountBFavs = favRepo.refreshWithSource()
        val accountBListings = listingRepo.listingsWithSource()
        assertTrue(accountBFavs.favourites.isEmpty())
        assertTrue(accountBListings.listings.isEmpty())

        // Reauthenticate as Account A -> Account A's cached data is restored
        sessions.save(AuthSession("account-A", "token-A", "refresh-A"))
        val restoredA = favRepo.refreshWithSource()
        assertEquals(1, restoredA.favourites.size)
        assertEquals("fav-A", restoredA.favourites.single().id)
        assertTrue(restoredA.fromCache)
    }

    @Test
    fun missingOfflineCacheAndStorageFailureAreHandledSafely() = runTest {
        online = false
        val missingDetail = runCatching { listingRepo.listingWithSource("unknown-id") }.exceptionOrNull()
        assertTrue(missingDetail is OfflineNoCacheException)

        cache.failReads = true
        val emptyList = listingRepo.listingsWithSource()
        assertTrue(emptyList.listings.isEmpty())
        assertTrue(emptyList.fromCache)
    }

    @Test
    fun viewModelsReflectFromCacheEmptyAndSignedOutStates() = runTest {
        val dto = ListingDto(
            id = "listing-1",
            name = "Linen Kurta",
            imageUrl = "https://images.example.pk/kurta.jpg",
            price = null,
            source = SourceDto("Fixture", "fixture.example.pk"),
            stock = StockDto("IN_STOCK", "In Stock"),
            purchaseRoutes = emptyList(),
            missingFields = emptyList(),
            hasConflicts = false,
        )
        val offlineListingSource = object : ListingDataSource {
            override suspend fun listings(): List<ListingDto> = listOf(dto)
            override suspend fun listing(id: String): ListingDto = dto
            override suspend fun listingsWithSource(): ListingBatch = ListingBatch(listOf(dto), fromCache = true)
            override suspend fun listingWithSource(id: String): ListingDetailResult = ListingDetailResult(dto, fromCache = true)
        }
        val listVm = ListingListViewModel(offlineListingSource)
        val detailVm = ListingDetailViewModel("listing-1", offlineListingSource)
        advanceUntilIdle()
        assertTrue((listVm.state.value as ListingListState.Content).fromCache)
        assertTrue((detailVm.state.value as ListingDetailState.Content).fromCache)

        val offlineEmptyFavSource = object : FavouriteDataSource {
            private val _favs = MutableStateFlow<List<FavouriteDto>>(emptyList())
            override val favourites: StateFlow<List<FavouriteDto>> = _favs.asStateFlow()
            override fun isSignedIn(): Boolean = true
            override suspend fun refresh(): List<FavouriteDto> = emptyList()
            override suspend fun refreshWithSource(): FavouriteBatch = FavouriteBatch(emptyList(), fromCache = true)
            override suspend fun addFavourite(listingId: String): FavouriteDto = error("unused")
            override suspend fun removeFavourite(favouriteId: String) = Unit
            override suspend fun toggleFavourite(listingId: String) = Unit
            override fun clearSessionCache() = Unit
        }
        val favVm = FavouritesViewModel(offlineEmptyFavSource)
        advanceUntilIdle()
        val favState = favVm.state.value as FavouritesState.Empty
        assertTrue(favState.fromCache)
    }
}
