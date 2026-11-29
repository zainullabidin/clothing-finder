package com.clothingfinder.app.ui.comparison

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.comparison.ComparisonDataSource
import com.clothingfinder.app.data.comparison.ComparisonSelectionResult
import com.clothingfinder.app.data.comparison.api.ComparisonResponseDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ComparisonUiState {
    data object Empty : ComparisonUiState
    data object Loading : ComparisonUiState
    data class Content(
        val response: ComparisonResponseDto,
        val availableListings: List<ListingDto> = emptyList(),
        val message: String? = null,
    ) : ComparisonUiState
    data class Error(val message: String) : ComparisonUiState
}

class ComparisonViewModel(
    private val source: ComparisonDataSource,
    private val listingSource: ListingDataSource? = null,
) : ViewModel() {
    private val _state = MutableStateFlow<ComparisonUiState>(ComparisonUiState.Loading)
    val state: StateFlow<ComparisonUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(statusMessage: String? = null) {
        if (source.selectedIds.value.isEmpty()) {
            _state.value = ComparisonUiState.Empty
            return
        }
        _state.value = ComparisonUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val response = source.fetchComparison()
                if (response.items.isEmpty()) {
                    ComparisonUiState.Empty
                } else {
                    val listings = runCatching {
                        listingSource?.listingsWithSource()?.listings ?: emptyList()
                    }.getOrDefault(emptyList())
                    ComparisonUiState.Content(
                        response = response,
                        availableListings = listings,
                        message = statusMessage,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                ComparisonUiState.Error(error.message ?: "Could not load comparison.")
            }
        }
    }

    fun removeItem(listingId: String) {
        source.removeListing(listingId)
        load()
    }

    fun replaceItem(oldListingId: String, newListingId: String) {
        when (source.replaceListing(oldListingId, newListingId)) {
            ComparisonSelectionResult.Replaced -> load()
            ComparisonSelectionResult.AlreadySelected -> {
                val current = _state.value as? ComparisonUiState.Content ?: return
                _state.value = current.copy(message = "That item is already in the comparison.")
            }
            else -> load()
        }
    }

    fun clearAll() {
        source.clear()
        _state.value = ComparisonUiState.Empty
    }
}

class ComparisonViewModelFactory(
    private val source: ComparisonDataSource,
    private val listingSource: ListingDataSource? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ComparisonViewModel(source, listingSource) as T
}
