package com.clothingfinder.app.ui.sizeprofile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.sizeprofile.SizeCategory
import com.clothingfinder.app.data.sizeprofile.SizeProfileDataSource
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SizeProfileUiState {
    data object Loading : SizeProfileUiState
    data object SignedOut : SizeProfileUiState
    data class Content(
        val profile: SizeProfileDto,
        val topsInput: String,
        val bottomsInput: String,
        val onePieceInput: String,
        val savingCategory: SizeCategory? = null,
        val statusMessage: String? = null,
        val errorMessage: String? = null,
    ) : SizeProfileUiState
    data class Error(val message: String) : SizeProfileUiState
}

class SizeProfileViewModel(
    private val source: SizeProfileDataSource,
) : ViewModel() {
    private val _state = MutableStateFlow<SizeProfileUiState>(SizeProfileUiState.Loading)
    val state: StateFlow<SizeProfileUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (!source.isSignedIn()) {
            _state.value = SizeProfileUiState.SignedOut
            return
        }
        _state.value = SizeProfileUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val loaded = source.loadProfile()
                SizeProfileUiState.Content(
                    profile = loaded,
                    topsInput = loaded.topsSize.orEmpty(),
                    bottomsInput = loaded.bottomsSize.orEmpty(),
                    onePieceInput = loaded.onePieceSize.orEmpty(),
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                SizeProfileUiState.SignedOut
            } catch (error: Exception) {
                SizeProfileUiState.Error(error.message ?: "Could not load size profile.")
            }
        }
    }

    fun updateInput(category: SizeCategory, value: String) {
        val current = _state.value as? SizeProfileUiState.Content ?: return
        _state.value = when (category) {
            SizeCategory.TOPS -> current.copy(topsInput = value, statusMessage = null, errorMessage = null)
            SizeCategory.BOTTOMS -> current.copy(bottomsInput = value, statusMessage = null, errorMessage = null)
            SizeCategory.ONE_PIECE -> current.copy(onePieceInput = value, statusMessage = null, errorMessage = null)
        }
    }

    fun saveCategory(category: SizeCategory) {
        val current = _state.value as? SizeProfileUiState.Content ?: return
        val rawValue = when (category) {
            SizeCategory.TOPS -> current.topsInput
            SizeCategory.BOTTOMS -> current.bottomsInput
            SizeCategory.ONE_PIECE -> current.onePieceInput
        }
        if (rawValue.trim().length > 40) {
            _state.value = current.copy(
                errorMessage = "${category.label} size must be 40 characters or fewer."
            )
            return
        }
        _state.value = current.copy(savingCategory = category, statusMessage = null, errorMessage = null)
        viewModelScope.launch {
            try {
                val updated = source.updateCategory(category, rawValue)
                val latest = (_state.value as? SizeProfileUiState.Content) ?: current
                _state.value = latest.copy(
                    profile = updated,
                    topsInput = if (category == SizeCategory.TOPS) updated.topsSize.orEmpty() else latest.topsInput,
                    bottomsInput = if (category == SizeCategory.BOTTOMS) updated.bottomsSize.orEmpty() else latest.bottomsInput,
                    onePieceInput = if (category == SizeCategory.ONE_PIECE) updated.onePieceSize.orEmpty() else latest.onePieceInput,
                    savingCategory = null,
                    statusMessage = "Saved ${category.label} preference.",
                    errorMessage = null,
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                _state.value = SizeProfileUiState.SignedOut
            } catch (error: Exception) {
                val latest = (_state.value as? SizeProfileUiState.Content) ?: current
                _state.value = latest.copy(
                    savingCategory = null,
                    errorMessage = error.message ?: "Could not save ${category.label} preference.",
                )
            }
        }
    }
}

class SizeProfileViewModelFactory(
    private val source: SizeProfileDataSource,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        SizeProfileViewModel(source) as T
}
