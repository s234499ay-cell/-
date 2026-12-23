package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.PreferencesRepository
import com.example.localization.getStrings
import com.example.util.IslamicCalendarAndPrayerCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.SimpleTimeZone

class PrayerScheduleRefreshReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_DAILY_REFRESH =
            "com.example.notifications.ACTION_DAILY_REFRESH"

        const val ACTION_PERSISTENT_CHECK =
            "com.example.notifications.ACTION_PERSISTENT_CHECK"

        private const val DAILY_REFRESH_REQUEST_CODE = 7001
        private const val PERSISTENT_CHECK_REQUEST_CODE = 7002

        private const val PERSISTENT_CHECK_INTERVAL =
            15 * 60 * 1000L
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = PreferencesRepository(appContext)

                val prefs = repository.notificationPrefsFlow.first()

                // جدولة الفحص القادم قبل تنفيذ بقية العمليات.
                if (prefs.persistentEnabled) {
                    schedulePersistentCheck(appContext)
                } else {
                    cancelPersistentCheck(appContext)
                }

                val city = repository.selectedCityFlow.first()
                val language = repository.languageFlow.first()

                val strings = getStrings(language)

                val schedule =
                    IslamicCalendarAndPrayerCalculator.calculateTodayPrayerSchedule(
                        latitude = city.latitude,
                        longitude = city.longitude,
                        timezoneHours = city.timezoneHours,
                        strings = strings
                    )

                NotificationScheduler.syncAllNotifications(
                    context = appContext,
                    prefs = prefs,
                    schedule = schedule,
                    lang = language,
                    strings = strings
                )

                scheduleNextRefresh(
                    context = appContext,
                    timezoneHours = city.timezoneHours
                )

            } catch (_: Exception) {
                // نحافظ على عمل التطبيق عند حدوث أي خطأ.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun scheduleNextRefresh(
        context: Context,
        timezoneHours: Double
    ) {
        val offsetMillis =
            (timezoneHours * 60 * 60 * 1000).toInt()

        val timezone = SimpleTimeZone(
            offsetMillis,
            "YaqeenSelectedCity"
        )

        val nextMidnight = Calendar.getInstance(timezone).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 10)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }

        val intent = Intent(
            context,
            PrayerScheduleRefreshReceiver::class.java
        ).apply {
            action = ACTION_DAILY_REFRESH
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                nextMidnight.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                nextMidnight.timeInMillis,
                pendingIntent
            )
        }
    }

    private fun schedulePersistentCheck(context: Context) {
        val intent = Intent(
            context,
            PrayerScheduleRefreshReceiver::class.java
        ).apply {
            action = ACTION_PERSISTENT_CHECK
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            PERSISTENT_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val triggerAt =
            System.currentTimeMillis() + PERSISTENT_CHECK_INTERVAL

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        } else {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    private fun cancelPersistentCheck(context: Context) {
        val intent = Intent(
            context,
            PrayerScheduleRefreshReceiver::class.java
        ).apply {
            action = ACTION_PERSISTENT_CHECK
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            PERSISTENT_CHECK_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or
                PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            val alarmManager =
                context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
