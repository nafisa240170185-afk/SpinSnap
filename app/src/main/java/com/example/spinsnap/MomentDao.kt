package com.example.spinsnap

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MomentDao {

    @Query("SELECT * FROM moments WHERE userId = :userId ORDER BY date DESC, id DESC")
    fun observeAll(userId: String): Flow<List<Moment>>

    @Query("SELECT * FROM moments WHERE id = :id AND userId = :userId LIMIT 1")
    suspend fun getById(id: Long, userId: String): Moment?

    @Query("SELECT photoPath FROM moments WHERE userId = :userId AND photoPath IS NOT NULL")
    suspend fun photoPaths(userId: String): List<String>

    @Query("DELETE FROM moments WHERE userId = :userId")
    suspend fun deleteAll(userId: String)

    @Insert
    suspend fun insert(moment: Moment): Long

    @Update
    suspend fun update(moment: Moment)

    @Delete
    suspend fun delete(moment: Moment)
}