package com.clothingfinder.app.data.wardrobe

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.wardrobe.api.AddFavouriteRequest
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException

class AuthenticationRequiredException(message: String) : IllegalStateException(message)

interface FavouriteDataSource {
    val favourites: StateFlow<List<FavouriteDto>>
    fun isSignedIn(): Boolean
    suspend fun refresh(): List<FavouriteDto>
    suspend fun addFavourite(listingId: String): FavouriteDto
    suspend fun removeFavourite(favouriteId: String)
    suspend fun toggleFavourite(listingId: String)
    fun clearSessionCache()
}

class FavouriteRepository(
    private val api: FavouriteApi,
    private val sessions: AuthSessionStore,
) : FavouriteDataSource {
    private val _favourites = MutableStateFlow<List<FavouriteDto>>(emptyList())
    override val favourites: StateFlow<List<FavouriteDto>> = _favourites.asStateFlow()

    override fun isSignedIn(): Boolean {
        val signedIn = sessions.load() != null
        if (!signedIn) _favourites.value = emptyList()
        return signedIn
    }

    override suspend fun refresh(): List<FavouriteDto> {
        val session = requireSession()
        val items = api.favourites(bearer(session)).results
        _favourites.value = items
        return items
    }

    override suspend fun addFavourite(listingId: String): FavouriteDto {
        val session = requireSession()
        val created = api.addFavourite(bearer(session), AddFavouriteRequest(listingId))
        val current = _favourites.value.filterNot { it.id == created.id || it.listingId == created.listingId }
        _favourites.value = listOf(created) + current
        return created
    }

    override suspend fun removeFavourite(favouriteId: String) {
        val session = requireSession()
        val response = api.removeFavourite(bearer(session), favouriteId)
        if (!response.isSuccessful && response.code() != 404) {
            throw HttpException(response)
        }
        _favourites.value = _favourites.value.filterNot { it.id == favouriteId }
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
