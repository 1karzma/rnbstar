package com.onek.rnbstar.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DailySongAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        DailySongNotificationScheduler.postNotificationIfAllowed(context)
    }

    companion object {
        const val ACTION_DAILY_SONG_ALERT = "com.onek.rnbstar.ACTION_DAILY_SONG_ALERT"
    }
}
