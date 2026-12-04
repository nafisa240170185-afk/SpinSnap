package com.example.spinsnap

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "moments")
data class Moment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val spinResult: String? = null,
    val photoPath: String? = null,
    val title: String,
    val caption: String = "",
    val date: Long,
    val weather: String? = null,
    val temperature: Double? = null,
    val music: String? = null,
    val artist: String? = null,
    val previewUrl: String? = null
)