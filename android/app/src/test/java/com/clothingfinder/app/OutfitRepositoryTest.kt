package com.clothingfinder.app

import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.PriceDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.outfit.OutfitRepository
import com.clothingfinder.app.data.outfit.api.AddOutfitItemRequest
import com.clothingfinder.app.data.outfit.api.CreateOutfitRequest
import com.clothingfinder.app.data.outfit.api.OutfitApi
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.outfit.api.OutfitItemDto
import com.clothingfinder.app.data.outfit.api.OutfitListResponseDto
import com.clothingfinder.app.data.outfit.api.ReplaceOutfitItemRequest
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

private class OutfitTestSessionStore(
    private var session: AuthSession? = AuthSession(
        userId = "user-1",
        accessToken = "access-1",
        refreshToken = "refresh-1",
    ),
) : AuthSessionStore {
    override fun save(session: AuthSession) { this.session = session }
    override fun load(): AuthSession? = session
    override fun clear() { session = null }
}

private class InMemoryOutfitCache : OfflineCacheStore {
    private val outfits = mutableMapOf<String, MutableList<OutfitDto>>()
    override fun saveListings(accountId: String, listings: List<ListingDto>) {}
    override fun saveListingDetail(accountId: String, listing: ListingDto) {}
    override fun getListings(accountId: String): List<ListingDto> = emptyList()
    override fun getListing(accountId: String, listingId: String): ListingDto? = null
    override fun saveFavourites(accountId: String, favourites: List<FavouriteDto>) {}
    override fun getFavourites(accountId: String): List<FavouriteDto> = emptyList()
    override fun clearAccount(accountId: String) { outfits.remove(accountId) }

    override fun saveOutfits(accountId: String, outfits: List<OutfitDto>) {
        this.outfits[accountId] = outfits.toMutableList()
    }

    override fun saveOutfit(accountId: String, outfit: OutfitDto) {
        val list = outfits.getOrPut(accountId) { mutableListOf() }
        val idx = list.indexOfFirst { it.id == outfit.id }
        if (idx >= 0) list[idx] = outfit else list.add(0, outfit)
    }

    override fun getOutfits(accountId: String): List<OutfitDto> =
        outfits[accountId]?.toList() ?: emptyList()

    override fun getOutfit(accountId: String, outfitId: String): OutfitDto? =
        outfits[accountId]?.firstOrNull { it.id == outfitId }

    override fun removeOutfit(accountId: String, outfitId: String) {
        outfits[accountId]?.removeAll { it.id == outfitId }
    }
}

private fun sampleListing(id: String, name: String = "Kurta"): ListingDto = ListingDto(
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

private class FakeOutfitApi : OutfitApi {
    val store = linkedMapOf<String, OutfitDto>()
    var counter = 0

    override suspend fun listOutfits(authorization: String): OutfitListResponseDto =
        OutfitListResponseDto(store.values.toList())

    override suspend fun getOutfit(authorization: String, id: String): OutfitDto =
        store[id] ?: error("Not found")

    override suspend fun createOutfit(authorization: String, request: CreateOutfitRequest): OutfitDto {
        val id = "outfit-${++counter}"
        val dto = OutfitDto(
            id = id,
            name = request.name,
            itemCount = 0,
            createdAt = "2026-11-28T10:00:00Z",
            updatedAt = "2026-11-28T10:00:00Z",
            items = emptyList(),
        )
        store[id] = dto
        return dto
    }

    override suspend fun deleteOutfit(authorization: String, id: String): Response<Unit> {
        store.remove(id)
        return Response.success(Unit)
    }

    override suspend fun addItem(authorization: String, outfitId: String, request: AddOutfitItemRequest): OutfitDto {
        val current = store[outfitId] ?: error("Not found")
        if (current.items.any { it.listing.id == request.listingId }) return current
        val item = OutfitItemDto(
            id = "item-${++counter}",
            listing = sampleListing(request.listingId),
            position = current.items.size,
            addedAt = "2026-11-28T10:01:00Z",
        )
        val updated = current.copy(items = current.items + item, itemCount = current.items.size + 1)
        store[outfitId] = updated
        return updated
    }

    override suspend fun removeItem(authorization: String, outfitId: String, itemId: String): Response<Unit> {
        val current = store[outfitId] ?: return Response.success(Unit)
        val remaining = current.items.filterNot { it.id == itemId }
        store[outfitId] = current.copy(items = remaining, itemCount = remaining.size)
        return Response.success(Unit)
    }

    override suspend fun replaceItem(
        authorization: String,
        outfitId: String,
        itemId: String,
        request: ReplaceOutfitItemRequest,
    ): OutfitDto {
        val current = store[outfitId] ?: error("Not found")
        val replaced = current.items.map { item ->
            if (item.id == itemId) {
                item.copy(id = "item-${++counter}", listing = sampleListing(request.newListingId, "Replaced Item"))
            } else {
                item
            }
        }
        val updated = current.copy(items = replaced, itemCount = replaced.size)
        store[outfitId] = updated
        return updated
    }
}

class OutfitRepositoryTest {
    @Test
    fun createAddRemoveReplaceAndCacheFlow() = runTest {
        val api = FakeOutfitApi()
        val cache = InMemoryOutfitCache()
        val repo = OutfitRepository(api, OutfitTestSessionStore(), ConnectivityChecker { true }, cache)

        val created = repo.createOutfit("Eid Outfit")
        assertEquals("Eid Outfit", created.name)
        assertEquals(0, created.itemCount)

        val withOne = repo.addItem(created.id, "l-1")
        assertEquals(1, withOne.itemCount)
        val withTwo = repo.addItem(created.id, "l-2")
        assertEquals(2, withTwo.itemCount)

        val firstItemId = withTwo.items.first().id
        val replaced = repo.replaceItem(created.id, firstItemId, "l-3")
        assertEquals(2, replaced.itemCount)
        assertTrue(replaced.items.any { it.listing.id == "l-3" })
        assertTrue(replaced.items.any { it.listing.id == "l-2" })

        val secondItemId = replaced.items.first { it.listing.id == "l-2" }.id
        repo.removeItem(created.id, secondItemId)
        val afterRemove = repo.getOutfit(created.id)
        assertEquals(1, afterRemove.itemCount)
        assertEquals("l-3", afterRemove.items.single().listing.id)
    }

    @Test
    fun offlineWritesThrowAndCachedReadsWork() = runTest {
        val api = FakeOutfitApi()
        val cache = InMemoryOutfitCache()
        val sessionStore = OutfitTestSessionStore()
        var online = true
        val repo = OutfitRepository(api, sessionStore, ConnectivityChecker { online }, cache)

        val created = repo.createOutfit("Casual")
        repo.addItem(created.id, "l-1")

        online = false
        val cachedList = repo.loadOutfits()
        assertEquals(1, cachedList.size)
        assertEquals("Casual", repo.getOutfit(created.id).name)

        var createFailed = false
        try {
            repo.createOutfit("Blocked")
        } catch (_: OfflineMutationUnsupportedException) {
            createFailed = true
        }
        assertTrue(createFailed)

        var addFailed = false
        try {
            repo.addItem(created.id, "l-2")
        } catch (_: OfflineMutationUnsupportedException) {
            addFailed = true
        }
        assertTrue(addFailed)
    }

    @Test
    fun signedOutUserRejected() = runTest {
        val repo = OutfitRepository(FakeOutfitApi(), OutfitTestSessionStore(session = null))
        var rejected = false
        try {
            repo.loadOutfits()
        } catch (_: AuthenticationRequiredException) {
            rejected = true
        }
        assertTrue(rejected)
    }
}
