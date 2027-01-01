package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.FootprintCategory
import com.example.model.FootprintLibrary
import com.example.model.FootprintTemplate
import com.example.model.PadShape
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.CadVoid
import com.example.ui.theme.LayerPadGold
import com.example.ui.theme.LayerSilkscreen
import com.example.ui.theme.PcbTeal
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComponentLibrarySheet(
    isBengali: Boolean,
    onSelect: (FootprintTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FootprintCategory?>(null) }

    val filtered = remember(query, selectedCategory) {
        FootprintLibrary.templates.filter { tpl ->
            val catOk = selectedCategory == null || tpl.category == selectedCategory
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() ||
                tpl.name.lowercase().contains(q) ||
                tpl.defaultValue.lowercase().contains(q) ||
                tpl.description.lowercase().contains(q)
            catOk && qOk
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (isBengali) "কম্পোনেন্ট লাইব্রেরি" else "Footprint Library",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                placeholder = {
                    Text(if (isBengali) "খুঁজুন (Resistor, LED, DIP-8...)" else "Search Resistor, LED, DIP-8...")
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(if (isBengali) "সব" else "All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PcbTeal.copy(alpha = 0.2f),
                        selectedLabelColor = PcbTeal
                    )
                )
                FootprintCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(if (isBengali) cat.labelBn else cat.labelEn) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PcbTeal.copy(alpha = 0.2f),
                            selectedLabelColor = PcbTeal
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { tpl ->
                    FootprintRow(
                        template = tpl,
                        onClick = {
                            onSelect(tpl)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FootprintRow(
    template: FootprintTemplate,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CadSurfaceElevated)
            .border(0.5.dp, CadBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("footprint_${template.id}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CadVoid)
                .border(0.5.dp, CadBorder, RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val maxDim = max(template.courtyardWidthMm, template.courtyardHeightMm).coerceAtLeast(4f)
                val s = min(size.width, size.height) * 0.78f / maxDim
                val cx = size.width / 2f
                val cy = size.height / 2f

                template.silkRect?.let { sr ->
                    drawRect(
                        color = LayerSilkscreen.copy(alpha = 0.8f),
                        topLeft = Offset(cx + sr.x * s, cy + sr.y * s),
                        size = Size(sr.width * s, sr.height * s),
                        style = Stroke(width = 1.5f)
                    )
                }
                template.pads.forEach { p ->
                    val px = cx + p.localX * s
                    val py = cy + p.localY * s
                    if (p.shape == PadShape.RECT) {
                        val pw = p.widthMm * s
                        val ph = p.heightMm * s
                        drawRect(
                            color = LayerPadGold,
                            topLeft = Offset(px - pw / 2f, py - ph / 2f),
                            size = Size(pw, ph)
                        )
                    } else {
                        drawCircle(
                            color = LayerPadGold,
                            radius = (max(p.widthMm, p.heightMm) / 2f) * s,
                            center = Offset(px, py)
                        )
                    }
                    if (p.drillMm > 0f) {
                        drawCircle(
                            color = CadVoid,
                            radius = (p.drillMm / 2f) * s,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = template.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${template.description} · ${template.defaultValue}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Icon(
            imageVector = Icons.Outlined.AddCircleOutline,
            contentDescription = "Add ${template.name}",
            tint = PcbTeal,
            modifier = Modifier.size(24.dp)
        )
    }
}
