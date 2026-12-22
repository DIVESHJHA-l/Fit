package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.BeastPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

object AlarmScheduler {
    const val ALARM_CHANNEL_ID = "beast_4am_alarm"
    const val REMINDER_CHANNEL_ID = "beast_reminders"
    const val ALARM_REQ_CODE = 4001
    const val INACTIVITY_REQ_CODE = 4002
    const val ALARM_NOTIF_ID = 5001
    const val REMINDER_NOTIF_ID = 5002

    const val ACTION_ALARM_FIRE = "com.example.action.ALARM_FIRE"
    const val ACTION_ALARM_DISMISS = "com.example.action.ALARM_DISMISS"
    const val ACTION_ALARM_SNOOZE = "com.example.action.ALARM_SNOOZE"
    const val ACTION_INACTIVITY_REMINDER = "com.example.action.INACTIVITY_REMINDER"
    const val EXTRA_MESSAGE = "extra_message"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val alarmCh = NotificationChannel(
                ALARM_CHANNEL_ID, "4 AM Discipline Alarm", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                description = "Optional daily motivational alarm."
            }
            val remCh = NotificationChannel(
                REMINDER_CHANNEL_ID, "Workout Reminders", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Inactivity, streak, and achievement reminders."
            }
            nm.createNotificationChannel(alarmCh)
            nm.createNotificationChannel(remCh)
        }
    }

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun scheduleDailyAlarm(context: Context, hour: Int, minute: Int, message: String): Boolean {
        ensureChannels(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            Intent(context, BeastAlarmReceiver::class.java).apply {
                action = ACTION_ALARM_FIRE
                putExtra(EXTRA_MESSAGE, message)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
            true
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            false
        }
    }

    fun cancelDailyAlarm(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            Intent(context, BeastAlarmReceiver::class.java).apply { action = ACTION_ALARM_FIRE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.cancel(pi)
    }

    fun scheduleSnooze(context: Context, message: String, minutes: Int = 10) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE + 10,
            Intent(context, BeastAlarmReceiver::class.java).apply {
                action = ACTION_ALARM_FIRE
                putExtra(EXTRA_MESSAGE, message)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    /**
     * Schedules the 24-hour inactivity nudge: "Come back and change your personality 🔥"
     */
    fun scheduleInactivityReminder(context: Context, delayHours: Long = 24L) {
        ensureChannels(context)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            INACTIVITY_REQ_CODE,
            Intent(context, BeastAlarmReceiver::class.java).apply {
                action = ACTION_INACTIVITY_REMINDER
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        am.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + delayHours * 3_600_000L,
            pi
        )
    }
}

class BeastAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AlarmScheduler.ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        when (intent.action) {
            AlarmScheduler.ACTION_ALARM_DISMISS -> {
                nm.cancel(AlarmScheduler.ALARM_NOTIF_ID)
            }
            AlarmScheduler.ACTION_ALARM_SNOOZE -> {
                nm.cancel(AlarmScheduler.ALARM_NOTIF_ID)
                val msg = intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE) ?: "Get up and train."
                AlarmScheduler.scheduleSnooze(context, msg, 10)
            }
            AlarmScheduler.ACTION_INACTIVITY_REMINDER -> {
                val openPi = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val notif = NotificationCompat.Builder(context, AlarmScheduler.REMINDER_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("BEAST MODE misses you")
                    .setContentText("Come back and change your personality 🔥")
                    .setAutoCancel(true)
                    .setContentIntent(openPi)
                    .build()
                nm.notify(AlarmScheduler.REMINDER_NOTIF_ID, notif)
            }
            AlarmScheduler.ACTION_ALARM_FIRE -> {
                val msg = intent.getStringExtra(AlarmScheduler.EXTRA_MESSAGE)
                    ?: "4 AM. Nobody cares about your excuses. Time to train."
                val openPi = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val snoozePi = PendingIntent.getBroadcast(
                    context, 1,
                    Intent(context, BeastAlarmReceiver::class.java).apply {
                        action = AlarmScheduler.ACTION_ALARM_SNOOZE
                        putExtra(AlarmScheduler.EXTRA_MESSAGE, msg)
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val dismissPi = PendingIntent.getBroadcast(
                    context, 2,
                    Intent(context, BeastAlarmReceiver::class.java).apply {
                        action = AlarmScheduler.ACTION_ALARM_DISMISS
                    },
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                val notif = NotificationCompat.Builder(context, AlarmScheduler.ALARM_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("BEAST MODE • 4 AM CALL")
                    .setContentText(msg)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setSound(sound)
                    .setAutoCancel(true)
                    .setContentIntent(openPi)
                    .addAction(0, "Snooze 10m", snoozePi)
                    .addAction(0, "Dismiss", dismissPi)
                    .build()
                nm.notify(AlarmScheduler.ALARM_NOTIF_ID, notif)
            }
        }
    }
}

class BootAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = BeastPreferences(context)
            runBlocking {
                if (prefs.alarmEnabled.first()) {
                    AlarmScheduler.scheduleDailyAlarm(
                        context,
                        prefs.alarmHour.first(),
                        prefs.alarmMinute.first(),
                        prefs.alarmMessage.first()
                    )
                }
            }
        }
    }
}
