package com.clothingfinder.app.ui.sizeprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.sizeprofile.SizeCategory
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionCard
import com.clothingfinder.app.ui.theme.FashionColors
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionPrimaryButton
import com.clothingfinder.app.ui.theme.FashionScaffold

@Composable
fun SizeProfileScreen(
    viewModel: SizeProfileViewModel,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SizeProfileScreenContent(
        state = state,
        onBack = onBack,
        onSignIn = onSignIn,
        onRetry = viewModel::load,
        onInputChange = viewModel::updateInput,
        onSaveCategory = viewModel::saveCategory,
    )
}

@Composable
fun SizeProfileScreenContent(
    state: SizeProfileUiState,
    onBack: () -> Unit,
    onSignIn: () -> Unit = {},
    onRetry: () -> Unit = {},
    onInputChange: (SizeCategory, String) -> Unit = { _, _ -> },
    onSaveCategory: (SizeCategory) -> Unit = {},
) {
    FashionScaffold(title = "Personal Size Profile", onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state) {
                SizeProfileUiState.Loading -> FashionLoadingState("Loading size profile…")

                SizeProfileUiState.SignedOut -> FashionMessageState(
                    title = "Sign in required",
                    subtitle = "Sign in to view and synchronize your personal size preferences across devices.",
                    actionLabel = "Sign in",
                    onAction = onSignIn,
                )

                is SizeProfileUiState.Error -> FashionMessageState(
                    title = "Could not load size profile",
                    subtitle = state.message,
                    actionLabel = "Retry",
                    onAction = onRetry,
                    isError = true,
                )

                is SizeProfileUiState.Content -> {
                    FashionNoticeBanner(
                        text = "Your Preferred Size entries are personal references only — never guaranteed fit, retailer-confirmed availability, or automatic purchase selection.",
                        tone = BannerTone.Info,
                    )
                    if (state.statusMessage != null) {
                        FashionNoticeBanner(text = state.statusMessage, tone = BannerTone.Success)
                    }
                    if (state.errorMessage != null) {
                        FashionNoticeBanner(text = state.errorMessage, tone = BannerTone.Error)
                    }
                    CategorySizeEditorCard(
                        title = "Your Preferred Size — Tops",
                        savedValue = state.profile.topsSize,
                        inputValue = state.topsInput,
                        isSaving = state.savingCategory == SizeCategory.TOPS,
                        onValueChange = { onInputChange(SizeCategory.TOPS, it) },
                        onSave = { onSaveCategory(SizeCategory.TOPS) },
                    )
                    CategorySizeEditorCard(
                        title = "Your Preferred Size — Bottoms",
                        savedValue = state.profile.bottomsSize,
                        inputValue = state.bottomsInput,
                        isSaving = state.savingCategory == SizeCategory.BOTTOMS,
                        onValueChange = { onInputChange(SizeCategory.BOTTOMS, it) },
                        onSave = { onSaveCategory(SizeCategory.BOTTOMS) },
                    )
                    CategorySizeEditorCard(
                        title = "Your Preferred Size — One-Piece",
                        savedValue = state.profile.onePieceSize,
                        inputValue = state.onePieceInput,
                        isSaving = state.savingCategory == SizeCategory.ONE_PIECE,
                        onValueChange = { onInputChange(SizeCategory.ONE_PIECE, it) },
                        onSave = { onSaveCategory(SizeCategory.ONE_PIECE) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategorySizeEditorCard(
    title: String,
    savedValue: String?,
    inputValue: String,
    isSaving: Boolean,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    FashionCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = FashionColors.ObsidianInk)
            Text(
                text = "Current saved preference: ${savedValue ?: "Not set"}",
                style = MaterialTheme.typography.bodySmall,
                color = FashionColors.MutedSlate,
            )
            OutlinedTextField(
                value = inputValue,
                onValueChange = onValueChange,
                label = { Text("Preferred size (optional)") },
                placeholder = { Text("e.g. M, 32, or leave blank to clear") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FashionPrimaryButton(
                text = if (isSaving) "Saving…" else "Save",
                onClick = onSave,
                enabled = !isSaving,
            )
        }
    }
}
