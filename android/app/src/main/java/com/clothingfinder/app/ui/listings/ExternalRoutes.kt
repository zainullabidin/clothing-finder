package com.clothingfinder.app.ui.listings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast

fun openExternalRoute(context: Context, url: String?) {
    if (url.isNullOrBlank()) return
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val network = connectivity.activeNetwork
    val capabilities = connectivity.getNetworkCapabilities(network)
    val online = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    if (!online) {
        Toast.makeText(context, "Internet is required to open this external destination.", Toast.LENGTH_LONG).show()
        return
    }
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No application can open this destination.", Toast.LENGTH_LONG).show()
    }
}
