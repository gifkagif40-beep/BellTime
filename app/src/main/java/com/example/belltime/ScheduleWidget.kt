package com.example.belltime

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Executors

class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        scheduleNext(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
            ids.forEach { update(context, manager, it) }
            scheduleNext(context)
        }
    }

    companion object {
        private const val ACTION_UPDATE = "com.example.belltime.UPDATE_WIDGET"
        private val dayNames = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
        private val fmt = DateTimeFormatter.ofPattern("HH:mm")
        private val executor = Executors.newSingleThreadExecutor()

        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            executor.execute {
                try { ScheduleApi.refresh(context) } catch (_: Exception) { }
                val lessons = ScheduleStore.load(context)
                val views = RemoteViews(context.packageName, R.layout.widget_schedule)
                val today = LocalDate.now().dayOfWeek.value
                val now = LocalTime.now()
                val todays = lessons.filter { it.day == today }.sortedBy { LocalTime.parse(it.start, fmt) }
                views.setTextViewText(R.id.widget_day, dayNames[today - 1].uppercase())
                val current = todays.firstOrNull { !now.isBefore(LocalTime.parse(it.start, fmt)) && now.isBefore(LocalTime.parse(it.end, fmt)) }
                val next = todays.firstOrNull { now.isBefore(LocalTime.parse(it.start, fmt)) }
                when {
                    current != null -> {
                        val end = LocalTime.parse(current.end, fmt)
                        val duration = java.time.Duration.between(now, end)
                        val mins = duration.toMinutes().coerceAtLeast(0)
                        views.setTextViewText(R.id.widget_subject, current.subject + if (current.room.isNotBlank()) " · каб. ${current.room}" else "")
                        views.setTextViewText(R.id.widget_time, "${current.start} – ${current.end}")
                        views.setTextViewText(R.id.widget_countdown, "До перемены: ${mins} мин")
                        views.setTextViewText(R.id.widget_next, next?.let { "Дальше: ${it.subject} · ${it.start}" + if (it.room.isNotBlank()) " · каб. ${it.room}" else "" } ?: "Следующих уроков сегодня нет")
                    }
                    next != null -> {
                        val mins = java.time.Duration.between(now, LocalTime.parse(next.start, fmt)).toMinutes().coerceAtLeast(0)
                        views.setTextViewText(R.id.widget_subject, "Следующий урок: ${next.subject}" + if (next.room.isNotBlank()) " · каб. ${next.room}" else "")
                        views.setTextViewText(R.id.widget_time, "Начало в ${next.start}")
                        views.setTextViewText(R.id.widget_countdown, "До урока: ${mins} мин")
                        views.setTextViewText(R.id.widget_next, "Сейчас перемена")
                    }
                    else -> {
                        views.setTextViewText(R.id.widget_subject, if (lessons.isEmpty()) "Расписание не загружено" else "Уроки закончились")
                        views.setTextViewText(R.id.widget_time, "")
                        views.setTextViewText(R.id.widget_countdown, if (lessons.isEmpty()) "Открой приложение" else "Можно отдыхать ✨")
                        views.setTextViewText(R.id.widget_next, "Общее расписание класса")
                    }
                }
                val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.widget_subject, open)
                manager.updateAppWidget(id, views)
            }
        }

        private fun scheduleNext(context: Context) {
            val intent = Intent(context, ScheduleWidget::class.java).setAction(ACTION_UPDATE)
            val pi = PendingIntent.getBroadcast(context, 7, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.setAndAllowWhileIdle(AlarmManager.RTC, System.currentTimeMillis() + 60_000L, pi)
        }
    }
}
