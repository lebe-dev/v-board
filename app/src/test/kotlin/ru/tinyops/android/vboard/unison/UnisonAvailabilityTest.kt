package ru.tinyops.android.vboard.unison

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.pm.SigningInfo
import app.unison.bridge.BridgeContract
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowApplicationPackageManager
import org.robolectric.shadows.ShadowSigningInfo

/** The states the integration page and the keyboard tell apart. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [BridgeSigningPackageManager::class])
class UnisonAvailabilityTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packages: BridgeSigningPackageManager = Shadow.extract(context.packageManager)

    @Test
    fun `an app that is not on the phone is missing`() {
        assertEquals(UnisonAvailability.MISSING, UnisonAvailability.of(context))
    }

    @Test
    fun `an app signed with another key is refused`() {
        packages.installUnison()
        packages.releaseDigest = ByteArray(32)
        assertEquals(UnisonAvailability.REFUSED, UnisonAvailability.of(context))
    }

    @Test
    fun `the Unison release certificate is trusted`() {
        packages.installUnison()
        packages.releaseDigest = unisonReleaseDigest()
        assertEquals(UnisonAvailability.READY, UnisonAvailability.of(context))
    }

    @Test
    fun `the same signing certificate is trusted for local builds`() {
        packages.installUnison()
        val signature = Signature(byteArrayOf(1, 2, 3))
        packages.rawCertificate = signature.toByteArray()
        val signingInfo = SigningInfo()
        Shadow.extract<ShadowSigningInfo>(signingInfo).setSignatures(arrayOf(signature))
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).signingInfo = signingInfo
        assertEquals(UnisonAvailability.READY, UnisonAvailability.of(context))
    }
}

internal fun unisonReleaseDigest(): ByteArray =
    "bf2d2d45bde27de295f551ffdab0be7a474342c9aaecf89b274c1c4738a768c0".hexToByteArray()

/** Robolectric does not implement PackageManager.hasSigningCertificate. */
@Implements(className = "android.app.ApplicationPackageManager", isInAndroidSdk = false)
class BridgeSigningPackageManager : ShadowApplicationPackageManager() {
    var releaseDigest: ByteArray? = null
    var rawCertificate: ByteArray? = null

    fun installUnison() {
        installPackage(
            PackageInfo().apply {
                packageName = BridgeContract.PACKAGE
                applicationInfo = ApplicationInfo().apply { packageName = BridgeContract.PACKAGE }
            },
        )
    }

    @Suppress("ProtectedMemberInFinalClass") // Robolectric invokes the shadow through the class hierarchy.
    @Implementation
    protected fun hasSigningCertificate(
        pkg: String,
        certificate: ByteArray,
        type: Int,
    ): Boolean =
        pkg == BridgeContract.PACKAGE &&
            when (type) {
                PackageManager.CERT_INPUT_SHA256 -> releaseDigest.contentEquals(certificate)
                PackageManager.CERT_INPUT_RAW_X509 -> rawCertificate.contentEquals(certificate)
                else -> false
            }
}
