package com.clothingfinder.app.ui.wardrobe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clothingfinder.app.data.wardrobe.FavouriteSyncStatus
import com.clothingfinder.app.ui.listings.ListingCard
import com.clothingfinder.app.ui.theme.BannerTone
import com.clothingfinder.app.ui.theme.FashionLoadingState
import com.clothingfinder.app.ui.theme.FashionMessageState
import com.clothingfinder.app.ui.theme.FashionNoticeBanner
import com.clothingfinder.app.ui.theme.FashionScaffold

@Composable
fun FavouritesScreen(
    viewModel: FavouritesViewModel,
    onBack: () -> Unit,
    onListingSelected: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    FashionScaffold(title = "Favourites", onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SyncStatusBanner(syncStatus = syncStatus, onRetrySync = viewModel::retrySync)
            when (val value = state) {
                FavouritesState.Loading -> FashionLoadingState("Loading favourites…")

                FavouritesState.SignedOut -> FashionMessageState(
                    title = "Sign in required",
                    subtitle = "Sign in to view and manage your saved favourites.",
                    actionLabel = "Sign in",
                    onAction = onSignIn,
                )

                is FavouritesState.Empty -> FashionMessageState(
                    title = "No saved favourites",
                    subtitle = if (value.fromCache) {
                        "No stored favourites are available offline."
                    } else {
                        "You have no saved favourites yet."
                    },
                )

                is FavouritesState.Error -> FashionMessageState(
                    title = "Could not load favourites",
                    subtitle = value.message,
                    actionLabel = "Retry",
                    onAction = viewModel::load,
                    isError = true,
                )

                is FavouritesState.Content -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (value.fromCache) {
                        item {
                            FashionNoticeBanner(
                                text = "Offline — showing locally stored favourites (not guaranteed current retailer information).",
                                tone = BannerTone.Warning,
                            )
                        }
                    }
                    if (value.actionError != null) {
                        item {
                            FashionNoticeBanner(
                                text = value.actionError,
                                tone = BannerTone.Error,
                            )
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
}

@Composable
private fun SyncStatusBanner(
    syncStatus: FavouriteSyncStatus,
    onRetrySync: () -> Unit,
) {
    if (syncStatus.isSyncing) {
        FashionNoticeBanner(
            text = "Synchronizing pending favourite changes…",
            tone = BannerTone.Info,
        )
    } else if (syncStatus.hasPersistentFailure) {
        FashionNoticeBanner(
            text = syncStatus.lastError ?: "Favourite synchronization failed after multiple attempts.",
            tone = BannerTone.Error,
            actionLabel = "Retry sync",
            onAction = onRetrySync,
        )
    } else if (syncStatus.pendingCount > 0) {
        FashionNoticeBanner(
            text = "${syncStatus.pendingCount} favourite change(s) pending synchronization.",
            tone = BannerTone.Warning,
        )
    }
}
