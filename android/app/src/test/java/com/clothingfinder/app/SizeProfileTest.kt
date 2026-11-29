package com.clothingfinder.app

import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.sizeprofile.SizeCategory
import com.clothingfinder.app.data.sizeprofile.SizeProfileDataSource
import com.clothingfinder.app.data.sizeprofile.SizeProfileRepository
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileApi
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.listings.ListingDetailState
import com.clothingfinder.app.ui.listings.ListingDetailViewModel
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.clothingfinder.app.ui.sizeprofile.SizeProfileUiState
import com.clothingfinder.app.ui.sizeprofile.SizeProfileViewModel
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private class SizeTestSessionStore(
    private var session: AuthSession? = AuthSession("u-1", "acc-1", "ref-1"),
) : AuthSessionStore {
    override fun save(session: AuthSession) { this.session = session }
    override fun load(): AuthSession? = session
    override fun clear() { session = null }
}

class SizeProfileRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: SizeProfileRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(SizeProfileApi::class.java)
        repository = SizeProfileRepository(api, SizeTestSessionStore(), ConnectivityChecker { true })
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun loadsAndUpdatesSingleCategoryWithoutOverwritingOthers() = runTest {
        server.enqueue(
            MockResponse()
                .setBody("""{"tops_size":null,"bottoms_size":null,"one_piece_size":null,"updated_at":null}""")
                .setHeader("Content-Type", "application/json")
        )
        val initial = repository.loadProfile()
        assertNull(initial.topsSize)
        assertEquals("/api/v1/auth/size-profile/", server.takeRequest().path)

        server.enqueue(
            MockResponse()
                .setBody("""{"tops_size":"M","bottoms_size":null,"one_piece_size":null,"updated_at":"2026-11-28T10:00:00Z"}""")
                .setHeader("Content-Type", "application/json")
        )
        val updated = repository.updateCategory(SizeCategory.TOPS, " M ")
        val patchReq = server.takeRequest()
        assertEquals("PATCH", patchReq.method)
        assertEquals("""{"tops_size":"M"}""", patchReq.body.readUtf8())
        assertEquals("M", updated.topsSize)
        assertNull(updated.bottomsSize)
    }

    @Test
    fun signedOutAndOfflineThrowAppropriateExceptions() = runTest {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(SizeProfileApi::class.java)

        val signedOut = SizeProfileRepository(api, SizeTestSessionStore(null), ConnectivityChecker { true })
        var authThrown = false
        try {
            signedOut.loadProfile()
        } catch (_: AuthenticationRequiredException) {
            authThrown = true
        }
        assertTrue(authThrown)

        val offline = SizeProfileRepository(api, SizeTestSessionStore(), ConnectivityChecker { false })
        var offlineThrown = false
        try {
            offline.updateCategory(SizeCategory.BOTTOMS, "32")
        } catch (_: OfflineMutationUnsupportedException) {
            offlineThrown = true
        }
        assertTrue(offlineThrown)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SizeProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSizeProfileDataSource(
        private val signedIn: Boolean = true,
        private val failLoad: Boolean = false,
        initial: SizeProfileDto = SizeProfileDto(),
    ) : SizeProfileDataSource {
        private val _profile = MutableStateFlow<SizeProfileDto?>(initial)
        override val profile: StateFlow<SizeProfileDto?> = _profile
        override fun isSignedIn(): Boolean = signedIn
        override suspend fun loadProfile(): SizeProfileDto {
            if (!signedIn) throw AuthenticationRequiredException("Sign in")
            if (failLoad) throw IllegalStateException("Network error")
            return _profile.value ?: SizeProfileDto()
        }

        override suspend fun updateCategory(category: SizeCategory, value: String?): SizeProfileDto {
            val current = _profile.value ?: SizeProfileDto()
            val cleaned = value?.trim()?.takeIf { it.isNotEmpty() }
            val next = when (category) {
                SizeCategory.TOPS -> current.copy(topsSize = cleaned)
                SizeCategory.BOTTOMS -> current.copy(bottomsSize = cleaned)
                SizeCategory.ONE_PIECE -> current.copy(onePieceSize = cleaned)
            }
            _profile.value = next
            return next
        }

        override fun clearSessionCache() {
            _profile.value = null
        }
    }

    @Test
    fun signedOutEmptyErrorAndIndependentCategorySavesWorkCorrectly() = runTest {
        val signedOutVm = SizeProfileViewModel(FakeSizeProfileDataSource(signedIn = false))
        advanceUntilIdle()
        assertTrue(signedOutVm.state.value is SizeProfileUiState.SignedOut)

        val errorVm = SizeProfileViewModel(FakeSizeProfileDataSource(failLoad = true))
        advanceUntilIdle()
        assertTrue(errorVm.state.value is SizeProfileUiState.Error)

        val vm = SizeProfileViewModel(FakeSizeProfileDataSource())
        advanceUntilIdle()
        val initial = vm.state.value as SizeProfileUiState.Content
        assertEquals("", initial.topsInput)

        vm.updateInput(SizeCategory.TOPS, "M")
        vm.saveCategory(SizeCategory.TOPS)
        advanceUntilIdle()
        val afterTops = vm.state.value as SizeProfileUiState.Content
        assertEquals("M", afterTops.profile.topsSize)
        assertNull(afterTops.profile.bottomsSize)

        vm.updateInput(SizeCategory.BOTTOMS, "32")
        vm.saveCategory(SizeCategory.BOTTOMS)
        advanceUntilIdle()
        val afterBottoms = vm.state.value as SizeProfileUiState.Content
        assertEquals("M", afterBottoms.profile.topsSize)
        assertEquals("32", afterBottoms.profile.bottomsSize)
        assertNull(afterBottoms.profile.onePieceSize)
    }

    @Test
    fun listingDetailLoadsSizeProfileAlongsideRetailerSizes() = runTest {
        val listing = ListingDto(
            id = "l-1",
            name = "Lawn Kurta",
            imageUrl = "https://img/1.jpg",
            price = null,
            source = SourceDto("Sapphire", "sapphire.pk"),
            stock = StockDto("UNKNOWN", "NA"),
            purchaseRoutes = emptyList(),
            missingFields = emptyList(),
            hasConflicts = false,
            availableSizes = listOf("S", "M"),
            availableSizesDisplay = "S, M",
        )
        val listingSource = object : ListingDataSource {
            override suspend fun listings(): List<ListingDto> = listOf(listing)
            override suspend fun listing(id: String): ListingDto = listing
        }
        val sizeRepo = FakeSizeProfileDataSource(
            initial = SizeProfileDto(topsSize = "M", bottomsSize = null, onePieceSize = null)
        )
        val detailVm = ListingDetailViewModel(
            id = "l-1",
            source = listingSource,
            sizeProfileRepo = sizeRepo,
        )
        advanceUntilIdle()
        val content = detailVm.state.value as ListingDetailState.Content
        assertEquals("S, M", content.listing.availableSizesDisplay)
        assertEquals("M", detailVm.sizeProfile.value?.topsSize)
        assertNull(detailVm.sizeProfile.value?.bottomsSize)
    }
}
