package com.example.belltime

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var listView: TextView
    private lateinit var statusView: TextView
    private val days = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        listView = findViewById(R.id.schedule_list)
        statusView = findViewById(R.id.schedule_status)
        findViewById<Button>(R.id.refresh_button).setOnClickListener { refreshSchedule(true) }
        showLessons(ScheduleStore.load(this))
        refreshSchedule(false)
    }

    private fun refreshSchedule(showToast: Boolean) {
        statusView.text = "Синхронизация с общей базой…"
        executor.execute {
            try {
                val lessons = ScheduleApi.refresh(this)
                runOnUiThread {
                    showLessons(lessons)
                    val updated = getSharedPreferences("belltime_schedule", MODE_PRIVATE).getString("updated_at", "")
                    statusView.text = if (lessons.isEmpty()) "Администратор ещё не загрузил расписание" else "Обновлено: ${updated ?: "только что"}"
                    updateWidgets()
                    if (showToast) Toast.makeText(this, "Расписание обновлено", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    statusView.text = "Нет соединения. Показана последняя сохранённая версия."
                    showLessons(ScheduleStore.load(this))
                    if (showToast) Toast.makeText(this, "Не удалось обновить расписание", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showLessons(lessons: List<Lesson>) {
        listView.text = if (lessons.isEmpty()) "Пока расписание 8А не опубликовано." else "РАСПИСАНИЕ · 8А\n\n" + days.mapIndexed { index, day ->
            val dayLessons = lessons.filter { it.day == index + 1 }.sortedBy { it.start }
            if (dayLessons.isEmpty()) "${day.uppercase()}\nНет уроков" else "${day.uppercase()}\n" + dayLessons.mapIndexed { i, l -> "${i + 1}. ${l.start}–${l.end}  ${l.subject}" + if (l.room.isNotBlank()) "  ·  каб. ${l.room}" else "" }.joinToString("\n")
        }.joinToString("\n\n")
    }

    private fun updateWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(ComponentName(this, ScheduleWidget::class.java))
        ids.forEach { ScheduleWidget.update(this, manager, it) }
    }
}
