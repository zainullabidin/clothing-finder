package com.clothingfinder.app

import com.clothingfinder.app.data.search.SearchRepository
import com.clothingfinder.app.data.search.api.SearchApi
import com.clothingfinder.app.data.search.api.SearchRequestDto
import com.google.gson.GsonBuilder
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SearchRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: SearchRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(SearchApi::class.java)
        repository = SearchRepository(api)
    }

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun fetchesOptionsAndSubmitsSearchRequest() = runTest {
        server.enqueue(
            MockResponse()
                .setBody("""{"predefined_styles":["Casual"],"occasions":["Everyday"],"clarification":{"enabled":false,"status":"provisional_disabled","reason":"Gate"}}""")
                .setHeader("Content-Type", "application/json")
        )
        val options = repository.options()
        assertEquals("/api/v1/search/options/", server.takeRequest().path)
        assertFalse(options.clarification.enabled)

        server.enqueue(
            MockResponse()
                .setBody("""{"criteria":{"predefined_style":"Casual","style_query":null,"occasion":null,"budget_pkr":null,"city":null},"match_status":"NO_RESULTS","explanation":"No suitable results are available for your selected criteria.","conflicts":[],"clarification":{"enabled":false,"status":"provisional_disabled","reason":"Gate","interpretations":[]},"summary":{"text":"No suitable clothing results.","provider_mode":"deterministic_mock","is_mocked":true,"clarification_active":false,"limitations":[]},"exact_matches":[],"closest_alternatives":[],"total_exact_matches":0,"total_closest_alternatives":0,"elapsed_ms":2}""")
                .setHeader("Content-Type", "application/json")
        )
        val result = repository.search(SearchRequestDto(predefinedStyle = "Casual"))
        val recorded = server.takeRequest()
        assertEquals("/api/v1/search/", recorded.path)
        assertEquals("POST", recorded.method)
        assertEquals("NO_RESULTS", result.matchStatus)
    }
}
