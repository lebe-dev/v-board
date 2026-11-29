package ru.tinyops.android.vboard.unison

import android.content.ComponentName
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.RemoteException
import app.unison.bridge.BridgeContract
import app.unison.bridge.ClipPayload
import app.unison.bridge.ClipSummary
import app.unison.bridge.IPublishCallback
import app.unison.bridge.IUnisonBridge
import app.unison.bridge.IUnisonBridgeListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [BridgeSigningPackageManager::class])
class UnisonBridgeClientTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packages: BridgeSigningPackageManager = Shadow.extract(context.packageManager)
    private val application = shadowOf(context)
    private val main = shadowOf(Looper.getMainLooper())

    @Test
    fun `an installed but untrusted Unison is not bound`() {
        packages.installUnison()
        val client = UnisonBridgeClient(context)
        try {
            assertFalse(client.bind())
            assertTrue(application.boundServiceConnections.isEmpty())
        } finally {
            client.destroy()
        }
    }

    @Test
    fun `a failed binder call unbinds and registers a new connection`() {
        packages.installUnison()
        packages.releaseDigest = unisonReleaseDigest()
        val component = ComponentName(BridgeContract.PACKAGE, BridgeContract.SERVICE_CLASS)
        val failing = TestBridge()
        val replacement = TestBridge()
        application.setComponentNameAndServiceForBindService(component, failing)
        val io = Executors.newSingleThreadExecutor()
        val client = UnisonBridgeClient(context, io)
        val connected = mutableListOf<Boolean>()
        client.onConnection = { connected += it }
        try {
            assertTrue(client.bind())
            main.idle()
            assertEquals(1, failing.registrations)
            application.setComponentNameAndServiceForBindService(component, replacement)

            client.setPaused(0L)
            io.submit {}.get(5, TimeUnit.SECONDS)
            main.idle()

            assertEquals(listOf(true, false, true), connected)
            assertEquals(1, failing.unregistrations)
            assertEquals(1, replacement.registrations)
            assertTrue(client.connected)
        } finally {
            client.destroy()
        }
    }

    private class TestBridge : IUnisonBridge.Stub() {
        var registrations = 0
            private set

        var unregistrations = 0
            private set

        override fun protocolVersion(): Int = BridgeContract.PROTOCOL_VERSION

        override fun registerListener(listener: IUnisonBridgeListener?) {
            registrations++
        }

        override fun unregisterListener(listener: IUnisonBridgeListener?) {
            unregistrations++
        }

        override fun setPaused(untilEpochMs: Long): Unit = throw RemoteException()

        override fun recentRemoteItems(limit: Int): List<ClipSummary> = emptyList()

        override fun openItem(
            itemId: String?,
            mime: String?,
        ): ParcelFileDescriptor? = null

        override fun publishText(payload: ClipPayload?) = Unit

        override fun publishTextWithResult(
            payload: ClipPayload?,
            callback: IPublishCallback?,
        ) = Unit

        override fun publishBinary(
            meta: ClipPayload?,
            data: ParcelFileDescriptor?,
        ) = Unit

        override fun publishBinaryWithResult(
            meta: ClipPayload?,
            data: ParcelFileDescriptor?,
            callback: IPublishCallback?,
        ) = Unit
    }
}
