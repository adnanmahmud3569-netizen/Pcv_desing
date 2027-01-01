package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ActiveTool
import com.example.model.BendMode
import com.example.model.EditorMode
import com.example.model.SolderMaskColor
import com.example.model.TraceLayer
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.DrcError
import com.example.ui.theme.LayerBotCopper
import com.example.ui.theme.LayerTopCopper
import com.example.ui.theme.PcbTeal
import com.example.viewmodel.StudioUiState

@Composable
fun BottomToolDock(
    state: StudioUiState,
    onOpenLibrary: () -> Unit,
    onOpenInspector: () -> Unit,
    onAutoArrange: () -> Unit,
    onRotate: () -> Unit,
    onFlipComponentLayer: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteSelected: () -> Unit,
    onZoomFit: () -> Unit,
    onToolChange: (ActiveTool) -> Unit,
    onLayerChange: (TraceLayer) -> Unit,
    onTraceWidthChange: (Float) -> Unit,
    onBendModeChange: (BendMode) -> Unit,
    onFinishTrace: () -> Unit,
    onCancelTrace: () -> Unit,
    onMaskColorChange: (SolderMaskColor) -> Unit,
    onTogglePreviewFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = CadSurface,
        tonalElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = CadBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            when (state.editorMode) {
                EditorMode.LAYOUT -> LayoutModeDock(
                    state = state,
                    onOpenLibrary = onOpenLibrary,
                    onOpenInspector = onOpenInspector,
                    onAutoArrange = onAutoArrange,
                    onRotate = onRotate,
                    onFlipComponentLayer = onFlipComponentLayer,
                    onDuplicate = onDuplicate,
                    onDeleteSelected = onDeleteSelected,
                    onZoomFit = onZoomFit
                )

                EditorMode.ROUTE -> RouteModeDock(
                    state = state,
                    onToolChange = onToolChange,
                    onLayerChange = onLayerChange,
                    onTraceWidthChange = onTraceWidthChange,
                    onBendModeChange = onBendModeChange,
                    onFinishTrace = onFinishTrace,
                    onCancelTrace = onCancelTrace,
                    onOpenInspector = onOpenInspector
                )

                EditorMode.PREVIEW -> PreviewModeDock(
                    state = state,
                    onMaskColorChange = onMaskColorChange,
                    onTogglePreviewFlip = onTogglePreviewFlip,
                    onZoomFit = onZoomFit
                )
            }
        }
    }
}

@Composable
private fun LayoutModeDock(
    state: StudioUiState,
    onOpenLibrary: () -> Unit,
    onOpenInspector: () -> Unit,
    onAutoArrange: () -> Unit,
    onRotate: () -> Unit,
    onFlipComponentLayer: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteSelected: () -> Unit,
    onZoomFit: () -> Unit
) {
    val hasComp = state.selectedComponentId != null
    val hasAnySelection = hasComp || state.selectedTraceId != null || state.selectedViaId != null
    val bn = state.isBengali

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        DockActionButton(
            icon = Icons.Outlined.Add,
            label = if (bn) "পার্টস" else "Add",
            accent = PcbTeal,
            highlighted = true,
            testTag = "add_component_button",
            onClick = onOpenLibrary
        )

        if (hasComp) {
            DockActionButton(
                icon = Icons.AutoMirrored.Filled.RotateRight,
                label = if (bn) "৯০°" else "Rotate",
                testTag = "rotate_component_button",
                onClick = onRotate
            )
            DockActionButton(
                icon = Icons.Outlined.Flip,
                label = if (bn) "পাশ বদল" else "Side",
                testTag = "flip_component_button",
                onClick = onFlipComponentLayer
            )
            DockActionButton(
                icon = Icons.Outlined.ContentCopy,
                label = if (bn) "কপি" else "Copy",
                testTag = "duplicate_component_button",
                onClick = onDuplicate
            )
        }

        DockActionButton(
            icon = Icons.Outlined.AutoAwesomeMosaic,
            label = if (bn) "অটো সাজাও" else "Arrange",
            testTag = "auto_arrange_button",
            onClick = onAutoArrange
        )

        DockActionButton(
            icon = Icons.Outlined.Tune,
            label = if (bn) (if (hasAnySelection) "এডিট" else "বোর্ড") else (if (hasAnySelection) "Edit" else "Board"),
            testTag = "inspector_button",
            onClick = onOpenInspector
        )

        if (hasAnySelection) {
            DockActionButton(
                icon = Icons.Outlined.DeleteOutline,
                label = if (bn) "ডিলিট" else "Delete",
                accent = DrcError,
                testTag = "delete_selected_button",
                onClick = onDeleteSelected
            )
        }

        DockActionButton(
            icon = Icons.Outlined.CenterFocusStrong,
            label = if (bn) "ফিট" else "Fit",
            testTag = "zoom_fit_button",
            onClick = onZoomFit
        )
    }
}

