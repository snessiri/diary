package com.snessiri.diary.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface SessionDao {

    @Query("SELECT * FROM sessions ORDER BY dateMillis ASC, timeSlot ASC, id ASC")
    fun observeAll(): LiveData<List<Session>>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Session?

    @Insert
    suspend fun insert(s: Session): Long

    @Update
    suspend fun update(s: Session)

    @Delete
    suspend fun delete(s: Session)
}


