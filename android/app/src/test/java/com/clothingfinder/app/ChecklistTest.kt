package com.clothingfinder.app

import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.checklist.ChecklistDataSource
import com.clothingfinder.app.data.checklist.ChecklistEntity
import com.clothingfinder.app.data.outfit.api.OutfitItemDto
import com.clothingfinder.app.ui.checklist.ChecklistUiState
import com.clothingfinder.app.ui.checklist.ChecklistViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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

/**
 * S-15 — Shopping Checklist unit tests.
 *
 * Tests verify:
 * - AC-19.1: Checklist identifies individual clothing items of the current outfit.
 * - AC-19.2: Toggle between Purchased and Not Purchased.
 * - AC-19.3: Purchased count updates correctly.
 * - AC-19.4: Status changes NEVER alter outfit composition.
 * - AC-19.5: Changing one item's status does not change another's.
 * - AC-19.6: Status is user-recorded (enforced by label convention in ChecklistItemUiModel).
 * - Offline: ChecklistRoomRepository is device-local; FakeChecklistDataSource simulates it.
 * - Initial status: NOT_PURCHASED (isPurchased = false).
 * - Reconciliation: Removed item no longer in checklist; replacement starts NOT_PURCHASED.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChecklistTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    // -------------------------------------------------------------------------
    // Fake in-memory data source (mirrors ChecklistRoomRepository semantics)
    // -------------------------------------------------------------------------

    private class FakeChecklistDataSource : ChecklistDataSource {
        private val store = mutableMapOf<Pair<String, String>, Boolean>()
        private val flow = MutableStateFlow<List<ChecklistEntity>>(emptyList())

        override fun checklistForOutfit(outfitId: String): Flow<List<ChecklistEntity>> {
            flow.value = store.entries
                .filter { it.key.first == outfitId }
                .map { ChecklistEntity(outfitId, it.key.second, it.value) }
            return flow.asStateFlow()
        }

        override suspend fun setStatus(outfitId: String, listingId: String, isPurchased: Boolean) {
            store[outfitId to listingId] = isPurchased
            flow.value = store.entries
                .filter { it.key.first == outfitId }
                .map { ChecklistEntity(outfitId, it.key.second, it.value) }
        }

        override suspend fun ensureItems(outfitId: String, listingIds: List<String>) {
            listingIds.forEach { lid ->
                if ((outfitId to lid) !in store) {
                    store[outfitId to lid] = false
                }
            }
            flow.value = store.entries
                .filter { it.key.first == outfitId }
                .map { ChecklistEntity(outfitId, it.key.second, it.value) }
        }

        override suspend fun reconcile(outfitId: String, currentListingIds: List<String>) {
            val existing = store.keys.filter { it.first == outfitId }.map { it.second }.toSet()
            val current = currentListingIds.toSet()
            (existing - current).forEach { store.remove(outfitId to it) }
            (current - existing).forEach { store[outfitId to it] = false }
            flow.value = store.entries
                .filter { it.key.first == outfitId }
                .map { ChecklistEntity(outfitId, it.key.second, it.value) }
        }

        fun snapshot(outfitId: String): Map<String, Boolean> =
            store.entries.filter { it.key.first == outfitId }.associate { it.key.second to it.value }
    }

    // -------------------------------------------------------------------------
    // Helpers to build test data
    // -------------------------------------------------------------------------

    private fun listing(id: String, name: String = "Item $id"): ListingDto =
        ListingDto(
            id = id,
            name = name,
            imageUrl = "https://example.com/$id.jpg",
            price = null,
            source = SourceDto(name = "TestRetailer", domain = "example.com"),
            stock = StockDto(status = "IN_STOCK", display = "In Stock"),
            purchaseRoutes = emptyList(),
            missingFields = emptyList(),
            hasConflicts = false,
        )

    private fun outfitItem(listingId: String, name: String = "Item $listingId"): OutfitItemDto =
        OutfitItemDto(id = "oi-$listingId", listing = listing(listingId, name), position = 0, addedAt = "2026-01-01")

    // -------------------------------------------------------------------------
    // Tests
    // -------------------------------------------------------------------------

    /** AC-19.1: Initial status for a newly introduced item is NOT_PURCHASED. */
    @Test
    fun initialStatusIsNotPurchased() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        state.items.forEach { assertFalse("${it.listingId} should start NOT_PURCHASED", it.isPurchased) }
    }

    /** AC-19.1 + AC-19.3: Checklist identifies all outfit items; total count correct. */
    @Test
    fun checklistIdentifiesAllOutfitItems() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"), outfitItem("L3"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertEquals(3, state.totalCount)
        assertEquals(setOf("L1", "L2", "L3"), state.items.map { it.listingId }.toSet())
    }

    /** AC-19.2: Toggle marks an item Purchased. */
    @Test
    fun toggleMarksPurchased() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        vm.toggleStatus("L1")
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertTrue(state.items.first { it.listingId == "L1" }.isPurchased)
        assertFalse(state.items.first { it.listingId == "L2" }.isPurchased)
    }

    /** AC-19.2: Second toggle reverts to Not Purchased. */
    @Test
    fun doubleToggleReverts() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        vm.toggleStatus("L1")
        advanceUntilIdle()
        vm.toggleStatus("L1")
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertFalse(state.items.first { it.listingId == "L1" }.isPurchased)
    }

    /** AC-19.3: Purchased count equals number of toggled items. */
    @Test
    fun purchasedCountUpdatesLive() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"), outfitItem("L3"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        vm.toggleStatus("L1")
        vm.toggleStatus("L3")
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertEquals(2, state.purchasedCount)
        assertEquals(3, state.totalCount)
    }

    /** AC-19.4: Status change must NOT alter outfit composition. */
    @Test
    fun statusChangeDoesNotAlterOutfitComposition() = runTest {
        val source = FakeChecklistDataSource()
        val originalItems = listOf(outfitItem("L1"), outfitItem("L2"))
        val vm = ChecklistViewModel("outfit-1", originalItems, source)
        advanceUntilIdle()

        vm.toggleStatus("L1")
        advanceUntilIdle()

        // Outfit items list (representing outfit composition) is unchanged.
        // The ViewModel holds a reference to the original list passed at construction.
        // We verify the content state's items list still mirrors the same outfit items.
        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertEquals(
            originalItems.map { it.listing.id }.toSet(),
            state.items.map { it.listingId }.toSet(),
        )
    }

    /** AC-19.5: Changing one item does not silently change another. */
    @Test
    fun independentStatusPerItem() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"), outfitItem("L3"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        vm.toggleStatus("L2")
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertFalse(state.items.first { it.listingId == "L1" }.isPurchased)
        assertTrue(state.items.first { it.listingId == "L2" }.isPurchased)
        assertFalse(state.items.first { it.listingId == "L3" }.isPurchased)
    }

    /** Empty checklist state: outfit with no items shows 0/0. */
    @Test
    fun emptyOutfitShowsZeroItems() = runTest {
        val source = FakeChecklistDataSource()
        val vm = ChecklistViewModel("outfit-1", emptyList(), source)
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertEquals(0, state.totalCount)
        assertEquals(0, state.purchasedCount)
        assertTrue(state.items.isEmpty())
    }

    /** Reconciliation: removed item no longer appears in checklist. */
    @Test
    fun reconcileRemovesDeletedItem() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        // Simulate L2 being removed from the outfit.
        vm.reconcile(listOf(outfitItem("L1")))
        advanceUntilIdle()

        val snapshot = source.snapshot("outfit-1")
        assertFalse("L2 should be removed from checklist", snapshot.containsKey("L2"))
        assertTrue("L1 should remain in checklist", snapshot.containsKey("L1"))
    }

    /** Reconciliation: replacement item starts as NOT_PURCHASED. */
    @Test
    fun reconcileReplacementStartsNotPurchased() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        // Mark L1 as purchased before replacement.
        vm.toggleStatus("L1")
        advanceUntilIdle()

        // Replace L2 with L3.
        vm.reconcile(listOf(outfitItem("L1"), outfitItem("L3")))
        advanceUntilIdle()

        val snapshot = source.snapshot("outfit-1")
        assertFalse("L2 should be removed", snapshot.containsKey("L2"))
        assertFalse("L3 (replacement) should start NOT_PURCHASED", snapshot["L3"] ?: false)
        assertTrue("L1 purchased status preserved", snapshot["L1"] ?: false)
    }

    /** Fully offline: FakeChecklistDataSource is device-local; no network required. */
    @Test
    fun checklistOperatesOffline() = runTest {
        // FakeChecklistDataSource has no network dependency. All operations succeed
        // without connectivity, which is the same contract as ChecklistRoomRepository.
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"))
        val vm = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        vm.toggleStatus("L1")
        advanceUntilIdle()

        val state = vm.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertTrue(state.items.first().isPurchased)
    }

    /** Status survives re-instantiation (simulates app restart via persistent source). */
    @Test
    fun statusSurvivesViewModelRecreation() = runTest {
        val source = FakeChecklistDataSource()
        val items = listOf(outfitItem("L1"), outfitItem("L2"))

        // First VM session — toggle L1.
        val vm1 = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()
        vm1.toggleStatus("L1")
        advanceUntilIdle()

        // Second VM session — same source, simulates re-creation.
        val vm2 = ChecklistViewModel("outfit-1", items, source)
        advanceUntilIdle()

        val state = vm2.state.first { it is ChecklistUiState.Content } as ChecklistUiState.Content
        assertTrue("L1 purchased status should persist", state.items.first { it.listingId == "L1" }.isPurchased)
        assertFalse("L2 should remain NOT_PURCHASED", state.items.first { it.listingId == "L2" }.isPurchased)
    }
}
