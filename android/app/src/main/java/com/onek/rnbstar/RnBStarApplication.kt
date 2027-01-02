package com.onek.rnbstar

import android.app.Application
import com.onek.rnbstar.data.RnBStarImageLoader
import com.onek.rnbstar.notifications.DailySongNotificationScheduler
import java.util.Locale

class RnBStarApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Locale.setDefault(Locale.US)
        RnBStarImageLoader.init(this)
        DailySongNotificationScheduler.scheduleNext(this)
    }
}
