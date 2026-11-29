package com.clothingfinder.app

import com.clothingfinder.app.data.ListingRepository
import com.clothingfinder.app.data.api.ListingApi
import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ListingRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ListingRepository

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build().create(ListingApi::class.java)
        repository = ListingRepository(api)
    }

    @After fun tearDown() = server.shutdown()

    @Test fun returnsBackendListings() = runTest {
        server.enqueue(MockResponse().setBody("""{"count":0,"next":null,"previous":null,"results":[]}""").setHeader("Content-Type", "application/json"))
        assertEquals(emptyList<Any>(), repository.listings())
        assertEquals("/api/v1/listings/", server.takeRequest().path)
    }
}
