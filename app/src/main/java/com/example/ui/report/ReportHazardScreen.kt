package com.example.ui.report

import androidx.compose.foundation.background
import com.example.ui.theme.RouteHeader
import com.example.ui.theme.routeHeaderColors
import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PhotoCamera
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import com.example.ui.assets.PremiumAsset
import com.example.ui.assets.PremiumImage
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.local.PhotoStorageHelper
import com.example.data.model.AppSettingsState
import com.example.data.model.GeoPoint
import com.example.data.model.HazardCategory
import com.example.data.model.HazardReport
import com.example.ui.map.HomeMapLibre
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
    val context = LocalContext.current

    BackHandler(enabled = true, onBack = onReturnHome)

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        viewModel.onPhotoPicked(uri)
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && pendingCameraUri != null) {
            viewModel.onPhotoPicked(pendingCameraUri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            val uri = PhotoStorageHelper.createCameraImageUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            viewModel.onPhotoPicked(null)
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.fetchCurrentGpsLocation()
    }

    // Map Picker Modal for Hazard Location
    if (uiState.showMapPickerDialog) {
        var recenterTrigger by remember { mutableIntStateOf(0) }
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
                    HomeMapLibre(
                        centerPoint = uiState.pickerCenter,
                        zoomLevel = uiState.pickerZoom,
                        userGpsLocation = uiState.selectedLatitude?.let { lat ->
                            uiState.selectedLongitude?.let { lon -> GeoPoint(lat, lon) }
                        },
                        isPickerMode = true,
                        recenterTrigger = recenterTrigger,
                        onViewportChanged = viewModel::onMapPickerViewportChanged
                    )

                    Surface(
                        onClick = { recenterTrigger++ },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 3.dp
                    ) {
                        Box(
                            modifier = Modifier.padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = "Recenter Map",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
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
            title = { Text(ReportCategory.from(report.hazardType).label) },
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
                modifier = Modifier.background(RouteHeader),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(R.string.report_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onReturnHome) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc)
                        )
                    }
                },
                colors = routeHeaderColors()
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
                    .widthIn(max = 760.dp)
            ) {
                // Segmented Tab Toggle: New Report vs My Reports
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SegmentedButton(
                        selected = !uiState.showHistoryTab,
                        onClick = { viewModel.setShowHistoryTab(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("New Report")
                    }
                    SegmentedButton(
                        selected = uiState.showHistoryTab,
                        onClick = { viewModel.setShowHistoryTab(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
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
                            ComposeHazardReportForm(
                                uiState = uiState,
                                onSelectCategory = viewModel::onSelectCategory,
                                onDescriptionChange = viewModel::onDescriptionChange,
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
                                onChoosePhoto = { galleryPickerLauncher.launch("image/*") },
                                onTakePhoto = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                onRemovePhoto = viewModel::removeAttachedPhoto,
                                onReviewClick = viewModel::goToReview
                            )
                        }
                        ReportFlowStep.REVIEW -> {
                            ReviewHazardReportView(
                                uiState = uiState,
                                onEditClick = viewModel::backToEdit,
                                onSubmitClick = viewModel::submitLocalReport
                            )
                        }
                        ReportFlowStep.CONFIRMATION -> {
                            ReportConfirmationView(
                                lastSavedReport = uiState.lastSavedReport,
                                onStartNew = viewModel::startNewReport,
                                onReturnHome = onReturnHome
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposeHazardReportForm(
    uiState: ReportHazardUiState,
    onSelectCategory: (HazardCategory) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onLocationNameChange: (String) -> Unit,
    onFetchGps: () -> Unit,
    onOpenMapPicker: () -> Unit,
    onChoosePhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onReviewClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "category_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Hazard Category",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                HazardCategoryGrid(
                    selectedCategory = uiState.selectedCategory,
                    onSelectCategory = onSelectCategory
                )
            }
        }

        item(key = "location_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. Location (Optional)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedTextField(
                    value = uiState.locationName,
                    onValueChange = onLocationNameChange,
                    label = { Text("Road name, landmark, or area") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_location_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onFetchGps,
                        enabled = !uiState.isFetchingGps,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.isFetchingGps) "Getting GPS..." else "Use GPS")
                    }
                    OutlinedButton(
                        onClick = onOpenMapPicker,
                        shape = RoundedCornerShape(10.dp),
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
                    fontWeight = FontWeight.SemiBold,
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
                    fontWeight = FontWeight.SemiBold,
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onChoosePhoto,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("attach_hazard_photo_button")
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                        OutlinedButton(
                            onClick = onTakePhoto,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("take_hazard_photo_button")
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Take Photo")
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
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
                                OutlinedButton(onClick = onChoosePhoto, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                    Text("Choose New")
                                }
                                OutlinedButton(onClick = onTakePhoto, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
                                    Text("Retake Photo")
                                }
                                OutlinedButton(onClick = onRemovePhoto, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f)) {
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
                Text(
                    text = "Review Report",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HazardCategoryGrid(
    selectedCategory: HazardCategory?,
    onSelectCategory: (HazardCategory) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HazardCategory.entries.chunked(3).forEach { rowCategories ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowCategories.forEach { cat ->
                    val isSelected = cat == selectedCategory
                    val catConfig = ReportCategory.from(cat)
                    val asset = when (catConfig) {
                        ReportCategory.POTHOLE -> PremiumAsset.HAZARD_POTHOLE
                        ReportCategory.DAMAGED_ROAD -> PremiumAsset.HAZARD_DAMAGED_ROAD
                        ReportCategory.ROAD_CONSTRUCTION -> PremiumAsset.HAZARD_ROADWORKS
                        ReportCategory.WATERLOGGING -> PremiumAsset.HAZARD_WATERLOGGING
                        ReportCategory.ACCIDENT_OBSTRUCTION -> PremiumAsset.HAZARD_ACCIDENT
                        ReportCategory.FALLEN_TREE -> PremiumAsset.HAZARD_FALLEN_TREE
                        ReportCategory.ROAD_BLOCKAGE -> PremiumAsset.HAZARD_ROAD_BLOCKAGE
                        ReportCategory.CONGESTION -> PremiumAsset.HAZARD_CONGESTION
                        ReportCategory.UNSAFE_UNLIT_STRETCH -> PremiumAsset.HAZARD_UNLIT_STRETCH
                        ReportCategory.LANE_CLOSURE -> PremiumAsset.HAZARD_LANE_CLOSURE
                        ReportCategory.OBJECT_ON_ROAD -> PremiumAsset.HAZARD_OBJECT_ON_ROAD
                        ReportCategory.LOW_VISIBILITY -> PremiumAsset.HAZARD_LOW_VISIBILITY
                        ReportCategory.OTHER_HAZARD -> PremiumAsset.HAZARD_OTHER
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 104.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCategory(cat) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PremiumImage(
                                asset = asset,
                                contentDescription = catConfig.label,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = catConfig.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - rowCategories.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ReviewHazardReportView(
    uiState: ReportHazardUiState,
    onEditClick: () -> Unit,
    onSubmitClick: () -> Unit
) {
    val category = uiState.selectedCategory ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Review Road Hazard Report",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val catConfig = ReportCategory.from(category)
                    val asset = when (catConfig) {
                        ReportCategory.POTHOLE -> PremiumAsset.HAZARD_POTHOLE
                        ReportCategory.DAMAGED_ROAD -> PremiumAsset.HAZARD_DAMAGED_ROAD
                        ReportCategory.ROAD_CONSTRUCTION -> PremiumAsset.HAZARD_ROADWORKS
                        ReportCategory.WATERLOGGING -> PremiumAsset.HAZARD_WATERLOGGING
                        ReportCategory.ACCIDENT_OBSTRUCTION -> PremiumAsset.HAZARD_ACCIDENT
                        ReportCategory.FALLEN_TREE -> PremiumAsset.HAZARD_FALLEN_TREE
                        ReportCategory.ROAD_BLOCKAGE -> PremiumAsset.HAZARD_ROAD_BLOCKAGE
                        ReportCategory.CONGESTION -> PremiumAsset.HAZARD_CONGESTION
                        ReportCategory.UNSAFE_UNLIT_STRETCH -> PremiumAsset.HAZARD_UNLIT_STRETCH
                        ReportCategory.LANE_CLOSURE -> PremiumAsset.HAZARD_LANE_CLOSURE
                        ReportCategory.OBJECT_ON_ROAD -> PremiumAsset.HAZARD_OBJECT_ON_ROAD
                        ReportCategory.LOW_VISIBILITY -> PremiumAsset.HAZARD_LOW_VISIBILITY
                        ReportCategory.OTHER_HAZARD -> PremiumAsset.HAZARD_OTHER
                    }
                    PremiumImage(
                        asset = asset,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = catConfig.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Location: ${uiState.locationName.ifBlank { "Location not specified" }}",
                    style = MaterialTheme.typography.bodyMedium
                )

                if (uiState.description.isNotBlank()) {
                    Text(
                        text = "Details: ${uiState.description}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                uiState.attachedPhotoPath?.let { path ->
                    LocalPhotoPreview(
                        photoPath = path,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                uiState.saveErrorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEditClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit")
            }

            Button(
                onClick = onSubmitClick,
                enabled = !uiState.isSaving,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("submit_hazard_report_button")
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Saving...")
                } else {
                    Text("Submit Report", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ReportConfirmationView(
    lastSavedReport: HazardReport?,
    onStartNew: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Hazard Report Saved",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                lastSavedReport?.let { r ->
                    Text(
                        text = "Report ID: ${r.reportId}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = r.syncStatusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onStartNew,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Report Another Hazard")
            }
            OutlinedButton(
                onClick = onReturnHome,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Return to Map")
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
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val catConfig = ReportCategory.from(report.hazardType)
                    Icon(
                        imageVector = catConfig.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = catConfig.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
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
