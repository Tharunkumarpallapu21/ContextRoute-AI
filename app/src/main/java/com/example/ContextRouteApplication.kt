package com.example

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.util.Log
import com.example.data.local.HazardReportStore
import com.example.data.remote.BackendApiClient
import com.example.data.remote.OfflineSyncManager
import com.example.diagnostics.StartupDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ContextRouteApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val hazardSyncMutex = Mutex()
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        StartupDiagnostics.installUncaughtExceptionHandler(this)
        StartupDiagnostics.recordStage(this, "application_on_create")

        val connectivityManager = getSystemService(ConnectivityManager::class.java)
        if (connectivityManager != null) {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    requestHazardSync()
                }
            }
            try {
                connectivityManager.registerDefaultNetworkCallback(callback)
                networkCallback = callback
                if (connectivityManager.activeNetwork != null) {
                    requestHazardSync()
                }
            } catch (error: Exception) {
                Log.w(TAG, "Could not register connectivity callback; hazard sync will retry on the next app/report event.", error)
            }
        }
    }

    /**
     * Non-blocking, serialized sync trigger used at app startup, network recovery,
     * report creation and manual retry. Route planning and UI startup never wait
     * for backend connectivity.
     */
    fun requestHazardSync() {
        applicationScope.launch {
            hazardSyncMutex.withLock {
                try {
                    val context = applicationContext
                    val manager = OfflineSyncManager(
                        backendApiClient = BackendApiClient(context),
                        hazardReportStore = HazardReportStore(context)
                    )
                    val synced = manager.syncPendingHazards()
                    StartupDiagnostics.recordStage(this@ContextRouteApplication, "hazard_sync_completed_$synced")
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Log.w(TAG, "Hazard sync could not start; local reports are retained.", error)
                }
            }
        }
    }

    private companion object {
        const val TAG = "ContextRouteSync"
    }
}
