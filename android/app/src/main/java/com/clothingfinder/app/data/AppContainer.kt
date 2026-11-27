package com.clothingfinder.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.clothingfinder.app.BuildConfig
import com.clothingfinder.app.data.api.ListingApi
import com.clothingfinder.app.data.auth.AuthDataSource
import com.clothingfinder.app.data.auth.AuthRepository
import com.clothingfinder.app.data.auth.EncryptedAuthSessionStore
import com.clothingfinder.app.data.auth.api.AuthApi
import com.clothingfinder.app.data.search.SearchDataSource
import com.clothingfinder.app.data.search.SearchRepository
import com.clothingfinder.app.data.search.api.SearchApi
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

    val listings: ListingDataSource by lazy { ListingRepository(api) }
    val search: SearchDataSource by lazy { SearchRepository(searchApi) }
    lateinit var auth: AuthDataSource
        private set
    lateinit var favourites: FavouriteDataSource
        private set
    lateinit var connectivity: ConnectivityChecker
        private set

    fun initialize(context: Context) {
        if (!::auth.isInitialized) {
            auth = AuthRepository(retrofit.create(AuthApi::class.java), EncryptedAuthSessionStore(context))
        }
        if (!::favourites.isInitialized) {
            favourites = FavouriteRepository(retrofit.create(FavouriteApi::class.java), EncryptedAuthSessionStore(context))
        }
        if (!::connectivity.isInitialized) {
            val appContext = context.applicationContext
            connectivity = ConnectivityChecker {
                val manager = appContext.getSystemService(ConnectivityManager::class.java)
                val capabilities = manager?.getNetworkCapabilities(manager.activeNetwork)
                capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            }
        }
    }
}
