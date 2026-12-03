package com.example.belltime

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object ScheduleApi {
    const val BASE_URL = "https://belltime-api.gifkagif40.workers.dev"

    fun refresh(context: Context): MutableList<Lesson> {
        val connection = (URL("$BASE_URL/api/schedule").openConnection() as HttpURLConnection)
        connection.requestMethod = "GET"
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val array = root.optJSONArray("lessons") ?: return ScheduleStore.load(context)
            val lessons = mutableListOf<Lesson>()
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                lessons.add(Lesson(
                    item.getInt("day"), item.getString("subject"),
                    item.getString("start"), item.getString("end"),
                    item.optString("room", "")
                ))
            }
            ScheduleStore.save(context, lessons)
            context.getSharedPreferences("belltime_schedule", Context.MODE_PRIVATE).edit()
                .putString("updated_at", root.optString("updatedAt", "")).apply()
            return lessons
        } finally {
            connection.disconnect()
        }
    }
}
