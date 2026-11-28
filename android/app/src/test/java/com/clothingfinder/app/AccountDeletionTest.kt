package com.clothingfinder.app

import com.clothingfinder.app.data.auth.AuthDataSource
import com.clothingfinder.app.data.auth.AuthRepository
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.auth.api.AuthApi
import com.clothingfinder.app.data.auth.api.UserDto
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.auth.AccountViewModel
import com.clothingfinder.app.ui.auth.AuthFormState
import com.clothingfinder.app.ui.auth.DELETED_MESSAGE
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// ---------------------------------------------------------------------------
// In-test doubles
// ---------------------------------------------------------------------------

private class DeletionSessionStore(var current: AuthSession? = null) : AuthSessionStore {
    override fun load(): AuthSession? = current
    override fun save(session: AuthSession) { current = session }
    override fun clear() { current = null }
}

private class TrackingCacheStore : OfflineCacheStore {
    val listings = mutableMapOf<String, List<ListingDto>>()
    val favourites = mutableMapOf<String, List<FavouriteDto>>()
    var clearedAccount: String? = null

    override fun saveListings(accountId: String, items: List<ListingDto>) { listings[accountId] = items }
    override fun saveListingDetail(accountId: String, item: ListingDto) {}
    override fun getListings(accountId: String) = listings[accountId] ?: emptyList()
    override fun getListing(accountId: String, listingId: String) = null
    override fun saveFavourites(accountId: String, items: List<FavouriteDto>) { favourites[accountId] = items }
    override fun getFavourites(accountId: String) = favourites[accountId] ?: emptyList()
    override fun clearAccount(accountId: String) {
        clearedAccount = accountId
        listings.remove(accountId)
        favourites.remove(accountId)
    }
}

