package com.clothingfinder.app.ui.listings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.clothingfinder.app.data.api.ListingDto

@Composable
fun ListingListScreen(
    viewModel: ListingListViewModel,
    onListingSelected: (String) -> Unit,
    onSearch: () -> Unit = {},
    onFavourites: () -> Unit = {},
    onAccount: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favouritedIds by viewModel.favouritedIds.collectAsStateWithLifecycle()
    val favouriteError by viewModel.favouriteError.collectAsStateWithLifecycle()
    when (val value = state) {
        ListingListState.Loading -> LoadingListings()
        is ListingListState.Empty -> EmptyListings(value.fromCache)
        is ListingListState.Error -> ErrorListings(value.message, viewModel::load)
        is ListingListState.Content -> LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Clothing listings", style = MaterialTheme.typography.headlineMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSearch) { Text("Search") }
                        Button(onClick = onFavourites) { Text("Favourites") }
                        Button(onClick = onAccount) { Text("Account") }
                    }
                }
            }
            if (value.fromCache) {
                item {
                    Text(
                        "Offline — showing locally stored listings (may not reflect current retailer stock or prices).",
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (favouriteError != null) {
                item {
                    Text(favouriteError ?: "", color = MaterialTheme.colorScheme.error)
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

@Composable
fun ListingCard(
    listing: ListingDto,
    isFavourited: Boolean = false,
    onToggleFavourite: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(
                model = listing.imageUrl,
                contentDescription = listing.name?.let { "Image of $it" } ?: "Clothing item image",
                modifier = Modifier.size(104.dp),
                contentScale = ContentScale.Crop,
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(listing.name ?: "Name unavailable", fontWeight = FontWeight.Bold)
                Text(listing.price?.let { "${it.currency} ${it.amount}" } ?: "Price unavailable")
                Text("Stock: ${listing.stock.display}")
                Text(listing.source.name, style = MaterialTheme.typography.bodySmall)
                if (listing.hasConflicts) Text("Conflicting source information", color = MaterialTheme.colorScheme.error)
                if (onToggleFavourite != null) {
                    OutlinedButton(onClick = onToggleFavourite) {
                        Text(if (isFavourited) "Saved" else "Save")
                    }
                }
            }
        }
    }
}

@Composable
fun ListingDetailScreen(viewModel: ListingDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isFavourited by viewModel.isFavourited.collectAsStateWithLifecycle()
    val favouriteError by viewModel.favouriteError.collectAsStateWithLifecycle()
    when (val value = state) {
        ListingDetailState.Loading -> LoadingListings()
        is ListingDetailState.Error -> ErrorListings(value.message, viewModel::load)
        is ListingDetailState.Content -> ListingDetail(
            listing = value.listing,
            fromCache = value.fromCache,
            isFavourited = isFavourited,
            favouriteError = favouriteError,
            onToggleFavourite = viewModel::toggleFavourite,
            onBack = onBack,
        )
    }
}

@Composable
private fun ListingDetail(
    listing: ListingDto,
    fromCache: Boolean,
    isFavourited: Boolean,
    favouriteError: String?,
    onToggleFavourite: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Button(onClick = onBack) { Text("Back") }
                OutlinedButton(onClick = onToggleFavourite) {
                    Text(if (isFavourited) "Saved" else "Save")
                }
            }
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
        modifier = modifier,
        contentScale = contentScale,
        loading = { CircularProgressIndicator(modifier = Modifier.size(32.dp)) },
        error = { Text("Image unavailable") },
    )
}

@Composable
fun LoadingListings() = Column(
    modifier = Modifier.fillMaxSize().semantics { contentDescription = "Loading clothing listings" },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
) { CircularProgressIndicator(); Spacer(Modifier.height(12.dp)); Text("Loading clothing listings…") }

@Composable
fun EmptyListings(fromCache: Boolean = false) = Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
) {
    Text(
        if (fromCache) {
            "No stored clothing listings are available offline."
        } else {
            "No eligible clothing listings are available."
        }
    )
}

@Composable
fun ErrorListings(message: String = "Could not load clothing listings.", onRetry: () -> Unit) = Column(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
) {
    Text(message)
    Spacer(Modifier.height(12.dp))
    Button(onClick = onRetry) { Text("Retry") }
}
