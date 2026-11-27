package com.example.diagnostics

import android.content.Context
import android.os.Process
import android.util.Log
import java.lang.Thread.UncaughtExceptionHandler
import kotlin.system.exitProcess

/**
 * Local-only startup diagnostics. Nothing is uploaded automatically; export is
 * initiated by the user from Help & About.
 */
object StartupDiagnostics {
    private const val TAG = "ContextRouteStartup"
    private const val PREFS = "startup_diagnostics"
    private const val KEY_STAGE = "last_stage"
    private const val KEY_STAGE_TIME = "last_stage_time"
    private const val KEY_EXCEPTION = "last_exception"
    private const val KEY_CRASH_TIME = "last_crash_time"
    private const val KEY_CRASH_THREAD = "last_crash_thread"

    @Synchronized
    fun installUncaughtExceptionHandler(context: Context) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is PersistingExceptionHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            PersistingExceptionHandler(context.applicationContext, current)
        )
    }

    fun recordStage(context: Context, stage: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STAGE, stage.take(120))
            .putLong(KEY_STAGE_TIME, System.currentTimeMillis())
            .apply()
    }

    fun recordFailure(context: Context, stage: String, failure: Throwable) {
        val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        preferences.edit()
            .putString(KEY_STAGE, stage.take(120))
            .putLong(KEY_STAGE_TIME, System.currentTimeMillis())
            .putString(KEY_EXCEPTION, Log.getStackTraceString(failure).take(24_000))
            .apply()
        Log.e(TAG, "Startup stage failed: $stage", failure)
    }

    fun export(context: Context): String {
        val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return buildString {
            appendLine("ContextRoute AI startup diagnostics")
            appendLine("Last stage: ${preferences.getString(KEY_STAGE, "not recorded")}")
            appendLine("Last stage timestamp (epoch ms): ${preferences.getLong(KEY_STAGE_TIME, 0L)}")
            appendLine("Last fatal exception timestamp (epoch ms): ${preferences.getLong(KEY_CRASH_TIME, 0L)}")
            appendLine("Crash thread: ${preferences.getString(KEY_CRASH_THREAD, "not recorded")}")
            appendLine()
            appendLine("Last exception:")
            append(preferences.getString(KEY_EXCEPTION, "No exception was recorded.") ?: "No exception was recorded.")
        }
    }

    private class PersistingExceptionHandler(
        context: Context,
        private val delegate: UncaughtExceptionHandler?
    ) : UncaughtExceptionHandler {
        private val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                preferences.edit()
                    .putString(KEY_EXCEPTION, Log.getStackTraceString(throwable).take(24_000))
                    .putLong(KEY_CRASH_TIME, System.currentTimeMillis())
                    .putString(KEY_CRASH_THREAD, thread.name.take(80))
                    .commit()
            } catch (diagnosticFailure: Exception) {
                Log.e(TAG, "Could not persist fatal startup diagnostics", diagnosticFailure)
            }

            val originalHandler = delegate
            if (originalHandler != null) {
                originalHandler.uncaughtException(thread, throwable)
            } else {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }
}
