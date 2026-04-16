package com.example.memoapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class AddNoteActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etContent: EditText
    private var existingId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_note)

        etTitle = findViewById(R.id.etNoteTitle)
        etContent = findViewById(R.id.etNoteContent)
        val btnSave = findViewById<Button>(R.id.btnSaveNoteManual)

        // Toolbar hide kar dete hain kyunke humne apna custom header banaya hai
        supportActionBar?.hide()

        existingId = intent.getIntExtra("id", -1)
        if (existingId != -1) {
            etTitle.setText(intent.getStringExtra("title"))
            etContent.setText(intent.getStringExtra("content"))
        }

        btnSave.setOnClickListener {
            showSaveDialog()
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

    private fun saveNote() {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()

        if (title.isNotEmpty() || content.isNotEmpty()) {
            val resultIntent = Intent()
            resultIntent.putExtra("note_title", title)
            resultIntent.putExtra("note_content", content)

            val idToSend = if (existingId != -1) existingId else System.currentTimeMillis().toInt()
            resultIntent.putExtra("note_id", idToSend)

            setResult(RESULT_OK, resultIntent)
            finish()
        } else {
            finish()
        }
    }
}