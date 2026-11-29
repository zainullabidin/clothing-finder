package com.clothingfinder.app.ui.listings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.comparison.ComparisonDataSource
import com.clothingfinder.app.data.comparison.ComparisonSelectionResult
import com.clothingfinder.app.data.outfit.OutfitDataSource
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.sizeprofile.SizeProfileDataSource
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.FavouriteDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ListingListState {
    data object Loading : ListingListState
    data class Empty(val fromCache: Boolean = false) : ListingListState
    data class Content(val listings: List<ListingDto>, val fromCache: Boolean = false) : ListingListState
    data class Error(val message: String) : ListingListState
}

class ListingListViewModel(
    private val source: ListingDataSource,
    private val favourites: FavouriteDataSource? = null,
) : ViewModel() {
    private val _state = MutableStateFlow<ListingListState>(ListingListState.Loading)
    val state: StateFlow<ListingListState> = _state.asStateFlow()

    private val _favouriteError = MutableStateFlow<String?>(null)
    val favouriteError: StateFlow<String?> = _favouriteError.asStateFlow()

    val favouritedIds: StateFlow<Set<String>> =
        favourites?.favourites
            ?.map { items -> items.map { it.listingId }.toSet() }
            ?.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
            ?: MutableStateFlow(emptySet())

    init {
        load()
        refreshFavouritesIfSignedIn()
    }

    fun load() {
        _state.value = ListingListState.Loading
        viewModelScope.launch {
            _state.value = try {
                val batch = source.listingsWithSource()
                if (batch.listings.isEmpty()) {
                    ListingListState.Empty(fromCache = batch.fromCache)
                } else {
                    ListingListState.Content(batch.listings, fromCache = batch.fromCache)
                }
            } catch (error: Exception) {
                ListingListState.Error(error.message ?: "Listing request failed")
            }
        }
    }

    fun toggleFavourite(listingId: String) {
        val repo = favourites ?: return
        _favouriteError.value = null
        viewModelScope.launch {
            try {
                repo.toggleFavourite(listingId)
            } catch (error: AuthenticationRequiredException) {
                _favouriteError.value = error.message ?: "Sign in to save favourites."
            } catch (error: Exception) {
                _favouriteError.value = error.message ?: "Could not update favourite."
            }
        }
    }

    fun clearFavouriteError() {
        _favouriteError.value = null
    }

    private fun refreshFavouritesIfSignedIn() {
        val repo = favourites ?: return
        if (!repo.isSignedIn()) return
        viewModelScope.launch {
            runCatching { repo.refresh() }
        }
    }
}

sealed interface ListingDetailState {
    data object Loading : ListingDetailState
    data class Content(val listing: ListingDto, val fromCache: Boolean = false) : ListingDetailState
    data class Error(val message: String) : ListingDetailState
}

