package com.sudowind.foldautorotator

import android.app.Application
import androidx.work.Configuration
import androidx.work.WorkManager

class App : Application() {
    
    override fun onCreate() {
        super.onCreate()
        
        // 初始化WorkManager
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
        
        WorkManager.initialize(this, config)
    }
} 