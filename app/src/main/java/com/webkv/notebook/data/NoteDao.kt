package com.webkv.notebook.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY favorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<Note>>

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("SELECT DISTINCT notebook FROM notes ORDER BY notebook")
    fun observeNotebooks(): Flow<List<String>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    suspend fun exportAll(): List<Note>

    @Query("DELETE FROM notes")
    suspend fun clear()
}
