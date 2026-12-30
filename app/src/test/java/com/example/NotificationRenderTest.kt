package com.example

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import androidx.core.view.drawToBitmap
import androidx.test.core.app.ApplicationProvider
import com.example.navigation.NavigationForegroundService
import com.example.navigation.NavigationNotificationHelper
import com.example.navigation.NavigationNotificationState
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-mdpi")
class NotificationRenderTest {
    @Test
    fun expandedNotificationReflectsVoiceState() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val state = NavigationNotificationState.format(1.5, "Head right along route", "8:44 AM", 205.0)
        val notification = NavigationNotificationHelper.buildNotification(context, state)
        assertEquals("Exit navigation", notification.actions[0].title.toString())
        assertEquals("Mute voice", notification.actions[1].title.toString())
        NavigationForegroundService.toggleVoice()
        try {
            val muted = NavigationNotificationHelper.buildNotification(context, state)
            assertEquals("Unmute voice", muted.actions[1].title.toString())
        } finally {
            NavigationForegroundService.toggleVoice()
        }

        val expanded = Notification.Builder.recoverBuilder(context, notification).createBigContentView()
        val frame = FrameLayout(context)
        frame.setBackgroundColor(android.graphics.Color.WHITE)
        frame.addView(requireNotNull(expanded).apply(context, frame))
        frame.measure(
            MeasureSpec.makeMeasureSpec(390, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(844, MeasureSpec.EXACTLY)
        )
        frame.layout(0, 0, 390, 844)
        File("build/portraits").mkdirs()
        File("build/portraits/14.png").outputStream().use {
            check(frame.drawToBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
