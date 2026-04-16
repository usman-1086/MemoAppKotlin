package com.example.memoapp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView


class NotesAdapter(
    private var notes: List<Note>,
    private val onNoteClick: (Note) -> Unit
) : RecyclerView.Adapter<NotesAdapter.NoteViewHolder>() {

    private val colors = listOf("#FFAB91", "#F48FB1", "#80CBC4", "#C5E1A5", "#FFF59D", "#CE93D8", "#90CAF9")

    private var fullNotesList: List<Note> = notes

    class NoteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvNoteTitle)
        val cardView: androidx.cardview.widget.CardView = view.findViewById(R.id.noteCard) // card ki ID item_note.xml mein add karein
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }


    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = notes[position]
        holder.tvTitle.text = note.title

        val color = Color.parseColor(colors[position % colors.size])
        holder.cardView.setCardBackgroundColor(color)

        holder.itemView.setOnClickListener { onNoteClick(note) }
    }

    fun updateNotes(newNotes: List<Note>) {
        this.notes = newNotes
        this.fullNotesList = newNotes
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        notes = if (query.isEmpty()) {
            fullNotesList
        } else {
            fullNotesList.filter { it.title.contains(query, ignoreCase = true) }
        }
        notifyDataSetChanged()
    }

    fun getNoteAt(position: Int) = notes[position]
    override fun getItemCount() = notes.size

}