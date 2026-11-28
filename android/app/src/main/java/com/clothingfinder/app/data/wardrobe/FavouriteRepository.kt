package com.clothingfinder.app.data.wardrobe

import com.clothingfinder.app.data.api.ListingDto
import com.clothingfinder.app.data.api.SourceDto
import com.clothingfinder.app.data.api.StockDto
import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.local.PendingFavouriteOp
import com.clothingfinder.app.data.local.PendingFavouriteOpType
import com.clothingfinder.app.data.wardrobe.api.AddFavouriteRequest
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.data.wardrobe.api.FavouriteDto
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import java.time.Instant

class AuthenticationRequiredException(message: String) : IllegalStateException(message)

class OfflineMutationUnsupportedException(message: String) : IllegalStateException(message)

data class FavouriteBatch(val favourites: List<FavouriteDto>, val fromCache: Boolean)

data class FavouriteSyncStatus(
    val pendingCount: Int = 0,
    val isSyncing: Boolean = false,
    val hasPersistentFailure: Boolean = false,
    val lastError: String? = null,
)

private val DefaultSyncStatus = MutableStateFlow(FavouriteSyncStatus()).asStateFlow()

interface FavouriteDataSource {
    val favourites: StateFlow<List<FavouriteDto>>
    val syncStatus: StateFlow<FavouriteSyncStatus> get() = DefaultSyncStatus
    fun isSignedIn(): Boolean
    suspend fun refresh(): List<FavouriteDto>
    suspend fun refreshWithSource(): FavouriteBatch = FavouriteBatch(refresh(), fromCache = false)
    suspend fun addFavourite(listingId: String): FavouriteDto
    suspend fun removeFavourite(favouriteId: String)
    suspend fun toggleFavourite(listingId: String)
    suspend fun syncPending(manual: Boolean = false) {}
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

    private val _syncStatus = MutableStateFlow(FavouriteSyncStatus())
    override val syncStatus: StateFlow<FavouriteSyncStatus> = _syncStatus.asStateFlow()

    private val syncMutex = Mutex()

    init {
        val currentSession = sessions.load()
        if (currentSession != null && cache != null) {
            _favourites.value = applyPendingOps(currentSession.userId, cache.getFavourites(currentSession.userId))
            updateSyncStatus(currentSession.userId)
        }
    }

    override fun isSignedIn(): Boolean {
        val session = sessions.load()
        if (session == null) {
            _favourites.value = emptyList()
            _syncStatus.value = FavouriteSyncStatus()
            return false
        }
        updateSyncStatus(session.userId)
        return true
    }

    override suspend fun refresh(): List<FavouriteDto> = refreshWithSource().favourites

