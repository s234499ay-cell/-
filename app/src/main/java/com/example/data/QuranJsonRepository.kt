package com.example.data

import android.content.Context
import org.json.JSONObject

data class QuranJsonAyah(
    val number: Int,
    val text: String
)

data class QuranJsonSurah(
    val number: Int,
    val nameUthmani: String,
    val ayahCount: Int,
    val basmala: String,
    val ayahs: List<QuranJsonAyah>
)

object QuranJsonRepository {

    private const val FILE_NAME =
        "quran/yaqeen_quran_hafs_v30.json"

    fun load(context: Context): List<QuranJsonSurah> {

        val jsonText = context.assets
            .open(FILE_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(jsonText)
        val surahsArray = root.getJSONArray("surahs")

        val surahs = mutableListOf<QuranJsonSurah>()

        for (i in 0 until surahsArray.length()) {

            val surahObject = surahsArray.getJSONObject(i)
            val ayahsArray = surahObject.getJSONArray("ayahs")

            val ayahs = mutableListOf<QuranJsonAyah>()

            for (j in 0 until ayahsArray.length()) {

                val ayahObject = ayahsArray.getJSONObject(j)

                ayahs.add(
                    QuranJsonAyah(
                        number = ayahObject.getInt("number"),
                        text = ayahObject.getString("text")
                    )
                )
            }

            surahs.add(
                QuranJsonSurah(
                    number = surahObject.getInt("number"),
                    nameUthmani = surahObject.getString("nameUthmani"),
                    ayahCount = surahObject.getInt("ayahCount"),
                    basmala = surahObject.optString("basmala", ""),
                    ayahs = ayahs
                )
            )
        }

        if (surahs.size != 114) {
            throw IllegalStateException(
                "عدد سور القرآن غير صحيح: ${surahs.size}"
            )
        }

        return surahs
    }
}
