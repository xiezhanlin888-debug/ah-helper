package com.ah.helper

import android.app.Application
import com.ah.helper.util.Prefs

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
    }
}
