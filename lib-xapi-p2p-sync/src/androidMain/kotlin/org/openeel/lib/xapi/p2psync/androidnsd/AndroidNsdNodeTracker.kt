package org.openeel.lib.xapi.p2psync.androidnsd

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.openeel.lib.xapi.p2psync.NodeTracker
import org.openeel.lib.xapi.p2psync.model.XapiP2pSyncNode
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * This is mostly as per https://developer.android.com/develop/connectivity/wifi/use-nsd
 */
class AndroidNsdNodeTracker(
    private val port: Int,
    private val context: Context,
): NodeTracker {

    data class NsdNode(
        val hostAddr: InetAddress,
        val port: Int,
    )

    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val _availableNodes = MutableStateFlow<List<NsdNode>>(emptyList())


    private val registrationLock = ReentrantLock()

    private val discoveryLock = ReentrantLock()

    private val serviceInfo = NsdServiceInfo().apply {
        serviceName = SERVICE_NAME
        serviceType = SERVICE_TYPE
        this.port = this@AndroidNsdNodeTracker.port
    }

    private val nsdManager = (context.getSystemService(Context.NSD_SERVICE) as NsdManager)

    private var serviceUnregistered = false

    private var discoveryStopped = false

    private val registrationListener = object: NsdManager.RegistrationListener {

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

    inner class ResolveListener: NsdManager.ResolveListener {

        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            // Called when the resolve fails. Use the error code to debug.
            Log.e(LOGTAG, "Resolve failed: $errorCode")
        }

        override fun onServiceResolved(service: NsdServiceInfo) {
            Log.i(LOGTAG, "Resolve Succeeded. $service")

            val neighborHostAddr = service.host
            scope.launch {
                val localAddresses: List<InetAddress> = NetworkInterface.getNetworkInterfaces()
                    .toList().flatMap { it.interfaceAddresses }.map { it.address }

                if(neighborHostAddr !in localAddresses) {
                    Log.i(LOGTAG, "Resolve: found node: host=${service.host} port=${service.port}")
                    _availableNodes.update {
                        it + listOf(NsdNode(service.host, service.port))
                    }
                }else {
                    Log.i(LOGTAG, "$neighborHostAddr is local device")
                }
            }
        }
    }

    private val discoveryListener = object: NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(serviceType: String?) {
            Log.i(LOGTAG, "Service discovery started")
        }

        override fun onDiscoveryStopped(serviceType: String?) {
            Log.i(LOGTAG, "Service discovery stopped")
        }

        /**
         *
         * When on serviceFound is hit: Seems to add a . - no docs, thanks Google.
         *
         * @param other service type (without trailing .)
         */
        private fun String.serviceTypeMatches(other: String): Boolean {
            return this == other || this == "${other}."
        }

        override fun onServiceFound(service: NsdServiceInfo) {
            Log.d(LOGTAG, "Service discovery: onServiceFound: $service")
            if(!service.serviceType.serviceTypeMatches(SERVICE_TYPE)) {
                Log.d(LOGTAG, "Unknown service type found: ${service.serviceType}")
            }else {
                Log.d(LOGTAG, "Service found: ${service.serviceType}")
                nsdManager.resolveService(service, ResolveListener())
            }
        }

        override fun onServiceLost(service: NsdServiceInfo) {
            Log.d(LOGTAG, "Service lost: $service")
            _availableNodes.update { list ->
                list.filter {
                    !(it.hostAddr == service.host && it.port == service.port)
                }
            }
        }

        override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
            Log.e(LOGTAG, "Start discovery failed: $serviceType errorCode=$errorCode")
        }

        override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
            Log.e(LOGTAG, "Stop discovery failed: $serviceType, errorCode=$errorCode")
        }
    }


    init {
        registerService()
        startDiscovery()
    }

    private fun registerService() {
        registrationLock.withLock {
            nsdManager.registerService(
                serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener
            )
        }
    }

    private fun unregisterService() {
        registrationLock.withLock {
            if(!serviceUnregistered) {
                nsdManager.unregisterService(registrationListener)
                serviceUnregistered = true
            }
        }
    }

    private fun startDiscovery() {
        discoveryLock.withLock {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        }
    }

    private fun stopDiscovery() {
        discoveryLock.withLock {
            if(!discoveryStopped) {
                nsdManager.stopServiceDiscovery(discoveryListener)
                discoveryStopped = true
            }
        }
    }

    override fun availablePeers(): Flow<List<XapiP2pSyncNode>> {
        return _availableNodes.map { list ->
            list.map {
                XapiP2pSyncNode(
                    nodeId = "${it.hostAddr}:{${it.port}",
                    name = null,
                    metadata = null,
                )
            }
        }
    }

    override fun close() {
        stopDiscovery()
        unregisterService()
        scope.cancel()
    }


    companion object {

        const val SERVICE_NAME = "xapip2p"

        const val SERVICE_TYPE = "_xapip2p._tcp"

        const val LOGTAG = "XapiP2p"

    }
}