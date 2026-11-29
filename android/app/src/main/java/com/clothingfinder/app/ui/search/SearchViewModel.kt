package com.clothingfinder.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.search.SearchDataSource
import com.clothingfinder.app.data.search.api.ClarificationStatusDto
import com.clothingfinder.app.data.search.api.ColourGuidanceResponseDto
import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchRequestDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

fun interface ConnectivityChecker {
    fun isOnline(): Boolean
}

data class SearchInputState(
    val predefinedStyle: String? = null,
    val styleQuery: String = "",
    val occasion: String? = null,
    val budgetText: String = "",
    val cityText: String = "",
    val colourGuidance: String? = null,
    val skinToneGuidance: String? = null,
)

sealed interface GuidanceUiState {
    data object Idle : GuidanceUiState
    data object Loading : GuidanceUiState
    data class Content(val response: ColourGuidanceResponseDto) : GuidanceUiState
    data class Error(val message: String) : GuidanceUiState
}

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Content(val response: SearchResponseDto) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

data class SearchScreenState(
    val input: SearchInputState = SearchInputState(),
    val options: SearchOptionsDto = defaultSearchOptions(),
    val validationError: String? = null,
    val offlineError: String? = null,
    val resultState: SearchUiState = SearchUiState.Idle,
    val guidanceState: GuidanceUiState = GuidanceUiState.Idle,
)

private fun defaultSearchOptions(): SearchOptionsDto = SearchOptionsDto(
    predefinedStyles = listOf(
        "Casual",
        "Formal",
        "Traditional / Ethnic",
        "Festive",
        "Smart Casual",
        "Minimalist",
    ),
    occasions = listOf(
        "Everyday",
        "Office / Work",
        "University",
        "Wedding / Festive",
        "Evening / Dinner",
    ),
    clarification = ClarificationStatusDto(
        enabled = false,
        status = "provisional_disabled",
        reason = "FR-02 AI-assisted style clarification is disabled pending identifiable client approval evidence.",
    ),
    colourOptions = listOf(
        "Black",
        "White",
        "Navy",
        "Emerald Green",
        "Maroon",
        "Beige / Cream",
        "Pastel Pink",
        "Mustard",
        "Olive",
        "Grey",
    ),
    skinToneOptions = listOf(
        "Fair",
        "Light-Medium",
        "Medium / Wheatish",
        "Olive",
        "Deep / Rich",
    ),
)

