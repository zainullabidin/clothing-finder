package com.clothingfinder.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.search.api.ColourGuidanceResponseDto
import com.clothingfinder.app.data.search.api.SearchConflictDto
import com.clothingfinder.app.data.search.api.SearchCriteriaDto
import com.clothingfinder.app.data.search.api.SearchSummaryDto
import com.clothingfinder.app.ui.listings.ListingCard
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionCard
import com.clothingfinder.app.ui.theme.FashionColors
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionPrimaryButton
import com.clothingfinder.app.ui.theme.FashionScaffold
import com.clothingfinder.app.ui.theme.FashionSecondaryButton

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
    var showMoreFilters by rememberSaveable { mutableStateOf(false) }
    var showGuidance by rememberSaveable { mutableStateOf(false) }

    FashionScaffold(title = "Search clothing", onBack = onBack) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FashionCard(contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.input.styleQuery,
                            onValueChange = onStyleQueryChange,
                            label = { Text("Style description") },
                            placeholder = { Text("e.g. breathable linen kurta") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FashionPrimaryButton(
                                text = "Search",
                                onClick = onSubmitSearch,
                                modifier = Modifier.weight(1f),
                            )
                            FashionSecondaryButton(
                                text = "Clear",
                                onClick = onClearCriteria,
                            )
                        }
                    }
                }
            }

            if (state.options.predefinedStyles.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Style",
                            style = MaterialTheme.typography.titleSmall,
                            color = FashionColors.ObsidianInk,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.options.predefinedStyles) { style ->
                                FilterChip(
                                    selected = state.input.predefinedStyle == style,
                                    onClick = { onSelectPredefinedStyle(style) },
                                    label = { Text(style) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                val activeFilters = listOfNotNull(
                    state.input.occasion,
                    state.input.budgetText.takeIf { it.isNotBlank() }?.let { "PKR $it" },
                    state.input.cityText.takeIf { it.isNotBlank() },
                )
                FashionCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Optional filters",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FashionColors.ObsidianInk,
                                )
                                if (!showMoreFilters && activeFilters.isNotEmpty()) {
                                    Text(
                                        text = activeFilters.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FashionColors.MutedSlate,
                                    )
                                }
                            }
                            TextButton(onClick = { showMoreFilters = !showMoreFilters }) {
                                Text(if (showMoreFilters) "Hide" else "Show")
                            }
                        }
                        if (showMoreFilters) {
                            if (state.options.occasions.isNotEmpty()) {
                                Text(
                                    text = "Occasion (optional)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FashionColors.MutedSlate,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    state.options.occasions.forEach { occasion ->
                                        FilterChip(
                                            selected = state.input.occasion == occasion,
                                            onClick = { onSelectOccasion(occasion) },
                                            label = { Text(occasion) },
                                            modifier = Modifier.heightIn(min = 44.dp),
                                        )
                                    }
                                }
                            }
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
                    }
                }
            }

            item {
                OptionalGuidanceSection(
                    state = state,
                    expanded = showGuidance,
                    onToggleExpanded = { showGuidance = !showGuidance },
                    onSelectColourGuidance = onSelectColourGuidance,
                    onSelectSkinToneGuidance = onSelectSkinToneGuidance,
                    onClearGuidance = onClearGuidance,
                    onRetryGuidance = onRetryGuidance,
                )
            }

        if (state.validationError != null) {
            item {
                FashionNoticeBanner(
                    text = state.validationError,
                    tone = BannerTone.Error,
                )
            }
        }

        if (state.offlineError != null) {
            item {
                FashionNoticeBanner(
                    text = state.offlineError,
                    tone = BannerTone.Error,
                )
            }
        }

        when (val result = state.resultState) {
            SearchUiState.Idle -> item {
                FashionMessageState(
                    title = "Ready to search",
                    subtitle = "Select a style or enter a description above. Occasion, budget, and city are optional.",
                )
            }

            SearchUiState.Loading -> item {
                FashionLoadingState(
                    message = "Searching clothing listings…",
                    modifier = Modifier.semantics { contentDescription = "Searching clothing listings" },
                )
            }

            is SearchUiState.Error -> item {
                FashionMessageState(
                    title = "Search failed",
                    subtitle = result.message,
                    actionLabel = "Retry",
                    onAction = onSubmitSearch,
                    isError = true,
                )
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
    FashionCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Your search",
                style = MaterialTheme.typography.titleSmall,
                color = FashionColors.ObsidianInk,
            )
            if (parts.isNotEmpty()) {
                Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = FashionColors.MutedSlate,
                )
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = FashionColors.ObsidianInk,
            )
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
    FashionCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Preference conflict detected",
                style = MaterialTheme.typography.titleSmall,
                color = FashionColors.CrimsonError,
            )
            Text(
                text = conflict.message,
                style = MaterialTheme.typography.bodyMedium,
                color = FashionColors.ObsidianInk,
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
    FashionCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Search summary",
                style = MaterialTheme.typography.titleSmall,
                color = FashionColors.ObsidianInk,
            )
            Text(
                text = summary.text,
                style = MaterialTheme.typography.bodyMedium,
                color = FashionColors.ObsidianInk,
            )
            summary.limitations.forEach { limitation ->
                Text(
                    text = limitation,
                    style = MaterialTheme.typography.bodySmall,
                    color = FashionColors.MutedSlate,
                )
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
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectColourGuidance: (String) -> Unit,
    onSelectSkinToneGuidance: (String) -> Unit,
    onClearGuidance: () -> Unit,
    onRetryGuidance: () -> Unit,
) {
    FashionCard(contentPadding = PaddingValues(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Colour & skin-tone guidance",
                        style = MaterialTheme.typography.titleSmall,
                        color = FashionColors.ObsidianInk,
                    )
                    if (!expanded) {
                        val selected = listOfNotNull(
                            state.input.colourGuidance,
                            state.input.skinToneGuidance,
                        )
                        Text(
                            text = if (selected.isEmpty()) "Optional styling advice" else selected.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = FashionColors.MutedSlate,
                        )
                    }
                }
                if (state.input.colourGuidance != null || state.input.skinToneGuidance != null) {
                    TextButton(onClick = onClearGuidance) { Text("Clear") }
                }
                TextButton(onClick = onToggleExpanded) {
                    Text(if (expanded) "Hide" else "Show")
                }
            }
            if (expanded) {
                Text(
                    text = "Advisory text only — does not filter search results or change your criteria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FashionColors.MutedSlate,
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
}
