package com.example.navigation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.LocationHelper

data class NavigationNotificationState(
    val title: String,
    val subText: String,
    val progressPercent: Int,
    val maneuverIconType: String
) {
    companion object {
        fun format(
            remainingDistanceKm: Double?,
            instruction: String?,
            arrivalTimeLabel: String?,
            totalDistanceKm: Double?
        ): NavigationNotificationState {
            val distLabel = remainingDistanceKm?.let { LocationHelper.formatDistanceKm(it) } ?: "-- km"
            val cleanInstruction = instruction?.trim()?.ifBlank { "Continue on route" } ?: "Continue on route"
            val title = "$distLabel • $cleanInstruction"

            val subText = arrivalTimeLabel?.let { "Arrive $it" } ?: "Navigation in progress"

            val rem = remainingDistanceKm ?: 0.0
            val total = totalDistanceKm ?: 0.0
            val progressPercent = if (total > 0.0) {
                (((total - rem) / total) * 100).toInt().coerceIn(0, 100)
            } else {
                0
            }

            val iconType = when {
                cleanInstruction.contains("left", ignoreCase = true) -> "TURN_LEFT"
                cleanInstruction.contains("right", ignoreCase = true) -> "TURN_RIGHT"
                cleanInstruction.contains("roundabout", ignoreCase = true) -> "ROUNDABOUT"
                cleanInstruction.contains("arrive", ignoreCase = true) || cleanInstruction.contains("destination", ignoreCase = true) -> "ARRIVE"
                else -> "STRAIGHT"
            }

            return NavigationNotificationState(
                title = title,
                subText = subText,
                progressPercent = progressPercent,
                maneuverIconType = iconType
            )
        }
    }
}

object NavigationNotificationHelper {

    const val CHANNEL_ID = "active_navigation_channel"
    const val CHANNEL_NAME = "Turn-by-Turn Navigation"
    const val NOTIFICATION_ID = 2001
    const val ACTION_TOGGLE_VOICE = "com.example.ACTION_TOGGLE_VOICE"
    const val ACTION_EXIT_NAVIGATION = "com.example.ACTION_EXIT_NAVIGATION"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live ongoing turn-by-turn navigation guidance"
                setShowBadge(false)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun buildNotification(
        context: Context,
        state: NavigationNotificationState
    ): Notification {
        createNotificationChannel(context)

        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val exitIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, NavigationForegroundService::class.java).apply {
                action = ACTION_EXIT_NAVIGATION
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, NavigationForegroundService::class.java).setAction(ACTION_TOGGLE_VOICE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val voiceLabel = if (NavigationForegroundService.voiceMuted.value) "Unmute voice" else "Mute voice"
        val largeIconBitmap = createManeuverBitmap(state.maneuverIconType)
        val primaryBlue = 0xFF005BDB.toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_contextroute_logo)
            .setLargeIcon(largeIconBitmap)
            .setContentTitle(state.title)
            .setContentText(state.subText)
            .setSubText("ContextRoute AI")
            .setColor(primaryBlue)
            .setColorized(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentIntent)
            .addAction(R.drawable.ic_contextroute_logo, "Exit navigation", exitIntent)
            .addAction(R.drawable.ic_contextroute_logo, voiceLabel, voiceIntent)

        if (Build.VERSION.SDK_INT >= 36) {
            runCatching {
                val progressStyle = Notification.ProgressStyle()
                    .setProgress(state.progressPercent)
                val platformBuilder = Notification.Builder.recoverBuilder(context, builder.build())
                platformBuilder.setStyle(progressStyle)
                return platformBuilder.build()
            }
        }

        builder.setProgress(100, state.progressPercent, false)
        builder.setStyle(
            NotificationCompat.BigTextStyle()
                .setBigContentTitle(state.title)
                .bigText(state.subText)
        )

        return builder.build()
    }

    fun createManeuverBitmap(iconType: String): Bitmap {
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(0f, 0f, 128f, 128f, 24f, 24f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF005BDB.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(3f, 3f, 125f, 125f, 22f, 22f, borderPaint)

        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF005BDB.toInt()
            style = Paint.Style.FILL
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        when (iconType) {
            "TURN_LEFT" -> {
                val path = Path().apply {
                    moveTo(84f, 96f)
                    lineTo(84f, 56f)
                    cubicTo(84f, 44f, 74f, 36f, 60f, 36f)
                    lineTo(40f, 36f)
                }
                canvas.drawPath(path, Paint(arrowPaint).apply { style = Paint.Style.STROKE })
                val head = Path().apply {
                    moveTo(44f, 24f)
                    lineTo(24f, 36f)
                    lineTo(44f, 48f)
                    close()
                }
                canvas.drawPath(head, arrowPaint)
            }
            "TURN_RIGHT" -> {
                val path = Path().apply {
                    moveTo(44f, 96f)
                    lineTo(44f, 56f)
                    cubicTo(44f, 44f, 54f, 36f, 68f, 36f)
                    lineTo(88f, 36f)
                }
                canvas.drawPath(path, Paint(arrowPaint).apply { style = Paint.Style.STROKE })
                val head = Path().apply {
                    moveTo(84f, 24f)
                    lineTo(104f, 36f)
                    lineTo(84f, 48f)
                    close()
                }
                canvas.drawPath(head, arrowPaint)
            }
            "ROUNDABOUT" -> {
                val circlePaint = Paint(arrowPaint).apply { style = Paint.Style.STROKE }
                canvas.drawCircle(64f, 64f, 28f, circlePaint)
                val head = Path().apply {
                    moveTo(64f, 24f)
                    lineTo(76f, 36f)
                    lineTo(52f, 36f)
                    close()
                }
                canvas.drawPath(head, arrowPaint)
            }
            "ARRIVE" -> {
                canvas.drawCircle(64f, 52f, 16f, arrowPaint)
                val pin = Path().apply {
                    moveTo(48f, 56f)
                    lineTo(64f, 96f)
                    lineTo(80f, 56f)
                    close()
                }
                canvas.drawPath(pin, arrowPaint)
            }
            else -> { // STRAIGHT
                canvas.drawLine(64f, 96f, 64f, 40f, Paint(arrowPaint).apply { style = Paint.Style.STROKE })
                val head = Path().apply {
                    moveTo(48f, 48f)
                    lineTo(64f, 24f)
                    lineTo(80f, 48f)
                    close()
                }
                canvas.drawPath(head, arrowPaint)
            }
        }

        return bitmap
    }

    fun createProgressPuckBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(32f, 32f, 28f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF005BDB.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(32f, 32f, 28f, borderPaint)

        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF005BDB.toInt()
            style = Paint.Style.FILL
        }
        val arrow = Path().apply {
            moveTo(32f, 16f)
            lineTo(44f, 44f)
            lineTo(32f, 38f)
            lineTo(20f, 44f)
            close()
        }
        canvas.drawPath(arrow, arrowPaint)

        return bitmap
    }
}
