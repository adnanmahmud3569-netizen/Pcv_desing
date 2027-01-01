package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.LayerVisibility
import com.example.model.UnitMode
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.LayerBoardEdge
import com.example.ui.theme.LayerBotCopper
import com.example.ui.theme.LayerCourtyard
import com.example.ui.theme.LayerGridMajor
import com.example.ui.theme.LayerPadGold
import com.example.ui.theme.LayerRatsnest
import com.example.ui.theme.LayerSilkscreen
import com.example.ui.theme.LayerTopCopper
import com.example.viewmodel.StudioUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayersAndSettingsSheet(
    state: StudioUiState,
    onUpdateLayers: ((LayerVisibility) -> LayerVisibility) -> Unit,
    onGridChange: (Float) -> Unit,
    onToggleSnap: () -> Unit,
    onUnitChange: (UnitMode) -> Unit,
    onToggleLanguage: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bn = state.isBengali
    val layers = state.layers

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (bn) "লেয়ার ও সেটিংস" else "Layers & Settings",
                style = MaterialTheme.typography.headlineSmall
            )

            LayerToggleRow(if (bn) "Top Copper (উপরের তামা)" else "Top Copper", LayerTopCopper, layers.topCopper) {
                onUpdateLayers { l -> l.copy(topCopper = it) }
            }
            LayerToggleRow(if (bn) "Bottom Copper (নিচের তামা)" else "Bottom Copper", LayerBotCopper, layers.bottomCopper) {
                onUpdateLayers { l -> l.copy(bottomCopper = it) }
            }
            LayerToggleRow(if (bn) "Silkscreen (লেবেল ও আউটলাইন)" else "Silkscreen", LayerSilkscreen, layers.silkscreen) {
                onUpdateLayers { l -> l.copy(silkscreen = it) }
            }
            LayerToggleRow(if (bn) "Pads & Holes" else "Pads & Holes", LayerPadGold, layers.pads) {
                onUpdateLayers { l -> l.copy(pads = it) }
            }
            LayerToggleRow(if (bn) "Ratsnest (অসম্পূর্ণ নেট লাইন)" else "Ratsnest Airwires", LayerRatsnest, layers.ratsnest) {
                onUpdateLayers { l -> l.copy(ratsnest = it) }
            }
            LayerToggleRow(if (bn) "Courtyard (লেআউট বক্স)" else "Courtyard Boxes", LayerCourtyard, layers.courtyard) {
                onUpdateLayers { l -> l.copy(courtyard = it) }
            }
            LayerToggleRow(if (bn) "Board Outline" else "Board Outline", LayerBoardEdge, layers.boardOutline) {
                onUpdateLayers { l -> l.copy(boardOutline = it) }
            }
            LayerToggleRow(if (bn) "Grid Lines" else "Grid Lines", LayerGridMajor, layers.grid) {
                onUpdateLayers { l -> l.copy(grid = it) }
            }

            HorizontalDivider(color = CadBorder, modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = if (bn) "গ্রিড স্পেসিং (Snap)" else "Grid Spacing",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1.0f, 1.27f, 2.54f).forEach { g ->
                    FilterChip(
                        selected = kotlin.math.abs(state.gridMm - g) < 0.01f,
                        onClick = { onGridChange(g) },
                        label = { Text("${g}mm") }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (bn) "Snap-to-Grid চালু" else "Snap to Grid")
                Switch(checked = state.snapToGrid, onCheckedChange = { onToggleSnap() })
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (bn) "ইউনিট:" else "Units:", modifier = Modifier.weight(1f))
                UnitMode.entries.forEach { u ->
                    FilterChip(
                        selected = state.unitMode == u,
                        onClick = { onUnitChange(u) },
                        label = { Text(u.suffix) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (bn) "ভাষা (বাংলা / English)" else "Language (English / বাংলা)")
                Switch(checked = state.isBengali, onCheckedChange = { onToggleLanguage() })
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun LayerToggleRow(
    title: String,
    swatch: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(swatch)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
