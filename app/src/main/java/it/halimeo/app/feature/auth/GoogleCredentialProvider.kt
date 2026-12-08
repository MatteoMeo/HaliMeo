package it.halimeo.app.feature.auth

import androidx.activity.ComponentActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import it.halimeo.app.BuildConfig

internal suspend fun requestGoogleCredential(activity: ComponentActivity): GoogleIdTokenCredential {
    val credentialManager = CredentialManager.create(activity)
    val googleOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()

    val result = try {
        credentialManager.getCredential(context = activity, request = request)
    } catch (_: NoCredentialException) {
        // The account may exist on the device without a prior authorization for HaliMeo.
        // Fall back to the explicit Google sign-in sheet instead of failing with
        // "No credential available".
        val signInOption = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .build()
        val signInRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        credentialManager.getCredential(context = activity, request = signInRequest)
    }

    val credential = result.credential
    if (credential !is CustomCredential ||
        credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        throw IllegalStateException("Google non ha restituito una credenziale valida.")
    }
    return GoogleIdTokenCredential.createFrom(credential.data)
}
