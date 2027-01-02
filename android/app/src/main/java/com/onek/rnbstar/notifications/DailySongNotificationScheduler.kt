package com.onek.rnbstar.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.onek.rnbstar.MainActivity
import com.onek.rnbstar.R
import com.onek.rnbstar.data.RnBStarStorage
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object DailySongNotificationScheduler {
    val EAT_ZONE: ZoneId = ZoneId.of("Africa/Dar_es_Salaam")
    const val TARGET_HOUR = 15
    const val TARGET_MINUTE = 0
    const val CHANNEL_ID = "rnbstar_daily_drop"
    const val NOTIFICATION_ID = 2002
    const val NOTIFICATION_TITLE = "Today's New song is live"
    const val NOTIFICATION_BODY = "Tap to stream free lossless FLAC on RnBStar."
    private const val ALARM_REQUEST_CODE = 3001
    private val EARLIEST_ALLOWED_TIME: LocalTime = LocalTime.of(14, 55)

    fun isWeekday(day: DayOfWeek): Boolean =
        day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY

    fun computeNextTriggerEat(
        nowEat: ZonedDateTime,
        alreadyNotifiedToday: Boolean
    ): ZonedDateTime {
        val localNow = nowEat.withZoneSameInstant(EAT_ZONE)
        val todayTarget = localNow.toLocalDate()
            .atTime(TARGET_HOUR, TARGET_MINUTE, 0)
            .atZone(EAT_ZONE)

        if (isWeekday(localNow.dayOfWeek) &&
            !alreadyNotifiedToday &&
            localNow.toLocalTime().isBefore(LocalTime.of(TARGET_HOUR, TARGET_MINUTE))
        ) {
            return todayTarget
        }

        var candidate = localNow.toLocalDate().plusDays(1)
        while (!isWeekday(candidate.dayOfWeek)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.atTime(TARGET_HOUR, TARGET_MINUTE, 0).atZone(EAT_ZONE)
    }

    fun shouldNotifyNow(
        nowEat: ZonedDateTime,
        lastNotifiedEatDate: String?,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        val localNow = nowEat.withZoneSameInstant(EAT_ZONE)
        if (!isWeekday(localNow.dayOfWeek)) return false
        if (localNow.toLocalTime().isBefore(EARLIEST_ALLOWED_TIME)) return false
        val todayIso = localNow.toLocalDate().toString()
        return lastNotifiedEatDate != todayIso
    }

    fun scheduleNext(context: Context) {
        val appContext = context.applicationContext
        val storage = RnBStarStorage(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(appContext)

        if (!storage.loadDailyNotificationsEnabled()) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val nowEat = ZonedDateTime.now(EAT_ZONE)
        val alreadyNotifiedToday = storage.loadLastNotifiedEatDate() == nowEat.toLocalDate().toString()
        val triggerEat = computeNextTriggerEat(nowEat, alreadyNotifiedToday)
        val triggerAtMillis = triggerEat.toInstant().toEpochMilli()

        runCatching {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(appContext))
    }

    fun postNotificationIfAllowed(context: Context) {
        val appContext = context.applicationContext
        val storage = RnBStarStorage(appContext)
        val nowEat = ZonedDateTime.now(EAT_ZONE)
        val enabled = storage.loadDailyNotificationsEnabled()
        val lastDate = storage.loadLastNotifiedEatDate()

        if (shouldNotifyNow(nowEat, lastDate, enabled)) {
            val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

            if (hasPerm) {
                ensureChannel(appContext)
                val openIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val contentIntent = PendingIntent.getActivity(
                    appContext,
                    NOTIFICATION_ID,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher)
                    .setContentTitle(NOTIFICATION_TITLE)
                    .setContentText(NOTIFICATION_BODY)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setContentIntent(contentIntent)
                    .build()

                runCatching {
                    NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
                    storage.saveLastNotifiedEatDate(nowEat.toLocalDate().toString())
                }
            }
        }

        scheduleNext(appContext)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailySongAlarmReceiver::class.java).apply {
            action = DailySongAlarmReceiver.ACTION_DAILY_SONG_ALERT
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily New Song Drop",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "One weekday alert at 15:00 EAT when today's new RnBStar song goes live"
            }
            manager.createNotificationChannel(channel)
        }
    }
}
