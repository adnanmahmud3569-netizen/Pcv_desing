package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.engine.PcbGeometry
import com.example.model.ActiveTool
import com.example.model.BoardPoint
import com.example.model.EditorMode
import com.example.model.MeasurementLine
import com.example.model.TraceLayer
import com.example.ui.canvas.PcbCanvasRenderer.drawActiveTracePreview
import com.example.ui.canvas.PcbCanvasRenderer.drawAirwires
import com.example.ui.canvas.PcbCanvasRenderer.drawBoardSubstrate
import com.example.ui.canvas.PcbCanvasRenderer.drawComponentsAndPads
import com.example.ui.canvas.PcbCanvasRenderer.drawDrcMarkers
import com.example.ui.canvas.PcbCanvasRenderer.drawGrid
import com.example.ui.canvas.PcbCanvasRenderer.drawMeasurement
import com.example.ui.canvas.PcbCanvasRenderer.drawTraces
import com.example.ui.canvas.PcbCanvasRenderer.drawVias
import com.example.ui.theme.CadVoid
import com.example.ui.theme.PcbTeal
import com.example.viewmodel.StudioUiState
import kotlin.math.hypot
import kotlin.math.min

@Composable
fun PcbCanvas(
    state: StudioUiState,
    onSelectComponent: (String?) -> Unit,
    onSelectTrace: (String?) -> Unit,
    onSelectVia: (String?) -> Unit,
    onClearSelection: () -> Unit,
    onBeginDragComponent: () -> Unit,
    onMoveComponentLive: (String, Float, Float) -> Unit,
    onEndDragComponent: () -> Unit,
    onAddTraceWaypoint: (BoardPoint) -> Unit,
    onUpdateHoverPoint: (BoardPoint?) -> Unit,
    onPlaceVia: (BoardPoint) -> Unit,
    onEraseAt: (BoardPoint) -> Unit,
    onUpdateMeasurement: (MeasurementLine?) -> Unit,
    onFocusConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val board = state.activeBoard ?: return
    val currentState by rememberUpdatedState(state)
    val currentBoard by rememberUpdatedState(board)

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(16f) }
    var offsetX by remember { mutableFloatStateOf(60f) }
    var offsetY by remember { mutableFloatStateOf(180f) }

    val mirrorPreview = state.editorMode == EditorMode.PREVIEW && state.previewBottomMirrored

    fun fitBoard(size: IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        val marginPx = 56f
        val sx = (size.width - marginPx * 2f) / board.widthMm
        val sy = (size.height - marginPx * 2f) / board.heightMm
        val fitScale = min(sx, sy).coerceIn(4f, 40f)
        scale = fitScale
        offsetX = (size.width - board.widthMm * fitScale) / 2f
        offsetY = (size.height - board.heightMm * fitScale) / 2f
    }

    LaunchedEffect(state.zoomFitTrigger, board.id, viewportSize) {
        if (viewportSize != IntSize.Zero) {
            fitBoard(viewportSize)
        }
    }

    LaunchedEffect(state.focusTarget) {
        val target = state.focusTarget ?: return@LaunchedEffect
        if (viewportSize != IntSize.Zero) {
            val focusScale = scale.coerceAtLeast(18f)
            scale = focusScale
            val tx = if (mirrorPreview) board.widthMm - target.x else target.x
            offsetX = viewportSize.width / 2f - tx * focusScale
            offsetY = viewportSize.height / 2f - target.y * focusScale
        }
        onFocusConsumed()
    }

    val overlappingIds = remember(board.components) {
        PcbCanvasRenderer.computeOverlappingComponentIds(board)
    }

    val transform = CanvasTransform(
        scalePxPerMm = scale,
        offsetX = offsetX,
        offsetY = offsetY,
        mirrorX = mirrorPreview,
        boardWidthMm = board.widthMm
    )
    val latestTransform by rememberUpdatedState(transform)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CadVoid)
            .onSizeChanged { viewportSize = it }
            .testTag("pcb_canvas")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(board.id) {
                    detectTapGestures { tapOffset ->
                        val st = currentState
                        val bd = currentBoard
                        val t = latestTransform
                        val worldPt = t.screenToWorld(tapOffset)

                        if (st.editorMode == EditorMode.PREVIEW) return@detectTapGestures

                        when {
                            st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.TRACE -> {
                                onAddTraceWaypoint(worldPt)
                            }
                            st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.VIA -> {
                                onPlaceVia(worldPt)
                            }
                            st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.ERASE -> {
                                onEraseAt(worldPt)
                            }
                            else -> {
                                val hitComp = PcbGeometry.hitTestComponent(bd, worldPt)
                                if (hitComp != null) {
                                    onSelectComponent(hitComp.id)
                                    return@detectTapGestures
                                }
                                val hitVia = PcbGeometry.hitTestVia(bd, worldPt)
                                if (hitVia != null) {
                                    onSelectVia(hitVia.id)
                                    return@detectTapGestures
                                }
                                val hitTrace = PcbGeometry.hitTestTrace(bd, worldPt, st.activeLayer)
                                if (hitTrace != null) {
                                    onSelectTrace(hitTrace.id)
                                    return@detectTapGestures
                                }
                                onClearSelection()
                            }
                        }
                    }
                }
                .pointerInput(board.id) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val st = currentState
                        val bd = currentBoard
                        val startTransform = latestTransform
                        val startWorld = startTransform.screenToWorld(firstDown.position)

                        var draggingComponentId: String? = null
                        var compOffsetDx = 0f
                        var compOffsetDy = 0f
                        var measureStart: BoardPoint? = null
                        var isRoutingGesture = false

                        if (st.editorMode == EditorMode.LAYOUT ||
                            (st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.SELECT)
                        ) {
                            val hit = PcbGeometry.hitTestComponent(bd, startWorld)
                            if (hit != null && !hit.isLocked &&
                                (hit.id == st.selectedComponentId || st.editorMode == EditorMode.LAYOUT)
                            ) {
                                draggingComponentId = hit.id
                                compOffsetDx = hit.x - startWorld.x
                                compOffsetDy = hit.y - startWorld.y
                                onSelectComponent(hit.id)
                                onBeginDragComponent()
                            }
                        } else if (st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.MEASURE) {
                            measureStart = startWorld
                        } else if (st.editorMode == EditorMode.ROUTE && st.activeTool == ActiveTool.TRACE) {
                            isRoutingGesture = true
                        }

                        var movedEnough = false
                        var multiTouch = false

                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                multiTouch = true
                                draggingComponentId = null
                                measureStart = null
                                isRoutingGesture = false

                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val oldScale = scale
                                val newScale = (oldScale * zoomChange).coerceIn(4f, 60f)
                                val centroid = pressed.fold(Offset.Zero) { acc, c -> acc + c.position } / pressed.size.toFloat()

                                // Zoom around pinch centroid
                                val worldX = (centroid.x - offsetX) / oldScale
                                val worldY = (centroid.y - offsetY) / oldScale
                                scale = newScale
                                offsetX = centroid.x - worldX * newScale + panChange.x
                                offsetY = centroid.y - worldY * newScale + panChange.y
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressed.size == 1 && !multiTouch) {
                                val change = pressed[0]
                                val delta = change.position - change.previousPosition
                                if (hypot(delta.x, delta.y) > 0.5f) {
                                    movedEnough = true
                                }
                                if (draggingComponentId != null && movedEnough) {
                                    val worldNow = latestTransform.screenToWorld(change.position)
                                    onMoveComponentLive(
                                        draggingComponentId!!,
                                        worldNow.x + compOffsetDx,
                                        worldNow.y + compOffsetDy
                                    )
                                    change.consume()
                                } else if (measureStart != null && movedEnough) {
                                    val worldNow = latestTransform.screenToWorld(change.position)
                                    onUpdateMeasurement(MeasurementLine(measureStart!!, worldNow))
                                    change.consume()
                                } else if (isRoutingGesture && movedEnough) {
                                    // Offset cursor slightly above finger so tip stays visible
                                    val offsetPos = Offset(change.position.x, change.position.y - 44f)
                                    val worldNow = latestTransform.screenToWorld(offsetPos)
                                    onUpdateHoverPoint(worldNow)
                                    change.consume()
                                } else if (movedEnough) {
                                    // Single finger pan on empty space
                                    offsetX += delta.x
                                    offsetY += delta.y
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (draggingComponentId != null) {
                            onEndDragComponent()
                        }
                    }
                }
        ) {
            val isPreview = state.editorMode == EditorMode.PREVIEW
            val maskTint = Color(board.maskColor.copperTintHex)

            if (state.layers.grid && !isPreview) {
                drawGrid(board, transform, state.gridMm)
            }

            drawBoardSubstrate(
                board = board,
                t = transform,
                isPreview = isPreview,
                showOutline = state.layers.boardOutline,
                unitMode = state.unitMode
            )

            // Bottom Copper
            if (state.layers.bottomCopper || (isPreview && state.previewBottomMirrored)) {
                drawTraces(
                    traces = board.traces.filter { it.layer == TraceLayer.BOTTOM },
                    t = transform,
                    selectedTraceId = state.selectedTraceId,
                    activeLayer = state.activeLayer,
                    isPreview = isPreview,
                    copperTint = maskTint,
                    alphaScale = if (state.previewBottomMirrored) 0.92f else 0.42f
                )
            }

            // Top Copper
            if (state.layers.topCopper || (isPreview && !state.previewBottomMirrored)) {
                drawTraces(
                    traces = board.traces.filter { it.layer == TraceLayer.TOP },
                    t = transform,
                    selectedTraceId = state.selectedTraceId,
                    activeLayer = state.activeLayer,
                    isPreview = isPreview,
                    copperTint = maskTint,
                    alphaScale = if (!state.previewBottomMirrored) 0.92f else 0.35f
                )
            }

            // Ratsnest airwires (critical in Layout Mode & Route Mode)
            if (state.layers.ratsnest && !isPreview) {
                drawAirwires(state.airwires, transform)
            }

            drawComponentsAndPads(
                board = board,
                t = transform,
                editorMode = state.editorMode,
                layers = state.layers,
                selectedComponentId = state.selectedComponentId,
                overlappingIds = overlappingIds
            )

            drawVias(
                board = board,
                t = transform,
                selectedViaId = state.selectedViaId,
                isPreview = isPreview
            )

            if (!isPreview) {
                drawDrcMarkers(state.drcIssues, transform)
            }

            if (state.editorMode == EditorMode.ROUTE && state.activeTool == ActiveTool.TRACE) {
                drawActiveTracePreview(
                    points = state.activeTracePoints,
                    hoverPoint = state.hoverPoint,
                    activeLayer = state.activeLayer,
                    widthMm = state.traceWidthMm,
                    bendMode = state.bendMode,
                    t = transform
                )
            }

            state.measurement?.let { line ->
                drawMeasurement(line, transform, state.unitMode)
            }
        }

        // Subtle coordinate & zoom telemetry pill (top-left over canvas)
        val selectedComp = board.components.firstOrNull { it.id == state.selectedComponentId }
        val pillText = when {
            selectedComp != null -> "${selectedComp.designator} · ${PcbGeometry.formatCoordPair(BoardPoint(selectedComp.x, selectedComp.y), state.unitMode)}"
            state.editorMode == EditorMode.PREVIEW -> {
                if (state.previewBottomMirrored) {
                    if (state.isBengali) "নিচের পাশ (Mirrored)" else "Bottom View (Mirrored)"
                } else {
                    if (state.isBengali) "উপরের পাশ (Top View)" else "Top View"
                }
            }
            else -> "${state.boardSummary(board, state.unitMode)} · Grid ${state.gridMm}mm"
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = pillText,
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedComp != null) PcbTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

private fun StudioUiState.boardSummary(board: com.example.model.PcbBoard, unit: com.example.model.UnitMode): String {
    return if (unit == com.example.model.UnitMode.MM) {
        "${board.widthMm.toInt()}×${board.heightMm.toInt()}mm"
    } else {
        "${(board.widthMm * PcbGeometry.MM_TO_MIL).toInt()}×${(board.heightMm * PcbGeometry.MM_TO_MIL).toInt()}mil"
    }
}
