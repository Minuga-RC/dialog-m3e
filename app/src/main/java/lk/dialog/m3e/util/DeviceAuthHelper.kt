package lk.dialog.m3e.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal

enum class DeviceAuthAvailability {
    AVAILABLE,
    NOT_ENROLLED,
    UNAVAILABLE
}

object DeviceAuthHelper {

    fun checkAvailability(context: Context): DeviceAuthAvailability {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            when (bm?.canAuthenticate(authenticators)) {
                BiometricManager.BIOMETRIC_SUCCESS -> DeviceAuthAvailability.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> DeviceAuthAvailability.NOT_ENROLLED
                else -> {
                    val km = context.getSystemService(KeyguardManager::class.java)
                    if (km?.isDeviceSecure == true) DeviceAuthAvailability.AVAILABLE
                    else DeviceAuthAvailability.UNAVAILABLE
                }
            }
        } else {
            val km = context.getSystemService(KeyguardManager::class.java)
            if (km?.isDeviceSecure == true) DeviceAuthAvailability.AVAILABLE
            else DeviceAuthAvailability.NOT_ENROLLED
        }
    }

    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCancel: () -> Unit = {},
        onError: (String) -> Unit
    ) {
        when (checkAvailability(context)) {
            DeviceAuthAvailability.NOT_ENROLLED -> {
                onError("Set up fingerprint, face unlock, or a screen lock PIN in Android Settings first.")
                return
            }
            DeviceAuthAvailability.UNAVAILABLE -> {
                onError("Biometric or PIN authentication isn't available on this device.")
                return
            }
            DeviceAuthAvailability.AVAILABLE -> Unit
        }

        val hostContext = findActivity(context) ?: context
        val executor = hostContext.mainExecutor

        val prompt = runCatching {
            val builder = BiometricPrompt.Builder(hostContext)
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                builder.setConfirmationRequired(true)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
                builder.setConfirmationRequired(true)
            } else {
                builder.setNegativeButton("Cancel", executor) { _, _ -> onCancel() }
            }
            builder.build()
        }.getOrElse { err ->
            onError(err.message ?: "Could not open biometric prompt.")
            return
        }

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                val isUserCancel = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                if (isUserCancel) {
                    onCancel()
                } else {
                    onError(errString?.toString()?.takeIf(String::isNotBlank) ?: "Authentication failed.")
                }
            }
        }

        runCatching {
            prompt.authenticate(CancellationSignal(), executor, callback)
        }.onFailure { err ->
            onError(err.message ?: "Authentication could not be started.")
        }
    }

    private fun findActivity(context: Context): Activity? {
        var cur: Context? = context
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return cur as? Activity
    }
}
