package com.wattwise.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.ui.components.EmptyStateCard
import com.wattwise.app.ui.components.MaroonPrimaryPillButton
import com.wattwise.app.ui.components.PillBadge
import com.wattwise.app.ui.components.WattWiseCard
import com.wattwise.app.ui.components.WattWiseSubTopBar
import com.wattwise.app.ui.components.WhiteSecondaryPillButton
import com.wattwise.app.ui.theme.BrandMaroon
import com.wattwise.app.ui.theme.CharcoalInk
import com.wattwise.app.ui.theme.CrispWhite
import com.wattwise.app.ui.theme.HairlineBorder
import com.wattwise.app.ui.theme.MutedTaupe
import com.wattwise.app.ui.theme.NestedChipBg
import com.wattwise.app.ui.theme.SoftBlushBadge
import com.wattwise.app.ui.theme.SoftBlushText
import com.wattwise.app.ui.theme.SoftStone
import com.wattwise.app.ui.theme.WarmAlabaster
import com.wattwise.app.viewmodel.ReadingFlowState
import java.io.File

@Composable
fun MeterReadingMethodScreen(
    rooms: List<RoomEntity>,
    selectedRoomId: Long?,
    onBack: () -> Unit,
    onAddRoom: () -> Unit,
    onStartCameraScan: (RoomEntity) -> Unit,
    onStartManualEntry: (RoomEntity) -> Unit
) {
    var chosenRoom by remember(rooms, selectedRoomId) {
        mutableStateOf(rooms.firstOrNull { it.roomId == selectedRoomId } ?: rooms.firstOrNull())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Record Meter Reading",
            subtitle = "Select room and capture method",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (rooms.isEmpty()) {
                EmptyStateCard(
                    title = "No rooms available",
                    message = "Add at least one boarding house room before recording an electricity meter reading.",
                    actionLabel = "Add Room",
                    onAction = onAddRoom
                )
            } else {
                WattWiseCard(containerColor = SoftStone) {
                    Text("1. Select Room", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Spacer(modifier = Modifier.height(10.dp))
                    rooms.forEach { room ->
                        val isSelected = chosenRoom?.roomId == room.roomId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { chosenRoom = room },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) SoftBlushBadge else CrispWhite,
                            border = BorderStroke(1.dp, if (isSelected) BrandMaroon else HairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = room.roomNumberOrName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CharcoalInk
                                    )
                                    Text(
                                        text = "${room.meterType.label} • ${room.billingArrangement.label}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                        color = MutedTaupe
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = BrandMaroon
                                    )
                                }
                            }
                        }
                    }
                }

                chosenRoom?.let { room ->
                    WattWiseCard(containerColor = SoftStone) {
                        Text("2. Choose Reading Method", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                        Spacer(modifier = Modifier.height(6.dp))

                        if (room.meterType == MeterType.DIGITAL) {
                            Text(
                                text = "Digital meters support Camera OCR scanning (with mandatory confirmation) or Manual Entry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedTaupe
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            MaroonPrimaryPillButton(
                                text = "Scan Digital Meter (Camera OCR)",
                                onClick = { onStartCameraScan(room) },
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Rounded.CameraAlt
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            WhiteSecondaryPillButton(
                                text = "Enter Reading Manually",
                                onClick = { onStartManualEntry(room) },
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Rounded.Edit
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NestedChipBg
                            ) {
                                Text(
                                    text = "Analog Meter Notice: Mechanical dial hands cannot be reliably interpreted by text OCR. Please read the dials directly and enter the reading manually.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = CharcoalInk,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            MaroonPrimaryPillButton(
                                text = "Enter Analog Dial Reading Manually",
                                onClick = { onStartManualEntry(room) },
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Rounded.Edit
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CameraMeterScannerScreen(
    flowState: ReadingFlowState,
    onBack: () -> Unit,
    onImageCapturedForOcr: (Uri) -> Unit,
    onProceedToConfirm: () -> Unit,
    onSwitchToManual: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageCapturedForOcr(uri)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var flashEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var showPreviewControls by remember { mutableStateOf(false) }

    LaunchedEffect(flowState.capturedImageUri, flowState.isOcrProcessing) {
        if (flowState.capturedImageUri != null && !flowState.isOcrProcessing) {
            showPreviewControls = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarmAlabaster)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WattWiseCard {
                    Text("Camera Permission Required", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "WattWise needs camera access to scan digital electricity meters. You can also pick a photo or enter the reading manually.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    MaroonPrimaryPillButton(
                        text = "Grant Camera Permission",
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WhiteSecondaryPillButton(
                        text = "Pick Meter Photo from Gallery",
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.PhotoLibrary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    WhiteSecondaryPillButton(
                        text = "Enter Manually Instead",
                        onClick = onSwitchToManual,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            return@Box
        }

        if (!showPreviewControls) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .build()
                        imageCapture = capture
                        cameraProvider.unbindAll()
                        val cam = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            capture
                        )
                        boundCamera = cam
                        hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // Meter framing guide overlay
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.84f)
                    .height(150.dp)
                    .border(2.5.dp, CrispWhite, RoundedCornerShape(18.dp))
            ) {
                Text(
                    text = "Align digital meter display inside frame",
                    color = CrispWhite,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                )
            }
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = CrispWhite)
            }

            Text(
                text = flowState.selectedRoom?.roomNumberOrName ?: "Meter Scanner",
                color = CrispWhite,
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Gallery", tint = CrispWhite)
                }

                if (hasFlashUnit && !showPreviewControls) {
                    IconButton(
                        onClick = {
                            flashEnabled = !flashEnabled
                            boundCamera?.cameraControl?.enableTorch(flashEnabled)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = "Toggle Flashlight",
                            tint = CrispWhite
                        )
                    }
                }
            }
        }

        // Bottom Capture or OCR Review Panel
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            if (flowState.isOcrProcessing) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WarmAlabaster,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = BrandMaroon, modifier = Modifier.size(28.dp))
                        Text("Running ML Kit OCR on meter image...", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else if (showPreviewControls) {
                WattWiseCard(containerColor = WarmAlabaster) {
                    Text(
                        text = if (flowState.currentReadingInput.isNotBlank())
                            "Detected Reading: ${flowState.currentReadingInput} kWh"
                        else "OCR Could Not Detect Clear Digits",
                        style = MaterialTheme.typography.titleMedium,
                        color = CharcoalInk
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = flowState.ocrError
                            ?: "Please review and confirm or correct the reading before saving.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedTaupe
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteSecondaryPillButton(
                            text = "Retake",
                            onClick = { showPreviewControls = false },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Refresh
                        )
                        MaroonPrimaryPillButton(
                            text = "Review & Confirm",
                            onClick = onProceedToConfirm,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WhiteSecondaryPillButton(
                        text = "Manual",
                        onClick = onSwitchToManual
                    )

                    Surface(
                        onClick = {
                            val capture = imageCapture ?: return@Surface
                            val file = File(context.cacheDir, "meter_${System.currentTimeMillis()}.jpg")
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        onImageCapturedForOcr(Uri.fromFile(file))
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        // Handled via manual fallback
                                    }
                                }
                            )
                        },
                        shape = CircleShape,
                        color = BrandMaroon,
                        border = BorderStroke(4.dp, CrispWhite),
                        modifier = Modifier.size(74.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Capture Meter", tint = CrispWhite, modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(68.dp))
                }
            }
        }
    }
}

@Composable
fun ManualMeterReadingScreen(
    flowState: ReadingFlowState,
    onBack: () -> Unit,
    onUpdateDraft: (
        currentReading: String?,
        billingPeriod: String?,
        isRollover: Boolean?,
        rolloverMax: String?
    ) -> Unit,
    onContinueToConfirm: () -> Unit
) {
    val room = flowState.selectedRoom

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Manual Meter Reading",
            subtitle = room?.roomNumberOrName,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (flowState.validationError != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = SoftBlushBadge) {
                    Text(
                        text = flowState.validationError,
                        color = SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Meter Type", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        Text(flowState.meterType.label, style = MaterialTheme.typography.titleMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Previous Reading", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                        Text("${"%.2f".format(flowState.previousReadingKwh)} kWh", style = MaterialTheme.typography.titleMedium, color = BrandMaroon)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Applicable Rate: ₱${flowState.rateInput}/kWh",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTaupe
                )
            }

            WattWiseCard(containerColor = SoftStone) {
                OutlinedTextField(
                    value = flowState.currentReadingInput,
                    onValueChange = { onUpdateDraft(it, null, null, null) },
                    label = { Text("Current Meter Reading (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = flowState.billingPeriod,
                    onValueChange = { onUpdateDraft(null, it, null, null) },
                    label = { Text("Billing Period (e.g., December 2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = flowState.isMeterRollover,
                        onCheckedChange = { onUpdateDraft(null, null, it, null) },
                        colors = CheckboxDefaults.colors(checkedColor = BrandMaroon)
                    )
                    Text(
                        text = "Meter rolled over / reset past dial limit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CharcoalInk
                    )
                }

                if (flowState.isMeterRollover) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = flowState.rolloverMaxInput,
                        onValueChange = { onUpdateDraft(null, null, null, it) },
                        label = { Text("Meter Maximum Dial Capacity (kWh)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            MaroonPrimaryPillButton(
                text = "Continue to Confirmation",
                onClick = onContinueToConfirm,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingConfirmationScreen(
    flowState: ReadingFlowState,
    onBack: () -> Unit,
    onUpdateReading: (String, String) -> Unit,
    onConfirmReading: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Confirm Meter Reading",
            subtitle = "${flowState.selectedRoom?.roomNumberOrName ?: ""} • ${flowState.captureMethod.label}",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (flowState.validationError != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = SoftBlushBadge) {
                    Text(
                        text = flowState.validationError,
                        color = SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text(
                    text = "Verify & Correct Reading",
                    style = MaterialTheme.typography.titleMedium,
                    color = CharcoalInk
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "OCR and manual inputs are never saved until you explicitly verify and confirm the reading below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedTaupe
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (flowState.ocrCandidates.isNotEmpty()) {
                    Text("Detected Numeric Candidates:", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        flowState.ocrCandidates.forEach { cand ->
                            FilterChip(
                                selected = flowState.currentReadingInput == cand,
                                onClick = { onUpdateReading(cand, flowState.billingPeriod) },
                                label = { Text(cand) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandMaroon,
                                    selectedLabelColor = CrispWhite
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = flowState.currentReadingInput,
                    onValueChange = { onUpdateReading(it, flowState.billingPeriod) },
                    label = { Text("Confirmed Current Reading (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = flowState.billingPeriod,
                    onValueChange = { onUpdateReading(flowState.currentReadingInput, it) },
                    label = { Text("Billing Period") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Previous Reading:", style = MaterialTheme.typography.bodyMedium)
                    Text("${"%.2f".format(flowState.previousReadingKwh)} kWh", fontWeight = FontWeight.SemiBold)
                }
            }

            if (!flowState.ocrRawText.isNullOrBlank()) {
                WattWiseCard(containerColor = SoftStone) {
                    Text("Raw OCR Text Detected", style = MaterialTheme.typography.labelLarge, color = MutedTaupe)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(flowState.ocrRawText, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp))
                }
            }

            MaroonPrimaryPillButton(
                text = "Confirm Reading & Preview Bill",
                onClick = onConfirmReading,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BillBreakdownScreen(
    flowState: ReadingFlowState,
    onBack: () -> Unit,
    onUpdateAdjustments: (rate: String, charges: String, discounts: String, notes: String) -> Unit,
    onFinalizeAndSaveBill: () -> Unit
) {
    val calc = flowState.calculationPreview

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmAlabaster)
    ) {
        WattWiseSubTopBar(
            title = "Bill Breakdown",
            subtitle = "${flowState.selectedRoom?.roomNumberOrName ?: ""} • ${flowState.billingPeriod}",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (flowState.validationError != null) {
                Surface(shape = RoundedCornerShape(16.dp), color = SoftBlushBadge) {
                    Text(
                        text = flowState.validationError,
                        color = SoftBlushText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (calc != null) {
                WattWiseCard(containerColor = SoftStone) {
                    Text("Automatic Calculation Summary", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                    Spacer(modifier = Modifier.height(10.dp))
                    BreakdownRow("Previous Reading", "${"%.2f".format(flowState.previousReadingKwh)} kWh")
                    BreakdownRow("Current Reading", "${flowState.currentReadingInput} kWh")
                    BreakdownRow("Total Meter kWh", "${calc.totalMeterConsumptionKwh.toPlainString()} kWh")
                    BreakdownRow("Billed Room kWh", "${calc.billedConsumptionKwh.toPlainString()} kWh")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = calc.allocationDescription,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = BrandMaroon
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                    BreakdownRow("Applied Rate", "₱${calc.appliedRatePerKwh.toPlainString()}/kWh")
                    BreakdownRow("Base Electricity Cost", CalculateBillUseCase.formatPeso(calc.baseElectricityCost))
                    BreakdownRow("Additional Charges", CalculateBillUseCase.formatPeso(calc.additionalCharges))
                    BreakdownRow("Discounts", "-${CalculateBillUseCase.formatPeso(calc.discounts)}")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = HairlineBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Final Bill Amount", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                        Text(
                            text = CalculateBillUseCase.formatPeso(calc.finalBillAmount),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = BrandMaroon
                        )
                    }
                }
            }

            WattWiseCard(containerColor = SoftStone) {
                Text("Bill Rate & Adjustments", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = flowState.rateInput,
                    onValueChange = { onUpdateAdjustments(it, flowState.additionalChargesInput, flowState.discountsInput, flowState.notesInput) },
                    label = { Text("Rate per kWh (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = flowState.additionalChargesInput,
                    onValueChange = { onUpdateAdjustments(flowState.rateInput, it, flowState.discountsInput, flowState.notesInput) },
                    label = { Text("Additional Charges (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = flowState.discountsInput,
                    onValueChange = { onUpdateAdjustments(flowState.rateInput, flowState.additionalChargesInput, it, flowState.notesInput) },
                    label = { Text("Discounts (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = flowState.notesInput,
                    onValueChange = { onUpdateAdjustments(flowState.rateInput, flowState.additionalChargesInput, flowState.discountsInput, it) },
                    label = { Text("Billing Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (flowState.isSaving) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrandMaroon)
                }
            } else {
                MaroonPrimaryPillButton(
                    text = "Finalize & Save Bill",
                    onClick = onFinalizeAndSaveBill,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun BreakdownRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedTaupe)
        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = CharcoalInk)
    }
}
