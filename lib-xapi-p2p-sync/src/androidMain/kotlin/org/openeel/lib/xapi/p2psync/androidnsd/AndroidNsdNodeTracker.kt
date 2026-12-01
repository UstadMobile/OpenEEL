package org.openeel.lib.xapi.p2psync.androidnsd

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.openeel.lib.xapi.p2psync.NodeTracker
import org.openeel.lib.xapi.p2psync.model.XapiP2pSyncNode
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class AndroidNsdNodeTracker(
    private val port: Int,
    private val context: Context,
): NodeTracker {

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val registrationLock = ReentrantLock()

    private val serviceInfo = NsdServiceInfo().apply {
        serviceName = SERVICE_NAME
        serviceType = SERVICE_TYPE
        this.port = this@AndroidNsdNodeTracker.port
    }

    private val nsdManager = (context.getSystemService(Context.NSD_SERVICE) as NsdManager)

    inner class RegistrationListener : NsdManager.RegistrationListener {

        override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
            Napier.i(tag = LOGTAG, message = "Registered: $serviceInfo")
        }

        override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
            Napier.i(tag = LOGTAG, message = "Unregistered: $serviceInfo")
        }

        override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            Napier.w(tag = LOGTAG, message = "Registered failed: $serviceInfo : $errorCode")
        }

        override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            Napier.w(tag = LOGTAG, message = "Unregister failed: $serviceInfo : $errorCode")
        }

    }

    private var mRegistrationListener: RegistrationListener? = null

    init {
        registerService()
    }

    fun registerService() {
        registrationLock.withLock {
            if(mRegistrationListener == null) {
                mRegistrationListener = RegistrationListener().also {
                    nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, it)
                }
            }
        }
    }

    fun unregisterService() {
        registrationLock.withLock {
            val registrationListenerVal = mRegistrationListener
            if(registrationListenerVal != null) {
                nsdManager.unregisterService(registrationListenerVal)
                mRegistrationListener = null
            }
        }
    }

    override fun availablePeers(): Flow<List<XapiP2pSyncNode>> {
        return flowOf(emptyList())
    }

    override fun close() {
        unregisterService()
        scope.cancel()

    }


    companion object {

        const val SERVICE_NAME = "xapip2p"

        const val SERVICE_TYPE = "_xapip2p._tcp"

        const val LOGTAG = "XapiP2p"

    }
}