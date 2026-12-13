package com.photoflow.app.feature.vault

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class AuthResult { Success, Cancelled, NotAvailable }

/**
 * אימות לפתיחת הכספת: טביעת אצבע או זיהוי פנים, ואם לא זמינים, קוד / סיסמה / קו ביטול הנעילה של המכשיר.
 * את מסך האימות עצמו מציגה מערכת ההפעלה, ולכן האפליקציה אף פעם לא רואה או שומרת את הקוד.
 */
object VaultAuth {
    private val authenticators =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onResult: (AuthResult) -> Unit
    ) {
        if (!isAvailable(activity)) {
            onResult(AuthResult.NotAvailable)
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(AuthResult.Success)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onResult(AuthResult.Cancelled)
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}