@Composable
private fun RouteModeDock(
    state: StudioUiState,
    onToolChange: (ActiveTool) -> Unit,
    onLayerChange: (TraceLayer) -> Unit,
    onTraceWidthChange: (Float) -> Unit,
    onBendModeChange: (BendMode) -> Unit,
    onFinishTrace: () -> Unit,
    onCancelTrace: () -> Unit,
    onOpenInspector: () -> Unit
) {
    val bn = state.isBengali
    val widths = listOf(0.25f, 0.4f, 0.6f, 0.8f, 1.2f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Sub-row 1: Active trace commit bar OR copper layer + width + bend chips
        if (state.activeTracePoints.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CadSurfaceElevated)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (bn) {
                        "পয়েন্ট: ${state.activeTracePoints.size} · ${state.activeLayer.shortLabel}"
                    } else {
                        "Pts: ${state.activeTracePoints.size} · ${state.activeLayer.shortLabel}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.activeLayer == TraceLayer.TOP) LayerTopCopper else LayerBotCopper,
                    modifier = Modifier.weight(1f)
                )
                SmallChip(
                    text = if (bn) "বাতিল" else "Cancel",
                    selected = false,
                    accent = DrcError,
                    icon = Icons.Outlined.Close,
                    testTag = "cancel_trace_button",
                    onClick = onCancelTrace
                )
                SmallChip(
                    text = if (bn) "শেষ করুন" else "Done",
                    selected = true,
                    accent = PcbTeal,
                    icon = Icons.Outlined.Check,
                    testTag = "finish_trace_button",
                    onClick = onFinishTrace
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                // Layer toggle chips
                SmallChip(
                    text = "TOP",
                    selected = state.activeLayer == TraceLayer.TOP,
                    accent = LayerTopCopper,
                    testTag = "layer_top_chip",
                    onClick = { onLayerChange(TraceLayer.TOP) }
                )
                SmallChip(
                    text = "BOT",
                    selected = state.activeLayer == TraceLayer.BOTTOM,
                    accent = LayerBotCopper,
                    testTag = "layer_bottom_chip",
                    onClick = { onLayerChange(TraceLayer.BOTTOM) }
                )
                Spacer(modifier = Modifier.width(2.dp))
                // Width selector
                widths.forEach { w ->
                    SmallChip(
                        text = "${w}mm",
                        selected = kotlin.math.abs(state.traceWidthMm - w) < 0.02f,
                        accent = PcbTeal,
                        testTag = "width_${w}_chip",
                        onClick = { onTraceWidthChange(w) }
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                BendMode.entries.forEach { bm ->
                    SmallChip(
                        text = bm.label,
                        selected = state.bendMode == bm,
                        accent = PcbTeal,
                        testTag = "bend_${bm.name.lowercase()}_chip",
                        onClick = { onBendModeChange(bm) }
                    )
                }
            }
        }

        // Sub-row 2: Tool icons
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            ActiveTool.entries.forEach { tool ->
                val icon = when (tool) {
                    ActiveTool.SELECT -> Icons.Outlined.TouchApp
                    ActiveTool.TRACE -> Icons.Outlined.Timeline
                    ActiveTool.VIA -> Icons.Outlined.RadioButtonChecked
                    ActiveTool.MEASURE -> Icons.Outlined.Straighten
                    ActiveTool.ERASE -> Icons.Outlined.DeleteSweep
                }
                val isSelected = state.activeTool == tool
                DockActionButton(
                    icon = icon,
                    label = if (bn) tool.labelBn else tool.labelEn,
                    accent = if (tool == ActiveTool.ERASE && isSelected) DrcError else PcbTeal,
                    highlighted = isSelected,
                    testTag = "tool_${tool.name.lowercase()}",
                    onClick = { onToolChange(tool) }
                )
            }
            if (state.selectedTraceId != null || state.selectedComponentId != null) {
                DockActionButton(
                    icon = Icons.Outlined.Tune,
                    label = if (bn) "এডিট" else "Edit",
                    testTag = "route_inspector_button",
                    onClick = onOpenInspector
                )
            }
        }
    }
}

@Composable
private fun PreviewModeDock(
    state: StudioUiState,
    onMaskColorChange: (SolderMaskColor) -> Unit,
    onTogglePreviewFlip: () -> Unit,
    onZoomFit: () -> Unit
) {
    val activeMask = state.activeBoard?.maskColor ?: SolderMaskColor.EMERALD
    val bn = state.isBengali

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp)
    ) {
        SolderMaskColor.entries.forEach { swatch ->
            val selected = activeMask == swatch
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(swatch.maskHex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) PcbTeal else CadBorder,
                        shape = CircleShape
                    )
                    .clickable { onMaskColorChange(swatch) }
                    .testTag("mask_${swatch.name.lowercase()}")
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = swatch.displayName,
                        modifier = Modifier.size(16.dp),
                        tint = if (swatch == SolderMaskColor.PEARL_WHITE) Color.Black else Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        DockActionButton(
            icon = Icons.Outlined.Flip,
            label = if (bn) (if (state.previewBottomMirrored) "উপরের পাশ" else "নিচের পাশ") else (if (state.previewBottomMirrored) "Front" else "Back"),
            accent = PcbTeal,
            highlighted = state.previewBottomMirrored,
            testTag = "preview_flip_button",
            onClick = onTogglePreviewFlip
        )

        DockActionButton(
            icon = Icons.Outlined.CenterFocusStrong,
            label = if (bn) "ফিট" else "Fit",
            testTag = "preview_fit_button",
            onClick = onZoomFit
        )
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    highlighted: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = if (highlighted) 1.dp else 0.dp,
                color = if (highlighted) accent.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(20.dp),
            tint = if (highlighted) accent else accent.copy(alpha = 0.9f)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallChip(
    text: String,
    selected: Boolean,
    accent: Color,
    icon: ImageVector? = null,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else CadSurfaceElevated)
            .border(
                width = 1.dp,
                color = if (selected) accent else CadBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
