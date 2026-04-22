package com.example.memoapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import java.util.Calendar

class AddNoteActivity : AppCompatActivity() {


    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private var existingId: Int = -1

    private lateinit var tvReminderTime: TextView

    private lateinit var viewModel: NoteViewModel


    private var selectedDaysList = mutableListOf<Int>()
    private var selectedReminderTime: Long? = null
    private var selectedDaysString: String? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_note)

        AlarmReceiver.ringtone?.let { if (it.isPlaying) it.stop() }

        viewModel = ViewModelProvider(this).get(NoteViewModel::class.java)

        etTitle = findViewById(R.id.etNoteTitle)
        etContent = findViewById(R.id.etNoteContent)
        tvReminderTime = findViewById(R.id.tvReminderTime)
        val btnSave = findViewById<Button>(R.id.btnSaveNoteManual)
        val btnSetReminder = findViewById<Button>(R.id.btnSetReminder)

        supportActionBar?.hide()

         val idFromNotification = intent.getIntExtra("note_id", -1)
        val idFromList = intent.getIntExtra("id", -1)

        existingId = if (idFromNotification != -1) idFromNotification else idFromList

        if (existingId != -1) {
            loadNoteData(existingId)
        }

        btnSave.setOnClickListener { showSaveDialog() }
        btnSetReminder.setOnClickListener { openReminderFragment() }
    }


    private fun saveNote() {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()

        if (title.isNotEmpty() || content.isNotEmpty()) {
            val uniqueId = if (existingId != -1) existingId else Math.abs(System.currentTimeMillis().toInt())
            var finalAlarmTime = selectedReminderTime

            if (selectedReminderTime != null && !selectedDaysString.isNullOrEmpty()) {
                val daysList = selectedDaysString!!.split(",").map { it.toInt() }
                finalAlarmTime = calculateNextAlarmTime(selectedReminderTime!!, daysList)
            }

            val note = Note(uniqueId, title, content, finalAlarmTime, selectedDaysString)
            if (existingId != -1) viewModel.updateNote(note) else viewModel.addNote(note)

            if (finalAlarmTime != null) {
                scheduleAlarm(note.copy(reminderTime = finalAlarmTime))
            }

            Toast.makeText(this, "Note Saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
    private fun scheduleAlarm(note: Note) {
        val reminderTime = note.reminderTime ?: return

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (reminderTime <= System.currentTimeMillis()) {
            android.util.Log.e("ALARM_DEBUG", "Warning: Time is in the past, but we will try to schedule.")
        }

        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("note_title", note.title)
            putExtra("note_id", note.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            this,
            note.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent)
                android.util.Log.d("ALARM_DEBUG", "Alarm set for: ${java.util.Date(reminderTime)}")
            } else {
                startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderTime, pendingIntent)
        }
    }
    private fun loadNoteData(id: Int) {
        viewModel.getNoteById(id) { note ->
            note?.let { currentNote ->
                runOnUiThread {
                    etTitle.setText(currentNote.title)
                    etContent.setText(currentNote.content)
                    selectedReminderTime = currentNote.reminderTime
                    selectedDaysString = currentNote.repeatDays

                    if (!currentNote.repeatDays.isNullOrEmpty()) {
                        selectedDaysList = currentNote.repeatDays.split(",")
                            .map { it.toInt() }
                            .toMutableList()

                        val timeFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                        val timeText = currentNote.reminderTime?.let { timeFormat.format(java.util.Date(it)) } ?: ""
                        tvReminderTime.text = "Alarm: $timeText | Repeat: ${selectedDaysList.size} days"
                    } else {
                        selectedDaysList.clear()
                    }
                }
            }
        }
    }

    private fun showSaveDialog() {
        AlertDialog.Builder(this)
            .setTitle("Save Note")
            .setMessage("Do you want to save your changes?")
            .setPositiveButton("Yes") { _, _ -> saveNote() }
            .setNegativeButton("No") { dialog, _ -> dialog.dismiss() }
            .show()
    }

    private fun openReminderFragment() {
        val fragment = ReminderFragment(selectedDaysList) { time, daysList ->
            selectedReminderTime = time

            selectedDaysList = daysList.toMutableList()

            selectedDaysString = if (daysList.isNotEmpty()) daysList.joinToString(",") else null

            val timeFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
            tvReminderTime.text = "Alarm: ${timeFormat.format(java.util.Date(time))} | Repeat: ${daysList.size} days"
        }
        fragment.show(supportFragmentManager, "ReminderFragment")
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

}