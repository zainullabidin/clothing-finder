package com.clothingfinder.app.data.currency

import com.clothingfinder.app.data.auth.AuthSession
import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.currency.api.CurrencyApi
import com.clothingfinder.app.data.currency.api.OutfitBudgetEvaluationDto
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.search.ConnectivityChecker
import retrofit2.HttpException

interface CurrencyBudgetDataSource {
    suspend fun evaluateBudget(outfitId: String, budgetPkr: String? = null): OutfitBudgetEvaluationDto
}

class CurrencyBudgetRepository(
    private val api: CurrencyApi,
    private val sessions: AuthSessionStore,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
) : CurrencyBudgetDataSource {

    override suspend fun evaluateBudget(
        outfitId: String,
        budgetPkr: String?,
    ): OutfitBudgetEvaluationDto {
        val session = requireSession()
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException(
                "Cannot evaluate currency conversions while offline."
            )
        }
        val normalizedBudget = budgetPkr?.trim()?.takeIf { it.isNotEmpty() }
        return try {
            api.evaluateBudget(bearer(session), outfitId, normalizedBudget)
        } catch (http: HttpException) {
            if (http.code() == 401) {
                throw AuthenticationRequiredException("Session expired. Sign in again.")
            }
            throw http
        }
    }

    private fun requireSession(): AuthSession =
        sessions.load() ?: throw AuthenticationRequiredException("Sign in to evaluate outfit budget.")

    private fun bearer(session: AuthSession) = "Bearer ${session.accessToken}"
}
