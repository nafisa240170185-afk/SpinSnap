package com.example.spinsnap

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "spin_options")
data class SpinOption(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val label: String
)