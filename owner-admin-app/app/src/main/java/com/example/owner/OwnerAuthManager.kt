package com.example.owner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "OwnerAuth"

tailrec fun Context?.findOwnerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findOwnerActivity()
    else -> null
}

fun isFirebaseConfigured(context: Context): Boolean =
    FirebaseApp.getApps(context).isNotEmpty()

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

private fun isVerifiedOwner(user: FirebaseUser?): Boolean {
    if (user == null) return false
    val email = user.email?.trim()?.lowercase() ?: return false
    return email == OWNER_EMAIL.lowercase() && user.isEmailVerified
}

suspend fun checkExistingOwnerSession(
    context: Context,
    credentialManager: CredentialManager
): AuthGateState {
    if (!isFirebaseConfigured(context)) {
        return AuthGateState.FirebaseMissing(
            "ملف ربط السحابة غير مضاف في هذه النسخة بعد. بعد تسجيل الحزمة في لوحة التحكم السحابية وإضافة الملف السري سيعمل تسجيل الدخول تلقائيا."
        )
    }
    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        return AuthGateState.SignedOut()
    }
    if (currentUser != null) {
        if (isVerifiedOwner(currentUser)) {
            return AuthGateState.Authorized(currentUser.uid, currentUser.email.orEmpty())
        }
        signOutOwner(credentialManager)
        return AuthGateState.SignedOut("هذا الحساب غير مصرح له بالدخول. الدخول مقتصر على حساب المالك فقط.")
    }

    val activity = context.findOwnerActivity() ?: return AuthGateState.SignedOut()
    val clientId = resolveWebClientId(context) ?: return AuthGateState.SignedOut()

    val option = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val res = Firebase.auth.signInWithCredential(
                GoogleAuthProvider.getCredential(token, null)
            ).await()
            val user = res.user
            if (isVerifiedOwner(user)) {
                AuthGateState.Authorized(user!!.uid, user.email.orEmpty())
            } else {
                signOutOwner(credentialManager)
                AuthGateState.SignedOut("هذا الحساب غير مصرح له بالدخول. استخدم حساب المالك فقط.")
            }
        } else {
            AuthGateState.SignedOut()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        AuthGateState.SignedOut()
    }
}

suspend fun signInOwnerWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): AuthGateState {
    if (!isFirebaseConfigured(context)) {
        return AuthGateState.FirebaseMissing(
            "ملف ربط السحابة غير مضاف في هذه النسخة بعد."
        )
    }
    val activity = context.findOwnerActivity()
        ?: return AuthGateState.SignedOut("تعذر فتح نافذة تسجيل الدخول حاليا.")
    val clientId = resolveWebClientId(context)
        ?: return AuthGateState.SignedOut("معرف الدخول السحابي غير متوفر في ملف الربط.")

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val res = Firebase.auth.signInWithCredential(
                GoogleAuthProvider.getCredential(token, null)
            ).await()
            val user = res.user
            if (isVerifiedOwner(user)) {
                AuthGateState.Authorized(user!!.uid, user.email.orEmpty())
            } else {
                signOutOwner(credentialManager)
                AuthGateState.SignedOut("تم رفض الدخول لأن هذا البريد ليس حساب المالك المعتمد.")
            }
        } else {
            AuthGateState.SignedOut("نوع بيانات الدخول غير متوقع.")
        }
    } catch (_: GetCredentialCancellationException) {
        AuthGateState.SignedOut()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Owner Google sign-in failed", e)
        AuthGateState.SignedOut("تعذر إتمام تسجيل الدخول. تأكد من الاتصال بالإنترنت وإعدادات الربط.")
    }
}

suspend fun signOutOwner(credentialManager: CredentialManager) {
    withContext(NonCancellable) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Clear credential state warning: ${e.message}")
        }
        try {
            Firebase.auth.signOut()
        } catch (_: Exception) {
            // Safe when Firebase is not configured
        }
    }
}
