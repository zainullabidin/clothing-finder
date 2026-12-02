package com.clothingfinder.app.ui.outfit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.currency.api.OutfitBudgetEvaluationDto
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.outfit.api.OutfitItemDto
import com.clothingfinder.app.ui.listings.ListingCard
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionColors
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionPrimaryButton
import com.clothingfinder.app.ui.theme.FashionScaffold
import com.clothingfinder.app.ui.theme.FashionSecondaryButton

@Composable
fun OutfitListScreen(
    viewModel: OutfitListViewModel,
    onBack: () -> Unit,
    onOutfitSelected: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    FashionScaffold(
        title = "Outfits",
        onBack = onBack,
        actions = {
            if (state is OutfitListState.Empty || state is OutfitListState.Content) {
                TextButton(onClick = { showCreateDialog = true }) { Text("New Outfit") }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            when (val value = state) {
                OutfitListState.Loading -> FashionLoadingState("Loading outfits…")

                OutfitListState.SignedOut -> FashionMessageState(
                    title = "Sign in required",
                    subtitle = "Sign in to create and manage your outfits.",
                    actionLabel = "Sign in",
                    onAction = onSignIn,
                )

                is OutfitListState.Empty -> FashionMessageState(
                    title = "No outfits yet",
                    subtitle = value.actionError ?: "Create an outfit manually to organize clothing items.",
                    actionLabel = "Create Outfit",
                    onAction = { showCreateDialog = true },
                    isError = value.actionError != null,
                )

                is OutfitListState.Error -> FashionMessageState(
                    title = "Could not load outfits",
                    subtitle = value.message,
                    actionLabel = "Retry",
                    onAction = viewModel::load,
                    isError = true,
                )

                is OutfitListState.Content -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (value.actionError != null) {
                        item { FashionNoticeBanner(text = value.actionError, tone = BannerTone.Error) }
                    }
                    items(value.outfits, key = { it.id }) { outfit ->
                        OutfitSummaryCard(
                            outfit = outfit,
                            onOpen = { onOutfitSelected(outfit.id) },
                            onDelete = { viewModel.deleteOutfit(outfit.id) },
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateOutfitDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                showCreateDialog = false
                viewModel.createOutfit(name) { createdId -> onOutfitSelected(createdId) }
            },
        )
    }
}

@Composable
private fun OutfitSummaryCard(
    outfit: OutfitDto,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(outfit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("${outfit.itemCount} item(s)", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = onDelete) { Text("Delete") }
        }
    }
}

@Composable
fun CreateOutfitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Outfit") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Outfit name (optional)") },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(name.ifBlank { "My Outfit" }) }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun OutfitDetailScreen(
    viewModel: OutfitDetailViewModel,
    onBack: () -> Unit,
    onListingSelected: (String) -> Unit,
    onSignIn: () -> Unit,
    onChecklist: ((outfitId: String) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAddPicker by remember { mutableStateOf(false) }
    var replacingItem by remember { mutableStateOf<OutfitItemDto?>(null) }
    var pendingReplaceChoice by remember { mutableStateOf<Pair<OutfitItemDto, ListingDto>?>(null) }
    var budgetInput by remember { mutableStateOf("") }

    FashionScaffold(
        title = "Outfit Details",
        onBack = onBack,
        actions = {
            if (state is OutfitDetailState.Content) {
                TextButton(onClick = { showAddPicker = true }) { Text("Add Item") }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            when (val value = state) {
                OutfitDetailState.Loading -> FashionLoadingState("Loading outfit…")

                OutfitDetailState.SignedOut -> FashionMessageState(
                    title = "Sign in required",
                    subtitle = "Sign in to view and customize outfits.",
                    actionLabel = "Sign in",
                    onAction = onSignIn,
                )

                is OutfitDetailState.Error -> FashionMessageState(
                    title = "Could not load outfit",
                    subtitle = value.message,
                    actionLabel = "Retry",
                    onAction = viewModel::load,
                    isError = true,
                )

            is OutfitDetailState.Content -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(value.outfit.name, style = MaterialTheme.typography.headlineMedium)
                                Text("${value.outfit.items.size} item(s)", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { viewModel.deleteOutfit(onBack) }) {
                                Text("Delete Outfit")
                            }
                        }
                    }
                    if (onChecklist != null) {
                        item {
                            FashionPrimaryButton(
                                text = "Shopping Checklist",
                                onClick = { onChecklist(value.outfit.id) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (value.actionError != null) {
                        item { Text(value.actionError, color = MaterialTheme.colorScheme.error) }
                    }
                    item {
                        OutfitBudgetCard(
                            budgetInput = budgetInput,
                            onBudgetInputChange = { budgetInput = it },
                            budgetState = value.budgetState,
                            onEvaluate = { viewModel.evaluateBudget(budgetInput) },
                        )
                    }
                    if (value.outfit.items.isEmpty()) {
                        item {
                            Text(
                                "No items in this outfit yet. Use Add Item to select clothing listings.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        items(value.outfit.items, key = { it.id }) { item ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ListingCard(
                                    listing = item.listing,
                                    onClick = { onListingSelected(item.listing.id) },
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { replacingItem = item }) {
                                        Text("Replace")
                                    }
                                    OutlinedButton(onClick = { viewModel.removeItem(item.id) }) {
                                        Text("Remove")
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAddPicker) {
                    ListingPickerDialog(
                        title = "Add item to outfit",
                        listings = value.availableListings,
                        onDismiss = { showAddPicker = false },
                        onSelected = { listing ->
                            showAddPicker = false
                            viewModel.addItem(listing.id)
                        },
                    )
                }

                val currentReplacing = replacingItem
                if (currentReplacing != null) {
                    ListingPickerDialog(
                        title = "Replace ${currentReplacing.listing.name ?: "item"}",
                        listings = value.availableListings.filterNot { it.id == currentReplacing.listing.id },
                        onDismiss = { replacingItem = null },
                        onSelected = { newListing ->
                            replacingItem = null
                            pendingReplaceChoice = currentReplacing to newListing
                        },
                    )
                }

                val confirmPair = pendingReplaceChoice
                if (confirmPair != null) {
                    AlertDialog(
                        onDismissRequest = { pendingReplaceChoice = null },
                        title = { Text("Confirm Replacement") },
                        text = {
                            Text(
                                "Replace '${confirmPair.first.listing.name ?: "item"}' with '${confirmPair.second.name ?: "selected item"}'?"
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                pendingReplaceChoice = null
                                viewModel.replaceItem(confirmPair.first.id, confirmPair.second.id)
                            }) { Text("Confirm") }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingReplaceChoice = null }) { Text("Cancel") }
                        },
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ListingPickerDialog(
    title: String,
    listings: List<ListingDto>,
    onDismiss: () -> Unit,
    onSelected: (ListingDto) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (listings.isEmpty()) {
                Text("No eligible listings available to select.")
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(listings, key = { it.id }) { listing ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelected(listing) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(listing.name ?: "Name unavailable", fontWeight = FontWeight.Bold)
                                Text(listing.price?.let { "${it.currency} ${it.amount}" } ?: "Price unavailable")
                                Text("Stock: ${listing.stock.display}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun OutfitBudgetCard(
    budgetInput: String,
    onBudgetInputChange: (String) -> Unit,
    budgetState: BudgetEvaluationState,
    onEvaluate: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Outfit Budget & PKR Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = onBudgetInputChange,
                    label = { Text("Budget in PKR (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onEvaluate) { Text("Calculate") }
            }
            when (budgetState) {
                BudgetEvaluationState.Idle -> Unit
                BudgetEvaluationState.Loading -> Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator()
                    Text("Calculating PKR total…")
                }
                is BudgetEvaluationState.Error -> Text(
                    budgetState.message,
                    color = MaterialTheme.colorScheme.error,
                )
                is BudgetEvaluationState.Loaded -> OutfitBudgetSummary(budgetState.evaluation)
            }
        }
    }
}

@Composable
private fun OutfitBudgetSummary(evaluation: OutfitBudgetEvaluationDto) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (evaluation.isComplete && evaluation.totalPkr != null) {
            Text(
                "Total: PKR ${evaluation.totalPkr}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Text(
                "Outfit total incomplete / unavailable",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
            )
            evaluation.incompleteReasons.forEach { reason ->
                Text("• $reason", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        when (evaluation.budgetStatus) {
            "WITHIN_BUDGET" -> Text(
                "Within budget (Budget: PKR ${evaluation.budgetPkr})",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
            "OVER_BUDGET" -> Text(
                "Over budget (Budget: PKR ${evaluation.budgetPkr})",
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Medium,
            )
            "UNAVAILABLE" -> Text(
                "Budget status unavailable until all item prices and conversions succeed.",
                style = MaterialTheme.typography.bodySmall,
            )
            else -> Unit
        }

        if (evaluation.rateDates.isNotEmpty()) {
            Text(
                "Provider: ${evaluation.provider} (Rate date: ${evaluation.rateDates.joinToString()})",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        evaluation.items.forEach { item ->
            val orig = item.originalPrice?.let { "${it.currency} ${it.amount}" } ?: "Price unavailable"
            val conv = when (item.conversionStatus) {
                "NATIVE_PKR" -> "PKR ${item.convertedPkrAmount}"
                "CONVERTED" -> "PKR ${item.convertedPkrAmount} (rate ${item.exchangeRate} on ${item.rateDate})"
                else -> item.unavailableReason ?: "Conversion unavailable"
            }
            Text(
                "${item.name ?: "Item"}: $orig → $conv",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

