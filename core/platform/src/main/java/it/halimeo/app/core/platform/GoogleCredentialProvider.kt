package it.halimeo.app.core.platform

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

data class GoogleCredentialResult(
    val idToken: String,
    val displayName: String?
)

suspend fun requestGoogleCredential(activity: Activity, webClientId: String): GoogleCredentialResult {
    val credentialManager = CredentialManager.create(activity)
    val googleOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(webClientId)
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
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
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
    val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
    return GoogleCredentialResult(
        idToken = tokenCredential.idToken,
        displayName = tokenCredential.displayName
    )
}
