package com.clothingfinder.app

import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.local.PendingFavouriteOp
import com.clothingfinder.app.data.local.PendingFavouriteOpType
import com.clothingfinder.app.data.wardrobe.FavouriteRepository
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.clothingfinder.app.ui.wardrobe.FavouritesState
import com.clothingfinder.app.ui.wardrobe.FavouritesViewModel
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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

private class SyncTestSessionStore(var current: AuthSession? = null) : AuthSessionStore {
    override fun load(): AuthSession? = current
    override fun save(session: AuthSession) { current = session }
    override fun clear() { current = null }
}

private class SyncTestCacheStore : OfflineCacheStore {
    private val listingsByAccount = mutableMapOf<String, LinkedHashMap<String, ListingDto>>()
    private val favouritesByAccount = mutableMapOf<String, List<FavouriteDto>>()
    private val pendingByAccount = mutableMapOf<String, LinkedHashMap<String, PendingFavouriteOp>>()

    override fun saveListings(accountId: String, listings: List<ListingDto>) {
        val map = listingsByAccount.getOrPut(accountId) { linkedMapOf() }
        listings.forEach { map[it.id] = it }
    }

    override fun saveListingDetail(accountId: String, listing: ListingDto) {
        listingsByAccount.getOrPut(accountId) { linkedMapOf() }[listing.id] = listing
    }

    override fun getListings(accountId: String): List<ListingDto> =
        listingsByAccount[accountId]?.values?.toList() ?: emptyList()

    override fun getListing(accountId: String, listingId: String): ListingDto? =
        listingsByAccount[accountId]?.get(listingId)

    override fun saveFavourites(accountId: String, favourites: List<FavouriteDto>) {
        favouritesByAccount[accountId] = favourites
        saveListings(accountId, favourites.map { it.listing })
    }

    override fun getFavourites(accountId: String): List<FavouriteDto> =
        favouritesByAccount[accountId] ?: emptyList()

    override fun clearAccount(accountId: String) {
        listingsByAccount.remove(accountId)
        favouritesByAccount.remove(accountId)
        pendingByAccount.remove(accountId)
    }

    override fun enqueuePendingFavouriteOp(op: PendingFavouriteOp) {
        pendingByAccount.getOrPut(op.accountId) { linkedMapOf() }[op.listingId] = op
    }

    override fun getPendingFavouriteOps(accountId: String): List<PendingFavouriteOp> =
        pendingByAccount[accountId]?.values?.sortedBy { it.createdAtMs } ?: emptyList()

    override fun removePendingFavouriteOp(accountId: String, listingId: String) {
        pendingByAccount[accountId]?.remove(listingId)
    }

