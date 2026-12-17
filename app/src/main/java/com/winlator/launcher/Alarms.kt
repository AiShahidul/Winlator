package com.winlator.launcher

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

object AlarmEvents {
    var onFired: ((String, String) -> Unit)? = null
}

object AlarmCenter {
    private const val PREFS = "winlator"
    private const val KEY = "alarms"
    const val ACTION = "com.winlator.launcher.ALARM"
    private const val CHANNEL = "winlator_alarms"

    fun load(context: Context): List<AlarmItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val days = buildList {
                        val d = o.optJSONArray("days") ?: JSONArray()
                        for (j in 0 until d.length()) add(d.getInt(j))
                    }
                    add(
                        AlarmItem(
                            id = o.getString("id"),
                            hour = o.getInt("hour"),
                            minute = o.getInt("minute"),
                            enabled = o.getBoolean("enabled"),
                            label = o.optString("label", "Alarm"),
                            days = days,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, alarms: List<AlarmItem>) {
        val arr = JSONArray()
        alarms.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("hour", a.hour)
                    .put("minute", a.minute)
                    .put("enabled", a.enabled)
                    .put("label", a.label)
                    .put("days", JSONArray(a.days)),
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun nextTrigger(alarm: AlarmItem, from: Long = System.currentTimeMillis()): Long? {
        if (!alarm.enabled) return null
        val start = Calendar.getInstance().apply {
            timeInMillis = from
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        for (add in 0..8) {
            val cal = start.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, add)
            cal.set(Calendar.HOUR_OF_DAY, alarm.hour)
            cal.set(Calendar.MINUTE, alarm.minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= from) continue
            if (alarm.days.isEmpty() && add > 1) return null
            if (alarm.days.isEmpty() || alarm.days.contains(isoDay(cal))) return cal.timeInMillis
        }
        return null
    }

    fun isoDay(cal: Calendar): Int = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        else -> 7
    }

    fun scheduleAll(context: Context) {
        load(context).forEach { scheduleOne(context, it) }
    }

    fun cancel(context: Context, id: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pending(context, id, "Alarm"))
    }

    fun scheduleOne(context: Context, alarm: AlarmItem) {
        cancel(context, alarm.id)
        val whenMs = nextTrigger(alarm) ?: return
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(context, alarm.id, alarm.label)
        try {
            val canExact = if (Build.VERSION.SDK_INT >= 31) am.canScheduleExactAlarms() else true
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
        }
    }

    private fun pending(context: Context, id: String, label: String): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION
            putExtra("id", id)
            putExtra("label", label)
        }
        return PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL, "Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Winlator alarms and timers"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    fun notify(context: Context, id: Int, title: String, text: String, fullScreen: Boolean, alarmId: String?) {
        ensureChannel(context)
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (alarmId != null) {
                putExtra("alarm", alarmId)
                putExtra("label", text)
            }
        }
        val content = PendingIntent.getActivity(
            context,
            id,
            open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(content)
        if (fullScreen) builder.setFullScreenIntent(content, true)
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.notify(id, builder.build())
    }

    fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            val vm = context.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 400, 500, 400, 800), 0)
        vibrator.vibrate(effect)
    }

    fun stopVibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        vibrator?.cancel()
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val label = intent.getStringExtra("label") ?: "Alarm"
        val alarms = AlarmCenter.load(context).toMutableList()
        val index = alarms.indexOfFirst { it.id == id }
        if (index >= 0) {
            val alarm = alarms[index]
            if (alarm.days.isEmpty()) {
                alarms[index] = alarm.copy(enabled = false)
                AlarmCenter.save(context, alarms)
            } else {
                AlarmCenter.scheduleOne(context, alarm)
            }
        }
        AlarmCenter.notify(context, id.hashCode(), "Alarm", label, fullScreen = true, alarmId = id)
        AlarmCenter.vibrate(context)
        AlarmEvents.onFired?.invoke(id, label)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AlarmCenter.scheduleAll(context)
        }
    }
}
