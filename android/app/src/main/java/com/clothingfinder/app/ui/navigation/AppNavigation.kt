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
import com.clothingfinder.app.ui.listings.ListingDetailScreen
import com.clothingfinder.app.ui.listings.ListingDetailViewModel
import com.clothingfinder.app.ui.listings.ListingDetailViewModelFactory
import com.clothingfinder.app.ui.listings.ListingListScreen
import com.clothingfinder.app.ui.listings.ListingListViewModel
import com.clothingfinder.app.ui.listings.ListingListViewModelFactory
import com.clothingfinder.app.ui.search.SearchScreen
import com.clothingfinder.app.ui.search.SearchViewModel
import com.clothingfinder.app.ui.search.SearchViewModelFactory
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
                onFavourites = { navController.navigate("favourites") },
                onAccount = { navController.navigate(if (AppContainer.auth.isSignedIn()) "account" else "login") },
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
                factory = ListingDetailViewModelFactory(id, AppContainer.listings, AppContainer.favourites),
            )
            ListingDetailScreen(viewModel) { navController.popBackStack() }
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
                    navController.navigate("listings") { popUpTo(0) { inclusive = true } }
                },
                onAccountDeleted = {
                    // Clear all account-associated in-memory and local cache state so
                    // the deleted account's data cannot be accessed after deletion.
                    // S-08 note: when S-08 is implemented it must observe that the
                    // session has been cleared here and discard any pending sync
                    // operations for this account rather than replaying them.
                    AppContainer.favourites.clearSessionCache()
                    val deletedId = model.deletedUserId.value
                    if (deletedId != null) AppContainer.offlineCache.clearAccount(deletedId)
                    navController.navigate("listings") { popUpTo(0) { inclusive = true } }
                },
            )
        }
    }
}
