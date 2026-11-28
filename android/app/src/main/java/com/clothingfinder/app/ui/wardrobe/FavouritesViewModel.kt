package com.clothingfinder.app.ui.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.FavouriteDataSource
import com.clothingfinder.app.data.wardrobe.FavouriteSyncStatus
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface FavouritesState {
    data object Loading : FavouritesState
    data object SignedOut : FavouritesState
    data class Empty(val fromCache: Boolean = false) : FavouritesState
    data class Content(
        val favourites: List<FavouriteDto>,
        val fromCache: Boolean = false,
        val actionError: String? = null,
    ) : FavouritesState
    data class Error(val message: String) : FavouritesState
}

class FavouritesViewModel(
    private val source: FavouriteDataSource,
) : ViewModel() {
    private val _state = MutableStateFlow<FavouritesState>(FavouritesState.Loading)
    val state: StateFlow<FavouritesState> = _state.asStateFlow()

    val syncStatus: StateFlow<FavouriteSyncStatus> = source.syncStatus

    init {
        viewModelScope.launch {
            source.favourites.collect { items ->
                val current = _state.value
                if (current is FavouritesState.Content) {
                    _state.value = if (items.isEmpty()) {
                        FavouritesState.Empty(fromCache = current.fromCache)
                    } else {
                        FavouritesState.Content(items, fromCache = current.fromCache, actionError = current.actionError)
                    }
                }
            }
        }
        load()
    }

    fun load() {
        if (!source.isSignedIn()) {
            _state.value = FavouritesState.SignedOut
            return
        }
        _state.value = FavouritesState.Loading
        viewModelScope.launch {
            _state.value = try {
                val batch = source.refreshWithSource()
                if (batch.favourites.isEmpty()) {
                    FavouritesState.Empty(fromCache = batch.fromCache)
                } else {
                    FavouritesState.Content(batch.favourites, fromCache = batch.fromCache)
                }
            } catch (_: AuthenticationRequiredException) {
                FavouritesState.SignedOut
            } catch (error: Exception) {
                FavouritesState.Error(error.message ?: "Could not load favourites.")
            }
        }
    }

    fun retrySync() {
        if (!source.isSignedIn()) {
            _state.value = FavouritesState.SignedOut
            return
        }
        viewModelScope.launch {
            try {
                source.syncPending(manual = true)
                val items = source.favourites.value
                val fromCache = (_state.value as? FavouritesState.Content)?.fromCache
                    ?: (_state.value as? FavouritesState.Empty)?.fromCache
                    ?: false
                _state.value = if (items.isEmpty()) {
                    FavouritesState.Empty(fromCache = fromCache)
                } else {
                    FavouritesState.Content(items, fromCache = fromCache, actionError = null)
                }
            } catch (_: AuthenticationRequiredException) {
                _state.value = FavouritesState.SignedOut
            } catch (error: Exception) {
                val current = _state.value
                if (current is FavouritesState.Content) {
                    _state.value = current.copy(actionError = error.message ?: "Could not sync favourites.")
                }
            }
        }
    }

    fun remove(favouriteId: String) {
        val currentFromCache = (_state.value as? FavouritesState.Content)?.fromCache ?: false
        viewModelScope.launch {
            try {
                source.removeFavourite(favouriteId)
                val items = source.favourites.value
                _state.value = if (items.isEmpty()) {
                    FavouritesState.Empty(fromCache = currentFromCache)
                } else {
                    FavouritesState.Content(items, fromCache = currentFromCache, actionError = null)
                }
            } catch (_: AuthenticationRequiredException) {
                _state.value = FavouritesState.SignedOut
            } catch (error: Exception) {
                val items = source.favourites.value
                _state.value = if (items.isEmpty()) {
                    FavouritesState.Error(error.message ?: "Could not remove favourite.")
                } else {
                    FavouritesState.Content(
                        favourites = items,
                        fromCache = currentFromCache,
                        actionError = error.message ?: "Could not remove favourite.",
                    )
                }
            }
        }
    }

    fun clearError() {
        val current = _state.value
        if (current is FavouritesState.Content && current.actionError != null) {
            _state.value = current.copy(actionError = null)
        }
    }
}

class FavouritesViewModelFactory(
    private val source: FavouriteDataSource,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        FavouritesViewModel(source) as T
}
