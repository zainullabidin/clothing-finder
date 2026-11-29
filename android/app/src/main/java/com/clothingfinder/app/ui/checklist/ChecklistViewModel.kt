package com.clothingfinder.app.ui.checklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.checklist.ChecklistDataSource
import com.clothingfinder.app.data.checklist.ChecklistEntity
import com.clothingfinder.app.data.outfit.api.OutfitItemDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** S-15: UI state for the shopping checklist screen. */
sealed interface ChecklistUiState {
    data object Loading : ChecklistUiState

    /**
     * Checklist loaded successfully.
     *
     * @param items Merged view of outfit items and their purchase status.
     * @param purchasedCount Number of items the user has marked as Purchased.
     * @param totalCount Total number of items in the outfit.
     */
    data class Content(
        val items: List<ChecklistItemUiModel>,
        val purchasedCount: Int,
        val totalCount: Int,
    ) : ChecklistUiState

    data class Error(val message: String) : ChecklistUiState
}

/**
 * A single checklist row merging outfit item metadata with purchase status.
 *
 * [isPurchased] reflects only what the user manually recorded.
 * It does NOT confirm payment, delivery, or stock (AC-19.6).
 */
data class ChecklistItemUiModel(
    val listingId: String,
    val name: String,
    val outfitItemId: String,
    val isPurchased: Boolean,
)

/**
 * S-15: ViewModel for the shopping checklist screen.
 *
 * - Ensures checklist rows exist for all current outfit items on creation.
 * - Toggles purchase status independently per item (AC-19.5).
 * - Never modifies outfit composition (AC-19.4).
 * - Exposes purchased count live (AC-19.3).
 * - Fully offline (Room-backed, device-local).
 */
class ChecklistViewModel(
    private val outfitId: String,
    private val outfitItems: List<OutfitItemDto>,
    private val source: ChecklistDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow<ChecklistUiState>(ChecklistUiState.Loading)
    val state: StateFlow<ChecklistUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Reconcile checklist with current outfit items (removes stale, adds new as NOT_PURCHASED).
            val listingIds = outfitItems.map { it.listing.id }
            source.reconcile(outfitId, listingIds)
            // Observe and emit merged UI state.
            source.checklistForOutfit(outfitId)
                .catch { e -> _state.value = ChecklistUiState.Error(e.message ?: "Could not load checklist.") }
                .collect { rows -> _state.value = buildContent(rows) }
        }
    }

    /**
     * Toggle the purchase status of a single item.
     * Does NOT affect any other item (AC-19.5).
     * Does NOT affect outfit composition (AC-19.4).
     */
    fun toggleStatus(listingId: String) {
        val current = _state.value as? ChecklistUiState.Content ?: return
        val item = current.items.firstOrNull { it.listingId == listingId } ?: return
        val newStatus = !item.isPurchased
        viewModelScope.launch {
            source.setStatus(outfitId, listingId, newStatus)
            // State updates automatically via Flow.
        }
    }

    /**
     * Reconcile the checklist when outfit items have changed externally.
     * Removes rows for items no longer in the outfit; adds NOT_PURCHASED rows for new ones.
     * Never modifies outfit composition.
     */
    fun reconcile(currentItems: List<OutfitItemDto>) {
        val listingIds = currentItems.map { it.listing.id }
        viewModelScope.launch {
            source.reconcile(outfitId, listingIds)
        }
    }

    // --- Private helpers ---

    private fun buildContent(rows: List<ChecklistEntity>): ChecklistUiState.Content {
        val statusMap = rows.associate { it.listingId to it.isPurchased }
        val uiModels = outfitItems.map { item ->
            ChecklistItemUiModel(
                listingId = item.listing.id,
                name = item.listing.name ?: item.listing.id,
                outfitItemId = item.id,
                isPurchased = statusMap[item.listing.id] ?: false,
            )
        }
        val purchasedCount = uiModels.count { it.isPurchased }
        return ChecklistUiState.Content(
            items = uiModels,
            purchasedCount = purchasedCount,
            totalCount = uiModels.size,
        )
    }
}

class ChecklistViewModelFactory(
    private val outfitId: String,
    private val outfitItems: List<OutfitItemDto>,
    private val source: ChecklistDataSource,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ChecklistViewModel(outfitId, outfitItems, source) as T
}
