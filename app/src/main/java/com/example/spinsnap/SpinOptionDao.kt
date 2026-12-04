package com.example.spinsnap

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SpinOptionDao {

    @Query("SELECT * FROM spin_options WHERE userId = :userId ORDER BY id ASC")
    fun observeAll(userId: String): Flow<List<SpinOption>>

    @Query("SELECT COUNT(*) FROM spin_options WHERE userId = :userId")
    suspend fun count(userId: String): Int

    @Insert
    suspend fun insert(option: SpinOption): Long

    @Insert
    suspend fun insertAll(options: List<SpinOption>)

    @Update
    suspend fun update(option: SpinOption)

    @Delete
    suspend fun delete(option: SpinOption)
}