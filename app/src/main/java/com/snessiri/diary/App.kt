package com.snessiri.diary

import android.app.Application
import com.snessiri.diary.model.StaticData

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        StaticData.init(this)
    }
}
