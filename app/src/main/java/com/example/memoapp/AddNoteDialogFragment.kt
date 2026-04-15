package com.example.memoapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider

class AddNoteDialogFragment : DialogFragment() {

    private lateinit var viewModel: NoteViewModel

    private var noteId: Int? = null


    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }




    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.dialog_note, container, false)
        viewModel = ViewModelProvider(requireActivity()).get(NoteViewModel::class.java)

        val etTitle = view.findViewById<EditText>(R.id.etNoteTitle)
        val etContent = view.findViewById<EditText>(R.id.etNoteContent)
        val btnSave = view.findViewById<Button>(R.id.btnSaveNote)

        arguments?.let {
            noteId = it.getInt("id")
            etTitle.setText(it.getString("title"))
            etContent.setText(it.getString("content"))
            btnSave.text = "Update Note"
        }

        btnSave.setOnClickListener {
            val title = etTitle.text.toString()
            val content = etContent.text.toString()

            if (title.isNotEmpty() && content.isNotEmpty()) {
                if (noteId != null) {
                    viewModel.updateNote(Note(noteId!!, title, content))
                } else {
                    viewModel.addNote(Note(System.currentTimeMillis().toInt(), title, content))
                }
                dismiss()
            }
        }
        return view
    }

}