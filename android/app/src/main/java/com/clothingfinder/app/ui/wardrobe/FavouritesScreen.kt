package com.clothingfinder.app.ui.wardrobe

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.wardrobe.FavouriteSyncStatus
import com.clothingfinder.app.ui.listings.ListingCard

@Composable
fun FavouritesScreen(
    viewModel: FavouritesViewModel,
    onBack: () -> Unit,
    onListingSelected: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onBack) { Text("Back") }
            Text("Favourites", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(Modifier.height(12.dp))
        SyncStatusBanner(syncStatus = syncStatus, onRetrySync = viewModel::retrySync)
        when (val value = state) {
            FavouritesState.Loading -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Loading favourites…")
            }

            FavouritesState.SignedOut -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Sign in to view and manage your saved favourites.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = onSignIn) { Text("Sign in") }
            }

            is FavouritesState.Empty -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    if (value.fromCache) {
                        "No stored favourites are available offline."
                    } else {
                        "You have no saved favourites yet."
                    }
                )
            }

            is FavouritesState.Error -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(value.message, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = viewModel::load) { Text("Retry") }
            }

            is FavouritesState.Content -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (value.fromCache) {
                    item {
                        Text(
                            "Offline — showing locally stored favourites (not guaranteed current retailer information).",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (value.actionError != null) {
                    item {
                        Text(value.actionError, color = MaterialTheme.colorScheme.error)
                    }
                }
                items(value.favourites, key = { it.id }) { favourite ->
                    ListingCard(
                        listing = favourite.listing,
                        isFavourited = true,
                        onToggleFavourite = { viewModel.remove(favourite.id) },
                        onClick = { onListingSelected(favourite.listingId) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncStatusBanner(
    syncStatus: FavouriteSyncStatus,
    onRetrySync: () -> Unit,
) {
    if (syncStatus.isSyncing) {
        Text(
            "Synchronizing pending favourite changes…",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
    } else if (syncStatus.hasPersistentFailure) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(
                syncStatus.lastError ?: "Favourite synchronization failed after multiple attempts.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(4.dp))
            OutlinedButton(onClick = onRetrySync) { Text("Retry sync") }
        }
    } else if (syncStatus.pendingCount > 0) {
        Text(
            "${syncStatus.pendingCount} favourite change(s) pending synchronization.",
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
    }
}
