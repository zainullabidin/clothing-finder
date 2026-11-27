package com.clothingfinder.app.data.wardrobe

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.wardrobe.api.AddFavouriteRequest
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException
import java.io.IOException

class AuthenticationRequiredException(message: String) : IllegalStateException(message)

class OfflineMutationUnsupportedException(message: String) : IllegalStateException(message)

data class FavouriteBatch(val favourites: List<FavouriteDto>, val fromCache: Boolean)

interface FavouriteDataSource {
    val favourites: StateFlow<List<FavouriteDto>>
    fun isSignedIn(): Boolean
    suspend fun refresh(): List<FavouriteDto>
    suspend fun refreshWithSource(): FavouriteBatch = FavouriteBatch(refresh(), fromCache = false)
    suspend fun addFavourite(listingId: String): FavouriteDto
    suspend fun removeFavourite(favouriteId: String)
    suspend fun toggleFavourite(listingId: String)
    fun clearSessionCache()
}

class FavouriteRepository(
    private val api: FavouriteApi,
    private val sessions: AuthSessionStore,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
    private val cache: OfflineCacheStore? = null,
) : FavouriteDataSource {
    private val _favourites = MutableStateFlow<List<FavouriteDto>>(emptyList())
    override val favourites: StateFlow<List<FavouriteDto>> = _favourites.asStateFlow()

    override fun isSignedIn(): Boolean {
        val signedIn = sessions.load() != null
        if (!signedIn) _favourites.value = emptyList()
        return signedIn
    }

    override suspend fun refresh(): List<FavouriteDto> = refreshWithSource().favourites

    override suspend fun refreshWithSource(): FavouriteBatch {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            val cached = cache?.getFavourites(session.userId) ?: emptyList()
            _favourites.value = cached
            return FavouriteBatch(cached, fromCache = true)
        }
        return try {
            val items = api.favourites(bearer(session)).results
            cache?.saveFavourites(session.userId, items)
            _favourites.value = items
            FavouriteBatch(items, fromCache = false)
        } catch (error: IOException) {
            if (cache != null) {
                val cached = cache.getFavourites(session.userId)
                if (cached.isNotEmpty()) {
                    _favourites.value = cached
                    return FavouriteBatch(cached, fromCache = true)
                }
            }
            throw error
        }
    }

    override suspend fun addFavourite(listingId: String): FavouriteDto {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException("Internet is required to save favourites.")
        }
        val created = api.addFavourite(bearer(session), AddFavouriteRequest(listingId))
        val current = _favourites.value.filterNot { it.id == created.id || it.listingId == created.listingId }
        val updated = listOf(created) + current
        _favourites.value = updated
        cache?.saveFavourites(session.userId, updated)
        return created
    }

    override suspend fun removeFavourite(favouriteId: String) {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException("Internet is required to remove favourites.")
        }
        val response = api.removeFavourite(bearer(session), favouriteId)
        if (!response.isSuccessful && response.code() != 404) {
            throw HttpException(response)
        }
        val updated = _favourites.value.filterNot { it.id == favouriteId }
        _favourites.value = updated
        cache?.saveFavourites(session.userId, updated)
    }

    override suspend fun toggleFavourite(listingId: String) {
        val existing = _favourites.value.firstOrNull { it.listingId == listingId }
        if (existing != null) {
            removeFavourite(existing.id)
        } else {
            addFavourite(listingId)
        }
    }

    override fun clearSessionCache() {
        _favourites.value = emptyList()
    }

    private fun requireSession(): AuthSession =
        sessions.load() ?: run {
            _favourites.value = emptyList()
            throw AuthenticationRequiredException("Sign in to save or manage favourites.")
        }

    private fun bearer(session: AuthSession): String = "Bearer ${session.accessToken}"
}
