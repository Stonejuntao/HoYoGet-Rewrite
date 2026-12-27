package com.stonejuntao.hoyoget

import android.app.Application
import com.stonejuntao.hoyoget.adb.AdbController

class HoYoGetApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AdbController.init(this)
    }
}