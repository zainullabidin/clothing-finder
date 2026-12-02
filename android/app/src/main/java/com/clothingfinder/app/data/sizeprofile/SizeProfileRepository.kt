package com.clothingfinder.app.data.sizeprofile

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileApi
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.search.ConnectivityChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.HttpException

enum class SizeCategory(val apiField: String, val label: String) {
    TOPS("tops_size", "Tops"),
    BOTTOMS("bottoms_size", "Bottoms"),
    ONE_PIECE("one_piece_size", "One-Piece"),
}

interface SizeProfileDataSource {
    val profile: StateFlow<SizeProfileDto?>
    fun isSignedIn(): Boolean
    suspend fun loadProfile(): SizeProfileDto
    suspend fun updateCategory(category: SizeCategory, value: String?): SizeProfileDto
    fun clearSessionCache()
}

class SizeProfileRepository(
    private val api: SizeProfileApi,
    private val sessions: AuthSessionStore,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
) : SizeProfileDataSource {

    private val _profile = MutableStateFlow<SizeProfileDto?>(null)
    override val profile: StateFlow<SizeProfileDto?> = _profile.asStateFlow()

    override fun isSignedIn(): Boolean = sessions.load() != null

    override suspend fun loadProfile(): SizeProfileDto {
        val session = requireSession()
        requireOnline()
        val fetched = try {
            api.getProfile(bearer(session))
        } catch (http: HttpException) {
            if (http.code() == 401) {
                _profile.value = null
                throw AuthenticationRequiredException("Session expired. Sign in again.")
            }
            throw http
        }
        _profile.value = fetched
        return fetched
    }

    override suspend fun updateCategory(category: SizeCategory, value: String?): SizeProfileDto {
        val session = requireSession()
        requireOnline()
        val cleaned = value?.trim()?.takeIf { it.isNotEmpty() }
        val payload = mapOf(category.apiField to cleaned)
        val updated = try {
            api.updateProfile(bearer(session), payload)
        } catch (http: HttpException) {
            if (http.code() == 401) {
                _profile.value = null
                throw AuthenticationRequiredException("Session expired. Sign in again.")
            }
            throw http
        }
        _profile.value = updated
        return updated
    }

    override fun clearSessionCache() {
        _profile.value = null
    }

    private fun requireSession(): AuthSession =
        sessions.load() ?: throw AuthenticationRequiredException("Sign in to manage your size profile.")

    private fun requireOnline() {
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException("Internet is required to load or update your size profile.")
        }
    }

    private fun bearer(session: AuthSession) = "Bearer ${session.accessToken}"
}
