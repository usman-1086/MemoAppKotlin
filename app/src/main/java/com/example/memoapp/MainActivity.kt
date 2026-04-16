package com.example.memoapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: NoteViewModel
    private lateinit var adapter: NotesAdapter
    private lateinit var ivEmptyState: ImageView
    private lateinit var recyclerView: RecyclerView

    private val addNoteLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            val id = data?.getIntExtra("note_id", -1) ?: -1
            val title = data?.getStringExtra("note_title") ?: ""
            val content = data?.getStringExtra("note_content") ?: ""

            if (title.isNotEmpty() || content.isNotEmpty()) {
                val note = Note(id, title, content)
                val existingNote = viewModel.allNotes.value?.find { it.id == id }
                if (existingNote != null) {
                    viewModel.updateNote(note)
                } else {
                    viewModel.addNote(note)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ivEmptyState = findViewById(R.id.ivEmptyState)
        recyclerView = findViewById(R.id.recyclerViewNotes)
        val searchView = findViewById<SearchView>(R.id.searchView)
        val mainLayout = findViewById<View>(R.id.main)

        viewModel = ViewModelProvider(this).get(NoteViewModel::class.java)

        adapter = NotesAdapter(emptyList(), { note ->
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("id", note.id)
            intent.putExtra("title", note.title)
            intent.putExtra("content", note.content)
            addNoteLauncher.launch(intent)
        })
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter


        val currentNotes = viewModel.allNotes.value
        if (currentNotes == null || currentNotes.isEmpty()) {
            showPlaceholder(R.drawable.empty_note)
        } else {
            hidePlaceholder()
        }

        viewModel.allNotes.observe(this) { updatedNotes ->
            adapter.updateNotes(updatedNotes)
            if (searchView.query.isNullOrEmpty()) {
                if (updatedNotes.isEmpty()) {
                    showPlaceholder(R.drawable.empty_note)
                } else {
                    hidePlaceholder()
                }
            }
        }

        mainLayout.setOnClickListener { searchView.clearFocus() }

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                searchView.clearFocus()
                return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                adapter.filter(newText ?: "")
                if (adapter.itemCount == 0 && !newText.isNullOrEmpty()) {
                    showPlaceholder(R.drawable.search_bg)
                } else if (newText.isNullOrEmpty()) {
                    if (viewModel.allNotes.value.isNullOrEmpty()) {
                        showPlaceholder(R.drawable.empty_note)
                    } else {
                        hidePlaceholder()
                    }
                } else {
                    hidePlaceholder()
                }
                return true
            }
        })

        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val noteToDelete = adapter.getNoteAt(position)
                viewModel.deleteNote(noteToDelete)
                Toast.makeText(this@MainActivity, "Note deleted", Toast.LENGTH_SHORT).show()
            }
        }
        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerView)

        findViewById<FloatingActionButton>(R.id.fabAddNote).setOnClickListener {
            addNoteLauncher.launch(Intent(this, AddNoteActivity::class.java))
        }
    }

    private fun showPlaceholder(resId: Int) {
        ivEmptyState.setImageResource(resId)
        ivEmptyState.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
    }

    private fun hidePlaceholder() {
        ivEmptyState.visibility = View.GONE
        recyclerView.visibility = View.VISIBLE
    }
}