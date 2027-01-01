package com.example.data

import com.example.engine.ExportFormat
import com.example.engine.GerberExporter
import com.example.model.PcbBoard
import com.example.model.StarterBoards
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PcbRepository(private val dao: PcbBoardDao) {

    val boards: Flow<List<PcbBoard>> = dao.observeAll().map { entities ->
        entities.mapNotNull { GerberExporter.boardFromJson(it.boardJson) }
    }

    suspend fun ensureSeeded() {
        if (dao.count() == 0) {
            StarterBoards.createAll().forEach { save(it) }
        }
    }

    suspend fun save(board: PcbBoard) {
        val stamped = board.copy(updatedAt = System.currentTimeMillis())
        val json = GerberExporter.export(stamped, ExportFormat.JSON)
        dao.upsert(
            PcbBoardEntity(
                id = stamped.id,
                name = stamped.name,
                boardJson = json,
                updatedAt = stamped.updatedAt
            )
        )
    }

    suspend fun delete(boardId: String) {
        dao.deleteById(boardId)
    }
}
