package com.dynamicisland.s26

import android.app.Application
import com.dynamicisland.s26.util.CrashLog

class DynamicIslandApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
    }
}
