package com.clothingfinder.app

import com.clothingfinder.app.data.ListingDataSource
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.ui.listings.ListingListState
import com.clothingfinder.app.ui.listings.ListingListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun emptyBackendResultBecomesEmptyState() = runTest {
        val viewModel = ListingListViewModel(object : ListingDataSource {
            override suspend fun listings(): List<ListingDto> = emptyList()
            override suspend fun listing(id: String): ListingDto = error("unused")
        })
        advanceUntilIdle()
        assertTrue(viewModel.state.value is ListingListState.Empty)
    }

    @Test fun backendFailureBecomesErrorState() = runTest {
        val viewModel = ListingListViewModel(object : ListingDataSource {
            override suspend fun listings(): List<ListingDto> = error("offline")
            override suspend fun listing(id: String): ListingDto = error("unused")
        })
        advanceUntilIdle()
        assertTrue(viewModel.state.value is ListingListState.Error)
    }
}
