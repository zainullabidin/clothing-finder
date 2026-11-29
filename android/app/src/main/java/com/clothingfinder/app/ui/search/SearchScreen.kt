package com.clothingfinder.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.search.api.ColourGuidanceResponseDto
import com.clothingfinder.app.data.search.api.SearchConflictDto
import com.clothingfinder.app.data.search.api.SearchCriteriaDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import com.clothingfinder.app.data.search.api.SearchSummaryDto
import com.clothingfinder.app.ui.listings.ListingCard
import com.clothingfinder.app.ui.theme.FashionScaffold

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onListingSelected: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SearchScreenContent(
        state = state,
        onBack = onBack,
        onSelectPredefinedStyle = viewModel::selectPredefinedStyle,
        onStyleQueryChange = viewModel::updateStyleQuery,
        onSelectOccasion = viewModel::selectOccasion,
        onBudgetChange = viewModel::updateBudgetText,
        onCityChange = viewModel::updateCityText,
        onSelectColourGuidance = viewModel::selectColourGuidance,
        onSelectSkinToneGuidance = viewModel::selectSkinToneGuidance,
        onClearGuidance = viewModel::clearGuidance,
        onRetryGuidance = viewModel::refreshGuidance,
        onSubmitSearch = viewModel::submitSearch,
        onClearCriteria = viewModel::clearCriteria,
        onClearBudget = viewModel::clearBudgetForConflict,
        onClearOccasion = viewModel::clearOccasionForConflict,
        onClearPredefinedStyle = viewModel::clearPredefinedStyleForConflict,
        onListingSelected = onListingSelected,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreenContent(
    state: SearchScreenState,
    onBack: () -> Unit,
    onSelectPredefinedStyle: (String) -> Unit,
    onStyleQueryChange: (String) -> Unit,
    onSelectOccasion: (String) -> Unit,
    onBudgetChange: (String) -> Unit,
    onCityChange: (String) -> Unit,
    onSelectColourGuidance: (String) -> Unit = {},
    onSelectSkinToneGuidance: (String) -> Unit = {},
    onClearGuidance: () -> Unit = {},
    onRetryGuidance: () -> Unit = {},
    onSubmitSearch: () -> Unit,
    onClearCriteria: () -> Unit,
    onClearBudget: () -> Unit,
    onClearOccasion: () -> Unit,
    onClearPredefinedStyle: () -> Unit,
    onListingSelected: (String) -> Unit,
) {
    FashionScaffold(title = "Search clothing", onBack = onBack) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {

        item {
            Text("Predefined style (optional)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.options.predefinedStyles.forEach { style ->
                    FilterChip(
                        selected = state.input.predefinedStyle == style,
                        onClick = { onSelectPredefinedStyle(style) },
                        label = { Text(style) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.input.styleQuery,
                onValueChange = onStyleQueryChange,
                label = { Text("Style description") },
                placeholder = { Text("e.g. breathable linen kurta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Text("Occasion (optional)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.options.occasions.forEach { occasion ->
                    FilterChip(
                        selected = state.input.occasion == occasion,
                        onClick = { onSelectOccasion(occasion) },
                        label = { Text(occasion) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.input.budgetText,
                    onValueChange = onBudgetChange,
                    label = { Text("Max budget (PKR)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.input.cityText,
                    onValueChange = onCityChange,
                    label = { Text("City (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSubmitSearch,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("Search") }
                OutlinedButton(
                    onClick = onClearCriteria,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Clear") }
            }
        }

        item {
            OptionalGuidanceSection(
                state = state,
                onSelectColourGuidance = onSelectColourGuidance,
                onSelectSkinToneGuidance = onSelectSkinToneGuidance,
                onClearGuidance = onClearGuidance,
                onRetryGuidance = onRetryGuidance,
            )
        }

        if (state.validationError != null) {
            item {
                Text(
                    text = state.validationError,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (state.offlineError != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Text(
                        text = state.offlineError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        when (val result = state.resultState) {
            SearchUiState.Idle -> item {
                Text(
                    text = "Select a predefined style or enter a style description. Occasion, budget, and city are optional.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SearchUiState.Loading -> item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                        .semantics { contentDescription = "Searching clothing listings" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Searching clothing listings…")
                }
            }

            is SearchUiState.Error -> item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(result.message, color = MaterialTheme.colorScheme.error)
                    Button(
                        onClick = onSubmitSearch,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Retry") }
                }
            }

            is SearchUiState.Content -> {
                val response = result.response
                item { PreservedCriteriaCard(response.criteria, response.explanation) }

                if (response.conflicts.isNotEmpty()) {
                    items(response.conflicts) { conflict ->
                        ConflictResolutionCard(
                            conflict = conflict,
                            onClearBudget = onClearBudget,
                            onClearOccasion = onClearOccasion,
                            onClearPredefinedStyle = onClearPredefinedStyle,
                        )
                    }
                }

                item { SearchSummaryCard(response.summary) }

                if (response.exactMatches.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text(
                            text = "Exact matches (${response.totalExactMatches})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(response.exactMatches, key = { "exact-${it.id}" }) { listing ->
                        ListingCard(listing) { onListingSelected(listing.id) }
                    }
                }

                if (response.closestAlternatives.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text(
                            text = "Closest alternatives (${response.totalClosestAlternatives})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(response.closestAlternatives, key = { "alt-${it.id}" }) { listing ->
                        ClosestAlternativeCard(listing) { onListingSelected(listing.id) }
                    }
                }

                if (response.exactMatches.isEmpty() && response.closestAlternatives.isEmpty()) {
                    item {
                        Text(
                            text = "No suitable results are available for your selected criteria.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PreservedCriteriaCard(criteria: SearchCriteriaDto, explanation: String) {
    val parts = buildList {
        criteria.predefinedStyle?.let { add("Style: $it") }
        criteria.styleQuery?.let { add("Description: \"$it\"") }
        criteria.occasion?.let { add("Occasion: $it") }
        criteria.budgetPkr?.let { add("Max budget: PKR $it") }
        criteria.city?.let { add("City: $it") }
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Entered criteria preserved", fontWeight = FontWeight.Bold)
            Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
            Text(explanation, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ConflictResolutionCard(
    conflict: SearchConflictDto,
    onClearBudget: () -> Unit,
    onClearOccasion: () -> Unit,
    onClearPredefinedStyle: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Preference conflict detected",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = conflict.message,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if ("budget_pkr" in conflict.conflictingFields) {
                    OutlinedButton(
                        onClick = onClearBudget,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Clear budget") }
                }
                if ("occasion" in conflict.conflictingFields) {
                    OutlinedButton(
                        onClick = onClearOccasion,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Clear occasion") }
                }
                if ("predefined_style" in conflict.conflictingFields) {
                    OutlinedButton(
                        onClick = onClearPredefinedStyle,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Clear style") }
                }
            }
        }
    }
}

@Composable
private fun SearchSummaryCard(summary: SearchSummaryDto) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (summary.isMocked) "Search summary (development mock)" else "Search summary",
                fontWeight = FontWeight.Bold,
            )
            Text(summary.text, style = MaterialTheme.typography.bodyMedium)
            summary.limitations.forEach { limitation ->
                Text(limitation, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ClosestAlternativeCard(listing: ListingDto, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = listing.matchLabel ?: "Closest alternative",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
        )
        ListingCard(listing = listing, onClick = onClick)
        val unmet = listing.unmetCriteria.orEmpty()
        if (unmet.isNotEmpty()) {
            Text(
                text = "Does not satisfy: ${unmet.joinToString("; ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionalGuidanceSection(
    state: SearchScreenState,
    onSelectColourGuidance: (String) -> Unit,
    onSelectSkinToneGuidance: (String) -> Unit,
    onClearGuidance: () -> Unit,
    onRetryGuidance: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Colour & skin-tone guidance (optional)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (state.input.colourGuidance != null || state.input.skinToneGuidance != null) {
                    OutlinedButton(
                        onClick = onClearGuidance,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Clear advice") }
                }
            }
            Text(
                text = "Advisory text only — does not filter search results or change your criteria.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.options.colourOptions.isNotEmpty()) {
                Text("Colour (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.options.colourOptions.forEach { colour ->
                        FilterChip(
                            selected = state.input.colourGuidance == colour,
                            onClick = { onSelectColourGuidance(colour) },
                            label = { Text(colour) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            if (state.options.skinToneOptions.isNotEmpty()) {
                Text("Skin tone (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.options.skinToneOptions.forEach { tone ->
                        FilterChip(
                            selected = state.input.skinToneGuidance == tone,
                            onClick = { onSelectSkinToneGuidance(tone) },
                            label = { Text(tone) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }
            when (val guidance = state.guidanceState) {
                GuidanceUiState.Idle -> Unit
                GuidanceUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator()
                        Text("Loading optional guidance…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is GuidanceUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = guidance.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(
                            onClick = onRetryGuidance,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("Retry advice") }
                    }
                }
                is GuidanceUiState.Content -> {
                    val response: ColourGuidanceResponseDto = guidance.response
                    if (response.hasGuidance) {
                        HorizontalDivider()
                        response.advisories.forEach { item ->
                            Text(
                                text = "${item.selected}: ${item.advice}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            text = response.advisoryNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
