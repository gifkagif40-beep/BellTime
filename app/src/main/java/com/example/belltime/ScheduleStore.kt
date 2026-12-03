package com.example.belltime

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ScheduleStore {
    private const val PREFS = "belltime_schedule"
    private const val KEY = "lessons"

    fun load(context: Context): MutableList<Lesson> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val result = mutableListOf<Lesson>()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                result.add(Lesson(o.getInt("day"), o.getString("subject"), o.getString("start"), o.getString("end"), o.optString("room", "")))
            }
        } catch (_: Exception) {}
        return result
    }

    fun save(context: Context, lessons: List<Lesson>) {
        val array = JSONArray()
        lessons.forEach {
            array.put(JSONObject().put("day", it.day).put("subject", it.subject)
                .put("start", it.start).put("end", it.end).put("room", it.room))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}
