package com.clothingfinder.app.ui.checklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionCard
import com.clothingfinder.app.ui.theme.FashionColors
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionPrimaryButton
import com.clothingfinder.app.ui.theme.FashionScaffold
import com.clothingfinder.app.ui.theme.FashionSecondaryButton

/**
 * S-15 — Shopping Checklist screen.
 *
 * Labels reflect ONLY user-recorded status — not payment, delivery, or stock (AC-19.6).
 * Status changes NEVER alter outfit composition (AC-19.4).
 * Independent per-item status (AC-19.5).
 * Purchased count updates live (AC-19.3).
 */
@Composable
fun ChecklistScreen(
    viewModel: ChecklistViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    FashionScaffold(title = "Shopping Checklist", onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FashionNoticeBanner(
                text = "Purchase status is user-recorded. This does not confirm payment, delivery, or stock availability.",
                tone = BannerTone.Info,
            )

            when (val value = state) {
                ChecklistUiState.Loading -> FashionLoadingState("Loading checklist…")

                is ChecklistUiState.Error -> FashionMessageState(
                    title = "Could not load checklist",
                    subtitle = value.message,
                    isError = true,
                )

                is ChecklistUiState.Content -> {
                    Text(
                        text = "${value.purchasedCount} of ${value.totalCount} items marked Purchased",
                        style = MaterialTheme.typography.titleMedium,
                        color = FashionColors.ObsidianInk,
                    )
                    HorizontalDivider(color = FashionColors.HairlineBorder)

                    if (value.items.isEmpty()) {
                        FashionMessageState(
                            title = "No items in this outfit yet",
                            subtitle = "Add clothing items to your outfit to track them here.",
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(value.items, key = { it.listingId }) { item ->
                                ChecklistItemCard(
                                    item = item,
                                    onToggle = { viewModel.toggleStatus(item.listingId) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemCard(
    item: ChecklistItemUiModel,
    onToggle: () -> Unit,
) {
    FashionCard {
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            color = FashionColors.ObsidianInk,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (item.isPurchased) "User marked as Purchased" else "User marked as Not Purchased",
            style = MaterialTheme.typography.bodySmall,
            color = if (item.isPurchased) FashionColors.ForestAccent else FashionColors.MutedSlate,
        )
        Spacer(Modifier.height(10.dp))
        if (item.isPurchased) {
            FashionSecondaryButton(
                text = "Mark as Not Purchased",
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            FashionPrimaryButton(
                text = "Mark as Purchased",
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
