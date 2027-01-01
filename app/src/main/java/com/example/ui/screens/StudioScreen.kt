package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.canvas.PcbCanvas
import com.example.ui.components.BottomToolDock
import com.example.ui.components.ComponentLibrarySheet
import com.example.ui.components.DrcReportSheet
import com.example.ui.components.ExportSheet
import com.example.ui.components.InspectorSheet
import com.example.ui.components.LayersAndSettingsSheet
import com.example.ui.components.TopStudioBar
import com.example.viewmodel.PcbStudioViewModel
import com.example.viewmodel.StudioUiState
import kotlinx.coroutines.launch

@Composable
fun StudioScreen(
    state: StudioUiState,
    viewModel: PcbStudioViewModel
) {
    val board = state.activeBoard ?: return
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showLibrary by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }
    var showLayers by remember { mutableStateOf(false) }
    var showDrc by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }

    BackHandler {
        if (state.activeTracePoints.isNotEmpty()) {
            viewModel.cancelActiveTrace()
        } else {
            viewModel.goBackToHub()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopStudioBar(
                state = state,
                onBack = { viewModel.goBackToHub() },
                onUndo = { viewModel.undo() },
                onRedo = { viewModel.redo() },
                onModeChange = { viewModel.setEditorMode(it) },
                onOpenDrc = {
                    viewModel.runDrcNow()
                    showDrc = true
                },
                onOpenLayers = { showLayers = true },
                onOpenExport = { showExport = true }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                PcbCanvas(
                    state = state,
                    onSelectComponent = { viewModel.selectComponent(it) },
                    onSelectTrace = { viewModel.selectTrace(it) },
                    onSelectVia = { viewModel.selectVia(it) },
                    onClearSelection = { viewModel.clearSelection() },
                    onBeginDragComponent = { viewModel.beginComponentDrag() },
                    onMoveComponentLive = { id, x, y -> viewModel.moveComponentLive(id, x, y) },
                    onEndDragComponent = { viewModel.endComponentDrag() },
                    onAddTraceWaypoint = { viewModel.addTraceWaypoint(it) },
                    onUpdateHoverPoint = { viewModel.updateHoverPoint(it) },
                    onPlaceVia = { viewModel.placeVia(it) },
                    onEraseAt = { viewModel.eraseAt(it) },
                    onUpdateMeasurement = { viewModel.updateMeasurement(it) },
                    onFocusConsumed = { viewModel.clearFocusTarget() }
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                )
            }

            BottomToolDock(
                state = state,
                onOpenLibrary = { showLibrary = true },
                onOpenInspector = { showInspector = true },
                onAutoArrange = { viewModel.autoArrangeLayout() },
                onRotate = { viewModel.rotateSelectedComponent() },
                onFlipComponentLayer = { viewModel.flipSelectedComponentLayer() },
                onDuplicate = { viewModel.duplicateSelectedComponent() },
                onDeleteSelected = { viewModel.deleteSelected() },
                onZoomFit = { viewModel.triggerZoomFit() },
                onToolChange = { viewModel.setActiveTool(it) },
                onLayerChange = { viewModel.setActiveLayer(it) },
                onTraceWidthChange = { viewModel.setTraceWidth(it) },
                onBendModeChange = { viewModel.setBendMode(it) },
                onFinishTrace = { viewModel.finishActiveTrace() },
                onCancelTrace = { viewModel.cancelActiveTrace() },
                onMaskColorChange = { viewModel.setMaskColor(it) },
                onTogglePreviewFlip = { viewModel.togglePreviewFlip() }
            )
        }
    }

    if (showLibrary) {
        ComponentLibrarySheet(
            isBengali = state.isBengali,
            onSelect = { viewModel.addComponent(it) },
            onDismiss = { showLibrary = false }
        )
    }

    if (showInspector) {
        InspectorSheet(
            isBengali = state.isBengali,
            board = board,
            selectedComponent = board.components.firstOrNull { it.id == state.selectedComponentId },
            selectedTrace = board.traces.firstOrNull { it.id == state.selectedTraceId },
            onSaveComponent = { viewModel.updateComponent(it) },
            onSaveTrace = { viewModel.updateTrace(it) },
            onSaveBoard = { name, w, h, mask, rules ->
                viewModel.updateBoardProperties(name, w, h, mask, rules)
            },
            onDismiss = { showInspector = false }
        )
    }

    if (showLayers) {
        LayersAndSettingsSheet(
            state = state,
            onUpdateLayers = { viewModel.updateLayers(it) },
            onGridChange = { viewModel.setGridMm(it) },
            onToggleSnap = { viewModel.toggleSnapToGrid() },
            onUnitChange = { viewModel.setUnitMode(it) },
            onToggleLanguage = { viewModel.toggleLanguage() },
            onDismiss = { showLayers = false }
        )
    }

    if (showDrc) {
        DrcReportSheet(
            isBengali = state.isBengali,
            issues = state.drcIssues,
            onJumpToIssue = { viewModel.focusOnPoint(it) },
            onDismiss = { showDrc = false }
        )
    }

    if (showExport) {
        ExportSheet(
            isBengali = state.isBengali,
            boardName = board.name,
            generateContent = { viewModel.generateExportContent(it) },
            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { showExport = false }
        )
    }
}
