package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.util.Log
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
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.widget.RemoteViews

object NotificationScheduler {

    private const val TAG = "YaqeenNotifications"

    const val CHANNEL_PERSISTENT = "yaqeen_persistent_v2"
    const val CHANNEL_PRE_PRAYER = "yaqeen_pre_prayer_voice"
    const val CHANNEL_ADHAN = "yaqeen_adhan"
    const val CHANNEL_SALAWAT = "yaqeen_salawat"
    const val CHANNEL_IQAMAH = "yaqeen_iqamah"
    const val CHANNEL_ADHKAR = "yaqeen_adhkar"

    private const val PERSISTENT_NOTIF_ID = 1001
    private const val PERSISTENT_REFRESH_REQUEST_CODE = 7003

    private var zoneShift = 0L

    private const val GREEN = 0xFF263044.toInt()
    private const val GOLD = 0xFFB49A78.toInt()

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

        manager.deleteNotificationChannel("yaqeen_persistent_prayer")

        val channels = listOf(
            NotificationChannel(
                CHANNEL_PERSISTENT,
                "Persistent Prayer Status",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Displays the next prayer and remaining time"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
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

        channels.forEach {
            manager.createNotificationChannel(it)
        }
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

        // إشعار «ذكر اليوم» الساعة 8 صباحًا
        val eight = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_MONTH, 1)
        }
        scheduleAlarm(context, 6010, eight.timeInMillis, PrayerAlarmReceiver.TYPE_DAILY_DHIKR, "", false, lang.code)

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
        val day = 86_400_000L
        val raw = System.currentTimeMillis() + schedule.remainingMillis - nextCal.timeInMillis
        val wrapped = Math.floorMod(raw + day / 2, day) - day / 2
        zoneShift = Math.round(wrapped / 900_000.0) * 900_000L
        nextCal.timeInMillis += zoneShift

        if (prefs.prePrayerVoiceEnabled) {
            val (trigger, label) =
                nextOffsetTrigger(schedule, -prefs.prePrayerMinutes)

            scheduleAlarm(
                context,
                2001,
                trigger,
                PrayerAlarmReceiver.TYPE_PRE_PRAYER_VOICE,
                label,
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
            // نحتفظ بموعد التذكير القادم حتى لا تؤجله كل مزامنة من جديد.
            val store = context.getSharedPreferences(
                "yaqeen_alarm_state",
                Context.MODE_PRIVATE
            )
            val now = System.currentTimeMillis()
            val interval = prefs.salawatIntervalMinutes * 60_000L
            val saved = store.getLong("next_salawat", 0L)
            val trigger =
                if (saved > now && saved - now <= interval) saved
                else now + interval
            store.edit().putLong("next_salawat", trigger).apply()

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
            val (trigger, label) =
                nextOffsetTrigger(schedule, prefs.iqamahDelayMinutes)

            scheduleAlarm(
                context,
                5001,
                trigger,
                PrayerAlarmReceiver.TYPE_IQAMAH,
                label,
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
            val (trigger, label) = nextOffsetTrigger(schedule, 20)

            scheduleAlarm(
                context,
                6002,
                trigger,
                PrayerAlarmReceiver.TYPE_ADHKAR_POST_PRAYER,
                label,
                prefs.fajrSpecialPhraseEnabled,
                lang.code
            )
        } else {
            cancelAlarm(context, 6002)
        }
    }

    // أقرب موعد قادم (وقت الصلاة + الإزاحة)، ويشمل الصلاة التي دخل وقتها قبل قليل.
    private fun nextOffsetTrigger(
        schedule: DailyPrayerSchedule,
        offsetMinutes: Int
    ): Pair<Long, String> {
        val now = System.currentTimeMillis()

        return schedule.slots
            .filter { it.id != "sunrise" }
            .map { slot ->
                val time = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, slot.hour)
                    set(Calendar.MINUTE, slot.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MINUTE, offsetMinutes)
                }
                var at = time.timeInMillis + zoneShift
                while (at <= now) at += 86_400_000L
                while (at > now + 86_400_000L) at -= 86_400_000L
                at to slot.label
            }
            .minBy { it.first }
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
            val manager = NotificationManagerCompat.from(context)

            if (!manager.areNotificationsEnabled()) {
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
                    Log.e(TAG, "Persistent channel is blocked")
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
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val arabic = lang == AppLanguage.AR
            val title = (if (arabic) "الصلاة التالية: " else "Next prayer: ") + prayerName
            val adhan = when {
                schedule.nextPrayer.id == "sunrise" -> if (arabic) "الوقت: " else "Time: "
                else -> if (arabic) "الأذان: " else "Adhan: "
            } + prayerTime
            // العداد يحدّثه النظام نفسه كل ثانية
            val base = SystemClock.elapsedRealtime() + remainingMillis

            fun views(layout: Int) = RemoteViews(context.packageName, layout).apply {
                setTextViewText(R.id.n_prayer, title)
                setTextViewText(R.id.n_adhan, adhan)
                setChronometer(R.id.n_timer, base, null, true)
                setChronometerCountDown(R.id.n_timer, true)
            }
            val big = views(R.layout.notification_prayer_persistent).apply {
                setTextViewText(R.id.n_day, day)
                setTextViewText(R.id.n_date, "$hijri  •  $greg")
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_PERSISTENT)
                .setSmallIcon(R.drawable.ic_stat_yaqeen)
                .setColor(GREEN)
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(views(R.layout.notification_prayer_small))
                .setCustomBigContentView(big)
                .setContentIntent(tapIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                // أندرويد 14 يسمح بسحب الإشعار، فنعيده مباشرة
                .setDeleteIntent(
                    PendingIntent.getBroadcast(
                        context,
                        7005,
                        Intent(context, PrayerScheduleRefreshReceiver::class.java)
                            .setAction(PrayerScheduleRefreshReceiver.ACTION_DAILY_REFRESH),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build()

            // تحديث دقيق عند دخول الوقت للانتقال إلى الصلاة التالية
            setAlarm(
                context,
                System.currentTimeMillis() + remainingMillis + 3_000L,
                PendingIntent.getBroadcast(
                    context,
                    7004,
                    Intent(context, PrayerScheduleRefreshReceiver::class.java)
                        .setAction(PrayerScheduleRefreshReceiver.ACTION_DAILY_REFRESH),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            manager.notify(PERSISTENT_NOTIF_ID, notification)
            PersistentPrayerService.show(context, PERSISTENT_NOTIF_ID, notification)

            Log.d(TAG, "Persistent notification posted successfully")

        } catch (e: SecurityException) {
            Log.e(TAG, "Notification security exception", e)
        } catch (e: Exception) {
            Log.e(TAG, "Persistent notification failed", e)
        }
    }

    private fun formatRemaining(millis: Long): String {
        val totalSeconds = millis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return String.format(
            java.util.Locale.getDefault(),
            "%02d:%02d:%02d",
            hours,
            minutes,
            seconds
        )
    }

    fun cancelPersistentNotification(context: Context) {
        PersistentPrayerService.stop(context)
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
            .setSmallIcon(R.drawable.ic_stat_yaqeen)
            .setColor(GREEN)
            .setLargeIcon(BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher_round))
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
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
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

        setAlarm(context, safeTime, pendingIntent)
    }

    fun setAlarm(context: Context, at: Long, intent: PendingIntent) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()) {
            // منبه النظام: أدق نوع ولا يؤجله توفير البطارية
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, open), intent)
        } else {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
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
