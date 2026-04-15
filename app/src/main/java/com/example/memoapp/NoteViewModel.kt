package com.example.memoapp

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class NoteViewModel : ViewModel() {

    private  val notesList = mutableListOf<Note>()

    val allNotes = MutableLiveData <List<Note>>()

    fun addNote (note: Note) {
        notesList.add(note)
        allNotes.value = notesList
    }

    fun deleteNote (note: Note){
        notesList.remove(note)
        allNotes.value = notesList
    }


    fun updateNote(updatedNote: Note) {
        val index = notesList.indexOfFirst { it.id == updatedNote.id }
        if (index != -1) {
            notesList[index] = updatedNote
            allNotes.value = notesList
        }
    }


}