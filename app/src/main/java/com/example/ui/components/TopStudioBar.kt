package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DrcSeverity
import com.example.model.EditorMode
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.DrcError
import com.example.ui.theme.DrcOk
import com.example.ui.theme.DrcWarning
import com.example.ui.theme.PcbTeal
import com.example.viewmodel.StudioUiState

@Composable
fun TopStudioBar(
    state: StudioUiState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onModeChange: (EditorMode) -> Unit,
    onOpenDrc: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val errorCount = state.drcIssues.count { it.severity == DrcSeverity.ERROR }
    val warnCount = state.drcIssues.count { it.severity == DrcSeverity.WARNING }
    val boardName = state.activeBoard?.name ?: "PCB"

    Surface(
        color = CadSurface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = CadBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(bottom = 8.dp)
        ) {
            // Row 1: Back, Project Name, Undo/Redo, DRC, Layers, Export
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = boardName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onUndo,
                    enabled = state.canUndo,
                    modifier = Modifier.testTag("undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        modifier = Modifier.size(20.dp),
                        tint = if (state.canUndo) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }

                IconButton(
                    onClick = onRedo,
                    enabled = state.canRedo,
                    modifier = Modifier.testTag("redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = stringResource(R.string.cd_redo),
                        modifier = Modifier.size(20.dp),
                        tint = if (state.canRedo) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                }

                // DRC Badge Button
                Box(contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onOpenDrc,
                        modifier = Modifier.testTag("drc_button")
                    ) {
                        val tint = when {
                            errorCount > 0 -> DrcError
                            warnCount > 0 -> DrcWarning
                            else -> DrcOk
                        }
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = stringResource(R.string.cd_drc),
                            modifier = Modifier.size(21.dp),
                            tint = tint
                        )
                    }
                    if (errorCount > 0 || warnCount > 0) {
                        val count = if (errorCount > 0) errorCount else warnCount
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (errorCount > 0) DrcError else DrcWarning)
                        ) {
                            Text(
                                text = if (count > 9) "9+" else "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenLayers,
                    modifier = Modifier.testTag("layers_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = stringResource(R.string.cd_layers),
                        modifier = Modifier.size(21.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onOpenExport,
                    modifier = Modifier.testTag("export_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = stringResource(R.string.cd_export),
                        modifier = Modifier.size(21.dp),
                        tint = PcbTeal
                    )
                }
            }

            // Row 2: Segmented Mode Switcher (Layout | Route | Preview)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CadSurfaceElevated)
                    .border(0.5.dp, CadBorder, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                EditorMode.entries.forEach { mode ->
                    val selected = state.editorMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (selected) PcbTeal.copy(alpha = 0.18f) else Color.Transparent
                            )
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) PcbTeal.copy(alpha = 0.65f) else Color.Transparent,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onModeChange(mode) }
                            .padding(vertical = 8.dp)
                            .testTag("mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = if (state.isBengali) mode.labelBn else mode.labelEn,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) PcbTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
