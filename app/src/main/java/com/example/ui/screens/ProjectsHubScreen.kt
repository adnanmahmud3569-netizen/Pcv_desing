package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.PcbGeometry
import com.example.model.PcbBoard
import com.example.model.SolderMaskColor
import com.example.model.TraceLayer
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.CadVoid
import com.example.ui.theme.DrcError
import com.example.ui.theme.LayerBoardEdge
import com.example.ui.theme.LayerBotCopper
import com.example.ui.theme.LayerPadGold
import com.example.ui.theme.LayerTopCopper
import com.example.ui.theme.PcbTeal
import com.example.viewmodel.StudioUiState
import kotlin.math.max
import kotlin.math.min

@Composable
fun ProjectsHubScreen(
    state: StudioUiState,
    onOpenBoard: (PcbBoard) -> Unit,
    onCreateBoard: (String, Float, Float, SolderMaskColor) -> Unit,
    onDuplicateBoard: (PcbBoard) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val bn = state.isBengali
    var showNewDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CadVoid,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewDialog = true },
                containerColor = PcbTeal,
                contentColor = CadVoid,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("new_board_fab")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_new_board)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PcbTeal.copy(alpha = 0.14f))
                        .border(1.dp, PcbTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = PcbTeal,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TraceCraft",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (bn) "পিসিবি লেআউট ও রাউটিং স্টুডিও" else "PCB Layout & Routing Studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = PcbTeal
                    )
                }
                IconButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("hub_language_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = "Toggle Bengali / English",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick capability strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                StatChip(
                    label = if (bn) "লেআউট মোড" else "Layout Mode",
                    value = if (bn) "Ratsnest" else "Ratsnest",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = if (bn) "রাউটিং" else "Routing",
                    value = "2-Layer",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = if (bn) "এক্সপোর্ট" else "Export",
                    value = "Gerber",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (bn) "আপনার প্রজেক্টসমূহ (${state.boards.size})" else "Your Boards (${state.boards.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.boards, key = { it.id }) { board ->
                    BoardCard(
                        board = board,
                        isBengali = bn,
                        onOpen = { onOpenBoard(board) },
                        onDuplicate = { onDuplicateBoard(board) },
                        onDelete = { onDeleteBoard(board.id) }
                    )
                }
            }
        }
    }

    if (showNewDialog) {
        NewBoardDialog(
            isBengali = bn,
            onCreate = { name, w, h, mask ->
                onCreateBoard(name, w, h, mask)
                showNewDialog = false
            },
            onDismiss = { showNewDialog = false }
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CadSurface)
            .border(0.5.dp, CadBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = PcbTeal,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun BoardCard(
    board: PcbBoard,
    isBengali: Boolean,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val unroutedCount = remember(board) { PcbGeometry.computeAirwires(board).size }

    Surface(
        color = CadSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, CadBorder, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("board_card_${board.id}")
    ) {
        Column {
            // Live mini-PCB thumbnail
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(CadSurfaceElevated)
                    .padding(14.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scale = min(
                        (size.width - 12f) / board.widthMm,
                        (size.height - 12f) / board.heightMm
                    )
                    val bw = board.widthMm * scale
                    val bh = board.heightMm * scale
                    val ox = (size.width - bw) / 2f
                    val oy = (size.height - bh) / 2f
                    val cr = board.cornerRadiusMm * scale

                    drawRoundRect(
                        color = Color(board.maskColor.maskHex),
                        topLeft = Offset(ox, oy),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                    drawRoundRect(
                        color = LayerBoardEdge.copy(alpha = 0.75f),
                        topLeft = Offset(ox, oy),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.6f)
                    )

                    board.traces.forEach { t ->
                        if (t.points.size >= 2) {
                            val path = Path().apply {
                                moveTo(ox + t.points[0].x * scale, oy + t.points[0].y * scale)
                                for (i in 1 until t.points.size) {
                                    lineTo(ox + t.points[i].x * scale, oy + t.points[i].y * scale)
                                }
                            }
                            drawPath(
                                path = path,
                                color = if (t.layer == TraceLayer.TOP) LayerTopCopper.copy(alpha = 0.85f)
                                else LayerBotCopper.copy(alpha = 0.7f),
                                style = Stroke(
                                    width = (t.widthMm * scale).coerceAtLeast(2f),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    PcbGeometry.getAllWorldPads(board).forEach { wp ->
                        val r = (max(wp.effectiveWidthMm, wp.effectiveHeightMm) / 2f * scale).coerceAtLeast(2.2f)
                        drawCircle(
                            color = LayerPadGold,
                            radius = r,
                            center = Offset(ox + wp.worldX * scale, oy + wp.worldY * scale)
                        )
                    }

                    board.mountingHoles.forEach { mh ->
                        drawCircle(
                            color = CadVoid,
                            radius = (mh.drillMm / 2f * scale).coerceAtLeast(2.5f),
                            center = Offset(ox + mh.x * scale, oy + mh.y * scale)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = board.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val meta = if (isBengali) {
                        "${board.widthMm.toInt()}×${board.heightMm.toInt()}mm · ${board.components.size} পার্টস · ${board.traces.size} ট্রেস · $unroutedCount বাকি"
                    } else {
                        "${board.widthMm.toInt()}×${board.heightMm.toInt()}mm · ${board.components.size} parts · ${board.traces.size} traces · $unroutedCount unrouted"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onDuplicate) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.cd_duplicate),
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        modifier = Modifier.size(20.dp),
                        tint = DrcError.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NewBoardDialog(
    isBengali: Boolean,
    onCreate: (String, Float, Float, SolderMaskColor) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("50") }
    var height by remember { mutableStateOf("35") }
    var mask by remember { mutableStateOf(SolderMaskColor.EMERALD) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CadSurface,
        title = {
            Text(if (isBengali) "নতুন PCB বোর্ড তৈরি করুন" else "Create New PCB Board")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isBengali) "বোর্ডের নাম" else "Board Name") },
                    placeholder = { Text("e.g. Sensor Node v1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_board_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = width,
                        onValueChange = { width = it },
                        label = { Text("W (mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("H (mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (isBengali) "সোল্ডার মাস্ক রঙ" else "Solder Mask Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SolderMaskColor.entries.forEach { swatch ->
                        val selected = mask == swatch
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatch.maskHex))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) PcbTeal else CadBorder,
                                    shape = CircleShape
                                )
                                .clickable { mask = swatch }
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
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name.ifBlank { if (isBengali) "নতুন বোর্ড" else "Untitled PCB" },
                        width.toFloatOrNull() ?: 50f,
                        height.toFloatOrNull() ?: 35f,
                        mask
                    )
                },
                modifier = Modifier.testTag("create_board_confirm_button")
            ) {
                Text(if (isBengali) "তৈরি করুন" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBengali) "বাতিল" else "Cancel")
            }
        }
    )
}
