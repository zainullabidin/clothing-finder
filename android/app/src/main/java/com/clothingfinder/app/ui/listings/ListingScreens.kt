package com.clothingfinder.app.ui.listings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileDto
import com.clothingfinder.app.ui.report.ReportListingDialog
import com.clothingfinder.app.ui.report.ReportViewModel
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
fun ListingListScreen(
    viewModel: ListingListViewModel,
    onListingSelected: (String) -> Unit,
    onSearch: () -> Unit = {},
    onCompare: () -> Unit = {},
    onFavourites: () -> Unit = {},
    onOutfits: () -> Unit = {},
    onAccount: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favouritedIds by viewModel.favouritedIds.collectAsStateWithLifecycle()
    val favouriteError by viewModel.favouriteError.collectAsStateWithLifecycle()
    FashionScaffold(
        title = "Clothing Finder",
        actions = {
            TextButton(onClick = onAccount) { Text("Account") }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FashionPrimaryButton(
                    text = "Search clothing",
                    onClick = onSearch,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { FashionSecondaryButton(text = "Compare", onClick = onCompare) }
                    item { FashionSecondaryButton(text = "Favourites", onClick = onFavourites) }
                    item { FashionSecondaryButton(text = "Outfits", onClick = onOutfits) }
                }
            }
            HorizontalDivider(color = FashionColors.HairlineBorder)
            when (val value = state) {
                ListingListState.Loading -> LoadingListings()
                is ListingListState.Empty -> EmptyListings(value.fromCache, onSearch = onSearch)
                is ListingListState.Error -> ErrorListings(value.message, viewModel::load)
                is ListingListState.Content -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (value.fromCache) {
                        item {
                            FashionNoticeBanner(
                                text = "Offline — showing locally stored listings (may not reflect current retailer stock or prices).",
                                tone = BannerTone.Warning,
                            )
                        }
                    }
                    if (favouriteError != null) {
                        item {
                            FashionNoticeBanner(
                                text = favouriteError ?: "",
                                tone = BannerTone.Error,
                            )
                        }
                    }
                    items(value.listings, key = { it.id }) { listing ->
                        ListingCard(
                            listing = listing,
                            isFavourited = listing.id in favouritedIds,
                            onToggleFavourite = { viewModel.toggleFavourite(listing.id) },
                            onClick = { onListingSelected(listing.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ListingCard(
    listing: ListingDto,
    isFavourited: Boolean = false,
    onToggleFavourite: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    FashionCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProductImage(
                model = listing.imageUrl,
                contentDescription = listing.name?.let { "Image of $it" } ?: "Clothing item image",
                modifier = Modifier.size(104.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
            Column(
                modifier = Modifier.weight(1f).padding(start = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = listing.name ?: "Name unavailable",
                    style = MaterialTheme.typography.titleMedium,
                    color = FashionColors.ObsidianInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listing.price?.let { "${it.currency} ${it.amount}" } ?: "Price unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = FashionColors.ObsidianInk,
                )
                Text(
                    text = "${listing.source.name} · Stock: ${listing.stock.display}",
                    style = MaterialTheme.typography.bodySmall,
                    color = FashionColors.MutedSlate,
                )
                if (listing.hasConflicts) {
                    Text(
                        text = "Conflicting source information",
                        style = MaterialTheme.typography.bodySmall,
                        color = FashionColors.CrimsonError,
                    )
                }
                if (onToggleFavourite != null) {
                    Spacer(Modifier.height(4.dp))
                    FashionSecondaryButton(
                        text = if (isFavourited) "Saved" else "Save",
                        onClick = onToggleFavourite,
                    )
                }
            }
        }
    }
}

@Composable
fun ListingDetailScreen(
    viewModel: ListingDetailViewModel,
    onBack: () -> Unit,
    onOpenCompare: () -> Unit = {},
    reportViewModel: ReportViewModel? = null,
    onSignIn: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isFavourited by viewModel.isFavourited.collectAsStateWithLifecycle()
    val favouriteError by viewModel.favouriteError.collectAsStateWithLifecycle()
    val outfits by viewModel.outfits.collectAsStateWithLifecycle()
    val outfitMessage by viewModel.outfitMessage.collectAsStateWithLifecycle()
    val compareMessage by viewModel.compareMessage.collectAsStateWithLifecycle()
    val sizeProfile by viewModel.sizeProfile.collectAsStateWithLifecycle()
    when (val value = state) {
        ListingDetailState.Loading -> LoadingListings()
        is ListingDetailState.Error -> ErrorListings(value.message, viewModel::load)
        is ListingDetailState.Content -> ListingDetail(
            listing = value.listing,
            fromCache = value.fromCache,
            isFavourited = isFavourited,
            favouriteError = favouriteError,
            outfits = outfits,
            outfitMessage = outfitMessage,
            compareMessage = compareMessage,
            sizeProfile = sizeProfile,
            onToggleFavourite = viewModel::toggleFavourite,
            onAddToOutfit = viewModel::addToOutfit,
            onCreateAndAddToOutfit = viewModel::createAndAddToOutfit,
            onAddToCompare = viewModel::addToCompare,
            onOpenCompare = onOpenCompare,
            onBack = onBack,
            reportViewModel = reportViewModel,
            onSignIn = onSignIn,
        )
    }
}

@Composable
private fun ListingDetail(
    listing: ListingDto,
    fromCache: Boolean,
    isFavourited: Boolean,
    favouriteError: String?,
    outfits: List<OutfitDto>,
    outfitMessage: String?,
    compareMessage: String?,
    sizeProfile: SizeProfileDto?,
    onToggleFavourite: () -> Unit,
    onAddToOutfit: (String) -> Unit,
    onCreateAndAddToOutfit: (String) -> Unit,
    onAddToCompare: () -> Unit,
    onOpenCompare: () -> Unit,
    onBack: () -> Unit,
    reportViewModel: ReportViewModel? = null,
    onSignIn: () -> Unit = {},
) {
    val context = LocalContext.current
    var showOutfitPicker by remember { mutableStateOf(false) }
    var newOutfitName by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }

    FashionScaffold(title = listing.name?.takeIf { it.isNotBlank() } ?: "Listing Details", onBack = onBack) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FashionSecondaryButton(text = "Compare", onClick = onAddToCompare) }
                    item { FashionSecondaryButton(text = "Add to Outfit", onClick = { showOutfitPicker = true }) }
                    item { FashionSecondaryButton(text = if (isFavourited) "Saved" else "Save", onClick = onToggleFavourite) }
                }
            }
        if (compareMessage != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = compareMessage,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenCompare) { Text("View Compare") }
                }
            }
        }
        if (outfitMessage != null) {
            item { Text(outfitMessage, color = MaterialTheme.colorScheme.primary) }
        }
        if (fromCache) {
            item {
                Text(
                    "Offline — showing locally stored listing details (not guaranteed current retailer information).",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (favouriteError != null) {
            item { Text(favouriteError, color = MaterialTheme.colorScheme.error) }
        }
        item {
            ProductImage(
                model = listing.imageUrl,
                contentDescription = listing.name?.let { "Image of $it" } ?: "Clothing item image unavailable",
                modifier = Modifier.fillMaxWidth().height(360.dp),
                contentScale = ContentScale.Crop,
            )
        }
        item { Text(listing.name ?: "Name unavailable", style = MaterialTheme.typography.headlineMedium) }
        item { Text(listing.price?.let { "${it.currency} ${it.amount}" } ?: "Price unavailable") }
        item { Text("Stock: ${listing.stock.display}") }
        item { Text("Retailer Available Sizes: ${listing.availableSizesDisplay ?: "Unavailable"}") }
        if (sizeProfile != null) {
            val entered = listOfNotNull(
                sizeProfile.topsSize?.let { "Tops: $it" },
                sizeProfile.bottomsSize?.let { "Bottoms: $it" },
                sizeProfile.onePieceSize?.let { "One-Piece: $it" },
            )
            if (entered.isNotEmpty()) {
                item {
                    FashionCard {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Your Preferred Size", fontWeight = FontWeight.Bold)
                            entered.forEach { line -> Text(line) }
                            Text(
                                text = "Personal preference only — not retailer-confirmed availability, guaranteed fit, or an automatically selected purchase size.",
                                style = MaterialTheme.typography.bodySmall,
                                color = FashionColors.MutedSlate,
                            )
                        }
                    }
                }
            }
        }
        if (listing.description != null) item { Text(listing.description) }
        if (listing.lastUpdatedDate != null) item { Text("Last updated: ${listing.lastUpdatedDate}") }
        if (listing.hasConflicts) item { Text("Some source facts conflict.", color = MaterialTheme.colorScheme.error) }
        if (listing.missingFields.isNotEmpty()) item {
            Text("Unavailable: ${listing.missingFields.joinToString()}")
        }
        item { HorizontalDivider() }
        items(listing.purchaseRoutes) { route ->
            val destination = route.url ?: route.externalMapsUrl
            Button(onClick = { openExternalRoute(context, destination) }, enabled = destination != null) {
                Text(route.label.ifBlank { if (route.kind == "STORE") "Open in Maps" else "Open purchase link" })
            }
            if (route.locationText != null) Text(route.locationText)
        }
        if (reportViewModel != null) {
            item { HorizontalDivider(color = FashionColors.HairlineBorder) }
            item {
                FashionSecondaryButton(
                    text = "Report Inaccurate Listing",
                    onClick = {
                        reportViewModel.refreshAuthState()
                        showReportDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        }
    }

    if (showReportDialog && reportViewModel != null) {
        ReportListingDialog(
            listingName = listing.name,
            listingId = listing.id,
            retailerName = listing.source.name,
            viewModel = reportViewModel,
            onDismiss = {
                showReportDialog = false
                reportViewModel.reset()
            },
            onSignIn = onSignIn,
        )
    }

    if (showOutfitPicker) {
        AlertDialog(
            onDismissRequest = { showOutfitPicker = false },
            title = { Text("Add to Outfit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (outfits.isNotEmpty()) {
                        Text("Select an existing outfit:", style = MaterialTheme.typography.bodySmall)
                        outfits.forEach { outfit ->
                            OutlinedButton(
                                onClick = {
                                    showOutfitPicker = false
                                    onAddToOutfit(outfit.id)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${outfit.name} (${outfit.itemCount} items)")
                            }
                        }
                        HorizontalDivider()
                    }
                    OutlinedTextField(
                        value = newOutfitName,
                        onValueChange = { newOutfitName = it },
                        label = { Text("Or create new outfit") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val name = newOutfitName.ifBlank { "My Outfit" }
                    newOutfitName = ""
                    showOutfitPicker = false
                    onCreateAndAddToOutfit(name)
                }) { Text("Create & Add") }
            },
            dismissButton = {
                TextButton(onClick = { showOutfitPicker = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ProductImage(
    model: String,
    contentDescription: String,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    SubcomposeAsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier.background(FashionColors.WarmStone),
        contentScale = contentScale,
        loading = {
            Box(
                modifier = Modifier.fillMaxSize().background(FashionColors.WarmStone),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = FashionColors.MutedSlate,
                )
            }
        },
        error = {
            Box(
                modifier = Modifier.fillMaxSize().background(FashionColors.WarmStone).padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Image unavailable",
                    style = MaterialTheme.typography.labelSmall,
                    color = FashionColors.MutedSlate,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}

@Composable
fun LoadingListings() = FashionLoadingState(
    message = "Loading clothing listings…",
    modifier = Modifier.semantics { contentDescription = "Loading clothing listings" },
)

@Composable
fun EmptyListings(fromCache: Boolean = false, onSearch: (() -> Unit)? = null) = FashionMessageState(
    title = if (fromCache) "Offline Cache Empty" else "Discover Clothing",
    subtitle = if (fromCache) {
        "No stored clothing listings are available offline."
    } else {
        "No eligible clothing listings are available. Search by style, occasion, or budget to discover items."
    },
    actionLabel = if (!fromCache && onSearch != null) "Search clothing" else null,
    onAction = if (!fromCache) onSearch else null,
)

@Composable
fun ErrorListings(message: String = "Could not load clothing listings.", onRetry: () -> Unit) =
    FashionMessageState(
        title = "Could not load listings",
        subtitle = message,
        actionLabel = "Retry",
        onAction = onRetry,
        isError = true,
    )
