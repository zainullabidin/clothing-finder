package com.clothingfinder.app.data.comparison

import com.clothingfinder.app.data.comparison.api.ComparisonApi
import com.clothingfinder.app.data.comparison.api.ComparisonRequestDto
import com.clothingfinder.app.data.comparison.api.ComparisonResponseDto
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface ComparisonSelectionResult {
    data object Added : ComparisonSelectionResult
    data object AlreadySelected : ComparisonSelectionResult
    data object LimitReached : ComparisonSelectionResult
    data object Replaced : ComparisonSelectionResult
    data object NotFound : ComparisonSelectionResult
}

interface ComparisonDataSource {
    val selectedIds: StateFlow<List<String>>
    fun addListing(listingId: String): ComparisonSelectionResult
    fun removeListing(listingId: String)
    fun replaceListing(oldListingId: String, newListingId: String): ComparisonSelectionResult
    fun clear()
    suspend fun fetchComparison(): ComparisonResponseDto
}

class ComparisonRepository(
    private val api: ComparisonApi,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
) : ComparisonDataSource {
    companion object {
        const val MAX_ITEMS = 3
    }

    private val _selectedIds = MutableStateFlow<List<String>>(emptyList())
    override val selectedIds: StateFlow<List<String>> = _selectedIds.asStateFlow()

    override fun addListing(listingId: String): ComparisonSelectionResult {
        val current = _selectedIds.value
        if (listingId in current) return ComparisonSelectionResult.AlreadySelected
        if (current.size >= MAX_ITEMS) return ComparisonSelectionResult.LimitReached
        _selectedIds.value = current + listingId
        return ComparisonSelectionResult.Added
    }

    override fun removeListing(listingId: String) {
        _selectedIds.value = _selectedIds.value.filterNot { it == listingId }
    }

    override fun replaceListing(oldListingId: String, newListingId: String): ComparisonSelectionResult {
        val current = _selectedIds.value
        val index = current.indexOf(oldListingId)
        if (index < 0) return ComparisonSelectionResult.NotFound
        if (newListingId in current && newListingId != oldListingId) {
            return ComparisonSelectionResult.AlreadySelected
        }
        val updated = current.toMutableList()
        updated[index] = newListingId
        _selectedIds.value = updated
        return ComparisonSelectionResult.Replaced
    }

    override fun clear() {
        _selectedIds.value = emptyList()
    }

    override suspend fun fetchComparison(): ComparisonResponseDto {
        val ids = _selectedIds.value
        if (ids.isEmpty()) {
            return ComparisonResponseDto(maxItems = MAX_ITEMS, count = 0, items = emptyList())
        }
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException(
                "Internet is required to load side-by-side comparison details."
            )
        }
        return api.compare(ComparisonRequestDto(listingIds = ids))
    }
}
