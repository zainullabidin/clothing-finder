package com.clothingfinder.app.ui.outfit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.checklist.ChecklistDataSource
import com.clothingfinder.app.data.currency.CurrencyBudgetDataSource
import com.clothingfinder.app.data.currency.api.OutfitBudgetEvaluationDto
import com.clothingfinder.app.data.outfit.OutfitDataSource
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface OutfitListState {
    data object Loading : OutfitListState
    data object SignedOut : OutfitListState
    data class Empty(val actionError: String? = null) : OutfitListState
    data class Content(
        val outfits: List<OutfitDto>,
        val actionError: String? = null,
    ) : OutfitListState
    data class Error(val message: String) : OutfitListState
}

class OutfitListViewModel(
    private val source: OutfitDataSource,
) : ViewModel() {
    private val _state = MutableStateFlow<OutfitListState>(OutfitListState.Loading)
    val state: StateFlow<OutfitListState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (!source.isSignedIn()) {
            _state.value = OutfitListState.SignedOut
            return
        }
        _state.value = OutfitListState.Loading
        viewModelScope.launch {
            _state.value = try {
                val outfits = source.loadOutfits()
                if (outfits.isEmpty()) OutfitListState.Empty() else OutfitListState.Content(outfits)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                OutfitListState.SignedOut
            } catch (error: Exception) {
                OutfitListState.Error(error.message ?: "Could not load outfits.")
            }
        }
    }

    fun createOutfit(name: String, onCreated: (String) -> Unit = {}) {
        if (!source.isSignedIn()) {
            _state.value = OutfitListState.SignedOut
            return
        }
        viewModelScope.launch {
            try {
                val created = source.createOutfit(name)
                val currentOutfits = source.outfits.value
                _state.value = OutfitListState.Content(currentOutfits)
                onCreated(created.id)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitListState.SignedOut
            } catch (error: Exception) {
                setActionError(error.message ?: "Could not create outfit.")
            }
        }
    }

    fun deleteOutfit(outfitId: String) {
        viewModelScope.launch {
            try {
                source.deleteOutfit(outfitId)
                val remaining = source.outfits.value
                _state.value = if (remaining.isEmpty()) {
                    OutfitListState.Empty()
                } else {
                    OutfitListState.Content(remaining)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitListState.SignedOut
            } catch (error: Exception) {
                setActionError(error.message ?: "Could not delete outfit.")
            }
        }
    }

    fun clearActionError() {
        when (val current = _state.value) {
            is OutfitListState.Empty -> _state.value = current.copy(actionError = null)
            is OutfitListState.Content -> _state.value = current.copy(actionError = null)
            else -> Unit
        }
    }

    private fun setActionError(message: String) {
        when (val current = _state.value) {
            is OutfitListState.Empty -> _state.value = current.copy(actionError = message)
            is OutfitListState.Content -> _state.value = current.copy(actionError = message)
            else -> _state.value = OutfitListState.Error(message)
        }
    }
}

sealed interface BudgetEvaluationState {
    data object Idle : BudgetEvaluationState
    data object Loading : BudgetEvaluationState
    data class Loaded(val evaluation: OutfitBudgetEvaluationDto) : BudgetEvaluationState
    data class Error(val message: String) : BudgetEvaluationState
}

sealed interface OutfitDetailState {
    data object Loading : OutfitDetailState
    data object SignedOut : OutfitDetailState
    data class Content(
        val outfit: OutfitDto,
        val availableListings: List<ListingDto> = emptyList(),
        val actionError: String? = null,
        val budgetState: BudgetEvaluationState = BudgetEvaluationState.Idle,
    ) : OutfitDetailState
    data class Error(val message: String) : OutfitDetailState
}

