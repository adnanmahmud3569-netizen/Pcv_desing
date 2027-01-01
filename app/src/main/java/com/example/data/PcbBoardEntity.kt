package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pcb_boards")
data class PcbBoardEntity(
    @PrimaryKey val id: String,
    val name: String,
    val boardJson: String,
    val updatedAt: Long
)
