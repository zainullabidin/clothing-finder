package com.clothingfinder.app

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.FavouriteRepository
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private class FakeSessionStore(var current: AuthSession? = AuthSession("u1", "jwt-access", "jwt-refresh")) : AuthSessionStore {
    override fun load(): AuthSession? = current
    override fun save(session: AuthSession) { current = session }
    override fun clear() { current = null }
}

class FavouriteRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var sessions: FakeSessionStore
    private lateinit var repository: FavouriteRepository

    private val sampleListingJson = """
        {
          "id": "11111111-1111-1111-1111-111111111111",
          "name": "Linen Kurta",
          "image_url": "https://images.example.pk/kurta.jpg",
          "price": {"amount": "2499.00", "currency": "PKR"},
          "source": {"name": "Fixture Retailer", "domain": "fixture.example.pk"},
          "stock": {"status": "IN_STOCK", "display": "In Stock"},
          "purchase_routes": [],
          "missing_fields": [],
          "has_conflicts": false
        }
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        sessions = FakeSessionStore()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(FavouriteApi::class.java)
        repository = FavouriteRepository(api, sessions)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun refreshAddAndRemoveUpdateStateFlow() = runTest {
        server.enqueue(
            MockResponse()
                .setBody("""{"results":[{"id":"fav-1","listing_id":"11111111-1111-1111-1111-111111111111","created_at":"2026-11-27T12:00:00Z","listing":$sampleListingJson}]}""")
                .setHeader("Content-Type", "application/json")
        )
        val items = repository.refresh()
        assertEquals(1, items.size)
        assertEquals("fav-1", repository.favourites.value.single().id)
        val getReq = server.takeRequest()
        assertEquals("Bearer jwt-access", getReq.getHeader("Authorization"))
        assertEquals("/api/v1/favourites/", getReq.path)

        server.enqueue(MockResponse().setResponseCode(204))
        repository.removeFavourite("fav-1")
        assertTrue(repository.favourites.value.isEmpty())
        val deleteReq = server.takeRequest()
        assertEquals("DELETE", deleteReq.method)
        assertEquals("/api/v1/favourites/fav-1/", deleteReq.path)
    }

    @Test
    fun guestCannotMutateFavourites() = runTest {
        sessions.current = null
        val thrown = runCatching { repository.addFavourite("11111111-1111-1111-1111-111111111111") }.exceptionOrNull()
        assertTrue(thrown is AuthenticationRequiredException)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun failedApiRequestDoesNotFakeLocalState() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))
        val thrown = runCatching { repository.addFavourite("11111111-1111-1111-1111-111111111111") }.exceptionOrNull()
        assertTrue(thrown is HttpException)
        assertTrue(repository.favourites.value.isEmpty())
    }
}
