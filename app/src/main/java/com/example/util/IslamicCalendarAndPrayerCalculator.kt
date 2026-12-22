package com.example.util

import android.os.Build
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.localization.YaqeenStrings
import com.example.model.AppLanguage
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.TimeZone
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PrayerTimeSlot(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int
) {
    val totalMinutes: Int
        get() = hour * 60 + minute

    fun formatted(lang: AppLanguage = AppLanguage.AR): String {
        val hour12 = when (val value = hour % 12) {
            0 -> 12
            else -> value
        }

        val period = if (
            lang == AppLanguage.AR || lang == AppLanguage.UR
        ) {
            if (hour < 12) "ص" else "م"
        } else {
            if (hour < 12) "AM" else "PM"
        }

        return String.format(
            Locale.US,
            "%d:%02d %s",
            hour12,
            minute,
            period
        )
    }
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

        val monthName = if (
            lang == AppLanguage.AR || lang == AppLanguage.UR
        ) {
            hijriMonthsAr.getOrElse(monthIndex) { "" }
        } else {
            hijriMonthsEn.getOrElse(monthIndex) { "" }
        }

        val era = if (
            lang == AppLanguage.AR || lang == AppLanguage.UR
        ) "هـ" else "AH"

        return "$day $monthName $year $era"
    }

    private fun getHijriComponents(): Triple<Int, Int, Int> {
        val calendar = Calendar.getInstance()

        return getHijriComponents(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH) + 1,
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun getHijriComponents(
        year: Int,
        month: Int,
        day: Int
    ): Triple<Int, Int, Int> {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hijrah = HijrahDate.from(
                LocalDate.of(year, month, day)
            )

            val hijriDay = hijrah.get(ChronoField.DAY_OF_MONTH)
            val hijriMonth = hijrah.get(ChronoField.MONTH_OF_YEAR) - 1
            val hijriYear = hijrah.get(ChronoField.YEAR)

            return Triple(
                hijriDay,
                hijriMonth.coerceIn(0, 11),
                hijriYear
            )
        }

        // Kuwaiti fallback for API 24-25
        val jd = gregorianToJulian(year, month, day)

        val l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        val l2 = l - 10631 * n + 354

        val j = ((10985 - l2) / 5316) *
            ((50 * l2) / 17719) +
            (l2 / 5670) * ((43 * l2) / 15238)

        val l3 = l2 -
            ((30 - j) / 15) * ((17719 * j) / 50) -
            (j / 16) * ((15238 * j) / 43) + 29

        val hijriMonth = (24 * l3) / 709
        val hijriDay = l3 - (709 * hijriMonth) / 24
        val hijriYear = 30 * n + j - 30

        return Triple(
            hijriDay,
            (hijriMonth - 1).coerceIn(0, 11),
            hijriYear
        )
    }

    private fun gregorianToJulian(
        year: Int,
        month: Int,
        day: Int
    ): Int {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3

        return day +
            (153 * m + 2) / 5 +
            365 * y +
            y / 4 -
            y / 100 +
            y / 400 -
            32045
    }

    fun getGregorianDateFormatted(lang: AppLanguage): String {
        val locale = Locale.forLanguageTag(lang.code)
        val sdf = java.text.SimpleDateFormat("d MMMM yyyy", locale)
        return sdf.format(Calendar.getInstance().time)
    }

    fun getDayName(lang: AppLanguage): String {
        val locale = Locale.forLanguageTag(lang.code)
        val sdf = java.text.SimpleDateFormat("EEEE", locale)
        return sdf.format(Calendar.getInstance().time)
    }

    fun calculateQiblaBearing(
        latitude: Double,
        longitude: Double
    ): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLon = lon2 - lon1

        val y = sin(dLon) * cos(lat2)

        val x = cos(lat1) * sin(lat2) -
            sin(lat1) * cos(lat2) * cos(dLon)

        val bearing = Math.toDegrees(atan2(y, x))

        return (bearing + 360.0) % 360.0
    }

    fun calculateDistanceToKaabaKm(
        latitude: Double,
        longitude: Double
    ): Double {
        val earthRadius = 6371.0

        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latitude)) *
            cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)

        val c = 2 * atan2(
            sqrt(a),
            sqrt(1 - a)
        )

        return earthRadius * c
    }

    fun getGeographicDirectionLabel(
        bearing: Double,
        strings: YaqeenStrings
    ): String {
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

        val cityTimeZone = createCityTimeZone(timezoneHours)
        val now = System.currentTimeMillis()

        val cityCalendar = Calendar.getInstance(cityTimeZone)

        val todayTimes = calculatePrayerTimes(
            latitude = latitude,
            longitude = longitude,
            calendar = cityCalendar
        )

        val slots = createSlots(
            prayerTimes = todayTimes,
            strings = strings,
            timeZone = cityTimeZone
        )

        val prayerCandidates = listOf(
            slots.first { it.id == "fajr" } to todayTimes.fajr,
            slots.first { it.id == "dhuhr" } to todayTimes.dhuhr,
            slots.first { it.id == "asr" } to todayTimes.asr,
            slots.first { it.id == "maghrib" } to todayTimes.maghrib,
            slots.first { it.id == "isha" } to todayTimes.isha
        )

        val nextToday = prayerCandidates.firstOrNull {
            it.second.time > now
        }

        val nextPrayer: PrayerTimeSlot
        val nextPrayerMillis: Long

        if (nextToday != null) {
            nextPrayer = nextToday.first
            nextPrayerMillis = nextToday.second.time
        } else {
            val tomorrowCalendar = cityCalendar.clone() as Calendar
            tomorrowCalendar.add(Calendar.DAY_OF_YEAR, 1)

            val tomorrowTimes = calculatePrayerTimes(
                latitude = latitude,
                longitude = longitude,
                calendar = tomorrowCalendar
            )

            nextPrayer = createSlot(
                id = "fajr",
                label = strings.prayersFajr,
                date = tomorrowTimes.fajr,
                timeZone = cityTimeZone
            )

            nextPrayerMillis = tomorrowTimes.fajr.time
        }

        val remainingMillis = (nextPrayerMillis - now).coerceAtLeast(0L)

        val remainingMinutes = (
            (remainingMillis + 59_999L) / 60_000L
        ).toInt()

        return DailyPrayerSchedule(
            slots = slots,
            nextPrayer = nextPrayer,
            remainingMinutes = remainingMinutes
        )
    }

    private fun calculatePrayerTimes(
        latitude: Double,
        longitude: Double,
        calendar: Calendar
    ): PrayerTimes {

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val coordinates = Coordinates(latitude, longitude)
        val dateComponents = DateComponents(year, month, day)

        val params = CalculationMethod.UMM_AL_QURA.getParameters()

        // Standard Asr calculation.
        params.madhab = Madhab.SHAFI

        // Umm Al-Qura: add 30 minutes to Isha during Ramadan.
        if (isRamadan(year, month, day)) {
            params.adjustments.isha = 30
        }

        return PrayerTimes(
            coordinates,
            dateComponents,
            params
        )
    }

    private fun isRamadan(
        year: Int,
        month: Int,
        day: Int
    ): Boolean {
        return try {
            val hijriComponents = getHijriComponents(
                year,
                month,
                day
            )

            hijriComponents.second == 8
        } catch (_: Exception) {
            false
        }
    }

    private fun createSlots(
        prayerTimes: PrayerTimes,
        strings: YaqeenStrings,
        timeZone: TimeZone
    ): List<PrayerTimeSlot> {
        return listOf(
            createSlot("fajr", strings.prayersFajr, prayerTimes.fajr, timeZone),
            createSlot("sunrise", strings.prayersSunrise, prayerTimes.sunrise, timeZone),
            createSlot("dhuhr", strings.prayersDhuhr, prayerTimes.dhuhr, timeZone),
            createSlot("asr", strings.prayersAsr, prayerTimes.asr, timeZone),
            createSlot("maghrib", strings.prayersMaghrib, prayerTimes.maghrib, timeZone),
            createSlot("isha", strings.prayersIsha, prayerTimes.isha, timeZone)
        )
    }

    private fun createSlot(
        id: String,
        label: String,
        date: Date,
        timeZone: TimeZone
    ): PrayerTimeSlot {
        val calendar = Calendar.getInstance(timeZone)
        calendar.time = date

        return PrayerTimeSlot(
            id = id,
            label = label,
            hour = calendar.get(Calendar.HOUR_OF_DAY),
            minute = calendar.get(Calendar.MINUTE)
        )
    }

    private fun createCityTimeZone(
        timezoneHours: Double
    ): TimeZone {
        val safeOffset = timezoneHours.coerceIn(-12.0, 14.0)
        val offsetMillis = (safeOffset * 3_600_000.0).roundToInt()

        return SimpleTimeZone(
            offsetMillis,
            "YaqeenSelectedCity"
        )
    }
}
