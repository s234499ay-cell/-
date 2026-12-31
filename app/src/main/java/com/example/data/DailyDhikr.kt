package com.example.data

import android.content.Context
import org.json.JSONArray
import java.util.TimeZone

// مئة ذكر، يتغير الذكر عند منتصف الليل بتوقيت الجوال
object DailyDhikr {
    fun today(context: Context): Pair<String, String> {
        val list = JSONArray(context.assets.open("daily_adhkar.json").bufferedReader().use { it.readText() })
        val now = System.currentTimeMillis()
        val day = (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
        val item = list.getJSONObject((day % list.length()).toInt())
        return item.getString("text") to item.getString("source")
    }
}
