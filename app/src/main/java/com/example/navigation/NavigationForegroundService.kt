package com.example.navigation

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class NavigationForegroundService : Service() {

    private var lastNavigation: NavigationNotificationState? = null

    private val scope = MainScope()

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            voiceMuted.collect { lastNavigation?.let(::showGuidance) }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        if (action == NavigationNotificationHelper.ACTION_EXIT_NAVIGATION) {
            lastNavigation = null
            muted.value = false
            sendBroadcast(Intent(ACTION_SESSION_EXIT_REQUESTED).setPackage(packageName))
            stopForegroundService()
            return START_NOT_STICKY
        }

        if (action == NavigationNotificationHelper.ACTION_TOGGLE_VOICE) {
            val current = lastNavigation
            if (current == null) {
                stopSelf(startId)
                return START_NOT_STICKY
            }
            toggleVoice()
            return START_STICKY
        }

        val remDist = intent?.getDoubleExtra(EXTRA_REMAINING_DIST_KM, -1.0)?.takeIf { it >= 0.0 }
        val instruction = intent?.getStringExtra(EXTRA_INSTRUCTION)
        val arrivalTime = intent?.getStringExtra(EXTRA_ARRIVAL_TIME)
        val totalDist = intent?.getDoubleExtra(EXTRA_TOTAL_DIST_KM, -1.0)?.takeIf { it >= 0.0 }

        val state = NavigationNotificationState.format(
            remainingDistanceKm = remDist,
            instruction = instruction,
            arrivalTimeLabel = arrivalTime,
            totalDistanceKm = totalDist
        )

        lastNavigation = state
        showGuidance(state)
        return START_STICKY
    }

    private fun showGuidance(state: NavigationNotificationState) {
        val notification = NavigationNotificationHelper.buildNotification(this, state)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NavigationNotificationHelper.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NavigationNotificationHelper.NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    companion object {
        private val muted = MutableStateFlow(false)
        val voiceMuted = muted.asStateFlow()

        fun toggleVoice() = muted.update { !it }

        const val ACTION_SESSION_EXIT_REQUESTED = "com.example.ACTION_SESSION_EXIT_REQUESTED"
        const val EXTRA_REMAINING_DIST_KM = "extra_remaining_dist_km"
        const val EXTRA_INSTRUCTION = "extra_instruction"
        const val EXTRA_ARRIVAL_TIME = "extra_arrival_time"
        const val EXTRA_TOTAL_DIST_KM = "extra_total_dist_km"

        fun startOrUpdateService(
            context: Context,
            remainingDistanceKm: Double?,
            instruction: String?,
            arrivalTimeLabel: String?,
            totalDistanceKm: Double?
        ) {
            val intent = Intent(context, NavigationForegroundService::class.java).apply {
                remainingDistanceKm?.let { putExtra(EXTRA_REMAINING_DIST_KM, it) }
                instruction?.let { putExtra(EXTRA_INSTRUCTION, it) }
                arrivalTimeLabel?.let { putExtra(EXTRA_ARRIVAL_TIME, it) }
                totalDistanceKm?.let { putExtra(EXTRA_TOTAL_DIST_KM, it) }
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopService(context: Context) {
            muted.value = false
            val intent = Intent(context, NavigationForegroundService::class.java)
            runCatching {
                context.stopService(intent)
            }
        }
    }
}
