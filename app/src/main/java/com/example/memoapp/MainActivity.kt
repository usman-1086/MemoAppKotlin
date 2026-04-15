package com.example.memoapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: NoteViewModel
    private lateinit var adapter: NotesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this).get(NoteViewModel::class.java)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewNotes)

        recyclerView.layoutManager = LinearLayoutManager(this)


        adapter = NotesAdapter(
            notes = emptyList(),
            onDeleteClick = { note -> viewModel.deleteNote(note) },
            onNoteClick = { note ->
                val dialog = AddNoteDialogFragment()

                val bundle = Bundle().apply {
                    putInt("id", note.id)
                    putString("title", note.title)
                    putString("content", note.content)
                }

                dialog.arguments = bundle
                dialog.show(supportFragmentManager, "EditNote")
            }
        )
        recyclerView.adapter = adapter

        viewModel.allNotes.observe(this) { updatedNotes ->
            adapter.updateNotes(updatedNotes)
        }

        findViewById<FloatingActionButton>(R.id.fabAddNote).setOnClickListener {
            AddNoteDialogFragment().show(supportFragmentManager, "AddNote")
        }
    }
}