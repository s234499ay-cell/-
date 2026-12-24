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
    val quarters: List<QuranMarker>
)

object QuranMetadataRepository {

    private const val FILE_NAME = "quran/quran-data.xml"

    fun load(context: Context): QuranMetadata {
        val parser = Xml.newPullParser()

        context.assets.open(FILE_NAME).use { input ->
            parser.setInput(input, "UTF-8")

            val surahs = mutableListOf<QuranSurahMetadata>()
            val ayahs = mutableListOf<QuranAyahMetadata>()
            val pages = mutableListOf<QuranMarker>()
            val juz = mutableListOf<QuranMarker>()
            val quarters = mutableListOf<QuranMarker>()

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

                        "aya" -> {
                            ayahs.add(
                                QuranAyahMetadata(
                                    surahNumber = parser.getAttributeValue(
                                        null, "sura"
                                    ).toInt(),
                                    ayahNumber = parser.getAttributeValue(
                                        null, "aya"
                                    ).toInt(),
                                    page = parser.getAttributeValue(
                                        null, "page"
                                    ).toInt(),
                                    juz = parser.getAttributeValue(
                                        null, "juz"
                                    ).toInt(),
                                    manzil = parser.getAttributeValue(
                                        null, "manzil"
                                    ).toInt(),
                                    ruku = parser.getAttributeValue(
                                        null, "ruku"
                                    ).toInt(),
                                    hizbQuarter = parser.getAttributeValue(
                                        null, "hizbquarter"
                                    ).toInt()
                                )
                            )
                        }

                        "page" -> {
                            pages.add(readMarker(parser))
                        }

                        "juz" -> {
                            juz.add(readMarker(parser))
                        }

                        "quarter" -> {
                            quarters.add(readMarker(parser))
                        }
                    }
                }

                event = parser.next()
            }

            if (surahs.size != 114) {
                error("عدد السور في ملف الفهرسة غير صحيح")
            }

            if (ayahs.size != 6236) {
                error("عدد الآيات في ملف الفهرسة غير صحيح")
            }

            if (pages.size != 604) {
                error("عدد الصفحات في ملف الفهرسة غير صحيح")
            }

            if (juz.size != 30) {
                error("عدد الأجزاء في ملف الفهرسة غير صحيح")
            }

            if (quarters.size != 240) {
                error("عدد الأرباع في ملف الفهرسة غير صحيح")
            }

            return QuranMetadata(
                surahs = surahs,
                ayahs = ayahs,
                pages = pages,
                juz = juz,
                quarters = quarters
            )
        }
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
}
