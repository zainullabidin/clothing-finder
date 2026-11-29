package com.clothingfinder.app.data.currency.api

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface CurrencyApi {
    @GET("api/v1/outfit/{outfitId}/budget/")
    suspend fun evaluateBudget(
        @Header("Authorization") authorization: String,
        @Path("outfitId") outfitId: String,
        @Query("budget_pkr") budgetPkr: String? = null,
    ): OutfitBudgetEvaluationDto
}
