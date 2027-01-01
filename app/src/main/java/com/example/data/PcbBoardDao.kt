package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PcbBoardDao {
    @Query("SELECT * FROM pcb_boards ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<PcbBoardEntity>>

    @Query("SELECT COUNT(*) FROM pcb_boards")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PcbBoardEntity)

    @Query("DELETE FROM pcb_boards WHERE id = :id")
    suspend fun deleteById(id: String)
}
