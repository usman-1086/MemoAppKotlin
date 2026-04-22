package com.example.memoapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TimePicker
import android.widget.ToggleButton
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.util.Calendar

class ReminderFragment(
    private val initialDays: List<Int>,
    val onReminderSet: (Long, List<Int>) -> Unit
) : BottomSheetDialogFragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_reminder_dialog, container, false)
        val timePicker = view.findViewById<TimePicker>(R.id.timePicker)
        val btnDone = view.findViewById<Button>(R.id.btnDone)

        val daysButtons = listOf(
            view.findViewById<ToggleButton>(R.id.tgMon), // index 0
            view.findViewById<ToggleButton>(R.id.tgTue), // index 1
            view.findViewById<ToggleButton>(R.id.tgWed), // index 2
            view.findViewById<ToggleButton>(R.id.tgThu), // index 3
            view.findViewById<ToggleButton>(R.id.tgFri), // index 4
            view.findViewById<ToggleButton>(R.id.tgSat), // index 5
            view.findViewById<ToggleButton>(R.id.tgSun)  // index 6
        )

        val calendarDays = listOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )

        daysButtons.forEachIndexed { index, button ->
            if (initialDays.contains(calendarDays[index])) {
                button.isChecked = true
            }
        }

        btnDone.setOnClickListener {
            val selectedDays = mutableListOf<Int>()
            daysButtons.forEachIndexed { index, button ->
                if (button.isChecked) {
                    selectedDays.add(calendarDays[index])
                }
            }

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, timePicker.hour)
                set(Calendar.MINUTE, timePicker.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            onReminderSet(calendar.timeInMillis, selectedDays)
            dismiss()
        }

        return view

    }

}