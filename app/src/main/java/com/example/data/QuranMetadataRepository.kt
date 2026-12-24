package com.example.data

import android.content.Context
import android.util.Xml
import org.xmlpull.v1.XmlPullParser

data class QuranSurahMetadata(
    val number: Int,
    val name: String,
    val ayahCount: Int,
    val startAyah: Int,
    val revelationType: String
)

data class QuranAyahMetadata(
    val surahNumber: Int,
    val ayahNumber: Int,
    val page: Int,
    val juz: Int,
    val manzil: Int,
    val ruku: Int,
    val hizbQuarter: Int
)

data class QuranMarker(
    val number: Int,
    val surahNumber: Int,
    val ayahNumber: Int
)

data class QuranMetadata(
    val surahs: List<QuranSurahMetadata>,
    val ayahs: List<QuranAyahMetadata>,
    val pages: List<QuranMarker>,
    val juz: List<QuranMarker>,
    val quarters: List<QuranMarker>,
    val manzils: List<QuranMarker>,
    val rukus: List<QuranMarker>
)

object QuranMetadataRepository {

    private const val FILE_NAME = "quran/quran-data.xml"

    fun load(context: Context): QuranMetadata {

        val surahs = mutableListOf<QuranSurahMetadata>()
        val pages = mutableListOf<QuranMarker>()
        val juz = mutableListOf<QuranMarker>()
        val quarters = mutableListOf<QuranMarker>()
        val manzils = mutableListOf<QuranMarker>()
        val rukus = mutableListOf<QuranMarker>()

        val parser = Xml.newPullParser()

        context.assets.open(FILE_NAME).use { input ->

            parser.setInput(input, "UTF-8")

            var event = parser.eventType

            while (event != XmlPullParser.END_DOCUMENT) {

                if (event == XmlPullParser.START_TAG) {

                    when (parser.name) {

                        "sura" -> {
                            surahs.add(
                                QuranSurahMetadata(
                                    number = parser.getAttributeValue(
                                        null, "index"
                                    ).toInt(),
                                    name = parser.getAttributeValue(
                                        null, "name"
                                    ) ?: "",
                                    ayahCount = parser.getAttributeValue(
                                        null, "ayas"
                                    ).toInt(),
                                    startAyah = parser.getAttributeValue(
                                        null, "start"
                                    ).toInt(),
                                    revelationType = parser.getAttributeValue(
                                        null, "type"
                                    ) ?: ""
                                )
                            )
                        }

                        "page" -> pages.add(readMarker(parser))
                        "juz" -> juz.add(readMarker(parser))
                        "quarter" -> quarters.add(readMarker(parser))
                        "manzil" -> manzils.add(readMarker(parser))
                        "ruku" -> rukus.add(readMarker(parser))
                    }
                }

                event = parser.next()
            }
        }

        val orderedSurahs = surahs.sortedBy { it.number }

        if (orderedSurahs.size != 114) {
            error("عدد السور في ملف الفهرسة غير صحيح")
        }

        val totalAyahs = orderedSurahs.sumOf { it.ayahCount }

        if (totalAyahs != 6236) {
            error("مجموع الآيات في بيانات السور غير صحيح: $totalAyahs")
        }

        if (pages.size != 604) {
            error("عدد الصفحات في ملف الفهرسة غير صحيح: ${pages.size}")
        }

        if (juz.size != 30) {
            error("عدد الأجزاء في ملف الفهرسة غير صحيح: ${juz.size}")
        }

        if (quarters.size != 240) {
            error("عدد الأرباع في ملف الفهرسة غير صحيح: ${quarters.size}")
        }

        if (manzils.size != 7) {
            error("عدد المنازل في ملف الفهرسة غير صحيح: ${manzils.size}")
        }

        if (rukus.size != 556) {
            error("عدد الركوعات في ملف الفهرسة غير صحيح: ${rukus.size}")
        }

        val surahStarts = orderedSurahs.associate {
            it.number to it.startAyah
        }

        val orderedPages = pages.sortedBy {
            globalPosition(it, surahStarts)
        }

        val orderedJuz = juz.sortedBy {
            globalPosition(it, surahStarts)
        }

        val orderedQuarters = quarters.sortedBy {
            globalPosition(it, surahStarts)
        }

        val orderedManzils = manzils.sortedBy {
            globalPosition(it, surahStarts)
        }

        val orderedRukus = rukus.sortedBy {
            globalPosition(it, surahStarts)
        }

        val ayahMetadata = mutableListOf<QuranAyahMetadata>()

        for (surah in orderedSurahs) {

            for (ayahNumber in 1..surah.ayahCount) {

                val position = surah.startAyah + ayahNumber - 1

                ayahMetadata.add(
                    QuranAyahMetadata(
                        surahNumber = surah.number,
                        ayahNumber = ayahNumber,
                        page = markerAt(
                            orderedPages, position, surahStarts
                        ),
                        juz = markerAt(
                            orderedJuz, position, surahStarts
                        ),
                        manzil = markerAt(
                            orderedManzils, position, surahStarts
                        ),
                        ruku = markerAt(
                            orderedRukus, position, surahStarts
                        ),
                        hizbQuarter = markerAt(
                            orderedQuarters, position, surahStarts
                        )
                    )
                )
            }
        }

        if (ayahMetadata.size != 6236) {
            error("تعذر إنشاء بيانات الآيات كاملة")
        }

        return QuranMetadata(
            surahs = orderedSurahs,
            ayahs = ayahMetadata,
            pages = orderedPages,
            juz = orderedJuz,
            quarters = orderedQuarters,
            manzils = orderedManzils,
            rukus = orderedRukus
        )
    }

    private fun readMarker(
        parser: XmlPullParser
    ): QuranMarker {
        return QuranMarker(
            number = parser.getAttributeValue(
                null, "index"
            ).toInt(),
            surahNumber = parser.getAttributeValue(
                null, "sura"
            ).toInt(),
            ayahNumber = parser.getAttributeValue(
                null, "aya"
            ).toInt()
        )
    }

    private fun globalPosition(
        marker: QuranMarker,
        starts: Map<Int, Int>
    ): Int {
        val start = starts[marker.surahNumber]
            ?: error("سورة غير موجودة في بيانات الفهرسة")

        return start + marker.ayahNumber - 1
    }

    private fun markerAt(
        markers: List<QuranMarker>,
        position: Int,
        starts: Map<Int, Int>
    ): Int {

        var activeNumber = 0

        for (marker in markers) {

            val markerPosition = globalPosition(marker, starts)

            if (markerPosition > position) break

            activeNumber = marker.number
        }

        if (activeNumber == 0) {
            error("علامة الفهرسة مفقودة عند الموضع $position")
        }

        return activeNumber
    }
}
