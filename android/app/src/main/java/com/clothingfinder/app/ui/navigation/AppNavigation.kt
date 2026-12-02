package com.clothingfinder.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.clothingfinder.app.data.AppContainer
import com.clothingfinder.app.ui.auth.AccountScreen
import com.clothingfinder.app.ui.auth.AccountViewModel
import com.clothingfinder.app.ui.auth.AuthActionsViewModel
import com.clothingfinder.app.ui.auth.AuthViewModelFactory
import com.clothingfinder.app.ui.auth.LoginScreen
import com.clothingfinder.app.ui.auth.LoginViewModel
import com.clothingfinder.app.ui.auth.RecoveryScreen
import com.clothingfinder.app.ui.auth.RegistrationScreen
import com.clothingfinder.app.ui.auth.ResetScreen
import com.clothingfinder.app.ui.auth.VerificationScreen
import com.clothingfinder.app.ui.checklist.ChecklistScreen
import com.clothingfinder.app.ui.checklist.ChecklistViewModel
import com.clothingfinder.app.ui.checklist.ChecklistViewModelFactory
import com.clothingfinder.app.ui.comparison.ComparisonScreen
import com.clothingfinder.app.ui.comparison.ComparisonViewModel
import com.clothingfinder.app.ui.comparison.ComparisonViewModelFactory
import com.clothingfinder.app.ui.listings.ListingDetailScreen
import com.clothingfinder.app.ui.listings.ListingDetailViewModel
import com.clothingfinder.app.ui.listings.ListingDetailViewModelFactory
import com.clothingfinder.app.ui.listings.ListingListScreen
import com.clothingfinder.app.ui.listings.ListingListViewModel
import com.clothingfinder.app.ui.listings.ListingListViewModelFactory
import com.clothingfinder.app.ui.outfit.OutfitDetailScreen
import com.clothingfinder.app.ui.outfit.OutfitDetailViewModel
import com.clothingfinder.app.ui.outfit.OutfitDetailViewModelFactory
import com.clothingfinder.app.ui.outfit.OutfitListScreen
import com.clothingfinder.app.ui.outfit.OutfitListViewModel
import com.clothingfinder.app.ui.outfit.OutfitListViewModelFactory
import com.clothingfinder.app.ui.report.ReportViewModel
import com.clothingfinder.app.ui.report.ReportViewModelFactory
import com.clothingfinder.app.ui.search.SearchScreen
import com.clothingfinder.app.ui.search.SearchViewModel
import com.clothingfinder.app.ui.search.SearchViewModelFactory
import com.clothingfinder.app.ui.sizeprofile.SizeProfileScreen
import com.clothingfinder.app.ui.sizeprofile.SizeProfileViewModel
import com.clothingfinder.app.ui.sizeprofile.SizeProfileViewModelFactory
import com.clothingfinder.app.ui.wardrobe.FavouritesScreen
import com.clothingfinder.app.ui.wardrobe.FavouritesViewModel
import com.clothingfinder.app.ui.wardrobe.FavouritesViewModelFactory

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    NavHost(navController, startDestination = "listings") {
        composable("listings") {
            val viewModel: ListingListViewModel = viewModel(
                factory = ListingListViewModelFactory(AppContainer.listings, AppContainer.favourites)
            )
            ListingListScreen(
                viewModel,
                onListingSelected = { id -> navController.navigate("listings/$id") },
                onSearch = { navController.navigate("search") },
                onCompare = { navController.navigate("compare") },
                onFavourites = { navController.navigate("favourites") },
                onOutfits = { navController.navigate("outfits") },
                onAccount = { navController.navigate(if (AppContainer.auth.isSignedIn()) "account" else "login") },
            )
        }
        composable("compare") {
            val viewModel: ComparisonViewModel = viewModel(
                factory = ComparisonViewModelFactory(AppContainer.comparison, AppContainer.listings)
            )
            ComparisonScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onListingSelected = { id -> navController.navigate("listings/$id") },
            )
        }
        composable("outfits") {
            val viewModel: OutfitListViewModel = viewModel(
                factory = OutfitListViewModelFactory(AppContainer.outfit)
            )
            OutfitListScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOutfitSelected = { id -> navController.navigate("outfit/$id") },
                onSignIn = { navController.navigate("login") },
            )
        }
        composable(
            route = "outfit/{outfitId}",
            arguments = listOf(navArgument("outfitId") { type = NavType.StringType }),
        ) { entry ->
            val outfitId = requireNotNull(entry.arguments?.getString("outfitId"))
            val viewModel: OutfitDetailViewModel = viewModel(
                key = outfitId,
                factory = OutfitDetailViewModelFactory(
                    outfitId = outfitId,
                    source = AppContainer.outfit,
                    listingSource = AppContainer.listings,
                    currencySource = AppContainer.currency,
                    checklistSource = AppContainer.checklist,
                ),
            )
            OutfitDetailScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onListingSelected = { id -> navController.navigate("listings/$id") },
                onSignIn = { navController.navigate("login") },
                onChecklist = { outfitId -> navController.navigate("checklist/$outfitId") },
            )
        }
        composable(
            route = "checklist/{outfitId}",
            arguments = listOf(navArgument("outfitId") { type = NavType.StringType }),
        ) { entry ->
            val outfitId = requireNotNull(entry.arguments?.getString("outfitId"))
            // Retrieve the outfit items from the in-memory outfit state to avoid an extra API call.
            val outfitItems = AppContainer.outfit.outfits.value
                .firstOrNull { it.id == outfitId }
                ?.items
                ?: emptyList()
            val viewModel: ChecklistViewModel = viewModel(
                key = outfitId,
                factory = ChecklistViewModelFactory(
                    outfitId = outfitId,
                    outfitItems = outfitItems,
                    source = AppContainer.checklist,
                ),
            )
            ChecklistScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable("favourites") {
            val viewModel: FavouritesViewModel = viewModel(
                factory = FavouritesViewModelFactory(AppContainer.favourites)
            )
            FavouritesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onListingSelected = { id -> navController.navigate("listings/$id") },
                onSignIn = { navController.navigate("login") },
            )
        }
        composable("search") {
            val viewModel: SearchViewModel = viewModel(
                factory = SearchViewModelFactory(AppContainer.search, AppContainer.connectivity)
            )
            SearchScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onListingSelected = { id -> navController.navigate("listings/$id") },
            )
        }
        composable(
            route = "listings/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entry ->
            val id = requireNotNull(entry.arguments?.getString("id"))
            val viewModel: ListingDetailViewModel = viewModel(
                key = id,
                factory = ListingDetailViewModelFactory(
                    id = id,
                    source = AppContainer.listings,
                    favourites = AppContainer.favourites,
                    outfit = AppContainer.outfit,
                    comparison = AppContainer.comparison,
                    sizeProfile = AppContainer.sizeProfile,
                ),
            )
            val reportViewModel: ReportViewModel = viewModel(
                key = "report-$id",
                factory = ReportViewModelFactory(
                    listingId = id,
                    source = AppContainer.reports,
                ),
            )
            ListingDetailScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenCompare = { navController.navigate("compare") },
                reportViewModel = reportViewModel,
                onSignIn = { navController.navigate("login") },
            )
        }
        composable("login") {
            val model: LoginViewModel = viewModel(factory = AuthViewModelFactory { LoginViewModel(AppContainer.auth) })
            val scope = rememberCoroutineScope()
            LoginScreen(model, { navController.popBackStack() }, { navController.navigate("register") }, { navController.navigate("verify") }, { navController.navigate("recover") }) {
                scope.launch { AppContainer.favourites.syncPending() }
                navController.navigate("account") { popUpTo("login") { inclusive = true } }
            }
        }
        composable("register") {
            val model: AuthActionsViewModel = viewModel(key = "register", factory = AuthViewModelFactory { AuthActionsViewModel(AppContainer.auth) })
            RegistrationScreen(model) { navController.popBackStack() }
        }
        composable("verify") {
            val model: AuthActionsViewModel = viewModel(key = "verify", factory = AuthViewModelFactory { AuthActionsViewModel(AppContainer.auth) })
            VerificationScreen(model) { navController.popBackStack() }
        }
        composable("recover") {
            val model: AuthActionsViewModel = viewModel(key = "recover", factory = AuthViewModelFactory { AuthActionsViewModel(AppContainer.auth) })
            RecoveryScreen(model, { navController.popBackStack() }) { navController.navigate("reset") }
        }
        composable("reset") {
            val model: AuthActionsViewModel = viewModel(key = "reset", factory = AuthViewModelFactory { AuthActionsViewModel(AppContainer.auth) })
            ResetScreen(model) { navController.popBackStack() }
        }
        composable("account") {
            val model: AccountViewModel = viewModel(factory = AuthViewModelFactory { AccountViewModel(AppContainer.auth) })
            AccountScreen(
                model,
                onBack = { navController.popBackStack() },
                onLoggedOut = {
                    AppContainer.favourites.clearSessionCache()
                    AppContainer.outfit.clearSessionCache()
                    AppContainer.sizeProfile.clearSessionCache()
                    navController.navigate("listings") { popUpTo(0) { inclusive = true } }
                },
                onAccountDeleted = {
                    // Clear all account-associated in-memory and local cache state so
                    // the deleted account's data cannot be accessed after deletion.
                    // S-08 note: when S-08 is implemented it must observe that the
                    // session has been cleared here and discard any pending sync
                    // operations for this account rather than replaying them.
                    AppContainer.favourites.clearSessionCache()
                    AppContainer.outfit.clearSessionCache()
                    AppContainer.sizeProfile.clearSessionCache()
                    val deletedId = model.deletedUserId.value
                    if (deletedId != null) AppContainer.offlineCache.clearAccount(deletedId)
                    navController.navigate("listings") { popUpTo(0) { inclusive = true } }
                },
                onSizeProfile = { navController.navigate("size-profile") },
            )
        }
        composable("size-profile") {
            val viewModel: SizeProfileViewModel = viewModel(
                factory = SizeProfileViewModelFactory(AppContainer.sizeProfile)
            )
            SizeProfileScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSignIn = { navController.navigate("login") },
            )
        }
    }
}
