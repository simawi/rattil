package com.noorquran.app

import android.app.Application
import com.noorquran.app.reminders.Reminders

class RattilApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.rescheduleAll(this)
    }
}
