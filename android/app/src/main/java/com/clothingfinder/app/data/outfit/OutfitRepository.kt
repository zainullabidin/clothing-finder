package com.clothingfinder.app.data.outfit

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.outfit.api.AddOutfitItemRequest
import com.clothingfinder.app.data.outfit.api.CreateOutfitRequest
import com.clothingfinder.app.data.outfit.api.OutfitApi
import com.clothingfinder.app.data.outfit.api.OutfitDto
import com.clothingfinder.app.data.outfit.api.ReplaceOutfitItemRequest
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface OutfitDataSource {
    val outfits: StateFlow<List<OutfitDto>>
    fun isSignedIn(): Boolean
    suspend fun loadOutfits(): List<OutfitDto>
    suspend fun getOutfit(outfitId: String): OutfitDto
    suspend fun createOutfit(name: String): OutfitDto
    suspend fun deleteOutfit(outfitId: String)
    suspend fun addItem(outfitId: String, listingId: String): OutfitDto
    suspend fun removeItem(outfitId: String, itemId: String)
    suspend fun replaceItem(outfitId: String, itemId: String, newListingId: String): OutfitDto
    fun clearSessionCache()
}

class OutfitRepository(
    private val api: OutfitApi,
    private val sessions: AuthSessionStore,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
    private val cache: OfflineCacheStore? = null,
) : OutfitDataSource {

    private val _outfits = MutableStateFlow<List<OutfitDto>>(emptyList())
    override val outfits: StateFlow<List<OutfitDto>> = _outfits.asStateFlow()

    init {
        val session = sessions.load()
        if (session != null && cache != null) {
            _outfits.value = cache.getOutfits(session.userId)
        }
    }

    override fun isSignedIn(): Boolean {
        val session = sessions.load()
        if (session == null) {
            _outfits.value = emptyList()
            return false
        }
        return true
    }

    override suspend fun loadOutfits(): List<OutfitDto> {
        val session = requireSession()
        val cached = cache?.getOutfits(session.userId) ?: emptyList()
        if (!connectivity.isOnline()) {
            _outfits.value = cached
            return cached
        }
        return try {
            val remote = api.listOutfits(bearer(session)).results
            cache?.saveOutfits(session.userId, remote)
            _outfits.value = remote
            remote
        } catch (e: java.io.IOException) {
            if (cached.isNotEmpty()) {
                _outfits.value = cached
                cached
            } else throw e
        }
    }

    override suspend fun getOutfit(outfitId: String): OutfitDto {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            val cached = cache?.getOutfit(session.userId, outfitId)
            return cached ?: throw OfflineMutationUnsupportedException(
                "Cannot load outfit details while offline."
            )
        }
        val outfit = api.getOutfit(bearer(session), outfitId)
        cache?.saveOutfit(session.userId, outfit)
        updateOutfitInState(outfit)
        return outfit
    }

    override suspend fun createOutfit(name: String): OutfitDto {
        requireOnline("Cannot create an outfit while offline.")
        val session = requireSession()
        val outfit = api.createOutfit(bearer(session), CreateOutfitRequest(name.ifBlank { "My Outfit" }))
        cache?.saveOutfit(session.userId, outfit)
        _outfits.value = listOf(outfit) + _outfits.value
        return outfit
    }

    override suspend fun deleteOutfit(outfitId: String) {
        requireOnline("Cannot delete an outfit while offline.")
        val session = requireSession()
        val response = api.deleteOutfit(bearer(session), outfitId)
        if (response.isSuccessful || response.code() == 404) {
            cache?.removeOutfit(session.userId, outfitId)
            _outfits.value = _outfits.value.filterNot { it.id == outfitId }
        } else {
            throw retrofit2.HttpException(response)
        }
    }

    override suspend fun addItem(outfitId: String, listingId: String): OutfitDto {
        requireOnline("Cannot add items to an outfit while offline.")
        val session = requireSession()
        val updated = api.addItem(bearer(session), outfitId, AddOutfitItemRequest(listingId))
        cache?.saveOutfit(session.userId, updated)
        updateOutfitInState(updated)
        return updated
    }

    override suspend fun removeItem(outfitId: String, itemId: String) {
        requireOnline("Cannot remove items from an outfit while offline.")
        val session = requireSession()
        val response = api.removeItem(bearer(session), outfitId, itemId)
        if (!response.isSuccessful && response.code() != 404) {
            throw retrofit2.HttpException(response)
        }
        // Refresh outfit detail from cache (or server if needed)
        runCatching {
            val updated = api.getOutfit(bearer(session), outfitId)
            cache?.saveOutfit(session.userId, updated)
            updateOutfitInState(updated)
        }
    }

    override suspend fun replaceItem(
        outfitId: String,
        itemId: String,
        newListingId: String,
    ): OutfitDto {
        requireOnline("Cannot replace outfit items while offline.")
        val session = requireSession()
        val updated = api.replaceItem(bearer(session), outfitId, itemId, ReplaceOutfitItemRequest(newListingId))
        cache?.saveOutfit(session.userId, updated)
        updateOutfitInState(updated)
        return updated
    }

    override fun clearSessionCache() {
        _outfits.value = emptyList()
    }

    private fun updateOutfitInState(outfit: OutfitDto) {
        val current = _outfits.value.toMutableList()
        val idx = current.indexOfFirst { it.id == outfit.id }
        if (idx >= 0) current[idx] = outfit else current.add(0, outfit)
        _outfits.value = current
    }

    private fun requireSession(): AuthSession =
        sessions.load() ?: run {
            _outfits.value = emptyList()
            throw AuthenticationRequiredException("Sign in to manage outfits.")
        }

    private fun requireOnline(message: String) {
        if (!connectivity.isOnline()) throw OfflineMutationUnsupportedException(message)
    }

    private fun bearer(session: AuthSession) = "Bearer ${session.accessToken}"
}