class OutfitDetailViewModel(
    private val outfitId: String,
    private val source: OutfitDataSource,
    private val listingSource: ListingDataSource? = null,
    private val currencySource: CurrencyBudgetDataSource? = null,
    private val checklistSource: ChecklistDataSource? = null,
) : ViewModel() {
    private val _state = MutableStateFlow<OutfitDetailState>(OutfitDetailState.Loading)
    val state: StateFlow<OutfitDetailState> = _state.asStateFlow()

    private var budgetJob: Job? = null

    init {
        load()
    }

    fun load() {
        if (!source.isSignedIn()) {
            _state.value = OutfitDetailState.SignedOut
            return
        }
        _state.value = OutfitDetailState.Loading
        viewModelScope.launch {
            _state.value = try {
                val outfit = source.getOutfit(outfitId)
                checklistSource?.reconcile(outfitId, outfit.items.map { it.listing.id })
                val listings = runCatching {
                    listingSource?.listingsWithSource()?.listings ?: emptyList()
                }.getOrDefault(emptyList())
                OutfitDetailState.Content(outfit = outfit, availableListings = listings)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                OutfitDetailState.SignedOut
            } catch (error: Exception) {
                OutfitDetailState.Error(error.message ?: "Could not load outfit.")
            }
        }
    }

    fun addItem(listingId: String) {
        val current = _state.value as? OutfitDetailState.Content ?: return
        budgetJob?.cancel()
        viewModelScope.launch {
            try {
                val updated = source.addItem(outfitId, listingId)
                checklistSource?.reconcile(outfitId, updated.items.map { it.listing.id })
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(
                    outfit = updated,
                    actionError = null,
                    budgetState = BudgetEvaluationState.Idle,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitDetailState.SignedOut
            } catch (error: Exception) {
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(actionError = error.message ?: "Could not add item to outfit.")
            }
        }
    }

    fun removeItem(itemId: String) {
        val current = _state.value as? OutfitDetailState.Content ?: return
        budgetJob?.cancel()
        viewModelScope.launch {
            try {
                source.removeItem(outfitId, itemId)
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                val refreshed = runCatching { source.getOutfit(outfitId) }
                    .getOrElse {
                        val remainingItems = latest.outfit.items.filterNot { it.id == itemId }
                        latest.outfit.copy(items = remainingItems, itemCount = remainingItems.size)
                    }
                checklistSource?.reconcile(outfitId, refreshed.items.map { it.listing.id })
                _state.value = latest.copy(
                    outfit = refreshed,
                    actionError = null,
                    budgetState = BudgetEvaluationState.Idle,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitDetailState.SignedOut
            } catch (error: Exception) {
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(actionError = error.message ?: "Could not remove item from outfit.")
            }
        }
    }

    fun replaceItem(itemId: String, newListingId: String) {
        val current = _state.value as? OutfitDetailState.Content ?: return
        budgetJob?.cancel()
        viewModelScope.launch {
            try {
                val updated = source.replaceItem(outfitId, itemId, newListingId)
                checklistSource?.reconcile(outfitId, updated.items.map { it.listing.id })
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(
                    outfit = updated,
                    actionError = null,
                    budgetState = BudgetEvaluationState.Idle,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitDetailState.SignedOut
            } catch (error: Exception) {
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(actionError = error.message ?: "Could not replace item in outfit.")
            }
        }
    }

    fun evaluateBudget(budgetInput: String? = null) {
        val currencyRepo = currencySource ?: return
        val current = _state.value as? OutfitDetailState.Content ?: return
        val normalized = budgetInput?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized != null) {
            val parsed = normalized.toBigDecimalOrNull()
            if (parsed == null || parsed < java.math.BigDecimal.ZERO) {
                _state.value = current.copy(
                    budgetState = BudgetEvaluationState.Error("Enter a valid non-negative budget in PKR.")
                )
                return
            }
        }
        budgetJob?.cancel()
        _state.value = current.copy(budgetState = BudgetEvaluationState.Loading)
        budgetJob = viewModelScope.launch {
            try {
                val evaluation = currencyRepo.evaluateBudget(outfitId, normalized)
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(budgetState = BudgetEvaluationState.Loaded(evaluation))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitDetailState.SignedOut
            } catch (error: Exception) {
                val latest = (_state.value as? OutfitDetailState.Content) ?: current
                _state.value = latest.copy(
                    budgetState = BudgetEvaluationState.Error(
                        error.message ?: "Could not evaluate outfit budget."
                    )
                )
            }
        }
    }

    fun clearBudgetEvaluation() {
        val current = _state.value as? OutfitDetailState.Content ?: return
        _state.value = current.copy(budgetState = BudgetEvaluationState.Idle)
    }

    fun deleteOutfit(onDeleted: () -> Unit) {
        val current = _state.value as? OutfitDetailState.Content
        viewModelScope.launch {
            try {
                source.deleteOutfit(outfitId)
                onDeleted()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = OutfitDetailState.SignedOut
            } catch (error: Exception) {
                if (current != null) {
                    _state.value = current.copy(actionError = error.message ?: "Could not delete outfit.")
                } else {
                    _state.value = OutfitDetailState.Error(error.message ?: "Could not delete outfit.")
                }
            }
        }
    }

    fun clearActionError() {
        val current = _state.value as? OutfitDetailState.Content ?: return
        if (current.actionError != null) {
            _state.value = current.copy(actionError = null)
        }
    }
}

class OutfitListViewModelFactory(
    private val source: OutfitDataSource,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        OutfitListViewModel(source) as T
}

class OutfitDetailViewModelFactory(
    private val outfitId: String,
    private val source: OutfitDataSource,
    private val listingSource: ListingDataSource? = null,
    private val currencySource: CurrencyBudgetDataSource? = null,
    private val checklistSource: ChecklistDataSource? = null,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        OutfitDetailViewModel(outfitId, source, listingSource, currencySource, checklistSource) as T
}