    override suspend fun refreshWithSource(): FavouriteBatch {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            val cached = applyPendingOps(
                session.userId,
                cache?.getFavourites(session.userId) ?: emptyList(),
            )
            _favourites.value = cached
            updateSyncStatus(session.userId)
            return FavouriteBatch(cached, fromCache = true)
        }
        syncPending(manual = false)
        return try {
            val remote = api.favourites(bearer(session)).results
            val activeSession = sessions.load()
            if (activeSession == null || activeSession.userId != session.userId) {
                throw AuthenticationRequiredException("Session changed during refresh.")
            }
            val reconciled = applyPendingOps(session.userId, remote)
            cache?.saveFavourites(session.userId, reconciled)
            _favourites.value = reconciled
            updateSyncStatus(session.userId)
            FavouriteBatch(reconciled, fromCache = false)
        } catch (error: IOException) {
            if (cache != null) {
                val cached = applyPendingOps(session.userId, cache.getFavourites(session.userId))
                if (cached.isNotEmpty() || cache.getPendingFavouriteOps(session.userId).isNotEmpty()) {
                    _favourites.value = cached
                    updateSyncStatus(session.userId)
                    return FavouriteBatch(cached, fromCache = true)
                }
            }
            throw error
        }
    }

    override suspend fun addFavourite(listingId: String): FavouriteDto {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            return enqueueOfflineAdd(session.userId, listingId)
        }
        return try {
            val created = api.addFavourite(bearer(session), AddFavouriteRequest(listingId))
            cache?.removePendingFavouriteOp(session.userId, listingId)
            val current = _favourites.value.filterNot { it.id == created.id || it.listingId == created.listingId }
            val updated = listOf(created) + current
            _favourites.value = updated
            cache?.saveFavourites(session.userId, updated)
            updateSyncStatus(session.userId)
            created
        } catch (_: IOException) {
            enqueueOfflineAdd(session.userId, listingId)
        }
    }

    override suspend fun removeFavourite(favouriteId: String) {
        val session = requireSession()
        val target = _favourites.value.firstOrNull { it.id == favouriteId }
            ?: cache?.getFavourites(session.userId)?.firstOrNull { it.id == favouriteId }
        val listingId = target?.listingId ?: favouriteId.removePrefix(LOCAL_ID_PREFIX)

        val updated = _favourites.value.filterNot { it.id == favouriteId }
        _favourites.value = updated
        cache?.saveFavourites(session.userId, updated)

        if (!connectivity.isOnline()) {
            enqueueOfflineRemove(session.userId, favouriteId, listingId)
            return
        }
        try {
            if (!favouriteId.startsWith(LOCAL_ID_PREFIX)) {
                val response = api.removeFavourite(bearer(session), favouriteId)
                if (!response.isSuccessful && response.code() != 404) {
                    if (response.code() == 401) {
                        enqueueOfflineRemove(
                            session.userId,
                            favouriteId,
                            listingId,
                            error = "Session expired. Sign in again to sync.",
                        )
                        throw AuthenticationRequiredException("Session expired. Sign in again to sync.")
                    }
                    throw HttpException(response)
                }
            }
            cache?.removePendingFavouriteOp(session.userId, listingId)
            updateSyncStatus(session.userId)
        } catch (_: IOException) {
            enqueueOfflineRemove(session.userId, favouriteId, listingId)
        }
    }

    override suspend fun toggleFavourite(listingId: String) {
        val existing = _favourites.value.firstOrNull { it.listingId == listingId }
        if (existing != null) {
            removeFavourite(existing.id)
        } else {
            addFavourite(listingId)
        }
    }

    override suspend fun syncPending(manual: Boolean) {
        syncMutex.withLock {
            val session = sessions.load()
            if (session == null) {
                _syncStatus.value = FavouriteSyncStatus()
                return
            }
            val accountId = session.userId
            val ops = cache?.getPendingFavouriteOps(accountId).orEmpty()
            if (ops.isEmpty()) {
                _syncStatus.value = FavouriteSyncStatus()
                return
            }
            if (!connectivity.isOnline()) {
                updateSyncStatus(accountId)
                return
            }
            _syncStatus.value = _syncStatus.value.copy(isSyncing = true)

            var authExpired = false
            var latestError: String? = null

            for (op in ops) {
                val activeSession = sessions.load()
                if (activeSession == null || activeSession.userId != op.accountId) {
                    // Logout or account switch occurred mid-sync: abort immediately.
                    if (activeSession == null) {
                        _syncStatus.value = FavouriteSyncStatus()
                    } else {
                        updateSyncStatus(activeSession.userId)
                    }
                    return
                }
                if (!manual && op.retryCount >= MAX_AUTO_RETRIES) {
                    latestError = op.lastError ?: "Synchronization repeatedly failed."
                    continue
                }
                try {
                    when (op.opType) {
                        PendingFavouriteOpType.ADD -> {
                            api.addFavourite(bearer(activeSession), AddFavouriteRequest(op.listingId))
                            cache?.removePendingFavouriteOp(op.accountId, op.listingId)
                        }
                        PendingFavouriteOpType.REMOVE -> {
                            val favId = op.favouriteId
                            if (favId != null && !favId.startsWith(LOCAL_ID_PREFIX)) {
                                val response = api.removeFavourite(bearer(activeSession), favId)
                                if (!response.isSuccessful && response.code() != 404) {
                                    throw HttpException(response)
                                }
                            }
                            cache?.removePendingFavouriteOp(op.accountId, op.listingId)
                        }
                    }
                } catch (http: HttpException) {
                    if (http.code() == 401) {
                        val msg = "Session expired. Sign in again to sync pending changes."
                        cache?.recordPendingFavouriteOpFailure(op.accountId, op.listingId, msg)
                        authExpired = true
                        latestError = msg
                        break
                    } else {
                        val msg = "Sync failed (HTTP ${http.code()})."
                        cache?.recordPendingFavouriteOpFailure(op.accountId, op.listingId, msg)
                        latestError = msg
                    }
                } catch (io: IOException) {
                    val msg = io.message ?: "Network error during synchronization."
                    cache?.recordPendingFavouriteOpFailure(op.accountId, op.listingId, msg)
                    latestError = msg
                }
            }

            val postSession = sessions.load()
            if (postSession == null || postSession.userId != accountId) {
                if (postSession == null) _syncStatus.value = FavouriteSyncStatus()
                return
            }

            val remaining = cache?.getPendingFavouriteOps(accountId).orEmpty()
            if (remaining.isEmpty() && !authExpired) {
                runCatching { api.favourites(bearer(postSession)).results }
                    .onSuccess { remote ->
                        val currentSession = sessions.load()
                        if (currentSession != null && currentSession.userId == accountId) {
                            val reconciled = applyPendingOps(accountId, remote)
                            cache?.saveFavourites(accountId, reconciled)
                            _favourites.value = reconciled
                        }
                    }
            } else {
                val base = cache?.getFavourites(accountId) ?: _favourites.value
                val overlaid = applyPendingOps(accountId, base)
                _favourites.value = overlaid
                cache?.saveFavourites(accountId, overlaid)
            }
            updateSyncStatus(accountId, explicitError = latestError, authExpired = authExpired)
        }
    }

    override fun clearSessionCache() {
        _favourites.value = emptyList()
        _syncStatus.value = FavouriteSyncStatus()
    }

    private fun enqueueOfflineAdd(accountId: String, listingId: String): FavouriteDto {
        val existing = _favourites.value.firstOrNull { it.listingId == listingId }
        if (existing != null) {
            return existing
        }
        val listing = cache?.getListing(accountId, listingId) ?: placeholderListing(listingId)
        val localFav = FavouriteDto(
            id = "$LOCAL_ID_PREFIX$listingId",
            listingId = listingId,
            createdAt = Instant.now().toString(),
            listing = listing,
        )
        val updated = listOf(localFav) + _favourites.value.filterNot { it.listingId == listingId }
        _favourites.value = updated
        cache?.saveFavourites(accountId, updated)
        cache?.enqueuePendingFavouriteOp(
            PendingFavouriteOp(
                accountId = accountId,
                listingId = listingId,
                opType = PendingFavouriteOpType.ADD,
                favouriteId = null,
                createdAtMs = System.currentTimeMillis(),
            )
        )
        updateSyncStatus(accountId)
        return localFav
    }

    private fun enqueueOfflineRemove(
        accountId: String,
        favouriteId: String,
        listingId: String,
        error: String? = null,
    ) {
        if (favouriteId.startsWith(LOCAL_ID_PREFIX)) {
            cache?.removePendingFavouriteOp(accountId, listingId)
        } else {
            cache?.enqueuePendingFavouriteOp(
                PendingFavouriteOp(
                    accountId = accountId,
                    listingId = listingId,
                    opType = PendingFavouriteOpType.REMOVE,
                    favouriteId = favouriteId,
                    createdAtMs = System.currentTimeMillis(),
                    retryCount = if (error != null) 1 else 0,
                    lastError = error,
                )
            )
        }
        updateSyncStatus(accountId, explicitError = error)
    }

    private fun applyPendingOps(accountId: String, base: List<FavouriteDto>): List<FavouriteDto> {
        val ops = cache?.getPendingFavouriteOps(accountId).orEmpty()
        if (ops.isEmpty()) return base
        var result = base.toMutableList()
        for (op in ops) {
            when (op.opType) {
                PendingFavouriteOpType.REMOVE -> {
                    result.removeAll { it.listingId == op.listingId || it.id == op.favouriteId }
                }
                PendingFavouriteOpType.ADD -> {
                    if (result.none { it.listingId == op.listingId }) {
                        val listing = cache?.getListing(accountId, op.listingId) ?: placeholderListing(op.listingId)
                        result.add(
                            0,
                            FavouriteDto(
                                id = "$LOCAL_ID_PREFIX${op.listingId}",
                                listingId = op.listingId,
                                createdAt = Instant.ofEpochMilli(op.createdAtMs).toString(),
                                listing = listing,
                            ),
                        )
                    }
                }
            }
        }
        return result
    }

    private fun updateSyncStatus(
        accountId: String,
        explicitError: String? = null,
        authExpired: Boolean = false,
    ) {
        val ops = cache?.getPendingFavouriteOps(accountId).orEmpty()
        val persistent = authExpired || ops.any { it.retryCount >= MAX_AUTO_RETRIES }
        val errorMsg = explicitError ?: ops.firstOrNull { it.lastError != null }?.lastError
        _syncStatus.value = FavouriteSyncStatus(
            pendingCount = ops.size,
            isSyncing = false,
            hasPersistentFailure = persistent,
            lastError = if (ops.isEmpty()) null else errorMsg,
        )
    }

    private fun placeholderListing(listingId: String): ListingDto = ListingDto(
        id = listingId,
        name = "Saved item",
        imageUrl = "",
        price = null,
        source = SourceDto(name = "Saved offline", domain = ""),
        stock = StockDto(status = "NA", display = "NA"),
        purchaseRoutes = emptyList(),
        missingFields = emptyList(),
        hasConflicts = false,
    )

    private fun requireSession(): AuthSession =
        sessions.load() ?: run {
            _favourites.value = emptyList()
            _syncStatus.value = FavouriteSyncStatus()
            throw AuthenticationRequiredException("Sign in to save or manage favourites.")
        }

    private fun bearer(session: AuthSession): String = "Bearer ${session.accessToken}"

    companion object {
        const val MAX_AUTO_RETRIES = 3
        private const val LOCAL_ID_PREFIX = "local-"
    }
}
