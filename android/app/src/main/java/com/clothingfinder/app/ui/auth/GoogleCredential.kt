package com.clothingfinder.app.ui.auth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

suspend fun requestGoogleIdToken(activity: Activity, serverClientId: String): String {
    require(serverClientId.isNotBlank()) { "Google sign-in is not configured." }
    val option = GetGoogleIdOption.Builder()
        .setServerClientId(serverClientId)
        .setFilterByAuthorizedAccounts(false)
        .setAutoSelectEnabled(false)
        .build()
    val response = CredentialManager.create(activity).getCredential(
        activity,
        GetCredentialRequest.Builder().addCredentialOption(option).build(),
    )
    val credential = response.credential
    require(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        "Google did not return an ID token."
    }
    return GoogleIdTokenCredential.createFrom(credential.data).idToken
}
