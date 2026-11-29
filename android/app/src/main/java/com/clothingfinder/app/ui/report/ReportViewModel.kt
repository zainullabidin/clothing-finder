package com.clothingfinder.app.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clothingfinder.app.data.report.ListingReportDataSource
import com.clothingfinder.app.data.report.api.ListingReportResponseDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReportUiState {
    data object Idle : ReportUiState
    data object SignedOut : ReportUiState
    data object Submitting : ReportUiState
    data class Success(val response: ListingReportResponseDto) : ReportUiState
    data class Error(val message: String) : ReportUiState
}

/**
 * S-16: ViewModel for submitting inaccurate clothing listing reports (FR-15 / AC-15.1–AC-15.7).
 */
class ReportViewModel(
    private val listingId: String,
    private val source: ListingReportDataSource,
) : ViewModel() {

    private val _state = MutableStateFlow<ReportUiState>(
        if (source.isSignedIn()) ReportUiState.Idle else ReportUiState.SignedOut
    )
    val state: StateFlow<ReportUiState> = _state.asStateFlow()

    fun refreshAuthState() {
        if (_state.value is ReportUiState.Submitting) return
        _state.value = if (source.isSignedIn()) ReportUiState.Idle else ReportUiState.SignedOut
    }

    fun submit(details: String) {
        if (_state.value is ReportUiState.Submitting) return
        if (!source.isSignedIn()) {
            _state.value = ReportUiState.SignedOut
            return
        }
        val trimmed = details.trim()
        if (trimmed.isEmpty()) {
            _state.value = ReportUiState.Error("Please describe the inaccuracy before submitting.")
            return
        }
        _state.value = ReportUiState.Submitting
        viewModelScope.launch {
            _state.value = try {
                val response = source.submitReport(listingId, trimmed)
                ReportUiState.Success(response)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: AuthenticationRequiredException) {
                ReportUiState.SignedOut
            } catch (error: Exception) {
                ReportUiState.Error(
                    error.message ?: "Report was not submitted successfully. Please try again."
                )
            }
        }
    }

    fun reset() {
        if (_state.value is ReportUiState.Submitting) return
        _state.value = if (source.isSignedIn()) ReportUiState.Idle else ReportUiState.SignedOut
    }
}

class ReportViewModelFactory(
    private val listingId: String,
    private val source: ListingReportDataSource,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ReportViewModel(listingId, source) as T
}
