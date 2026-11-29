package com.clothingfinder.app

import com.clothingfinder.app.data.search.SearchDataSource
import com.clothingfinder.app.data.search.SearchRepository
import com.clothingfinder.app.data.search.api.ClarificationStatusDto
import com.clothingfinder.app.data.search.api.ColourGuidanceResponseDto
import com.clothingfinder.app.data.search.api.GuidanceAdvisoryDto
import com.clothingfinder.app.data.search.api.SearchApi
import com.clothingfinder.app.data.search.api.SearchCriteriaDto
import com.clothingfinder.app.data.search.api.SearchOptionsDto
import com.clothingfinder.app.data.search.api.SearchRequestDto
import com.clothingfinder.app.data.search.api.SearchResponseDto
import com.clothingfinder.app.data.search.api.SearchSummaryDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.clothingfinder.app.ui.search.GuidanceUiState
import com.clothingfinder.app.ui.search.SearchUiState
import com.clothingfinder.app.ui.search.SearchViewModel
import com.google.gson.GsonBuilder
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

class ColourGuidanceRepositoryTest {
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
    fun fetchesColourAndSkinToneGuidanceAndOptions() = runTest {
        server.enqueue(
            MockResponse()
                .setBody(
                    """{"predefined_styles":["Casual"],"occasions":["Everyday"],"colour_options":["Black","Navy"],"skin_tone_options":["Fair","Olive"],"clarification":{"enabled":false,"status":"provisional_disabled","reason":"Gate"}}"""
                )
                .setHeader("Content-Type", "application/json")
        )
        val options = repository.options()
        assertEquals(listOf("Black", "Navy"), options.colourOptions)
        assertEquals(listOf("Fair", "Olive"), options.skinToneOptions)
        server.takeRequest()

        server.enqueue(
            MockResponse()
                .setBody(
                    """{"colour":"Navy","skin_tone":"Olive","has_guidance":true,"advisory_note":"Optional styling advice only.","advisories":[{"kind":"colour","selected":"Navy","advice":"Pairs well with white and cream."},{"kind":"skin_tone","selected":"Olive","advice":"Warm neutrals harmonize well."}],"summary_text":"Pairs well with white and cream. Warm neutrals harmonize well."}"""
                )
                .setHeader("Content-Type", "application/json")
        )
        val guidance = repository.colourGuidance(colour = "Navy", skinTone = "Olive")
        val recorded = server.takeRequest()
        assertEquals("/api/v1/guidance/colour/?colour=Navy&skin_tone=Olive", recorded.path)
        assertTrue(guidance.hasGuidance)
        assertEquals(2, guidance.advisories.size)
        assertEquals("Navy", guidance.colour)
        assertEquals("Olive", guidance.skinTone)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ColourGuidanceViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun fakeDataSource(
        failGuidance: Boolean = false,
        onSearch: (SearchRequestDto) -> Unit = {},
    ): SearchDataSource = object : SearchDataSource {
        override suspend fun options() = SearchOptionsDto(
            predefinedStyles = listOf("Casual", "Formal"),
            occasions = listOf("Everyday"),
            clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate"),
            colourOptions = listOf("Black", "Navy"),
            skinToneOptions = listOf("Fair", "Olive"),
        )

        override suspend fun search(request: SearchRequestDto): SearchResponseDto {
            onSearch(request)
            return SearchResponseDto(
                criteria = SearchCriteriaDto(
                    predefinedStyle = request.predefinedStyle,
                    styleQuery = request.styleQuery,
                    occasion = request.occasion,
                    budgetPkr = request.budgetPkr,
                    city = request.city,
                ),
                matchStatus = "NO_RESULTS",
                explanation = "No results",
                conflicts = emptyList(),
                clarification = ClarificationStatusDto(false, "provisional_disabled", "Gate", emptyList()),
                summary = SearchSummaryDto("Summary", "deterministic_mock", true, false, emptyList()),
                exactMatches = emptyList(),
                closestAlternatives = emptyList(),
                totalExactMatches = 0,
                totalClosestAlternatives = 0,
                elapsedMs = 1,
            )
        }

        override suspend fun colourGuidance(colour: String?, skinTone: String?): ColourGuidanceResponseDto {
            if (failGuidance) throw IOException("Network failure")
            val advisories = buildList {
                if (colour != null) add(GuidanceAdvisoryDto("colour", colour, "Pairs well with white."))
                if (skinTone != null) add(GuidanceAdvisoryDto("skin_tone", skinTone, "Earthy tones complement."))
            }
            return ColourGuidanceResponseDto(
                colour = colour,
                skinTone = skinTone,
                hasGuidance = advisories.isNotEmpty(),
                advisories = advisories,
                summaryText = advisories.joinToString(" ") { it.advice }.ifBlank { null },
            )
        }
    }

    @Test
    fun selectingGuidanceShowsAdviceWithoutAlteringSearchCriteria() = runTest {
        var capturedRequest: SearchRequestDto? = null
        val vm = SearchViewModel(
            dataSource = fakeDataSource(onSearch = { capturedRequest = it }),
            connectivity = ConnectivityChecker { true },
        )
        advanceUntilIdle()

        vm.selectColourGuidance("Navy")
        advanceUntilIdle()
        val first = vm.state.value.guidanceState as GuidanceUiState.Content
        assertEquals(1, first.response.advisories.size)
        assertEquals("Navy", first.response.colour)

        vm.selectSkinToneGuidance("Olive")
        advanceUntilIdle()
        val second = vm.state.value.guidanceState as GuidanceUiState.Content
        assertEquals(2, second.response.advisories.size)

        vm.updateStyleQuery("linen kurta")
        vm.submitSearch()
        advanceUntilIdle()
        assertTrue(vm.state.value.resultState is SearchUiState.Content)
        assertEquals("linen kurta", capturedRequest?.styleQuery)
        assertNull(capturedRequest?.occasion)

        vm.clearGuidance()
        assertTrue(vm.state.value.guidanceState is GuidanceUiState.Idle)
        assertNull(vm.state.value.input.colourGuidance)
        assertNull(vm.state.value.input.skinToneGuidance)
    }

    @Test
    fun guidanceErrorOrOfflineDoesNotBlockSearch() = runTest {
        val offlineVm = SearchViewModel(
            dataSource = fakeDataSource(),
            connectivity = ConnectivityChecker { false },
        )
        advanceUntilIdle()
        offlineVm.selectColourGuidance("Black")
        advanceUntilIdle()
        assertTrue(offlineVm.state.value.guidanceState is GuidanceUiState.Error)

        val failingVm = SearchViewModel(
            dataSource = fakeDataSource(failGuidance = true),
            connectivity = ConnectivityChecker { true },
        )
        advanceUntilIdle()
        failingVm.selectSkinToneGuidance("Fair")
        advanceUntilIdle()
        assertTrue(failingVm.state.value.guidanceState is GuidanceUiState.Error)

        // User can still search normally even when guidance fails
        failingVm.updateStyleQuery("kurta")
        failingVm.submitSearch()
        advanceUntilIdle()
        assertTrue(failingVm.state.value.resultState is SearchUiState.Content)
    }
}
