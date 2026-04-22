package com.example.memoapp

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        var ringtone: android.media.Ringtone? = null
    }

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getIntExtra("note_id", -1)

        android.util.Log.d("ALARM_DEBUG", "ON_RECEIVE TRIGGERED FOR ID: $noteId Action: ${intent.action}")

        if (intent.action == "ACTION_DISMISS_ALARM") {
            android.util.Log.d("ALARM_DEBUG", "Alarm dismissed via swipe")

            ringtone?.let {
                if (it.isPlaying) {
                    it.stop()
                    android.util.Log.d("ALARM_DEBUG", "Ringtone stopped successfully")
                }
            }
            ringtone = null

            if (noteId != -1) {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(noteId)
            }
            return
        }

        val title = intent.getStringExtra("note_title") ?: "Note Reminder"
        playPersistentSound(context)
        startVibration(context)
        showNotification(context, title, noteId)

        if (noteId != -1) {
            val dao = NoteDatabase.getDatabase(context).getNoteDao()
            CoroutineScope(Dispatchers.IO).launch {
                val note = dao.getNoteById(noteId)
                if (note != null && !note.repeatDays.isNullOrEmpty()) {
                    val daysList = note.repeatDays.split(",").map { it.toInt() }

                    val nextTime = calculateNextAlarmTime(note.reminderTime ?: System.currentTimeMillis(), daysList)

                    if (nextTime != -1L) {
                        rescheduleNextAlarm(context, note, nextTime)
                        android.util.Log.d("ALARM_DEBUG", "Weekly Repeat Scheduled for: ${java.util.Date(nextTime)}")
                    }
                }
            }
        }
    }
    private fun rescheduleNextAlarm(context: Context, note: Note, time: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("note_id", note.id)
            putExtra("note_title", note.title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, note.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pendingIntent)
    }

    private fun calculateNextAlarmTime(baseTime: Long, days: List<Int>): Long {
        val now = Calendar.getInstance()
        val baseCal = Calendar.getInstance().apply { timeInMillis = baseTime }
        var minDiff = Long.MAX_VALUE
        var nextAlarmTime = -1L

        if (days.isEmpty()) return baseTime

        for (day in days) {
            val tempTarget = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, day)
                set(Calendar.HOUR_OF_DAY, baseCal.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, baseCal.get(Calendar.MINUTE))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            while (tempTarget.timeInMillis <= System.currentTimeMillis() + 1000) {
                tempTarget.add(Calendar.WEEK_OF_YEAR, 1)
            }

            val diff = tempTarget.timeInMillis - now.timeInMillis
            if (diff < minDiff) {
                minDiff = diff
                nextAlarmTime = tempTarget.timeInMillis
            }
        }
        return nextAlarmTime
    }
    private fun playPersistentSound(context: Context) {
        try {
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            ringtone = RingtoneManager.getRingtone(context, alarmSound)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val aa = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ringtone?.audioAttributes = aa
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone?.isLooping = true
            }

            ringtone?.play()
            android.util.Log.d("ALARM_DEBUG", "Ringtone play() called")
        } catch (e: Exception) {
            android.util.Log.e("ALARM_DEBUG", "Error playing sound: ${e.message}")
        }
    }
    private fun showNotification(context: Context, title: String, noteId: Int) {
        val channelId = "memo_alarm_v11"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val contentIntent = Intent(context, AddNoteActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("note_id", noteId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context, noteId, contentIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = "ACTION_DISMISS_ALARM"
            putExtra("note_id", noteId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context, noteId, dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(dismissPendingIntent)

        notificationManager.notify(noteId, builder.build())
    }
    private fun startVibration(context: Context) {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        vibrator.vibrate(VibrationEffect.createOneShot(2000, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}