package com.clothingfinder.app.data

import com.clothingfinder.app.data.api.ListingApi
import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.ui.search.ConnectivityChecker
import java.io.IOException

class OfflineNoCacheException(message: String) : IllegalStateException(message)

data class ListingBatch(val listings: List<ListingDto>, val fromCache: Boolean)

data class ListingDetailResult(val listing: ListingDto, val fromCache: Boolean)

interface ListingDataSource {
    suspend fun listings(): List<ListingDto>
    suspend fun listing(id: String): ListingDto
    suspend fun listingsWithSource(): ListingBatch = ListingBatch(listings(), fromCache = false)
    suspend fun listingWithSource(id: String): ListingDetailResult = ListingDetailResult(listing(id), fromCache = false)
}

class ListingRepository(
    private val api: ListingApi,
    private val sessions: AuthSessionStore? = null,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
    private val cache: OfflineCacheStore? = null,
) : ListingDataSource {
    override suspend fun listings(): List<ListingDto> = listingsWithSource().listings

    override suspend fun listing(id: String): ListingDto = listingWithSource(id).listing

    override suspend fun listingsWithSource(): ListingBatch {
        val accountId = sessions?.load()?.userId
        if (!connectivity.isOnline()) {
            if (accountId == null || cache == null) {
                throw OfflineNoCacheException("Internet is required. Sign in to view stored offline listings.")
            }
            return ListingBatch(cache.getListings(accountId), fromCache = true)
        }
        return try {
            val remote = api.listings().results
            if (accountId != null && cache != null) {
                cache.saveListings(accountId, remote)
            }
            ListingBatch(remote, fromCache = false)
        } catch (error: IOException) {
            if (accountId != null && cache != null) {
                val cached = cache.getListings(accountId)
                if (cached.isNotEmpty()) {
                    return ListingBatch(cached, fromCache = true)
                }
            }
            throw error
        }
    }

    override suspend fun listingWithSource(id: String): ListingDetailResult {
        val accountId = sessions?.load()?.userId
        if (!connectivity.isOnline()) {
            if (accountId == null || cache == null) {
                throw OfflineNoCacheException("Internet is required. Sign in to view stored offline listing details.")
            }
            val cached = cache.getListing(accountId, id)
                ?: throw OfflineNoCacheException("This listing is not available in your offline cache.")
            return ListingDetailResult(cached, fromCache = true)
        }
        return try {
            val remote = api.listing(id)
            if (accountId != null && cache != null) {
                cache.saveListingDetail(accountId, remote)
            }
            ListingDetailResult(remote, fromCache = false)
        } catch (error: IOException) {
            if (accountId != null && cache != null) {
                val cached = cache.getListing(accountId, id)
                if (cached != null) {
                    return ListingDetailResult(cached, fromCache = true)
                }
            }
            throw error
        }
    }
}
