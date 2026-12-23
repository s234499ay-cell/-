package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.localization.YaqeenStrings
import com.example.model.AppLanguage
import com.example.model.NotificationPreferences
import com.example.util.DailyPrayerSchedule
import com.example.util.IslamicCalendarAndPrayerCalculator
import java.util.Calendar

object NotificationScheduler {

    private const val TAG = "YaqeenNotifications"

    const val CHANNEL_PERSISTENT = "yaqeen_persistent_prayer"
    const val CHANNEL_PRE_PRAYER = "yaqeen_pre_prayer_voice"
    const val CHANNEL_ADHAN = "yaqeen_adhan"
    const val CHANNEL_SALAWAT = "yaqeen_salawat"
    const val CHANNEL_IQAMAH = "yaqeen_iqamah"
    const val CHANNEL_ADHKAR = "yaqeen_adhkar"

    private const val PERSISTENT_NOTIF_ID = 1001
    private const val PERSISTENT_REFRESH_REQUEST_CODE = 7003

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                CHANNEL_PERSISTENT,
                "Persistent Prayer Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays the next prayer and remaining time"
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_PRE_PRAYER,
                "Pre-Prayer Voice Alert",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_ADHAN,
                "Adhan Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_SALAWAT,
                "Salawat Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            NotificationChannel(
                CHANNEL_IQAMAH,
                "Iqamah Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_ADHKAR,
                "Adhkar Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )

        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun syncAllNotifications(
        context: Context,
        prefs: NotificationPreferences,
        schedule: DailyPrayerSchedule,
        lang: AppLanguage,
        strings: YaqeenStrings
    ) {
        ensureChannels(context)

        Log.d(
            TAG,
            "Sync started. Persistent enabled=${prefs.persistentEnabled}"
        )

        if (!hasNotificationPermission(context)) {
            Log.e(TAG, "Notification permission is not granted")
            cancelPersistentNotification(context)
            cancelAlarm(context, PERSISTENT_REFRESH_REQUEST_CODE)
            return
        }

        if (prefs.persistentEnabled) {
            showPersistentNotification(context, schedule, lang, strings)

            val refreshTrigger = nextPrayerCalendar(
                schedule.nextPrayer.hour,
                schedule.nextPrayer.minute
            ).timeInMillis + 10_000L

            scheduleAlarm(
                context,
                PERSISTENT_REFRESH_REQUEST_CODE,
                refreshTrigger,
                PrayerAlarmReceiver.TYPE_PERSISTENT_REFRESH,
                schedule.nextPrayer.label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelPersistentNotification(context)
            cancelAlarm(context, PERSISTENT_REFRESH_REQUEST_CODE)
        }

        val next = schedule.nextPrayer
        val nextCal = nextPrayerCalendar(next.hour, next.minute)

        if (prefs.prePrayerVoiceEnabled) {
            val trigger =
                nextCal.timeInMillis - prefs.prePrayerMinutes * 60_000L

            scheduleAlarm(
                context,
                2001,
                trigger,
                PrayerAlarmReceiver.TYPE_PRE_PRAYER_VOICE,
                next.label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 2001)
        }

        if (prefs.adhanEnabled) {
            scheduleAlarm(
                context,
                3001,
                nextCal.timeInMillis,
                PrayerAlarmReceiver.TYPE_ADHAN,
                next.label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 3001)
        }

        if (prefs.salawatEnabled) {
            val trigger =
                System.currentTimeMillis() +
                    prefs.salawatIntervalMinutes * 60_000L

            scheduleAlarm(
                context,
                4001,
                trigger,
                PrayerAlarmReceiver.TYPE_SALAWAT,
                "",
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 4001)
        }

        if (prefs.iqamahEnabled) {
            val trigger =
                nextCal.timeInMillis +
                    prefs.iqamahDelayMinutes * 60_000L

            scheduleAlarm(
                context,
                5001,
                trigger,
                PrayerAlarmReceiver.TYPE_IQAMAH,
                next.label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 5001)
        }

        if (prefs.adhkarMorningEveningEnabled) {
            val fajrSlot = schedule.slots.firstOrNull {
                it.id == "fajr"
            }

            if (fajrSlot != null) {
                val trigger = nextPrayerCalendar(
                    fajrSlot.hour,
                    fajrSlot.minute
                ).timeInMillis + 15 * 60_000L

                scheduleAlarm(
                    context,
                    6001,
                    trigger,
                    PrayerAlarmReceiver.TYPE_ADHKAR_ME,
                    "",
                    prefs.fajrSpecialPhraseEnabled,
                    lang.code
                )
            }
        } else {
            cancelAlarm(context, 6001)
        }

        if (prefs.adhkarPostPrayerEnabled) {
            val trigger = nextCal.timeInMillis + 20 * 60_000L

            scheduleAlarm(
                context,
                6002,
                trigger,
                PrayerAlarmReceiver.TYPE_ADHKAR_POST_PRAYER,
                next.label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 6002)
        }
    }

    fun showPersistentNotification(
        context: Context,
        schedule: DailyPrayerSchedule,
        lang: AppLanguage,
        strings: YaqeenStrings
    ) {
        ensureChannels(context)

        if (!hasNotificationPermission(context)) {
            Log.e(TAG, "No notification permission")
            return
        }

        try {
            val notificationManager =
                NotificationManagerCompat.from(context)

            if (!notificationManager.areNotificationsEnabled()) {
                Log.e(TAG, "App notifications are disabled")
                return
            }

            val systemManager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel =
                    systemManager.getNotificationChannel(CHANNEL_PERSISTENT)

                if (channel == null ||
                    channel.importance == NotificationManager.IMPORTANCE_NONE
                ) {
                    Log.e(TAG, "Persistent channel is blocked or missing")
                    return
                }
            }

            val hijri =
                IslamicCalendarAndPrayerCalculator.getHijriDateFormatted(lang)

            val greg =
                IslamicCalendarAndPrayerCalculator.getGregorianDateFormatted(lang)

            val day =
                IslamicCalendarAndPrayerCalculator.getDayName(lang)

            val prayerName = schedule.nextPrayer.label
            val prayerTime = schedule.nextPrayer.formatted(lang)

            val remainingMillis =
                schedule.remainingMillis.coerceAtLeast(0L)

            val tapIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            // عدّاد تنازلي باستخدام ساعة الجهاز المنقضية.
            val chronometerBase =
                SystemClock.elapsedRealtime() + remainingMillis

            val remoteViews = RemoteViews(
                context.packageName,
                R.layout.notification_prayer_persistent
            ).apply {
                setTextViewText(R.id.notificationDay, day)
                setTextViewText(
                    R.id.notificationPrayerName,
                    prayerName
                )
                setTextViewText(
                    R.id.notificationPrayerTime,
                    prayerTime
                )
                setTextViewText(
                    R.id.notificationDates,
                    "$hijri | $greg"
                )
                setChronometer(
                    R.id.notificationCountdown,
                    chronometerBase,
                    "%s",
                    true
                )
            }

            // إشعار احتياطي نصي إذا تعذر إنشاء الواجهة المخصصة.
            val fallback = NotificationCompat.Builder(
                context,
                CHANNEL_PERSISTENT
            )
                .setSmallIcon(R.drawable.ic_tasbih)
                .setContentTitle("يقين | الصلاة القادمة: $prayerName")
                .setContentText(
                    "$prayerTime • $day • $hijri"
                )
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "$prayerName\n$prayerTime\n$day\n$hijri\n$greg"
                    )
                )
                .setContentIntent(tapIntent)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .build()

