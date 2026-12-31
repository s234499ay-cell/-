
package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class PrayerAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_TYPE = "notif_type"
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_FAJR_PHRASE = "fajr_phrase"
        const val EXTRA_LANG_CODE = "lang_code"

        const val TYPE_DAILY_DHIKR = "daily_dhikr"
        const val TYPE_PERSISTENT_REFRESH = "persistent_refresh"
        const val TYPE_PRE_PRAYER_VOICE = "pre_prayer_voice"
        const val TYPE_ADHAN = "adhan"
        const val TYPE_SALAWAT = "salawat"
        const val TYPE_IQAMAH = "iqamah"
        const val TYPE_ADHKAR_ME = "adhkar_me"
        const val TYPE_ADHKAR_POST_PRAYER = "adhkar_post_prayer"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(EXTRA_TYPE) ?: return
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: ""
        val fajrPhrase = intent.getBooleanExtra(EXTRA_FAJR_PHRASE, true)
        val langCode = intent.getStringExtra(EXTRA_LANG_CODE) ?: "ar"

        // بعد أي تنبيه نعيد الجدولة حتى يُضبط التنبيه التالي.
        if (type != TYPE_PERSISTENT_REFRESH) {
            context.sendBroadcast(
                Intent(context, PrayerScheduleRefreshReceiver::class.java).apply {
                    action = PrayerScheduleRefreshReceiver.ACTION_DAILY_REFRESH
                }
            )
        }

        when (type) {
            TYPE_DAILY_DHIKR -> {
                val (text, source) = com.example.data.DailyDhikr.today(context)
                NotificationScheduler.showAlertNotification(
                    context, NotificationScheduler.CHANNEL_ADHKAR, 2010, "ذكر اليوم", "$text\n$source"
                )
            }

            TYPE_PERSISTENT_REFRESH -> {
                val refreshIntent = Intent(
                    context,
                    PrayerScheduleRefreshReceiver::class.java
                ).apply {
                    action =
                        PrayerScheduleRefreshReceiver.ACTION_PERSISTENT_CHECK
                }

                context.sendBroadcast(refreshIntent)
            }

            TYPE_PRE_PRAYER_VOICE -> {
                val title = if (langCode == "ar") {
                    "اقترب وقت صلاة $prayerName"
                } else {
                    "Approaching $prayerName Prayer"
                }

                val body = if (langCode == "ar") {
                    "استعد للصلاة — تبقى دقائق معدودة"
                } else {
                    "Prepare for prayer"
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_PRE_PRAYER,
                    notifId = 2001,
                    title = title,
                    body = body
                )

                speakText(context, title, langCode)
            }

            TYPE_ADHAN -> {
                val isFajr = prayerName.contains("فجر") ||
                    prayerName.equals("Fajr", ignoreCase = true)

                val title = if (langCode == "ar") {
                    "حان الآن موعد صلاة $prayerName"
                } else {
                    "Time for $prayerName Prayer"
                }

                val body = if (isFajr && fajrPhrase) {
                    if (langCode == "ar") {
                        "حي على الصلاة — الصلاة خير من النوم"
                    } else {
                        "Prayer is better than sleep"
                    }
                } else {
                    if (langCode == "ar") {
                        "الله أكبر، حي على الصلاة"
                    } else {
                        "Allahu Akbar — Come to prayer"
                    }
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_ADHAN,
                    notifId = 3001,
                    title = title,
                    body = body
                )

                try {
                    val uri = RingtoneManager.getDefaultUri(
                        RingtoneManager.TYPE_NOTIFICATION
                    )
                    RingtoneManager.getRingtone(context, uri)?.play()
                } catch (_: Exception) {
                }
            }

            TYPE_SALAWAT -> {
                val title = if (langCode == "ar") {
                    "الصلاة على النبي ﷺ"
                } else {
                    "Salawat Reminder ﷺ"
                }

                val body = if (langCode == "ar") {
                    "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
                } else {
                    "O Allah, send peace and blessings upon Prophet Muhammad ﷺ"
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_SALAWAT,
                    notifId = 4001,
                    title = title,
                    body = body
                )
            }

            TYPE_IQAMAH -> {
                val title = if (langCode == "ar") {
                    "تذكير بالإقامة — $prayerName"
                } else {
                    "Iqamah Reminder — $prayerName"
                }

                val body = if (langCode == "ar") {
                    "أقم الصلاة يرحمك الله"
                } else {
                    "Time for Iqamah"
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_IQAMAH,
                    notifId = 5001,
                    title = title,
                    body = body
                )
            }

            TYPE_ADHKAR_ME -> {
                val title = if (langCode == "ar") {
                    "تذكير أذكار الصباح والمساء"
                } else {
                    "Morning & Evening Adhkar"
                }

                val body = if (langCode == "ar") {
                    "لا تنسَ وردك اليومي من الأذكار في يقين"
                } else {
                    "Remember your daily Adhkar in Yaqeen"
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_ADHKAR,
                    notifId = 6001,
                    title = title,
                    body = body
                )
            }

            TYPE_ADHKAR_POST_PRAYER -> {
                val title = if (langCode == "ar") {
                    "أذكار ما بعد الصلاة المفروضة"
                } else {
                    "Post-Prayer Adhkar"
                }

                val body = if (langCode == "ar") {
                    "مضت 20 دقيقة على الأذان — لا تنسَ أذكار الصلاة"
                } else {
                    "20 minutes since Adhan — remember post-prayer Adhkar"
                }

                NotificationScheduler.showAlertNotification(
                    context = context,
                    channelId = NotificationScheduler.CHANNEL_ADHKAR,
                    notifId = 6002,
                    title = title,
                    body = body
                )
            }
        }
    }

    private fun speakText(
        context: Context,
        text: String,
        langCode: String
    ) {
        var tts: TextToSpeech? = null

        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech

                val result = engine.setLanguage(
                    Locale.forLanguageTag(langCode)
                )

                if (result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.speak(
                        text,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "yaqeen_voice_alert"
                    )
                }
            }
        }
    }
}
