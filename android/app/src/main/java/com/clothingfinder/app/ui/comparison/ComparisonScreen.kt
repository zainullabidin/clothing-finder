package com.clothingfinder.app.ui.comparison

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.comparison.api.ComparisonItemDto
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionScaffold

@Composable
fun ComparisonScreen(
    viewModel: ComparisonViewModel,
    onBack: () -> Unit,
    onListingSelected: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ComparisonScreenContent(
        state = state,
        onBack = onBack,
        onRetry = { viewModel.load() },
        onRemoveItem = viewModel::removeItem,
        onReplaceItem = viewModel::replaceItem,
        onClearAll = viewModel::clearAll,
        onListingSelected = onListingSelected,
    )
}

@Composable
fun ComparisonScreenContent(
    state: ComparisonUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    onRemoveItem: (String) -> Unit = {},
    onReplaceItem: (String, String) -> Unit = { _, _ -> },
    onClearAll: () -> Unit = {},
    onListingSelected: (String) -> Unit = {},
) {
    var replacingItemId by remember { mutableStateOf<String?>(null) }

    FashionScaffold(
        title = "Compare (max 3)",
        onBack = onBack,
        actions = {
            if (state is ComparisonUiState.Content) {
                TextButton(onClick = onClearAll) { Text("Clear") }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state) {
                ComparisonUiState.Loading -> FashionLoadingState("Loading comparison…")

                ComparisonUiState.Empty -> FashionMessageState(
                    title = "No items selected",
                    subtitle = "No clothing items selected for comparison. Open any listing and tap Compare to add up to 3 items.",
                )

                is ComparisonUiState.Error -> FashionMessageState(
                    title = "Comparison failed",
                    subtitle = state.message,
                    actionLabel = "Retry",
                    onAction = onRetry,
                    isError = true,
                )

            is ComparisonUiState.Content -> {
                if (state.message != null) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
                Text(
                    text = "Comparing ${state.response.count} of ${state.response.maxItems} items side by side.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.response.items.forEach { item ->
                        ComparisonColumnCard(
                            item = item,
                            canReplace = state.availableListings.any { listing ->
                                listing.id != item.id && state.response.items.none { it.id == listing.id }
                            },
                            onOpen = { if (item.isAvailable) onListingSelected(item.id) },
                            onRemove = { onRemoveItem(item.id) },
                            onReplaceClick = { replacingItemId = item.id },
                        )
                    }
                }

                val targetId = replacingItemId
                if (targetId != null) {
                    val candidates = state.availableListings.filter { candidate ->
                        candidate.id != targetId && state.response.items.none { it.id == candidate.id }
                    }
                    ReplaceComparisonDialog(
                        candidates = candidates,
                        onSelect = { newId ->
                            replacingItemId = null
                            onReplaceItem(targetId, newId)
                        },
                        onDismiss = { replacingItemId = null },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ComparisonColumnCard(
    item: ComparisonItemDto,
    canReplace: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onReplaceClick: () -> Unit,
) {
    Card(modifier = Modifier.width(220.dp)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!item.imageUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.nameDisplay,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    contentScale = ContentScale.Crop,
                    loading = { CircularProgressIndicator() },
                    error = { Text("Image Unavailable") },
                )
            } else {
                Text("Image: Unavailable", style = MaterialTheme.typography.bodySmall)
            }
            Text(item.nameDisplay, fontWeight = FontWeight.Bold)
            HorizontalDivider()
            ComparisonFieldRow("Price", item.priceDisplay)
            ComparisonFieldRow("Available sizes", item.availableSizesDisplay)
            ComparisonFieldRow("Stock", item.stock.display)
            ComparisonFieldRow("Retailer", item.retailer)
            if (!item.isAvailable && item.unavailableReason != null) {
                Text(
                    text = item.unavailableReason,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (item.isAvailable) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("View") }
            }
            if (canReplace) {
                OutlinedButton(
                    onClick = onReplaceClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text("Replace") }
            }
            OutlinedButton(
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Remove") }
        }
    }
}

@Composable
private fun ComparisonFieldRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReplaceComparisonDialog(
    candidates: List<ListingDto>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Replace compared item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (candidates.isEmpty()) {
                    Text("No other eligible listings available to replace with.")
                } else {
                    candidates.forEach { listing ->
                        OutlinedButton(
                            onClick = { onSelect(listing.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(listing.name ?: "Name unavailable")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
