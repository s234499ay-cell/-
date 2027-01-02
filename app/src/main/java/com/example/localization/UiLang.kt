package com.example.localization

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** ترجمة نصوص الواجهة من assets/i18n.json، والمفتاح هو النص العربي */
object UiLang {
    var code by mutableStateOf("ar")
    private var table: JSONObject? = null
    private val order = listOf("en", "fr", "tr", "id", "ur")

    fun use(context: Context, language: String) {
        if (table == null) table = runCatching {
            JSONObject(context.assets.open("i18n.json").bufferedReader().use { it.readText() })
        }.getOrNull()
        if (code != language) code = language
    }

    fun get(ar: String): String {
        val i = order.indexOf(code.lowercase())
        if (i < 0) return ar
        return table?.optJSONArray(ar)?.optString(i)?.takeIf { it.isNotBlank() } ?: ar
    }
}

fun tr(ar: String): String = UiLang.get(ar)