class ListingDetailViewModel(
    private val id: String,
    private val source: ListingDataSource,
    private val favourites: FavouriteDataSource? = null,
    private val outfit: OutfitDataSource? = null,
    private val comparison: ComparisonDataSource? = null,
    private val sizeProfileRepo: SizeProfileDataSource? = null,
) : ViewModel() {
    private val _state = MutableStateFlow<ListingDetailState>(ListingDetailState.Loading)
    val state: StateFlow<ListingDetailState> = _state.asStateFlow()

    private val _favouriteError = MutableStateFlow<String?>(null)
    val favouriteError: StateFlow<String?> = _favouriteError.asStateFlow()

    private val _outfitMessage = MutableStateFlow<String?>(null)
    val outfitMessage: StateFlow<String?> = _outfitMessage.asStateFlow()

    private val _compareMessage = MutableStateFlow<String?>(null)
    val compareMessage: StateFlow<String?> = _compareMessage.asStateFlow()

    val outfits: StateFlow<List<OutfitDto>> = outfit?.outfits ?: MutableStateFlow(emptyList())

    val sizeProfile: StateFlow<SizeProfileDto?> =
        sizeProfileRepo?.profile ?: MutableStateFlow(null)

    val isFavourited: StateFlow<Boolean> =
        favourites?.favourites
            ?.map { items -> items.any { it.listingId == id } }
            ?.stateIn(viewModelScope, SharingStarted.Eagerly, false)
            ?: MutableStateFlow(false)

    init {
        load()
        val repo = favourites
        if (repo != null && repo.isSignedIn()) {
            viewModelScope.launch { runCatching { repo.refresh() } }
        }
        val outfitRepo = outfit
        if (outfitRepo != null && outfitRepo.isSignedIn()) {
            viewModelScope.launch { runCatching { outfitRepo.loadOutfits() } }
        }
        val sizeRepo = sizeProfileRepo
        if (sizeRepo != null && sizeRepo.isSignedIn()) {
            viewModelScope.launch { runCatching { sizeRepo.loadProfile() } }
        }
    }

    fun load() {
        _state.value = ListingDetailState.Loading
        viewModelScope.launch {
            _state.value = try {
                val result = source.listingWithSource(id)
                ListingDetailState.Content(result.listing, fromCache = result.fromCache)
            } catch (error: Exception) {
                ListingDetailState.Error(error.message ?: "Listing request failed")
            }
        }
    }

    fun toggleFavourite() {
        val repo = favourites ?: return
        _favouriteError.value = null
        viewModelScope.launch {
            try {
                repo.toggleFavourite(id)
            } catch (error: AuthenticationRequiredException) {
                _favouriteError.value = error.message ?: "Sign in to save favourites."
            } catch (error: Exception) {
                _favouriteError.value = error.message ?: "Could not update favourite."
            }
        }
    }

    fun clearFavouriteError() {
        _favouriteError.value = null
    }

    fun addToOutfit(outfitId: String) {
        val outfitRepo = outfit ?: return
        _outfitMessage.value = null
        viewModelScope.launch {
            try {
                val updated = outfitRepo.addItem(outfitId, id)
                _outfitMessage.value = "Added to ${updated.name}."
            } catch (error: Exception) {
                _outfitMessage.value = error.message ?: "Could not add item to outfit."
            }
        }
    }

    fun createAndAddToOutfit(name: String) {
        val outfitRepo = outfit ?: return
        _outfitMessage.value = null
        viewModelScope.launch {
            try {
                val created = outfitRepo.createOutfit(name)
                val updated = outfitRepo.addItem(created.id, id)
                _outfitMessage.value = "Added to ${updated.name}."
            } catch (error: Exception) {
                _outfitMessage.value = error.message ?: "Could not add item to outfit."
            }
        }
    }

    fun clearOutfitMessage() {
        _outfitMessage.value = null
    }

    fun addToCompare() {
        val repo = comparison ?: return
        _compareMessage.value = when (repo.addListing(id)) {
            ComparisonSelectionResult.Added -> "Added to comparison (${repo.selectedIds.value.size}/3)."
            ComparisonSelectionResult.AlreadySelected -> "Already selected for comparison."
            ComparisonSelectionResult.LimitReached -> "Comparison is full (maximum 3 items). Remove or replace an item first."
            else -> null
        }
    }

    fun clearCompareMessage() {
        _compareMessage.value = null
    }
}

class ListingListViewModelFactory(
    private val source: ListingDataSource,
    private val favourites: FavouriteDataSource? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ListingListViewModel(source, favourites) as T
}

class ListingDetailViewModelFactory(
    private val id: String,
    private val source: ListingDataSource,
    private val favourites: FavouriteDataSource? = null,
    private val outfit: OutfitDataSource? = null,
    private val comparison: ComparisonDataSource? = null,
    private val sizeProfile: SizeProfileDataSource? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ListingDetailViewModel(id, source, favourites, outfit, comparison, sizeProfile) as T
}
