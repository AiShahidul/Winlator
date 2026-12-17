package com.winlator.launcher

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatClock(ms: Long, hour24: Boolean): String {
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    return if (hour24) {
        "%02d:%02d".format(h, m)
    } else {
        val am = if (h < 12) "AM" else "PM"
        val hr = if (h % 12 == 0) 12 else h % 12
        "%d:%02d %s".format(hr, m, am)
    }
}

fun formatDateLong(ms: Long): String =
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(ms))

fun formatDateTime(ms: Long): String =
    SimpleDateFormat("M/d/yyyy h:mm a", Locale.getDefault()).format(Date(ms))

fun formatBytes(n: Long): String {
    if (n < 1024) return "$n B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = n.toDouble()
    var i = -1
    do {
        v /= 1024.0
        i++
    } while (v >= 1024 && i < units.lastIndex)
    return String.format(Locale.US, "%.1f %s", v, units[i])
}
