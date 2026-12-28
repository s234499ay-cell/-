package com.example.notifications

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R

// خدمة أمامية تبقي إشعار الصلاة الدائم ظاهرًا
class PersistentPrayerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ready = latest
        val notification = ready ?: NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_yaqeen)
            .setContentTitle("يقين")
            .setOngoing(true)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(ID, notification)
            }
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        // بعد إعادة النظام تشغيل الخدمة نعيد بناء محتوى الإشعار
        if (ready == null) {
            sendBroadcast(
                Intent(this, PrayerScheduleRefreshReceiver::class.java)
                    .setAction(PrayerScheduleRefreshReceiver.ACTION_DAILY_REFRESH)
            )
        }
        return START_STICKY
    }

    companion object {
        private var latest: Notification? = null
        private var ID = 0
            get() = if (field == 0) 1001 else field
        private var CHANNEL = "yaqeen_persistent_v2"

        fun show(context: Context, id: Int, notification: Notification): Boolean {
            latest = notification
            ID = id
            return try {
                val intent = Intent(context, PersistentPrayerService::class.java)
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
                else context.startService(intent)
                true
            } catch (e: Exception) {
                false
            }
        }

        fun stop(context: Context) {
            latest = null
            context.stopService(Intent(context, PersistentPrayerService::class.java))
        }
    }
}
