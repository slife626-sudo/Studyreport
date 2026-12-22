package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName,
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private fun getAppSigningSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val certBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES,
            )
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                ?: info.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_SIGNATURES,
            ).signatures?.firstOrNull()?.toByteArray()
        } ?: return "unknown"
        val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (e: Exception) {
        "error:${e.javaClass.simpleName}"
    }
}

private fun formatAuthDiagnostic(context: Context, clientId: String, header: String, detail: String): String {
    val sha1 = getAppSigningSha1(context)
    val clientTail = if (clientId.length > 28) "...${clientId.takeLast(28)}" else clientId
    return "$header\n$detail\n\nAPK: ${context.packageName}\nSHA-1: $sha1\nWebID: $clientTail"
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("সাইন ইন চালু করতে Activity পাওয়া যায়নি।")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(context.getString(R.string.error_sign_in_missing_config))
        return
    }
    val activeManager = CredentialManager.create(activity)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    performGoogleCredentialSignIn(
        activity = activity,
        credentialManager = activeManager,
        request = request,
        clientId = clientId,
        scope = scope,
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        onAuthCancelled = onAuthCancelled,
    )
}

fun onGoogleIdFallbackClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("সাইন ইন চালু করতে Activity পাওয়া যায়নি।")
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(context.getString(R.string.error_sign_in_missing_config))
        return
    }
    val activeManager = CredentialManager.create(activity)
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    performGoogleCredentialSignIn(
        activity = activity,
        credentialManager = activeManager,
        request = request,
        clientId = clientId,
        scope = scope,
        onAuthSuccess = onAuthSuccess,
        onAuthError = onAuthError,
        onAuthCancelled = onAuthCancelled,
    )
}

private fun performGoogleCredentialSignIn(
    activity: Activity,
    credentialManager: CredentialManager,
    request: GetCredentialRequest,
    clientId: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("অপ্রত্যাশিত অ্যাকাউন্ট তথ্য পাওয়া গেছে (${credential.type})।")
            }
        } catch (e: GetCredentialCancellationException) {
            val rawMsg = e.message.orEmpty().trim()
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled/interrupted: $rawMsg", e)
            val detail = rawMsg.ifBlank { "অ্যাকাউন্ট নির্বাচনের পর সাইন ইন বাতিল হয়েছে।" }
            onAuthError(
                formatAuthDiagnostic(
                    context = activity,
                    clientId = clientId,
                    header = "সাইন ইন সম্পন্ন হয়নি (GetCredentialCancellationException):",
                    detail = detail,
                ),
            )
        } catch (e: androidx.credentials.exceptions.GetCredentialException) {
            val detail = listOfNotNull(e.type.takeIf { it.isNotBlank() }, e.message?.takeIf { it.isNotBlank() })
                .joinToString(" — ")
            Log.e(AUTH_TAG, "GetCredentialException: $detail", e)
            onAuthError(
                formatAuthDiagnostic(
                    context = activity,
                    clientId = clientId,
                    header = "সাইন ইন অনুমোদন ব্যর্থ হয়েছে:",
                    detail = detail.ifBlank { "সাইন ইন সম্পন্ন করা যায়নি।" },
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(
                formatAuthDiagnostic(
                    context = activity,
                    clientId = clientId,
                    header = "সাইন ইন ত্রুটি (${e.javaClass.simpleName}):",
                    detail = e.localizedMessage ?: "সাইন ইন সম্পন্ন করা যায়নি।",
                ),
            )
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
