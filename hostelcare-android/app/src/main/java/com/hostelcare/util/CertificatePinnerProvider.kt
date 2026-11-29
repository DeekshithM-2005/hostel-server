package com.hostelcare.util

import com.hostelcare.BuildConfig
import okhttp3.CertificatePinner

/**
 * Provides shared SSL/TLS CertificatePinner configuration for all OkHttp clients
 * (main API client and TokenAuthenticator refresh client) so public key pins are
 * consistently enforced without duplication.
 */
object CertificatePinnerProvider {

    fun create(
        pinnedHost: String = BuildConfig.PINNED_HOST,
        primaryPin: String = BuildConfig.CERT_PIN_PRIMARY,
        backupPin: String = BuildConfig.CERT_PIN_BACKUP
    ): CertificatePinner {
        val builder = CertificatePinner.Builder()
        if (pinnedHost.isNotBlank() && isValidPin(primaryPin)) {
            builder.add(pinnedHost, primaryPin)
            if (isValidPin(backupPin)) {
                builder.add(pinnedHost, backupPin)
            }
        }
        return builder.build()
    }

    internal fun isValidPin(pin: String): Boolean {
        return pin.startsWith("sha256/") && pin.length > "sha256/".length
    }
}
