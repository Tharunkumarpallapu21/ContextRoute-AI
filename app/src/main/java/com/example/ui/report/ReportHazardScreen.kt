package com.example.ui.report

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CarCrash
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flood
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Nature
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.model.AppSettingsState
import com.example.data.model.HazardCategory
import com.example.data.model.HazardReport
import com.example.ui.map.InteractiveVectorMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportHazardScreen(
    uiState: ReportHazardUiState,
    settings: AppSettingsState,
    viewModel: ReportHazardViewModel,
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onPhotoPicked(uri)
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchCurrentGpsLocation()
        } else {
            viewModel.fetchCurrentGpsLocation()
        }
    }

    // Map Picker Modal for Hazard Location
    if (uiState.showMapPickerDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeMapPicker,
            title = { Text("Pin Hazard Location") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    InteractiveVectorMap(
                        centerPoint = uiState.pickerCenter,
                        zoomLevel = uiState.pickerZoom,
                        onViewportChanged = viewModel::onMapPickerViewportChanged,
                        isPickerMode = true,
                        showOsmTiles = settings.showOsmTiles,
                        attributionBottomPaddingDp = 8
                    )
                }
            },
            confirmButton = {
                Button(onClick = viewModel::confirmMapPickerLocation) {
                    Text(stringResource(R.string.confirm_location))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeMapPicker) {
                    Text("Cancel")
                }
            }
        )
    }

    // Saved Report Detail Modal
    uiState.viewingReport?.let { report ->
        AlertDialog(
            onDismissRequest = viewModel::closeReportDetails,
            title = { Text(report.hazardType.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Report ID: ${report.reportId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Status: ${report.localStatus.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Submitted: ${IndiaFormatters.formatIndiaDateTime(report.createdAtMillis)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Location: ${report.locationName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (report.description.isNotBlank()) {
                        Text(
                            text = report.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    report.photoPath?.let { path ->
                        LocalPhotoPreview(
                            photoPath = path,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::closeReportDetails) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.deleteReport(report.reportId) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.report_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    SegmentedButton(
                        selected = !uiState.showHistoryTab,
                        onClick = { viewModel.setShowHistoryTab(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("report_new_tab")
                    ) {
                        Text("New Report")
                    }
                    SegmentedButton(
                        selected = uiState.showHistoryTab,
                        onClick = { viewModel.setShowHistoryTab(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("report_history_tab")
                    ) {
                        Text("My Reports (${uiState.reportHistory.size})")
                    }
                }

                if (uiState.showHistoryTab) {
                    ReportHistoryList(
                        reports = uiState.reportHistory,
                        onOpenReport = viewModel::openReportDetails,
                        onDeleteReport = viewModel::deleteReport
                    )
                } else {
                    when (uiState.step) {
                        ReportFlowStep.COMPOSE -> {
                            ComposeReportView(
                                uiState = uiState,
                                onSelectCategory = viewModel::onSelectCategory,
                                onLocationNameChange = viewModel::onLocationNameChange,
                                onFetchGps = {
                                    gpsPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                onOpenMapPicker = viewModel::openMapPicker,
                                onDescriptionChange = viewModel::onDescriptionChange,
                                onAttachPhoto = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onRemovePhoto = viewModel::removeAttachedPhoto,
                                onReviewClick = viewModel::goToReview
                            )
                        }

                        ReportFlowStep.REVIEW -> {
                            ReviewReportView(
                                uiState = uiState,
                                onBackToEdit = viewModel::backToEdit,
                                onSubmit = viewModel::submitLocalReport
                            )
                        }

                        ReportFlowStep.CONFIRMATION -> {
                            ConfirmationReportView(
                                report = uiState.lastSavedReport,
                                onViewReport = {
                                    uiState.lastSavedReport?.let { saved ->
                                        viewModel.setShowHistoryTab(true)
                                        viewModel.openReportDetails(saved)
                                    }
                                },
                                onReportAnother = viewModel::startNewReport,
                                onReturnHome = {
                                    viewModel.startNewReport()
                                    onReturnHome()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeReportView(
    uiState: ReportHazardUiState,
    onSelectCategory: (HazardCategory) -> Unit,
    onLocationNameChange: (String) -> Unit,
    onFetchGps: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAttachPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onReviewClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "cat_title") {
            Text(
                text = "1. Select Hazard Category",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // 2-column icon-first grid of 8 approved categories
        val pairs = HazardCategory.entries.chunked(2)
        items(pairs.size) { rowIdx ->
            val rowItems = pairs[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { category ->
                    val isSelected = uiState.selectedCategory == category
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCategory(category) }
                            .testTag("hazard_cat_${category.id}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = hazardIconFor(category),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "location_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. Location (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = uiState.locationName,
                    onValueChange = onLocationNameChange,
                    label = { Text("Road name, landmark, or area") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onFetchGps,
                        enabled = !uiState.isFetchingGps,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isFetchingGps) "Getting GPS..." else "Use GPS")
                    }
                    OutlinedButton(
                        onClick = onOpenMapPicker,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick on Map")
                    }
                }
                uiState.gpsMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "details_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "3. Road Condition Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = onDescriptionChange,
                    placeholder = { Text(stringResource(R.string.report_details_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_details_input")
                )
            }
        }

        item(key = "photo_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "4. Attach Photo (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (uiState.isAttachingPhoto) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving selected photo locally...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                uiState.photoErrorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                val photoPath = uiState.attachedPhotoPath
                if (photoPath == null) {
                    OutlinedButton(
                        onClick = onAttachPhoto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("attach_hazard_photo_button")
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose Photo")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LocalPhotoPreview(
                                photoPath = photoPath,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(onClick = onAttachPhoto, modifier = Modifier.weight(1f)) {
                                    Text("Replace")
                                }
                                OutlinedButton(onClick = onRemovePhoto, modifier = Modifier.weight(1f)) {
                                    Text("Remove", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "review_cta") {
            Button(
                onClick = onReviewClick,
                enabled = uiState.canReview,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("review_hazard_report_button")
            ) {
                Text("Review Report")
            }
        }
    }
}

@Composable
private fun ReviewReportView(
    uiState: ReportHazardUiState,
    onBackToEdit: () -> Unit,
    onSubmit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "review_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Review Hazard Report",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Category: ${uiState.selectedCategory?.label.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Location: ${uiState.locationName.ifBlank { "Not specified" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Details: ${uiState.description.ifBlank { "No additional text provided" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    uiState.attachedPhotoPath?.let { path ->
                        LocalPhotoPreview(
                            photoPath = path,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "This report will be saved locally on your device. No remote backend is connected in this release.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        uiState.saveErrorMessage?.let { err ->
            item(key = "save_err") {
                Text(text = err, color = MaterialTheme.colorScheme.error)
            }
        }

        item(key = "review_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit")
                }
                Button(
                    onClick = onSubmit,
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("submit_hazard_report_button")
                ) {
                    Text(if (uiState.isSaving) "Saving..." else "Save Locally")
                }
            }
        }
    }
}

@Composable
private fun ConfirmationReportView(
    report: HazardReport?,
    onViewReport: () -> Unit,
    onReportAnother: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Report Saved Locally",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (report != null) {
                    Text(
                        text = "Local Reference ID: ${report.reportId}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${report.hazardType.label} • ${report.localStatus.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Stored safely on this device and available in Route Details and Report History.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onViewReport,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View Report")
                }
                OutlinedButton(
                    onClick = onReportAnother,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Report Another Hazard")
                }
                TextButton(
                    onClick = onReturnHome,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Return Home")
                }
            }
        }
    }
}

@Composable
private fun ReportHistoryList(
    reports: List<HazardReport>,
    onOpenReport: (HazardReport) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    if (reports.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No hazard reports saved yet",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Reports you save locally will appear here and along matching routes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(reports, key = { it.reportId }) { report ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenReport(report) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = hazardIconFor(report.hazardType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = report.hazardType.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${report.locationName} • ${IndiaFormatters.formatIndiaDateTime(report.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${report.reportId} • ${report.localStatus.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { onDeleteReport(report.reportId) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete report",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalPhotoPreview(
    photoPath: String,
    modifier: Modifier = Modifier
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(photoPath) }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Attached road hazard photo",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Surface(
            modifier = modifier,
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("Loading photo...", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun hazardIconFor(category: HazardCategory): ImageVector = when (category) {
    HazardCategory.POTHOLE -> Icons.Outlined.Terrain
    HazardCategory.DAMAGED_ROAD -> Icons.Outlined.ReportProblem
    HazardCategory.ROAD_CONSTRUCTION -> Icons.Outlined.Construction
    HazardCategory.WATERLOGGING -> Icons.Outlined.Flood
    HazardCategory.ACCIDENT_OBSTRUCTION -> Icons.Outlined.CarCrash
    HazardCategory.FALLEN_TREE -> Icons.Outlined.Nature
    HazardCategory.ROAD_BLOCKAGE -> Icons.Outlined.Block
    HazardCategory.OTHER_HAZARD -> Icons.Outlined.WarningAmber
}
