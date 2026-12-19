package com.example.util

import android.os.Build
import com.example.localization.YaqeenStrings
import com.example.model.AppLanguage
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class PrayerTimeSlot(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int
) {
    val totalMinutes: Int get() = hour * 60 + minute
    fun formatted(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

data class DailyPrayerSchedule(
    val slots: List<PrayerTimeSlot>,
    val nextPrayer: PrayerTimeSlot,
    val remainingMinutes: Int
)

object IslamicCalendarAndPrayerCalculator {

    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    private val hijriMonthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val hijriMonthsEn = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun getHijriDateFormatted(lang: AppLanguage): String {
        val (day, monthIndex, year) = getHijriComponents()
        val monthName = if (lang == AppLanguage.AR || lang == AppLanguage.UR) {
            hijriMonthsAr.getOrElse(monthIndex) { "" }
        } else {
            hijriMonthsEn.getOrElse(monthIndex) { "" }
        }
        val era = if (lang == AppLanguage.AR || lang == AppLanguage.UR) "هـ" else "AH"
        return "$day $monthName $year $era"
    }

    private fun getHijriComponents(): Triple<Int, Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hijrah = HijrahDate.now()
            val d = hijrah.get(ChronoField.DAY_OF_MONTH)
            val m = hijrah.get(ChronoField.MONTH_OF_YEAR) - 1
            val y = hijrah.get(ChronoField.YEAR)
            return Triple(d, m.coerceIn(0, 11), y)
        }
        // Fallback Kuwaiti algorithm for API 24-25
        val cal = Calendar.getInstance()
        val jd = gregorianToJulian(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
        val l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354
        val j = ((10985 - l2) / 5316) * ((50 * l2) / 17719) + (l2 / 5670) * ((43 * l2) / 15238)
        val l3 = l2 - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l3) / 709
        val day = l3 - (709 * month) / 24
        val year = 30 * n + j - 30
        return Triple(day, (month - 1).coerceIn(0, 11), year)
    }

    private fun gregorianToJulian(year: Int, month: Int, day: Int): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun getGregorianDateFormatted(lang: AppLanguage): String {
        val locale = Locale.forLanguageTag(lang.code)
        val sdf = SimpleDateFormat("d MMMM yyyy", locale)
        return sdf.format(Calendar.getInstance().time)
    }

    fun getDayName(lang: AppLanguage): String {
        val locale = Locale.forLanguageTag(lang.code)
        val sdf = SimpleDateFormat("EEEE", locale)
        return sdf.format(Calendar.getInstance().time)
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun getGeographicDirectionLabel(bearing: Double, strings: YaqeenStrings): String {
        val normalized = ((bearing % 360.0) + 360.0) % 360.0
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return when (index) {
            0 -> strings.dirNorth
            1 -> strings.dirNorthEast
            2 -> strings.dirEast
            3 -> strings.dirSouthEast
            4 -> strings.dirSouth
            5 -> strings.dirSouthWest
            6 -> strings.dirWest
            else -> strings.dirNorthWest
        }
    }

    fun calculateTodayPrayerSchedule(
        latitude: Double,
        longitude: Double,
        timezoneHours: Double,
        strings: YaqeenStrings
    ): DailyPrayerSchedule {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val jd = julianDay(year, month, day) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        val dhuhrHours = fixHour(12.0 + timezoneHours - longitude / 15.0 - eqTime)
        val sunriseHours = dhuhrHours - sunAngleTime(0.833, latitude, decl)
        val sunsetHours = dhuhrHours + sunAngleTime(0.833, latitude, decl)
        val fajrHours = dhuhrHours - sunAngleTime(18.5, latitude, decl)
        val ishaHours = dhuhrHours + sunAngleTime(17.0, latitude, decl)
        val asrAngle = -atanDeg(1.0 / (1.0 + tan(Math.toRadians(abs(latitude - decl)))))
        val asrHours = dhuhrHours + sunAngleTime(-asrAngle, latitude, decl)

        val slots = listOf(
            hoursToSlot("fajr", strings.prayersFajr, fajrHours),
            hoursToSlot("sunrise", strings.prayersSunrise, sunriseHours),
            hoursToSlot("dhuhr", strings.prayersDhuhr, dhuhrHours),
            hoursToSlot("asr", strings.prayersAsr, asrHours),
            hoursToSlot("maghrib", strings.prayersMaghrib, sunsetHours),
            hoursToSlot("isha", strings.prayersIsha, ishaHours)
        )

        val fardSlots = slots.filter { it.id != "sunrise" }
        val next = fardSlots.firstOrNull { it.totalMinutes > nowMinutes } ?: fardSlots.first()
        val remaining = if (next.totalMinutes > nowMinutes) {
            next.totalMinutes - nowMinutes
        } else {
            (24 * 60 - nowMinutes) + next.totalMinutes
        }
        return DailyPrayerSchedule(slots = slots, nextPrayer = next, remainingMinutes = remaining)
    }

    private fun sunAngleTime(angle: Double, lat: Double, decl: Double): Double {
        val num = -sinDeg(angle) - sinDeg(lat) * sinDeg(decl)
        val den = cosDeg(lat) * cosDeg(decl)
        val cosVal = (num / den).coerceIn(-0.9999, 0.9999)
        return Math.toDegrees(acos(cosVal)) / 15.0
    }

    private fun hoursToSlot(id: String, label: String, hours: Double): PrayerTimeSlot {
        val fixed = fixHour(hours + 0.5 / 60.0)
        val h = floor(fixed).toInt().coerceIn(0, 23)
        val m = floor((fixed - h) * 60.0).toInt().coerceIn(0, 59)
        return PrayerTimeSlot(id = id, label = label, hour = h, minute = m)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
    private fun sinDeg(d: Double): Double = sin(Math.toRadians(d))
    private fun cosDeg(d: Double): Double = cos(Math.toRadians(d))
    private fun asinDeg(x: Double): Double = Math.toDegrees(asin(x.coerceIn(-1.0, 1.0)))
    private fun atanDeg(x: Double): Double = Math.toDegrees(kotlin.math.atan(x))
    private fun atan2Deg(y: Double, x: Double): Double = Math.toDegrees(atan2(y, x))
}
