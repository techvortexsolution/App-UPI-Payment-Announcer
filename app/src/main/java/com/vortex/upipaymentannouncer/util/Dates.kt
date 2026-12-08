package com.vortex.upipaymentannouncer.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Dates {
    const val DAY = 24 * 60 * 60 * 1000L

    fun startOfDay(t: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun startOfWeek(t: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = startOfDay(t)
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        if (timeInMillis > t) add(Calendar.WEEK_OF_YEAR, -1)
    }.timeInMillis

    fun startOfMonth(t: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = startOfDay(t)
        set(Calendar.DAY_OF_MONTH, 1)
    }.timeInMillis

    fun minuteOfDay(t: Long = System.currentTimeMillis()): Int = Calendar.getInstance().run {
        timeInMillis = t
        get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)
    }

    fun hourOf(t: Long): Int = Calendar.getInstance().run { timeInMillis = t; get(Calendar.HOUR_OF_DAY) }

    fun inQuietHours(start: Int, end: Int, now: Int = minuteOfDay()): Boolean =
        if (start <= end) now in start until end else now >= start || now < end

    fun time(t: Long): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(t))
    fun dayLabel(t: Long): String {
        val today = startOfDay()
        return when (startOfDay(t)) {
            today -> "Today"
            today - DAY -> "Yesterday"
            else -> SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(t))
        }
    }
    fun shortDay(t: Long): String = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(t))
    fun full(t: Long): String = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(Date(t))
    fun hm(minutes: Int): String {
        val h = minutes / 60; val m = minutes % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "%d:%02d %s".format(h12, m, if (h < 12) "AM" else "PM")
    }
}
