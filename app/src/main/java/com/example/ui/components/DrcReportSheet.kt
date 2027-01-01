package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BoardPoint
import com.example.model.DrcIssue
import com.example.model.DrcSeverity
import com.example.ui.theme.CadBorder
import com.example.ui.theme.CadSurface
import com.example.ui.theme.CadSurfaceElevated
import com.example.ui.theme.DrcError
import com.example.ui.theme.DrcOk
import com.example.ui.theme.DrcWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DrcReportSheet(
    isBengali: Boolean,
    issues: List<DrcIssue>,
    onJumpToIssue: (BoardPoint) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val errorCount = issues.count { it.severity == DrcSeverity.ERROR }
    val warnCount = issues.count { it.severity == DrcSeverity.WARNING }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CadSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (isBengali) "DRC রিপোর্ট (Design Rule Check)" else "Design Rule Check (DRC)",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = if (isBengali) {
                    "$errorCount টি ত্রুটি · $warnCount টি সতর্কতা"
                } else {
                    "$errorCount errors · $warnCount warnings"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (issues.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = DrcOk,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isBengali) "কোনো DRC সমস্যা নেই! বোর্ডটি প্রস্তুত।" else "No DRC issues found! Board looks clean.",
                        style = MaterialTheme.typography.titleMedium,
                        color = DrcOk
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(issues, key = { it.id }) { issue ->
                        val color = if (issue.severity == DrcSeverity.ERROR) DrcError else DrcWarning
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CadSurfaceElevated)
                                .border(0.5.dp, color.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    onJumpToIssue(issue.location)
                                    onDismiss()
                                }
                                .padding(12.dp)
                                .testTag("drc_issue_item")
                        ) {
                            Icon(
                                imageVector = if (issue.severity == DrcSeverity.ERROR) {
                                    Icons.Outlined.ErrorOutline
                                } else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBengali) issue.titleBn else issue.titleEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = color
                                )
                                Text(
                                    text = issue.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = "Locate on canvas",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
