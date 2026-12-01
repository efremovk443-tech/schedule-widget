package com.school.schedule9a

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    data class Lesson(
        val num: Int,
        val startMin: Int,
        val endMin: Int,
        val timeStr: String,
        val subject: String,
        val room: String,
        val icon: String
    )

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
        scheduleNextTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            onUpdate(context, mgr, ids)
        }
    }

    private fun scheduleNextTick(context: Context) {
        try {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            val pi = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarm.set(
                AlarmManager.RTC,
                System.currentTimeMillis() + 60_000L,
                pi
            )
        } catch (_: Exception) {
        }
    }

    private fun getDaySchedule(dayOfWeek: Int): List<Lesson> {
        val times = listOf(
            Triple(480, 520, "8:00 – 8:40"),
            Triple(525, 565, "8:45 – 9:25"),
            Triple(585, 625, "9:45 – 10:25"),
            Triple(640, 680, "10:40 – 11:20"),
            Triple(690, 730, "11:30 – 12:10"),
            Triple(740, 780, "12:20 – 13:00"),
            Triple(790, 830, "13:10 – 13:50"),
            Triple(840, 880, "14:00 – 14:40")
        )

        val raw: List<Triple<String, String, String>> = when (dayOfWeek) {
            Calendar.MONDAY -> listOf(
                Triple("РОВ", "", "💬"),
                Triple("Английский", "каб. 219", "🇬🇧"),
                Triple("Физ-ра", "", "⚽"),
                Triple("Физика", "каб. 201Б", "⚡"),
                Triple("Русский яз.", "каб. 108", "✍️"),
                Triple("Литература", "каб. 108", "📖"),
                Triple("Конс. Русский", "каб. 108", "📝")
            )
            Calendar.TUESDAY -> listOf(
                Triple("Алгебра", "каб. 307", "➗"),
                Triple("Химия", "каб. 101Б", "🧪"),
                Triple("Труд", "", "🔨"),
                Triple("ВиС", "каб. 307", "🎲"),
                Triple("Английский", "каб. 219", "🇬🇧"),
                Triple("Физика", "каб. 201Б", "⚡"),
                Triple("Информатика", "каб. 308", "💻")
            )
            Calendar.WEDNESDAY -> listOf(
                Triple("Английский", "каб. 219", "🇬🇧"),
                Triple("География", "каб. 303Б", "🌍"),
                Triple("Русский яз.", "каб. 108", "✍️"),
                Triple("Геометрия", "каб. 307", "📐"),
                Triple("Геометрия", "каб. 307", "📐"),
                Triple("Физика", "каб. 201Б", "⚡")
            )
            Calendar.THURSDAY -> listOf(
                Triple("География", "каб. 303Б", "🌍"),
                Triple("Алгебра", "каб. 307", "➗"),
                Triple("Алгебра", "каб. 307", "➗"),
                Triple("История", "каб. 303", "🏛️"),
                Triple("Биология", "каб. 301Б", "🧬"),
                Triple("Литература", "каб. 107", "📖"),
                Triple("Химия", "каб. 101Б", "🧪"),
                Triple("Конс. Матем", "каб. 307", "📐")
            )
            Calendar.FRIDAY -> listOf(
                Triple("Информатика", "каб. 308", "💻"),
                Triple("Геометрия", "каб. 307", "📐"),
                Triple("ОБЗР", "каб. 203Б", "🛡️"),
                Triple("Русский яз.", "каб. 108", "✍️"),
                Triple("Литература", "каб. 108", "📖"),
                Triple("Биология", "каб. 301Б", "🧬"),
                Triple("Конс. Инфор", "каб. 308", "💻")
            )
            Calendar.SATURDAY -> listOf(
                Triple("Общество", "каб. 303", "⚖️"),
                Triple("КНРСЯ", "каб. 108", "📚"),
                Triple("Физ-ра", "", "⚽"),
                Triple("Физика", "каб. 201Б", "⚡"),
                Triple("История", "каб. 303", "🏛️"),
                Triple("Конс. Геогр", "каб. 303Б", "🌍")
            )
            else -> emptyList()
        }

        return raw.mapIndexed { idx, item ->
            val t = times[idx]
            Lesson(idx + 1, t.first, t.second, t.third, item.first, item.second, item.third)
        }
    }

    private fun dayName(dow: Int): String = when (dow) {
        Calendar.MONDAY -> "Понедельник"
        Calendar.TUESDAY -> "Вторник"
        Calendar.WEDNESDAY -> "Среда"
        Calendar.THURSDAY -> "Четверг"
        Calendar.FRIDAY -> "Пятница"
        Calendar.SATURDAY -> "Суббота"
        else -> "Воскресенье"
    }

    private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule)
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        var dow = cal.get(Calendar.DAY_OF_WEEK)

        var lessons = getDaySchedule(dow)
        var isTomorrow = false

        if (lessons.isEmpty() || nowMin >= lessons.last().endMin) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow == Calendar.SUNDAY) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                dow = Calendar.MONDAY
            }
            lessons = getDaySchedule(dow)
            isTomorrow = true
        }

        val currentIdx = if (isTomorrow) 0 else lessons.indexOfFirst { nowMin < it.endMin }.coerceAtLeast(0)
        val main = lessons[currentIdx]
        val isRunning = !isTomorrow && nowMin >= main.startMin && nowMin < main.endMin

        views.setTextViewText(R.id.tv_status, if (isRunning) "СЕЙЧАС ИДЁТ" else "СЛЕДУЮЩИЙ УРОК")
        views.setTextViewText(R.id.tv_icon, main.icon)
        views.setTextViewText(R.id.tv_subject, main.subject)
        views.setTextViewText(R.id.tv_room, if (main.room.isNotEmpty()) main.room else "${main.num} урок")
        views.setTextViewText(R.id.tv_time, main.timeStr)
        views.setTextViewText(
            R.id.tv_day_label,
            if (isTomorrow) "Завтра · ${dayName(dow)}" else "9А · ${dayName(dow)}"
        )

        val dots = lessons.indices.joinToString(" ") { if (it == currentIdx) "●" else "○" }
        views.setTextViewText(R.id.tv_dots, dots)

        val nextIds = listOf(R.id.tv_next_1, R.id.tv_next_2, R.id.tv_next_3)
        for (i in 0..2) {
            val l = lessons.getOrNull(currentIdx + 1 + i)
            if (l != null) {
                val startOnly = l.timeStr.substringBefore(" ")
                val roomPart = if (l.room.isNotEmpty()) " · ${l.room}" else ""
                views.setTextViewText(nextIds[i], "${l.icon} ${l.subject}\n$startOnly$roomPart")
            } else {
                views.setTextViewText(nextIds[i], "")
            }
        }

        mgr.updateAppWidget(widgetId, views)
    }
}