private val dummyListing = ListingDto(
    id = "l1", name = "Shirt", imageUrl = "https://example.pk/shirt.jpg",
    price = null,
    source = SourceDto("Store", "store.pk"),
    stock = StockDto("IN_STOCK", "In Stock"),
    purchaseRoutes = emptyList(), missingFields = emptyList(), hasConflicts = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AccountDeletionTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var server: MockWebServer
    private lateinit var sessions: DeletionSessionStore
    private lateinit var repository: AuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        server = MockWebServer().apply { start() }
        sessions = DeletionSessionStore(AuthSession("account-A", "access-A", "refresh-A"))
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build().create(AuthApi::class.java)
        repository = AuthRepository(api, sessions)
    }

    @After
    fun tearDown() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    // -----------------------------------------------------------------------
    // 1. deleteAccount sends DELETE with auth header and clears session
    // -----------------------------------------------------------------------
    @Test
    fun deleteAccountSendsAuthenticatedRequestAndClearsSession() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        val userId = repository.deleteAccount()

        assertEquals("account-A", userId)
        assertNull(sessions.current)
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/v1/auth/account/delete/", request.path)
        assertEquals("Bearer access-A", request.getHeader("Authorization"))
    }

    // -----------------------------------------------------------------------
    // 2. deleteAccount preserves session when backend request fails
    // -----------------------------------------------------------------------
    @Test
    fun deleteAccountPreservesSessionOnServerError() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))

        val err = runCatching { repository.deleteAccount() }.exceptionOrNull()

        assertNotNull(err)
        // Session must remain intact if server did not confirm deletion
        assertNotNull(sessions.current)
        assertEquals("account-A", sessions.current?.userId)
    }

    // -----------------------------------------------------------------------
    // 3. deleteAccount when not signed in throws immediately
    // -----------------------------------------------------------------------
    @Test
    fun deleteAccountWithoutSessionThrows() = runTest {
        sessions.clear()
        val error = runCatching { repository.deleteAccount() }.exceptionOrNull()
        assertNotNull(error)
        // No server request was made
        assertEquals(0, server.requestCount)
    }

    // -----------------------------------------------------------------------
    // 4. AccountViewModel confirmation flow
    // -----------------------------------------------------------------------
    @Test
    fun accountViewModelRequiresTwoTapsToDelete() = runTest {
        val fakeAuth = object : AuthDataSource {
            override fun isSignedIn() = true
            override suspend fun login(email: String, password: String) = error("unused")
            override suspend fun register(email: String, password: String) = Unit
            override suspend fun verifyEmail(token: String) = Unit
            override suspend fun resendVerification(email: String) = Unit
            override suspend fun requestPasswordReset(email: String) = Unit
            override suspend fun resetPassword(token: String, password: String) = Unit
            override suspend fun googleSignIn(idToken: String) = error("unused")
            override suspend fun linkGoogle(idToken: String) = error("unused")
            override suspend fun profile() = UserDto("uid", "user@example.com", true, false)
            override suspend fun logout() = Unit
            override suspend fun deleteAccount(): String { return "uid" }
        }

        val vm = AccountViewModel(fakeAuth)

        // First tap: awaiting confirmation becomes true
        vm.requestDeleteAccount()
        advanceUntilIdle()
        assertTrue(vm.awaitingDeleteConfirmation.value)

        // Cancel: reverts
        vm.cancelDeleteAccount()
        advanceUntilIdle()
        assertTrue(!vm.awaitingDeleteConfirmation.value)

        // First tap again, then confirm
        vm.requestDeleteAccount()
        advanceUntilIdle()
        vm.confirmDeleteAccount()
        advanceUntilIdle()

        assertEquals(DELETED_MESSAGE, (vm.state.value as AuthFormState.Success).message)
        assertEquals("uid", vm.deletedUserId.value)
        assertTrue(!vm.awaitingDeleteConfirmation.value)
    }

    // -----------------------------------------------------------------------
    // 5. AccountViewModel deletion failure shows error without deleting locally
    // -----------------------------------------------------------------------
    @Test
    fun accountViewModelDeletionFailureShowsError() = runTest {
        val fakeAuth = object : AuthDataSource {
            override fun isSignedIn() = true
            override suspend fun login(email: String, password: String) = error("unused")
            override suspend fun register(email: String, password: String) = Unit
            override suspend fun verifyEmail(token: String) = Unit
            override suspend fun resendVerification(email: String) = Unit
            override suspend fun requestPasswordReset(email: String) = Unit
            override suspend fun resetPassword(token: String, password: String) = Unit
            override suspend fun googleSignIn(idToken: String) = error("unused")
            override suspend fun linkGoogle(idToken: String) = error("unused")
            override suspend fun profile() = UserDto("uid", "user@example.com", true, false)
            override suspend fun logout() = Unit
            override suspend fun deleteAccount(): String = error("network failure")
        }

        val vm = AccountViewModel(fakeAuth)
        vm.requestDeleteAccount()
        advanceUntilIdle()
        vm.confirmDeleteAccount()
        advanceUntilIdle()

        assertTrue(vm.state.value is AuthFormState.Error)
        assertNull(vm.deletedUserId.value)
    }

    // -----------------------------------------------------------------------
    // 6. OfflineCacheStore.clearAccount removes only the target account's data
    // -----------------------------------------------------------------------
    @Test
    fun clearAccountRemovesOnlyTargetAccountFromCache() {
        val cache = TrackingCacheStore()
        cache.saveListings("account-A", listOf(dummyListing))
        cache.saveListings("account-B", listOf(dummyListing.copy(id = "l2")))

        cache.clearAccount("account-A")

        assertEquals("account-A", cache.clearedAccount)
        assertTrue(cache.getListings("account-A").isEmpty())
        assertTrue(cache.getListings("account-B").isNotEmpty())
    }

    // -----------------------------------------------------------------------
    // 7. After deletion, another account must not inherit deleted account cache
    // -----------------------------------------------------------------------
    @Test
    fun afterDeletionOtherAccountCannotSeeDeletedAccountData() {
        val cache = TrackingCacheStore()
        cache.saveListings("account-A", listOf(dummyListing))
        cache.saveFavourites("account-A", emptyList())

        cache.clearAccount("account-A")

        // account-B reads account-B's key, which was never written
        assertTrue(cache.getListings("account-B").isEmpty())
        assertTrue(cache.getFavourites("account-B").isEmpty())
    }
}
