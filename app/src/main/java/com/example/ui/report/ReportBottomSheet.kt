package com.example.ui.report

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.HazardReport
import kotlinx.coroutines.delay

private sealed interface ReportSheetStage {
    data object Selection : ReportSheetStage
    data class Countdown(val category: ReportCategory) : ReportSheetStage
    data class Submitting(val category: ReportCategory) : ReportSheetStage
    data class Failed(val category: ReportCategory, val message: String) : ReportSheetStage
    data class Submitted(val category: ReportCategory, val report: HazardReport) : ReportSheetStage
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportBottomSheet(
    onDismissRequest: () -> Unit,
    onSubmit: suspend (ReportCategory) -> Result<HazardReport>
) {
    var stage by remember { mutableStateOf<ReportSheetStage>(ReportSheetStage.Selection) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(stage) {
        when (val current = stage) {
            is ReportSheetStage.Countdown -> {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = 5_000, easing = LinearEasing))
                stage = ReportSheetStage.Submitting(current.category)
            }
            is ReportSheetStage.Submitting -> {
                onSubmit(current.category).fold(
                    onSuccess = { stage = ReportSheetStage.Submitted(current.category, it) },
                    onFailure = {
                        stage = ReportSheetStage.Failed(
                            current.category,
                            it.message ?: "Could not save this report. Please try again."
                        )
                    }
                )
            }
            is ReportSheetStage.Submitted -> {
                delay(2_000)
                onDismissRequest()
            }
            else -> Unit
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        when (val current = stage) {
            ReportSheetStage.Selection -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add a report", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Only tap if it's safe to do so",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismissRequest),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close report sheet",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ReportCategory.entries, key = { it.name }) { category ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        stage = ReportSheetStage.Countdown(category)
                                    }
                                    .testTag("quick_report_${category.hazardCategory.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    HazardBadgeIcon(category, size = 44.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is ReportSheetStage.Countdown -> CountdownContent(
                category = current.category,
                progress = progress.value,
                onUndo = { stage = ReportSheetStage.Selection },
                onDone = { stage = ReportSheetStage.Submitting(current.category) }
            )
            is ReportSheetStage.Submitting -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HazardBadgeIcon(current.category, size = 44.dp)
                Text(
                    "Reporting ${current.category.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text("Saving report…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is ReportSheetStage.Failed -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Report not saved", style = MaterialTheme.typography.titleMedium)
                Text(current.message, color = MaterialTheme.colorScheme.error)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SheetPillButton(
                        label = "Cancel",
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                        onClick = { stage = ReportSheetStage.Selection }
                    )
                    SheetPillButton(
                        label = "Try again",
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = { stage = ReportSheetStage.Countdown(current.category) }
                    )
                }
            }
            is ReportSheetStage.Submitted -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HazardBadgeIcon(
                        current.category,
                        size = 36.dp,
                        displaySeverity = ReportSeverity.CONFIRMED
                    )
                    Text(
                        "${current.category.label} reported",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "Thanks for helping others",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CountdownContent(
    category: ReportCategory,
    progress: Float,
    onUndo: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HazardBadgeIcon(category, size = 44.dp)
            Text(
                "Reporting ${category.label}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetPillButton(
                label = "Undo",
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
                onClick = onUndo
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDone)
                    .testTag("quick_report_done"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                            .align(Alignment.CenterStart)
                    )
                    Text("Done", color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun SheetPillButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = color
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = contentColor, style = MaterialTheme.typography.labelLarge)
        }
    }
}

