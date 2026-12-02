package com.clothingfinder.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.clothingfinder.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.clothingfinder.app.data.api.ListingApi
import com.clothingfinder.app.data.auth.AuthDataSource
import com.clothingfinder.app.data.auth.AuthRepository
import com.clothingfinder.app.data.auth.EncryptedAuthSessionStore
import com.clothingfinder.app.data.auth.api.AuthApi
import com.clothingfinder.app.data.comparison.ComparisonDataSource
import com.clothingfinder.app.data.comparison.ComparisonRepository
import com.clothingfinder.app.data.comparison.api.ComparisonApi
import com.clothingfinder.app.data.currency.CurrencyBudgetDataSource
import com.clothingfinder.app.data.currency.CurrencyBudgetRepository
import com.clothingfinder.app.data.currency.api.CurrencyApi
import com.clothingfinder.app.data.local.OfflineCacheStore
import com.clothingfinder.app.data.local.SqliteOfflineCacheStore
import com.clothingfinder.app.data.outfit.OutfitDataSource
import com.clothingfinder.app.data.outfit.OutfitRepository
import com.clothingfinder.app.data.outfit.api.OutfitApi
import com.clothingfinder.app.data.report.ListingReportDataSource
import com.clothingfinder.app.data.report.ListingReportRepository
import com.clothingfinder.app.data.report.api.ReportApi
import com.clothingfinder.app.data.search.SearchDataSource
import com.clothingfinder.app.data.search.SearchRepository
import com.clothingfinder.app.data.search.api.SearchApi
import com.clothingfinder.app.data.sizeprofile.SizeProfileDataSource
import com.clothingfinder.app.data.sizeprofile.SizeProfileRepository
import com.clothingfinder.app.data.sizeprofile.api.SizeProfileApi
import com.clothingfinder.app.data.checklist.ChecklistDataSource
import com.clothingfinder.app.data.checklist.ChecklistRoomRepository
import com.clothingfinder.app.data.checklist.ChecklistSqliteStore
import com.clothingfinder.app.data.wardrobe.FavouriteDataSource
import com.clothingfinder.app.data.wardrobe.FavouriteRepository
import com.clothingfinder.app.data.wardrobe.api.FavouriteApi
import com.clothingfinder.app.ui.search.ConnectivityChecker
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object AppContainer {
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val api: ListingApi by lazy { retrofit.create(ListingApi::class.java) }
    private val searchApi: SearchApi by lazy { retrofit.create(SearchApi::class.java) }

    val search: SearchDataSource by lazy { SearchRepository(searchApi) }

    lateinit var auth: AuthDataSource
        private set
    lateinit var listings: ListingDataSource
        private set
    lateinit var favourites: FavouriteDataSource
        private set
    lateinit var outfit: OutfitDataSource
        private set
    lateinit var currency: CurrencyBudgetDataSource
        private set
    lateinit var comparison: ComparisonDataSource
        private set
    lateinit var sizeProfile: SizeProfileDataSource
        private set
    lateinit var checklist: ChecklistDataSource
        private set
    lateinit var reports: ListingReportDataSource
        private set
    lateinit var offlineCache: OfflineCacheStore
        private set
    lateinit var connectivity: ConnectivityChecker
        private set

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var networkCallbackRegistered = false

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val sessionStore = EncryptedAuthSessionStore(appContext)
        if (!::connectivity.isInitialized) {
            connectivity = ConnectivityChecker {
                val manager = appContext.getSystemService(ConnectivityManager::class.java)
                val capabilities = manager?.getNetworkCapabilities(manager.activeNetwork)
                capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
        if (!::offlineCache.isInitialized) {
            offlineCache = SqliteOfflineCacheStore(appContext)
        }
        if (!::auth.isInitialized) {
            auth = AuthRepository(retrofit.create(AuthApi::class.java), sessionStore)
        }
        if (!::listings.isInitialized) {
            listings = ListingRepository(api, sessionStore, connectivity, offlineCache)
        }
        if (!::favourites.isInitialized) {
            favourites = FavouriteRepository(retrofit.create(FavouriteApi::class.java), sessionStore, connectivity, offlineCache)
        }
        if (!::outfit.isInitialized) {
            outfit = OutfitRepository(retrofit.create(OutfitApi::class.java), sessionStore, connectivity, offlineCache)
        }
        if (!::currency.isInitialized) {
            currency = CurrencyBudgetRepository(retrofit.create(CurrencyApi::class.java), sessionStore, connectivity)
        }
        if (!::comparison.isInitialized) {
            comparison = ComparisonRepository(retrofit.create(ComparisonApi::class.java), connectivity)
        }
        if (!::sizeProfile.isInitialized) {
            sizeProfile = SizeProfileRepository(retrofit.create(SizeProfileApi::class.java), sessionStore, connectivity)
        }
        if (!::checklist.isInitialized) {
            checklist = ChecklistRoomRepository(ChecklistSqliteStore(appContext))
        }
        if (!::reports.isInitialized) {
            reports = ListingReportRepository(retrofit.create(ReportApi::class.java), sessionStore, connectivity)
        }
        if (!networkCallbackRegistered) {
            networkCallbackRegistered = true
            val manager = appContext.getSystemService(ConnectivityManager::class.java)
            runCatching {
                manager?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        syncScope.launch {
                            runCatching { favourites.syncPending(manual = false) }
                        }
                    }
                })
            }
        }
    }
}
