package com.example

import android.app.Application
import com.example.diagnostics.StartupDiagnostics

class ContextRouteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        StartupDiagnostics.installUncaughtExceptionHandler(this)
        StartupDiagnostics.recordStage(this, "application_on_create")
    }
}
