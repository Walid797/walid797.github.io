package net.hoshmand.ramji

import android.app.Activity
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** پنجره گزیدن حساب گوگلِ خود اندروید. اگر در این گوشی نشد، ورود از مرورگر انجام می‌شود. */
class GoogleSignIn(private val activity: Activity) : NativeSignIn {
    override suspend fun ask(clientId: String, nonce: String): SignIn = try {
        val option = GetSignInWithGoogleOption.Builder(clientId).setNonce(nonce).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val got = CredentialManager.create(activity).getCredential(activity, request).credential
        if (got is CustomCredential && got.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
            SignIn.Token(GoogleIdTokenCredential.createFrom(got.data).idToken)
        else SignIn.Unavailable
    } catch (e: GetCredentialCancellationException) {
        SignIn.Cancelled
    } catch (e: Exception) {
        // بی خدمات گوگل، یا کلاینت اندروید در کنسول درست نیست
        Log.w("ramji", "google sign-in", e)
        SignIn.Unavailable
    }

    /** پس از خروج، دفعه بعد دوباره حساب پرسیده شود. */
    override suspend fun forget() {
        runCatching { CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