class SearchViewModel(
    private val dataSource: SearchDataSource,
    private val connectivity: ConnectivityChecker,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchScreenState())
    val state: StateFlow<SearchScreenState> = _state.asStateFlow()

    private var guidanceJob: Job? = null

    init {
        loadOptions()
    }

    fun loadOptions() {
        viewModelScope.launch {
            runCatching { dataSource.options() }
                .onSuccess { loaded -> _state.update { it.copy(options = loaded) } }
        }
    }

    fun selectPredefinedStyle(style: String?) {
        _state.update { current ->
            val next = if (current.input.predefinedStyle == style) null else style
            current.copy(
                input = current.input.copy(predefinedStyle = next),
                validationError = null,
                offlineError = null,
            )
        }
    }

    fun updateStyleQuery(query: String) {
        _state.update { current ->
            current.copy(
                input = current.input.copy(styleQuery = query),
                validationError = null,
                offlineError = null,
            )
        }
    }

    fun selectOccasion(occasion: String?) {
        _state.update { current ->
            val next = if (current.input.occasion == occasion) null else occasion
            current.copy(
                input = current.input.copy(occasion = next),
                validationError = null,
                offlineError = null,
            )
        }
    }

    fun updateBudgetText(budget: String) {
        _state.update { current ->
            current.copy(
                input = current.input.copy(budgetText = budget),
                validationError = null,
                offlineError = null,
            )
        }
    }

    fun updateCityText(city: String) {
        _state.update { current ->
            current.copy(
                input = current.input.copy(cityText = city),
                validationError = null,
                offlineError = null,
            )
        }
    }

    fun clearCriteria() {
        guidanceJob?.cancel()
        _state.update { current ->
            current.copy(
                input = SearchInputState(),
                validationError = null,
                offlineError = null,
                resultState = SearchUiState.Idle,
                guidanceState = GuidanceUiState.Idle,
            )
        }
    }

    fun selectColourGuidance(colour: String?) {
        val next = if (_state.value.input.colourGuidance == colour) null else colour
        _state.update { current ->
            current.copy(input = current.input.copy(colourGuidance = next))
        }
        refreshGuidance()
    }

    fun selectSkinToneGuidance(skinTone: String?) {
        val next = if (_state.value.input.skinToneGuidance == skinTone) null else skinTone
        _state.update { current ->
            current.copy(input = current.input.copy(skinToneGuidance = next))
        }
        refreshGuidance()
    }

    fun clearGuidance() {
        guidanceJob?.cancel()
        _state.update { current ->
            current.copy(
                input = current.input.copy(colourGuidance = null, skinToneGuidance = null),
                guidanceState = GuidanceUiState.Idle,
            )
        }
    }

    fun refreshGuidance() {
        val colour = _state.value.input.colourGuidance?.trim()?.ifBlank { null }
        val skinTone = _state.value.input.skinToneGuidance?.trim()?.ifBlank { null }
        guidanceJob?.cancel()
        if (colour == null && skinTone == null) {
            _state.update { it.copy(guidanceState = GuidanceUiState.Idle) }
            return
        }
        if (!connectivity.isOnline()) {
            _state.update {
                it.copy(
                    guidanceState = GuidanceUiState.Error(
                        "Internet is required to load colour and skin-tone guidance."
                    )
                )
            }
            return
        }
        _state.update { it.copy(guidanceState = GuidanceUiState.Loading) }
        guidanceJob = viewModelScope.launch {
            val nextGuidance = try {
                GuidanceUiState.Content(
                    dataSource.colourGuidance(colour = colour, skinTone = skinTone)
                )
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                GuidanceUiState.Error("Could not load colour guidance. You can still search normally.")
            }
            _state.update { it.copy(guidanceState = nextGuidance) }
        }
    }

    fun clearBudgetForConflict() {
        _state.update { current ->
            current.copy(
                input = current.input.copy(budgetText = ""),
                validationError = null,
            )
        }
    }

    fun clearOccasionForConflict() {
        _state.update { current ->
            current.copy(
                input = current.input.copy(occasion = null),
                validationError = null,
            )
        }
    }

    fun clearPredefinedStyleForConflict() {
        _state.update { current ->
            current.copy(
                input = current.input.copy(predefinedStyle = null),
                validationError = null,
            )
        }
    }

    fun submitSearch() {
        val currentInput = _state.value.input
        val hasPredefined = !currentInput.predefinedStyle.isNullOrBlank()
        val cleanQuery = currentInput.styleQuery.trim().ifBlank { null }

        if (!hasPredefined && cleanQuery == null) {
            _state.update {
                it.copy(
                    validationError = "Select a predefined style or enter a style description.",
                    offlineError = null,
                )
            }
            return
        }

        val cleanBudget = currentInput.budgetText.trim().ifBlank { null }
        if (cleanBudget != null) {
            val parsed = cleanBudget.toBigDecimalOrNull()
            if (parsed == null || parsed <= BigDecimal.ZERO) {
                _state.update {
                    it.copy(
                        validationError = "Budget must be a positive amount in PKR.",
                        offlineError = null,
                    )
                }
                return
            }
        }

        if (!connectivity.isOnline()) {
            _state.update {
                it.copy(
                    validationError = null,
                    offlineError = "Internet is required for a new clothing search.",
                )
            }
            return
        }

        val request = SearchRequestDto(
            predefinedStyle = currentInput.predefinedStyle,
            styleQuery = cleanQuery,
            occasion = currentInput.occasion,
            budgetPkr = cleanBudget,
            city = currentInput.cityText.trim().ifBlank { null },
        )

        _state.update {
            it.copy(
                validationError = null,
                offlineError = null,
                resultState = SearchUiState.Loading,
            )
        }

        viewModelScope.launch {
            val nextResult = try {
                SearchUiState.Content(dataSource.search(request))
            } catch (_: Exception) {
                SearchUiState.Error("Could not complete clothing search. Please try again.")
            }
            _state.update { it.copy(resultState = nextResult) }
        }
    }
}

class SearchViewModelFactory(
    private val dataSource: SearchDataSource,
    private val connectivity: ConnectivityChecker,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        SearchViewModel(dataSource, connectivity) as T
}