            val notification = try {
                NotificationCompat.Builder(
                    context,
                    CHANNEL_PERSISTENT
                )
                    .setSmallIcon(R.drawable.ic_tasbih)
                    .setContentTitle("يقين | مواقيت الصلاة")
                    .setContentText(
                        "$prayerName • $prayerTime"
                    )
                    .setStyle(
                        NotificationCompat.DecoratedCustomViewStyle()
                    )
                    .setCustomContentView(remoteViews)
                    .setCustomBigContentView(remoteViews)
                    .setContentIntent(tapIntent)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .setWhen(System.currentTimeMillis())
                    .build()
            } catch (e: Exception) {
                Log.e(TAG, "Custom notification creation failed", e)
                fallback
            }

            notificationManager.notify(
                PERSISTENT_NOTIF_ID,
                notification
            )

            Log.d(TAG, "Persistent notification posted")

        } catch (e: SecurityException) {
            Log.e(TAG, "Notification security exception", e)
        } catch (e: Exception) {
            Log.e(TAG, "Persistent notification failed", e)
        }
    }

    fun cancelPersistentNotification(context: Context) {
        NotificationManagerCompat.from(context)
            .cancel(PERSISTENT_NOTIF_ID)

        Log.d(TAG, "Persistent notification cancelled")
    }

    fun showAlertNotification(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return

        ensureChannels(context)

        val tapIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(R.drawable.ic_tasbih)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(body)
            )
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(notifId, notification)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show alert notification", e)
        }
    }

    fun triggerImmediateTest(
        context: Context,
        type: String,
        prayerName: String,
        fajrPhrase: Boolean,
        langCode: String
    ) {
        val intent = Intent(
            context,
            PrayerAlarmReceiver::class.java
        ).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_TYPE, type)
            putExtra(
                PrayerAlarmReceiver.EXTRA_PRAYER_NAME,
                prayerName
            )
            putExtra(
                PrayerAlarmReceiver.EXTRA_FAJR_PHRASE,
                fajrPhrase
            )
            putExtra(
                PrayerAlarmReceiver.EXTRA_LANG_CODE,
                langCode
            )
        }

        PrayerAlarmReceiver().onReceive(context, intent)
    }

    private fun scheduleAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        type: String,
        prayerName: String,
        fajrPhrase: Boolean,
        langCode: String
    ) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(
            context,
            PrayerAlarmReceiver::class.java
        ).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_TYPE, type)
            putExtra(
                PrayerAlarmReceiver.EXTRA_PRAYER_NAME,
                prayerName
            )
            putExtra(
                PrayerAlarmReceiver.EXTRA_FAJR_PHRASE,
                fajrPhrase
            )
            putExtra(
                PrayerAlarmReceiver.EXTRA_LANG_CODE,
                langCode
            )
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val safeTime = maxOf(
            triggerAtMillis,
            System.currentTimeMillis() + 5_000L
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            safeTime,
            pendingIntent
        )
    }

    private fun cancelAlarm(
        context: Context,
        requestCode: Int
    ) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(
            context,
            PrayerAlarmReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or
                PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun nextPrayerCalendar(
        hour: Int,
        minute: Int
    ): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }
}
