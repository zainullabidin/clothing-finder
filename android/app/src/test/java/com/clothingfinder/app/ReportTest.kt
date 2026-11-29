package com.clothingfinder.app

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.report.ListingReportDataSource
import com.clothingfinder.app.data.report.ListingReportRepository
import com.clothingfinder.app.data.report.api.ListingReportResponseDto
import com.clothingfinder.app.data.report.api.ReportApi
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.report.ReportUiState
import com.clothingfinder.app.ui.report.ReportViewModel
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private class ReportTestSessionStore(
    private var session: AuthSession? = AuthSession("u-1", "acc-token", "ref-token"),
) : AuthSessionStore {
    override fun save(session: AuthSession) { this.session = session }
    override fun load(): AuthSession? = session
    override fun clear() { session = null }
}

class ReportRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var api: ReportApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(ReportApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test(expected = AuthenticationRequiredException::class)
    fun anonymousUserRejectedWithoutNetworkCall() = runTest {
        val repo = ListingReportRepository(api, ReportTestSessionStore(null))
        repo.submitReport("listing-1", "Wrong price")
    }

    @Test(expected = OfflineMutationUnsupportedException::class)
    fun offlineSubmissionRejected() = runTest {
        val repo = ListingReportRepository(
            api,
            ReportTestSessionStore(),
            ConnectivityChecker { false },
        )
        repo.submitReport("listing-1", "Wrong price")
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankDetailsRejected() = runTest {
        val repo = ListingReportRepository(api, ReportTestSessionStore())
        repo.submitReport("listing-1", "   ")
    }

    @Test
    fun authenticatedSubmissionSucceedsAndParsesResponse() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "id": "rep-1",
                      "listing_id": "listing-1",
                      "listing_name": "Cotton Kurta",
                      "details": "Price is outdated",
                      "created_at": "2026-11-28T10:00:00Z",
                      "message": "Report submitted for review. The original retailer remains responsible for correcting listing information."
                    }
                    """.trimIndent()
                )
        )
        val repo = ListingReportRepository(api, ReportTestSessionStore())
        val result = repo.submitReport("listing-1", "  Price is outdated  ")

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/listings/listing-1/report/", recorded.path)
        assertEquals("Bearer acc-token", recorded.getHeader("Authorization"))
        assertTrue(recorded.body.readUtf8().contains("Price is outdated"))
        assertEquals("rep-1", result.id)
        assertEquals("listing-1", result.listingId)
        assertTrue(result.message.contains("original retailer remains responsible"))
    }

    @Test
    fun serverValidationFailureSurfacesErrorMessage() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody("""{"detail":"Only eligible clothing listings can be reported; shoes and accessories are not eligible."}""")
        )
        val repo = ListingReportRepository(api, ReportTestSessionStore())
        val failure = runCatching { repo.submitReport("shoes-1", "Wrong price") }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertTrue(failure!!.message!!.contains("shoes and accessories"))
    }

    @Test(expected = AuthenticationRequiredException::class)
    fun http401MapsToAuthenticationRequired() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"detail":"Unauthorized"}"""))
        val repo = ListingReportRepository(api, ReportTestSessionStore())
        repo.submitReport("listing-1", "Wrong price")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private class FakeReportDataSource(
        var signedIn: Boolean = true,
        var failWith: Exception? = null,
        var deferred: CompletableDeferred<ListingReportResponseDto>? = null,
    ) : ListingReportDataSource {
        var callCount = 0

        override fun isSignedIn(): Boolean = signedIn

        override suspend fun submitReport(listingId: String, details: String): ListingReportResponseDto {
            callCount += 1
            failWith?.let { throw it }
            deferred?.let { return it.await() }
            return ListingReportResponseDto(
                id = "rep-$callCount",
                listingId = listingId,
                listingName = "Cotton Kurta",
                details = details,
                createdAt = "2026-11-28T10:00:00Z",
                message = "Report submitted for review. The original retailer remains responsible for correcting listing information.",
            )
        }
    }

    @Test
    fun signedOutShowsSignedOutState() = runTest(dispatcher) {
        val source = FakeReportDataSource(signedIn = false)
        val vm = ReportViewModel("listing-1", source)
        assertTrue(vm.state.value is ReportUiState.SignedOut)

        vm.submit("Price wrong")
        advanceUntilIdle()
        assertTrue(vm.state.value is ReportUiState.SignedOut)
        assertEquals(0, source.callCount)
    }

    @Test
    fun successfulSubmissionTransitionsToSuccess() = runTest(dispatcher) {
        val source = FakeReportDataSource(signedIn = true)
        val vm = ReportViewModel("listing-1", source)
        assertTrue(vm.state.value is ReportUiState.Idle)

        vm.submit("Wrong size listed")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is ReportUiState.Success)
        assertEquals("listing-1", (state as ReportUiState.Success).response.listingId)
        assertEquals(1, source.callCount)
    }

    @Test
    fun failedSubmissionTransitionsToErrorWithoutFalseSuccess() = runTest(dispatcher) {
        val source = FakeReportDataSource(
            signedIn = true,
            failWith = IllegalStateException("Server error"),
        )
        val vm = ReportViewModel("listing-1", source)

        vm.submit("Wrong price")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is ReportUiState.Error)
        assertEquals("Server error", (state as ReportUiState.Error).message)
    }

    @Test
    fun duplicateSubmissionPreventedWhileInFlight() = runTest(dispatcher) {
        val gate = CompletableDeferred<ListingReportResponseDto>()
        val source = FakeReportDataSource(signedIn = true, deferred = gate)
        val vm = ReportViewModel("listing-1", source)

        vm.submit("Wrong price")
        // Advance just enough to start the coroutine and enter Submitting state
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.state.value is ReportUiState.Submitting)

        // Second submit while Submitting must be ignored
        vm.submit("Wrong price again")
        dispatcher.scheduler.runCurrent()
        assertEquals(1, source.callCount)

        gate.complete(
            ListingReportResponseDto(
                id = "rep-1",
                listingId = "listing-1",
                listingName = "Cotton Kurta",
                details = "Wrong price",
                createdAt = "2026-11-28T10:00:00Z",
                message = "Report submitted for review. The original retailer remains responsible for correcting listing information.",
            )
        )
        advanceUntilIdle()
        assertTrue(vm.state.value is ReportUiState.Success)
        assertEquals(1, source.callCount)
    }
}
