package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PcbDatabase
import com.example.data.PcbRepository
import com.example.engine.DrcEngine
import com.example.engine.ExportFormat
import com.example.engine.GerberExporter
import com.example.engine.PcbGeometry
import com.example.model.ActiveTool
import com.example.model.Airwire
import com.example.model.BendMode
import com.example.model.BoardPoint
import com.example.model.DesignRules
import com.example.model.DrcIssue
import com.example.model.EditorMode
import com.example.model.FootprintTemplate
import com.example.model.LayerVisibility
import com.example.model.MeasurementLine
import com.example.model.MountingHole
import com.example.model.PcbBoard
import com.example.model.PcbComponent
import com.example.model.PcbTrace
import com.example.model.PcbVia
import com.example.model.SolderMaskColor
import com.example.model.TraceLayer
import com.example.model.UnitMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppScreen {
    data object ProjectsHub : AppScreen
    data object Studio : AppScreen
}

data class StudioUiState(
    val screen: AppScreen = AppScreen.ProjectsHub,
    val boards: List<PcbBoard> = emptyList(),
    val activeBoard: PcbBoard? = null,
    val editorMode: EditorMode = EditorMode.LAYOUT,
    val activeTool: ActiveTool = ActiveTool.SELECT,
    val activeLayer: TraceLayer = TraceLayer.TOP,
    val bendMode: BendMode = BendMode.DEG_45,
    val traceWidthMm: Float = 0.4f,
    val gridMm: Float = 1.0f,
    val snapToGrid: Boolean = true,
    val unitMode: UnitMode = UnitMode.MM,
    val layers: LayerVisibility = LayerVisibility(),
    val previewBottomMirrored: Boolean = false,
    val selectedComponentId: String? = null,
    val selectedTraceId: String? = null,
    val selectedViaId: String? = null,
    val activeTracePoints: List<BoardPoint> = emptyList(),
    val activeTraceNet: String = "",
    val hoverPoint: BoardPoint? = null,
    val measurement: MeasurementLine? = null,
    val airwires: List<Airwire> = emptyList(),
    val drcIssues: List<DrcIssue> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isBengali: Boolean = true,
    val focusTarget: BoardPoint? = null,
    val statusMessage: String? = null,
    val zoomFitTrigger: Int = 0
)

class PcbStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PcbRepository(PcbDatabase.getInstance(application).boardDao())

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<PcbBoard>()
    private val redoStack = ArrayDeque<PcbBoard>()
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.boards.collect { list ->
                _uiState.update { state ->
                    val current = state.activeBoard
                    // Keep activeBoard edits intact unless none is loaded
                    val syncedActive = if (current != null) current else list.firstOrNull()
                    state.copy(boards = list, activeBoard = syncedActive)
                }
            }
        }
    }

    fun openBoard(board: PcbBoard) {
        undoStack.clear()
        redoStack.clear()
        val airwires = PcbGeometry.computeAirwires(board)
        val issues = DrcEngine.check(board)
        _uiState.update {
            it.copy(
                screen = AppScreen.Studio,
                activeBoard = board,
                selectedComponentId = null,
                selectedTraceId = null,
                selectedViaId = null,
                activeTracePoints = emptyList(),
                measurement = null,
                airwires = airwires,
                drcIssues = issues,
                canUndo = false,
                canRedo = false,
                previewBottomMirrored = false,
                zoomFitTrigger = it.zoomFitTrigger + 1
            )
        }
    }

    fun goBackToHub() {
        _uiState.value.activeBoard?.let { board ->
            viewModelScope.launch { repository.save(board) }
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.ProjectsHub,
                activeTracePoints = emptyList(),
                selectedComponentId = null,
                selectedTraceId = null,
                selectedViaId = null
            )
        }
    }

    fun createNewBoard(name: String, widthMm: Float, heightMm: Float, maskColor: SolderMaskColor) {
        val w = widthMm.coerceIn(15f, 200f)
        val h = heightMm.coerceIn(15f, 150f)
        val board = PcbBoard(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Untitled PCB" },
            widthMm = w,
            heightMm = h,
            maskColor = maskColor,
            mountingHoles = listOf(
                MountingHole(3.5f, 3.5f),
                MountingHole(w - 3.5f, 3.5f),
                MountingHole(3.5f, h - 3.5f),
                MountingHole(w - 3.5f, h - 3.5f)
            )
        )
        viewModelScope.launch {
            repository.save(board)
            openBoard(board)
        }
    }

    fun duplicateBoard(board: PcbBoard) {
        val copy = board.copy(
            id = UUID.randomUUID().toString(),
            name = "${board.name} Copy",
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch { repository.save(copy) }
    }

    fun deleteBoard(boardId: String) {
        viewModelScope.launch {
            repository.delete(boardId)
            if (_uiState.value.activeBoard?.id == boardId) {
                _uiState.update { it.copy(activeBoard = null, screen = AppScreen.ProjectsHub) }
            }
        }
    }

    fun setEditorMode(mode: EditorMode) {
        finishActiveTrace()
        _uiState.update {
            val nextTool = when (mode) {
                EditorMode.LAYOUT -> ActiveTool.SELECT
                EditorMode.ROUTE -> if (it.activeTool == ActiveTool.SELECT) ActiveTool.TRACE else it.activeTool
                EditorMode.PREVIEW -> ActiveTool.SELECT
            }
            it.copy(
                editorMode = mode,
                activeTool = nextTool,
                measurement = null,
                hoverPoint = null
            )
        }
    }

    fun setActiveTool(tool: ActiveTool) {
        if (tool != ActiveTool.TRACE) finishActiveTrace()
        _uiState.update {
            it.copy(
                activeTool = tool,
                measurement = if (tool == ActiveTool.MEASURE) it.measurement else null
            )
        }
    }

    fun setActiveLayer(layer: TraceLayer) {
        _uiState.update { it.copy(activeLayer = layer) }
    }

    fun setBendMode(bendMode: BendMode) {
        _uiState.update { it.copy(bendMode = bendMode) }
    }

    fun setTraceWidth(widthMm: Float) {
        _uiState.update { it.copy(traceWidthMm = widthMm.coerceIn(0.15f, 3.0f)) }
    }

    fun setGridMm(gridMm: Float) {
        _uiState.update { it.copy(gridMm = gridMm) }
    }

    fun toggleSnapToGrid() {
        _uiState.update { it.copy(snapToGrid = !it.snapToGrid) }
    }

    fun setUnitMode(unit: UnitMode) {
        _uiState.update { it.copy(unitMode = unit) }
    }

    fun toggleLanguage() {
        _uiState.update { it.copy(isBengali = !it.isBengali) }
    }

    fun updateLayers(transform: (LayerVisibility) -> LayerVisibility) {
        _uiState.update { it.copy(layers = transform(it.layers)) }
    }

    fun togglePreviewFlip() {
        _uiState.update { it.copy(previewBottomMirrored = !it.previewBottomMirrored) }
    }

    fun triggerZoomFit() {
        _uiState.update { it.copy(zoomFitTrigger = it.zoomFitTrigger + 1) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun clearFocusTarget() {
        _uiState.update { it.copy(focusTarget = null) }
    }

    fun focusOnPoint(pt: BoardPoint) {
        _uiState.update { it.copy(focusTarget = pt) }
    }

    private fun pushUndoAndApply(newBoard: PcbBoard, message: String? = null) {
        val current = _uiState.value.activeBoard ?: return
        undoStack.addLast(current)
        if (undoStack.size > 40) undoStack.removeFirst()
        redoStack.clear()
        applyBoard(newBoard, message)
    }

    private fun applyBoard(board: PcbBoard, message: String? = null) {
        val airwires = PcbGeometry.computeAirwires(board)
        val issues = DrcEngine.check(board)
        _uiState.update {
            it.copy(
                activeBoard = board,
                airwires = airwires,
                drcIssues = issues,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusMessage = message ?: it.statusMessage
            )
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(450)
            repository.save(board)
        }
    }

    fun undo() {
        val current = _uiState.value.activeBoard ?: return
        if (undoStack.isEmpty()) return
        redoStack.addLast(current)
        val prev = undoStack.removeLast()
        applyBoard(prev, if (_uiState.value.isBengali) "আনডু করা হয়েছে" else "Undone")
    }

    fun redo() {
        val current = _uiState.value.activeBoard ?: return
        if (redoStack.isEmpty()) return
        undoStack.addLast(current)
        val next = redoStack.removeLast()
        applyBoard(next, if (_uiState.value.isBengali) "রিডু করা হয়েছে" else "Redone")
    }

    fun addComponent(template: FootprintTemplate) {
        val board = _uiState.value.activeBoard ?: return
        val designator = PcbGeometry.nextDesignator(board, template.designatorPrefix)
        val rawX = board.widthMm / 2f
        val rawY = board.heightMm / 2f
        val pt = if (_uiState.value.snapToGrid) {
            PcbGeometry.snapPoint(BoardPoint(rawX, rawY), _uiState.value.gridMm)
        } else BoardPoint(rawX, rawY)

        // Slight offset if something is already at center
        var offsetX = pt.x
        var offsetY = pt.y
        var tries = 0
        while (board.components.any { PcbGeometry.distance(BoardPoint(it.x, it.y), BoardPoint(offsetX, offsetY)) < 2.5f } && tries < 8) {
            offsetX = (offsetX + 3f).coerceAtMost(board.widthMm - 4f)
            offsetY = (offsetY + 2f).coerceAtMost(board.heightMm - 4f)
            tries++
        }

        val component = template.instantiate(
            designator = designator,
            x = offsetX,
            y = offsetY,
            layer = _uiState.value.activeLayer
        )
        val updated = board.copy(components = board.components + component)
        pushUndoAndApply(
            updated,
            if (_uiState.value.isBengali) "$designator যোগ করা হয়েছে" else "Added $designator"
        )
        _uiState.update {
            it.copy(
                selectedComponentId = component.id,
                selectedTraceId = null,
                selectedViaId = null,
                editorMode = EditorMode.LAYOUT
            )
        }
    }

    fun selectComponent(componentId: String?) {
        _uiState.update {
            it.copy(
                selectedComponentId = componentId,
                selectedTraceId = if (componentId != null) null else it.selectedTraceId,
                selectedViaId = if (componentId != null) null else it.selectedViaId
            )
        }
    }

    fun selectTrace(traceId: String?) {
        _uiState.update {
            it.copy(
                selectedTraceId = traceId,
                selectedComponentId = if (traceId != null) null else it.selectedComponentId,
                selectedViaId = if (traceId != null) null else it.selectedViaId
            )
        }
    }

    fun selectVia(viaId: String?) {
        _uiState.update {
            it.copy(
                selectedViaId = viaId,
                selectedComponentId = if (viaId != null) null else it.selectedComponentId,
                selectedTraceId = if (viaId != null) null else it.selectedTraceId
            )
        }
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedComponentId = null,
                selectedTraceId = null,
                selectedViaId = null
            )
        }
    }

    private var dragSnapshotPushed = false

    fun beginComponentDrag() {
        dragSnapshotPushed = false
    }

    fun moveComponentLive(componentId: String, newX: Float, newY: Float) {
        val board = _uiState.value.activeBoard ?: return
        val comp = board.components.firstOrNull { it.id == componentId } ?: return
        if (comp.isLocked) return

        val target = if (_uiState.value.snapToGrid) {
            PcbGeometry.snapPoint(BoardPoint(newX, newY), _uiState.value.gridMm)
        } else BoardPoint(newX, newY)

        val clampedX = target.x.coerceIn(0f, board.widthMm)
        val clampedY = target.y.coerceIn(0f, board.heightMm)

        if (!dragSnapshotPushed) {
            undoStack.addLast(board)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
            dragSnapshotPushed = true
        }

        val updated = board.copy(
            components = board.components.map {
                if (it.id == componentId) it.copy(x = clampedX, y = clampedY) else it
            }
        )
        applyBoard(updated)
    }

    fun endComponentDrag() {
        dragSnapshotPushed = false
    }

    fun rotateSelectedComponent() {
        val board = _uiState.value.activeBoard ?: return
        val id = _uiState.value.selectedComponentId ?: return
        val updated = board.copy(
            components = board.components.map {
                if (it.id == id && !it.isLocked) {
                    it.copy(rotationDeg = (it.rotationDeg + 90) % 360)
                } else it
            }
        )
        pushUndoAndApply(updated)
    }

    fun flipSelectedComponentLayer() {
        val board = _uiState.value.activeBoard ?: return
        val id = _uiState.value.selectedComponentId ?: return
        val updated = board.copy(
            components = board.components.map {
                if (it.id == id && !it.isLocked) {
                    val next = if (it.layer == TraceLayer.TOP) TraceLayer.BOTTOM else TraceLayer.TOP
                    it.copy(layer = next)
                } else it
            }
        )
        pushUndoAndApply(updated)
    }

    fun duplicateSelectedComponent() {
        val board = _uiState.value.activeBoard ?: return
        val id = _uiState.value.selectedComponentId ?: return
        val src = board.components.firstOrNull { it.id == id } ?: return
        val prefix = src.designator.takeWhile { it.isLetter() }.ifEmpty { "U" }
        val nextDes = PcbGeometry.nextDesignator(board, prefix)
        val copy = src.copy(
            id = UUID.randomUUID().toString(),
            designator = nextDes,
            x = (src.x + 4f).coerceAtMost(board.widthMm - 2f),
            y = (src.y + 4f).coerceAtMost(board.heightMm - 2f),
            isLocked = false
        )
        pushUndoAndApply(board.copy(components = board.components + copy))
        selectComponent(copy.id)
    }

    fun deleteSelected() {
        val board = _uiState.value.activeBoard ?: return
        val compId = _uiState.value.selectedComponentId
        val traceId = _uiState.value.selectedTraceId
        val viaId = _uiState.value.selectedViaId
        val updated = when {
            compId != null -> board.copy(components = board.components.filterNot { it.id == compId })
            traceId != null -> board.copy(traces = board.traces.filterNot { it.id == traceId })
            viaId != null -> board.copy(vias = board.vias.filterNot { it.id == viaId })
            else -> return
        }
        pushUndoAndApply(updated, if (_uiState.value.isBengali) "মুছে ফেলা হয়েছে" else "Deleted")
        clearSelection()
    }

    fun updateComponent(updatedComp: PcbComponent) {
        val board = _uiState.value.activeBoard ?: return
        val updated = board.copy(
            components = board.components.map { if (it.id == updatedComp.id) updatedComp else it }
        )
        pushUndoAndApply(updated)
    }

    fun updateTrace(updatedTrace: PcbTrace) {
        val board = _uiState.value.activeBoard ?: return
        val updated = board.copy(
            traces = board.traces.map { if (it.id == updatedTrace.id) updatedTrace else it }
        )
        pushUndoAndApply(updated)
    }

    fun updateBoardProperties(
        name: String,
        widthMm: Float,
        heightMm: Float,
        maskColor: SolderMaskColor,
        rules: DesignRules
    ) {
        val board = _uiState.value.activeBoard ?: return
        val updated = board.copy(
            name = name.trim().ifEmpty { board.name },
            widthMm = widthMm.coerceIn(15f, 200f),
            heightMm = heightMm.coerceIn(15f, 150f),
            maskColor = maskColor,
            rules = rules
        )
        pushUndoAndApply(updated)
    }

    fun setMaskColor(maskColor: SolderMaskColor) {
        val board = _uiState.value.activeBoard ?: return
        pushUndoAndApply(board.copy(maskColor = maskColor))
    }

    fun autoArrangeLayout() {
        val board = _uiState.value.activeBoard ?: return
        val arranged = PcbGeometry.autoArrangeComponents(board, _uiState.value.gridMm)
        pushUndoAndApply(
            board.copy(components = arranged),
            if (_uiState.value.isBengali) "অটো-সাজানো সম্পন্ন" else "Layout auto-arranged"
        )
    }

    // --- Routing interactions ---

    fun addTraceWaypoint(rawPoint: BoardPoint) {
        val board = _uiState.value.activeBoard ?: return
        val snappedPad = PcbGeometry.findNearestPad(board, rawPoint, snapRadiusMm = 1.8f)
        val pt = if (snappedPad != null) {
            BoardPoint(snappedPad.worldX, snappedPad.worldY)
        } else if (_uiState.value.snapToGrid) {
            PcbGeometry.snapPoint(rawPoint, _uiState.value.gridMm)
        } else {
            rawPoint
        }

        val state = _uiState.value
        val existing = state.activeTracePoints
        if (existing.isEmpty()) {
            _uiState.update {
                it.copy(
                    activeTracePoints = listOf(pt),
                    activeTraceNet = snappedPad?.pad?.netName ?: "",
                    hoverPoint = pt
                )
            }
            return
        }

        val last = existing.last()
        if (PcbGeometry.distance(last, pt) < 0.2f) return

        val bent = PcbGeometry.buildBentPoints(last, pt, state.bendMode)
        val newPoints = existing + bent.drop(1)
        val resolvedNet = state.activeTraceNet.ifEmpty { snappedPad?.pad?.netName ?: "" }

        // If user clicked another pad while routing, finish trace automatically for fast mobile workflow!
        if (snappedPad != null && existing.isNotEmpty()) {
            val trace = PcbTrace(
                netName = resolvedNet,
                layer = state.activeLayer,
                widthMm = state.traceWidthMm,
                points = newPoints
            )
            pushUndoAndApply(
                board.copy(traces = board.traces + trace),
                if (state.isBengali) "ট্রেস সংযুক্ত হয়েছে" else "Trace routed"
            )
            _uiState.update {
                it.copy(
                    activeTracePoints = emptyList(),
                    activeTraceNet = "",
                    hoverPoint = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    activeTracePoints = newPoints,
                    activeTraceNet = resolvedNet,
                    hoverPoint = pt
                )
            }
        }
    }

    fun updateHoverPoint(rawPoint: BoardPoint?) {
        val board = _uiState.value.activeBoard ?: return
        if (rawPoint == null) {
            _uiState.update { it.copy(hoverPoint = null) }
            return
        }
        val snappedPad = PcbGeometry.findNearestPad(board, rawPoint, snapRadiusMm = 1.6f)
        val pt = if (snappedPad != null) {
            BoardPoint(snappedPad.worldX, snappedPad.worldY)
        } else if (_uiState.value.snapToGrid) {
            PcbGeometry.snapPoint(rawPoint, _uiState.value.gridMm)
        } else {
            rawPoint
        }
        _uiState.update { it.copy(hoverPoint = pt) }
    }

    fun finishActiveTrace() {
        val state = _uiState.value
        val board = state.activeBoard ?: return
        if (state.activeTracePoints.size >= 2) {
            val trace = PcbTrace(
                netName = state.activeTraceNet,
                layer = state.activeLayer,
                widthMm = state.traceWidthMm,
                points = state.activeTracePoints
            )
            pushUndoAndApply(board.copy(traces = board.traces + trace))
        }
        _uiState.update {
            it.copy(
                activeTracePoints = emptyList(),
                activeTraceNet = "",
                hoverPoint = null
            )
        }
    }

    fun cancelActiveTrace() {
        _uiState.update {
            it.copy(
                activeTracePoints = emptyList(),
                activeTraceNet = "",
                hoverPoint = null
            )
        }
    }

    fun placeVia(rawPoint: BoardPoint) {
        val board = _uiState.value.activeBoard ?: return
        val pt = if (_uiState.value.snapToGrid) {
            PcbGeometry.snapPoint(rawPoint, _uiState.value.gridMm)
        } else rawPoint
        val clamped = BoardPoint(pt.x.coerceIn(0f, board.widthMm), pt.y.coerceIn(0f, board.heightMm))
        val nearbyTrace = PcbGeometry.hitTestTrace(board, clamped, toleranceMm = 0.8f)
        val via = PcbVia(
            x = clamped.x,
            y = clamped.y,
            outerDiameterMm = (_uiState.value.traceWidthMm * 1.9f).coerceAtLeast(0.8f),
            drillMm = (_uiState.value.traceWidthMm * 0.9f).coerceAtLeast(0.4f),
            netName = nearbyTrace?.netName ?: ""
        )
        pushUndoAndApply(
            board.copy(vias = board.vias + via),
            if (_uiState.value.isBengali) "ভায়া যোগ করা হয়েছে" else "Via placed"
        )
    }

    fun eraseAt(point: BoardPoint) {
        val board = _uiState.value.activeBoard ?: return
        val via = PcbGeometry.hitTestVia(board, point, toleranceMm = 1.4f)
        if (via != null) {
            pushUndoAndApply(board.copy(vias = board.vias.filterNot { it.id == via.id }))
            return
        }
        val trace = PcbGeometry.hitTestTrace(board, point, _uiState.value.activeLayer, toleranceMm = 1.2f)
        if (trace != null) {
            pushUndoAndApply(board.copy(traces = board.traces.filterNot { it.id == trace.id }))
        }
    }

    fun updateMeasurement(line: MeasurementLine?) {
        _uiState.update { it.copy(measurement = line) }
    }

    fun runDrcNow() {
        val board = _uiState.value.activeBoard ?: return
        val issues = DrcEngine.check(board)
        _uiState.update { it.copy(drcIssues = issues) }
    }

    fun generateExportContent(format: ExportFormat): String {
        val board = _uiState.value.activeBoard ?: return ""
        return GerberExporter.export(board, format)
    }
}
