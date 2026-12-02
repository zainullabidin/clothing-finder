package com.clothingfinder.app.data.report

import com.clothingfinder.app.data.auth.AuthSessionStore
import com.clothingfinder.app.data.report.api.ListingReportRequest
import com.clothingfinder.app.data.report.api.ListingReportResponseDto
import com.clothingfinder.app.data.report.api.ReportApi
import com.clothingfinder.app.data.wardrobe.AuthenticationRequiredException
import com.clothingfinder.app.data.wardrobe.OfflineMutationUnsupportedException
import com.clothingfinder.app.ui.search.ConnectivityChecker
import com.google.gson.JsonParser
import retrofit2.HttpException

interface ListingReportDataSource {
    fun isSignedIn(): Boolean
    suspend fun submitReport(listingId: String, details: String): ListingReportResponseDto
}

class ListingReportRepository(
    private val api: ReportApi,
    private val sessions: AuthSessionStore,
    private val connectivity: ConnectivityChecker = ConnectivityChecker { true },
) : ListingReportDataSource {

    override fun isSignedIn(): Boolean = sessions.load() != null

    override suspend fun submitReport(
        listingId: String,
        details: String,
    ): ListingReportResponseDto {
        val session = sessions.load()
            ?: throw AuthenticationRequiredException("Sign in to report inaccurate listings.")
        if (!connectivity.isOnline()) {
            throw OfflineMutationUnsupportedException("Reporting requires an internet connection.")
        }
        val trimmed = details.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Please describe the inaccuracy before submitting.")
        }
        return try {
            api.submitReport(
                authorization = "Bearer ${session.accessToken}",
                listingId = listingId,
                request = ListingReportRequest(details = trimmed),
            )
        } catch (error: HttpException) {
            if (error.code() == 401) {
                throw AuthenticationRequiredException("Sign in to report inaccurate listings.")
            }
            val serverMessage = extractErrorDetail(error)
            throw IllegalStateException(
                serverMessage ?: "Could not submit report (HTTP ${error.code()})."
            )
        }
    }

    private fun extractErrorDetail(error: HttpException): String? {
        val raw = runCatching { error.response()?.errorBody()?.string() }.getOrNull() ?: return null
        return runCatching {
            val obj = JsonParser.parseString(raw).asJsonObject
            when {
                obj.has("detail") -> obj.get("detail").asString
                obj.has("details") -> obj.get("details").asJsonArray.firstOrNull()?.asString
                else -> null
            }
        }.getOrNull()
    }
}
