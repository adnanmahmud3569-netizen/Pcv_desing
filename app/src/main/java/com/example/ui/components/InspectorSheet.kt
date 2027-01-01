package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.DesignRules
import com.example.model.PcbBoard
import com.example.model.PcbComponent
import com.example.model.PcbTrace
import com.example.model.SolderMaskColor
import com.example.model.TraceLayer
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.PcbTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectorSheet(
    isBengali: Boolean,
    board: PcbBoard,
    selectedComponent: PcbComponent?,
    selectedTrace: PcbTrace?,
    onSaveComponent: (PcbComponent) -> Unit,
    onSaveTrace: (PcbTrace) -> Unit,
    onSaveBoard: (String, Float, Float, SolderMaskColor, DesignRules) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            when {
                selectedComponent != null -> ComponentEditorContent(
                    isBengali = isBengali,
                    component = selectedComponent,
                    onSave = {
                        onSaveComponent(it)
                        onDismiss()
                    }
                )
                selectedTrace != null -> TraceEditorContent(
                    isBengali = isBengali,
                    trace = selectedTrace,
                    onSave = {
                        onSaveTrace(it)
                        onDismiss()
                    }
                )
                else -> BoardEditorContent(
                    isBengali = isBengali,
                    board = board,
                    onSave = { name, w, h, mask, rules ->
                        onSaveBoard(name, w, h, mask, rules)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun ComponentEditorContent(
    isBengali: Boolean,
    component: PcbComponent,
    onSave: (PcbComponent) -> Unit
) {
    var designator by remember(component.id) { mutableStateOf(component.designator) }
    var value by remember(component.id) { mutableStateOf(component.value) }
    var posX by remember(component.id) { mutableStateOf(component.x.toString()) }
    var posY by remember(component.id) { mutableStateOf(component.y.toString()) }
    var rotation by remember(component.id) { mutableStateOf(component.rotationDeg) }
    var layer by remember(component.id) { mutableStateOf(component.layer) }
    var locked by remember(component.id) { mutableStateOf(component.isLocked) }
    var padNets by remember(component.id) {
        mutableStateOf(component.pads.map { it.netName })
    }

    Text(
        text = if (isBengali) "কম্পোনেন্ট প্রপার্টিজ" else "Component Inspector",
        style = MaterialTheme.typography.headlineSmall
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = designator,
            onValueChange = { designator = it },
            label = { Text(if (isBengali) "নাম (Ref)" else "Designator") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text(if (isBengali) "মান (Value)" else "Value") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = posX,
            onValueChange = { posX = it },
            label = { Text("X (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = posY,
            onValueChange = { posY = it },
            label = { Text("Y (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    Text(
        text = if (isBengali) "রোটেশন ও লেয়ার" else "Rotation & Layer",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0, 90, 180, 270).forEach { deg ->
            FilterChip(
                selected = rotation == deg,
                onClick = { rotation = deg },
                label = { Text("$deg°") }
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TraceLayer.entries.forEach { l ->
            FilterChip(
                selected = layer == l,
                onClick = { layer = l },
                label = { Text(l.fullLabel) }
            )
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (isBengali) "পজিশন লক করুন" else "Lock Position")
        Switch(checked = locked, onCheckedChange = { locked = it })
    }

    HorizontalDivider(color = CadBorder)
    Text(
        text = if (isBengali) "প্যাড নেট কানেকশন (Ratsnest-এর জন্য)" else "Pad Net Assignments (Ratsnest)",
        style = MaterialTheme.typography.titleSmall,
        color = PcbTeal
    )
    component.pads.forEachIndexed { idx, pad ->
        OutlinedTextField(
            value = padNets.getOrElse(idx) { "" },
            onValueChange = { net ->
                padNets = padNets.toMutableList().also { it[idx] = net.uppercase() }
            },
            label = { Text("Pin ${pad.number} Net (e.g. VCC, GND)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Button(
        onClick = {
            onSave(
                component.copy(
                    designator = designator.trim().ifEmpty { component.designator },
                    value = value.trim(),
                    x = posX.toFloatOrNull() ?: component.x,
                    y = posY.toFloatOrNull() ?: component.y,
                    rotationDeg = rotation,
                    layer = layer,
                    isLocked = locked,
                    pads = component.pads.mapIndexed { idx, p ->
                        p.copy(netName = padNets.getOrElse(idx) { p.netName }.trim().uppercase())
                    }
                )
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_component_button")
    ) {
        Text(if (isBengali) "আপডেট করুন" else "Apply Changes")
    }
}

@Composable
private fun TraceEditorContent(
    isBengali: Boolean,
    trace: PcbTrace,
    onSave: (PcbTrace) -> Unit
) {
    var net by remember(trace.id) { mutableStateOf(trace.netName) }
    var width by remember(trace.id) { mutableStateOf(trace.widthMm.toString()) }
    var layer by remember(trace.id) { mutableStateOf(trace.layer) }

    Text(
        text = if (isBengali) "ট্রেস প্রপার্টিজ" else "Trace Inspector",
        style = MaterialTheme.typography.headlineSmall
    )
    OutlinedTextField(
        value = net,
        onValueChange = { net = it.uppercase() },
        label = { Text("Net Name (e.g. VCC, GND, OUT)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = width,
        onValueChange = { width = it },
        label = { Text(if (isBengali) "ট্রেস চওড়া (mm)" else "Trace Width (mm)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TraceLayer.entries.forEach { l ->
            FilterChip(
                selected = layer == l,
                onClick = { layer = l },
                label = { Text(l.fullLabel) }
            )
        }
    }
    Button(
        onClick = {
            onSave(
                trace.copy(
                    netName = net.trim().uppercase(),
                    widthMm = (width.toFloatOrNull() ?: trace.widthMm).coerceIn(0.15f, 3.0f),
                    layer = layer
                )
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_trace_button")
    ) {
        Text(if (isBengali) "আপডেট করুন" else "Apply Changes")
    }
}

@Composable
private fun BoardEditorContent(
    isBengali: Boolean,
    board: PcbBoard,
    onSave: (String, Float, Float, SolderMaskColor, DesignRules) -> Unit
) {
    var name by remember(board.id) { mutableStateOf(board.name) }
    var width by remember(board.id) { mutableStateOf(board.widthMm.toString()) }
    var height by remember(board.id) { mutableStateOf(board.heightMm.toString()) }
    var minClear by remember(board.id) { mutableStateOf(board.rules.minClearanceMm.toString()) }
    var minTrace by remember(board.id) { mutableStateOf(board.rules.minTraceWidthMm.toString()) }
    var mask by remember(board.id) { mutableStateOf(board.maskColor) }

    Text(
        text = if (isBengali) "বোর্ড সেটিংস ও সাইজ" else "Board Outline & Rules",
        style = MaterialTheme.typography.headlineSmall
    )
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(if (isBengali) "প্রজেক্টের নাম" else "Project Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = width,
            onValueChange = { width = it },
            label = { Text(if (isBengali) "প্রস্থ (mm)" else "Width (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = height,
            onValueChange = { height = it },
            label = { Text(if (isBengali) "উচ্চতা (mm)" else "Height (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = minClear,
            onValueChange = { minClear = it },
            label = { Text(if (isBengali) "DRC ক্লিয়ারেন্স (mm)" else "Min Clearance (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = minTrace,
            onValueChange = { minTrace = it },
            label = { Text(if (isBengali) "সর্বনিম্ন ট্রেস (mm)" else "Min Trace (mm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
    Button(
        onClick = {
            onSave(
                name,
                width.toFloatOrNull() ?: board.widthMm,
                height.toFloatOrNull() ?: board.heightMm,
                mask,
                DesignRules(
                    minClearanceMm = (minClear.toFloatOrNull() ?: 0.2f).coerceIn(0.1f, 2f),
                    minTraceWidthMm = (minTrace.toFloatOrNull() ?: 0.2f).coerceIn(0.1f, 2f)
                )
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_board_button")
    ) {
        Text(if (isBengali) "বোর্ড আপডেট করুন" else "Save Board Settings")
    }
}