    override fun recordPendingFavouriteOpFailure(accountId: String, listingId: String, error: String) {
        val existing = pendingByAccount[accountId]?.get(listingId) ?: return
        pendingByAccount[accountId]?.set(
            listingId,
            existing.copy(retryCount = existing.retryCount + 1, lastError = error),
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class FavouriteSyncTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var server: MockWebServer
    private lateinit var sessions: SyncTestSessionStore
    private lateinit var cache: SyncTestCacheStore
    private lateinit var api: FavouriteApi
    private var online = true
    private val connectivity = ConnectivityChecker { online }
    private lateinit var repo: FavouriteRepository

    private fun listingJson(id: String, name: String = "Linen Kurta") = """
        {
          "id": "$id",
          "name": "$name",
          "image_url": "https://images.example.pk/$id.jpg",
          "price": {"amount": "2499.00", "currency": "PKR"},
          "source": {"name": "Fixture Retailer", "domain": "fixture.example.pk"},
          "stock": {"status": "IN_STOCK", "display": "In Stock"},
          "purchase_routes": [],
          "missing_fields": [],
          "has_conflicts": false
        }
    """.trimIndent()

    private fun favJson(favId: String, listingId: String) =
        """{"id":"$favId","listing_id":"$listingId","created_at":"2026-11-28T08:00:00Z","listing":${listingJson(listingId)}}"""

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        server = MockWebServer().apply { start() }
        sessions = SyncTestSessionStore(AuthSession("account-A", "token-A", "refresh-A"))
        cache = SyncTestCacheStore()
        online = true
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(FavouriteApi::class.java)
        repo = FavouriteRepository(api, sessions, connectivity, cache)
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    @Test
    fun offlineAdditionAndRemovalUpdateLocalViewAndSyncWhenOnline() = runTest {
        cache.saveFavourites(
            "account-A",
            listOf(
                FavouriteDto(
                    id = "fav-1",
                    listingId = "listing-1",
                    createdAt = "2026-11-28T07:00:00Z",
                    listing = ListingDto("listing-1", "Kurta", "", null, SourceDto("Store", "store.pk"), StockDto("IN_STOCK", "In Stock"), emptyList(), emptyList(), false),
                )
            ),
        )
        repo = FavouriteRepository(api, sessions, connectivity, cache)

        // 1. Offline add + offline remove
        online = false
        repo.addFavourite("listing-2")
        repo.removeFavourite("fav-1")

        assertEquals(listOf("listing-2"), repo.favourites.value.map { it.listingId })
        assertEquals(2, repo.syncStatus.value.pendingCount)
        assertEquals(0, server.requestCount)

        // 2. Reconnect -> syncPending replays ADD and DELETE, then reconciles
        online = true
        server.enqueue(MockResponse().setResponseCode(201).setBody(favJson("fav-2", "listing-2")).setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody("""{"results":[${favJson("fav-2", "listing-2")}]}""").setHeader("Content-Type", "application/json"))

        repo.syncPending()

        assertEquals(0, repo.syncStatus.value.pendingCount)
        assertFalse(repo.syncStatus.value.hasPersistentFailure)
        assertEquals(listOf("fav-2"), repo.favourites.value.map { it.id })
        assertEquals(3, server.requestCount)
    }

    @Test
    fun repeatedSyncFailuresTriggerPersistentNoticeAndManualRetryRecovers() = runTest {
        cache.saveFavourites(
            "account-A",
            listOf(
                FavouriteDto(
                    id = "fav-1",
                    listingId = "listing-1",
                    createdAt = "2026-11-28T07:00:00Z",
                    listing = ListingDto("listing-1", "Kurta", "", null, SourceDto("Store", "store.pk"), StockDto("IN_STOCK", "In Stock"), emptyList(), emptyList(), false),
                )
            ),
        )
        repo = FavouriteRepository(api, sessions, connectivity, cache)
        online = false
        repo.removeFavourite("fav-1")

        // Reconnect, but server fails 3 times (MAX_AUTO_RETRIES)
        online = true
        repeat(FavouriteRepository.MAX_AUTO_RETRIES) {
            server.enqueue(MockResponse().setResponseCode(500))
            repo.syncPending(manual = false)
        }

        assertTrue(repo.syncStatus.value.hasPersistentFailure)
        assertEquals(1, repo.syncStatus.value.pendingCount)
        // Local removal is retained while sync is pending
        assertTrue(repo.favourites.value.isEmpty())

        // Automatic retry no longer fires once threshold reached
        val requestsBeforeAuto = server.requestCount
        repo.syncPending(manual = false)
        assertEquals(requestsBeforeAuto, server.requestCount)

        // Manual retry succeeds
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody("""{"results":[]}""").setHeader("Content-Type", "application/json"))
        repo.syncPending(manual = true)

        assertEquals(0, repo.syncStatus.value.pendingCount)
        assertFalse(repo.syncStatus.value.hasPersistentFailure)
        assertTrue(repo.favourites.value.isEmpty())

        // FavouritesViewModel reflects Empty state and exposes retrySync()
        server.enqueue(MockResponse().setBody("""{"results":[]}""").setHeader("Content-Type", "application/json"))
        val vm = FavouritesViewModel(repo)
        advanceUntilIdle()
        vm.retrySync()
        advanceUntilIdle()

        assertTrue(vm.state.value is FavouritesState.Empty)
    }

    @Test
    fun duplicateAndConflictingOfflineOperationsFollowMostRecentActionWins() = runTest {
        online = false
        repo.addFavourite("listing-1")
        // Duplicate add does not create a second pending op
        repo.addFavourite("listing-1")
        assertEquals(1, cache.getPendingFavouriteOps("account-A").size)

        // Removing an unsynced local favourite cancels the pending ADD cleanly
        repo.removeFavourite("local-listing-1")
        assertTrue(cache.getPendingFavouriteOps("account-A").isEmpty())
        assertEquals(0, repo.syncStatus.value.pendingCount)

        // Re-adding sets pending ADD again
        repo.addFavourite("listing-1")
        val ops = cache.getPendingFavouriteOps("account-A")
        assertEquals(1, ops.size)
        assertEquals(PendingFavouriteOpType.ADD, ops.single().opType)
    }

    @Test
    fun expiredTokenPreservesPendingOpsUntilReauthentication() = runTest {
        online = false
        repo.addFavourite("listing-1")

        // Server rejects with 401 Unauthorized
        online = true
        server.enqueue(MockResponse().setResponseCode(401))
        repo.syncPending()

        assertTrue(repo.syncStatus.value.hasPersistentFailure)
        assertEquals(1, cache.getPendingFavouriteOps("account-A").size)

        // Reauthenticate with fresh token -> manual/re-auth sync succeeds
        sessions.save(AuthSession("account-A", "fresh-token-A", "refresh-A"))
        server.enqueue(MockResponse().setResponseCode(201).setBody(favJson("fav-1", "listing-1")).setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setBody("""{"results":[${favJson("fav-1", "listing-1")}]}""").setHeader("Content-Type", "application/json"))

        repo.syncPending()

        assertEquals(0, repo.syncStatus.value.pendingCount)
        assertFalse(repo.syncStatus.value.hasPersistentFailure)
        assertEquals("Bearer fresh-token-A", server.takeRequest().let { server.takeRequest().getHeader("Authorization") })
    }

    @Test
    fun accountSwitchingLogoutAndDeletionIsolateAndProtectPendingOps() = runTest {
        online = false
        repo.addFavourite("listing-A")
        assertEquals(1, cache.getPendingFavouriteOps("account-A").size)

        // Logout stops sync and clears in-memory state, while preserving A's durable pending ops
        sessions.clear()
        repo.clearSessionCache()
        online = true
        repo.syncPending()
        assertEquals(0, server.requestCount)
        assertEquals(0, repo.syncStatus.value.pendingCount)
        assertEquals(1, cache.getPendingFavouriteOps("account-A").size)

        // Switch to Account B -> B must NEVER sync Account A's pending ops
        sessions.save(AuthSession("account-B", "token-B", "refresh-B"))
        repo.syncPending()
        assertEquals(0, server.requestCount)
        assertEquals(0, repo.syncStatus.value.pendingCount)

        // S-07 Account Deletion clears Account A's pending ops so they can never replay
        cache.clearAccount("account-A")
        assertTrue(cache.getPendingFavouriteOps("account-A").isEmpty())

        // Even if an old session were somehow loaded for A, nothing replays
        sessions.save(AuthSession("account-A", "token-A", "refresh-A"))
        repo.syncPending()
        assertEquals(0, server.requestCount)
    }

    @Test
    fun pendingOperationsSurviveApplicationRestartAndPartialFailuresAreHandled() = runTest {
        online = false
        repo.addFavourite("listing-1")
        repo.addFavourite("listing-2")
        assertEquals(2, cache.getPendingFavouriteOps("account-A").size)

        // Simulate app restart with a brand new FavouriteRepository instance
        val restartedRepo = FavouriteRepository(api, sessions, connectivity, cache)
        assertEquals(2, restartedRepo.syncStatus.value.pendingCount)

        // Reconnect: op 1 succeeds (201), op 2 fails (500) -> partial failure
        online = true
        server.enqueue(MockResponse().setResponseCode(201).setBody(favJson("fav-1", "listing-1")).setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setResponseCode(500))

        restartedRepo.syncPending()

        val remaining = cache.getPendingFavouriteOps("account-A")
        assertEquals(1, remaining.size)
        assertEquals("listing-2", remaining.single().listingId)
        assertEquals(1, remaining.single().retryCount)
        assertEquals(1, restartedRepo.syncStatus.value.pendingCount)
    }

    @Test
    fun offlineRemoveFollowedByAddReplacesPendingRemoveAndSyncsAdd() = runTest {
        cache.saveFavourites(
            "account-A",
            listOf(
                FavouriteDto(
                    id = "fav-1",
                    listingId = "listing-1",
                    createdAt = "2026-11-28T07:00:00Z",
                    listing = ListingDto("listing-1", "Kurta", "", null, SourceDto("Store", "store.pk"), StockDto("IN_STOCK", "In Stock"), emptyList(), emptyList(), false),
                )
            ),
        )
        repo = FavouriteRepository(api, sessions, connectivity, cache)

        online = false
        repo.removeFavourite("fav-1")
        assertEquals(PendingFavouriteOpType.REMOVE, cache.getPendingFavouriteOps("account-A").single().opType)

        // User re-adds the same listing offline -> ADD replaces REMOVE
        repo.addFavourite("listing-1")
        val ops = cache.getPendingFavouriteOps("account-A")
        assertEquals(1, ops.size)
        assertEquals(PendingFavouriteOpType.ADD, ops.single().opType)

        // Reconnect -> sends POST /favourites/ (not DELETE)
        online = true
        server.enqueue(MockResponse().setResponseCode(200).setBody(favJson("fav-1", "listing-1")).setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setBody("""{"results":[${favJson("fav-1", "listing-1")}]}""").setHeader("Content-Type", "application/json"))

        repo.syncPending()

        assertEquals("POST", server.takeRequest().method)
        assertEquals("GET", server.takeRequest().method)
        assertEquals(0, repo.syncStatus.value.pendingCount)
        assertEquals(listOf("fav-1"), repo.favourites.value.map { it.id })
    }

    @Test
    fun concurrentSyncCallsDoNotSendDuplicateRequests() = runTest {
        online = false
        repo.addFavourite("listing-1")

        online = true
        server.enqueue(MockResponse().setResponseCode(201).setBody(favJson("fav-1", "listing-1")).setHeader("Content-Type", "application/json"))
        server.enqueue(MockResponse().setBody("""{"results":[${favJson("fav-1", "listing-1")}]}""").setHeader("Content-Type", "application/json"))

        // Fire two concurrent syncPending calls (simulating rapid NetworkCallback + screen load)
        listOf(
            async { repo.syncPending() },
            async { repo.syncPending() },
        ).awaitAll()

        // Only 1 POST + 1 GET should have been executed
        assertEquals(2, server.requestCount)
        assertEquals(0, repo.syncStatus.value.pendingCount)
    }

    @Test
    fun serverReconciliationPreservesNewerLocalPendingChanges() = runTest {
        online = false
        repo.addFavourite("listing-1")

        // Server returns stale empty list during refreshWithSource after sync fails
        online = true
        server.enqueue(MockResponse().setResponseCode(500)) // syncPending fails on listing-1
        server.enqueue(MockResponse().setBody("""{"results":[]}""").setHeader("Content-Type", "application/json")) // remote lacks listing-1

        val batch = repo.refreshWithSource()

        // Newer local pending ADD must still be preserved in the reconciled result
        assertEquals(listOf("listing-1"), batch.favourites.map { it.listingId })
        assertEquals(1, repo.syncStatus.value.pendingCount)
    }
}
