package ru.tinyops.android.vboard.unison

import android.content.Context
import android.content.pm.PackageManager
import app.unison.bridge.BridgeContract

/** Whether Unison can carry the clipboard of this keyboard. */
internal enum class UnisonAvailability {
    /** Unison is not installed. */
    MISSING,

    /** Unison is installed but its signing certificate is not trusted. */
    REFUSED,

    /** Unison is installed and trusted; the bridge still authorizes the keyboard. */
    READY,
    ;

    companion object {
        private val UNISON_RELEASE_SHA256 =
            "bf2d2d45bde27de295f551ffdab0be7a474342c9aaecf89b274c1c4738a768c0".hexToByteArray()

        fun of(context: Context): UnisonAvailability =
            when {
                !installed(context) -> MISSING
                !trusted(context) -> REFUSED
                else -> READY
            }

        private fun trusted(context: Context): Boolean {
            val manager = context.packageManager
            val target = BridgeContract.PACKAGE
            val releaseSigner =
                manager.hasSigningCertificate(target, UNISON_RELEASE_SHA256, PackageManager.CERT_INPUT_SHA256)
            if (releaseSigner) return true

            // Local debug builds can use the same signing key for both apps.
            val signers =
                try {
                    manager
                        .getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                        .signingInfo
                        ?.apkContentsSigners
                        .orEmpty()
                } catch (_: PackageManager.NameNotFoundException) {
                    return false
                }
            return signers.any {
                manager.hasSigningCertificate(target, it.toByteArray(), PackageManager.CERT_INPUT_RAW_X509)
            }
        }

        fun installed(context: Context): Boolean =
            try {
                context.packageManager.getPackageInfo(BridgeContract.PACKAGE, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
    }
}
