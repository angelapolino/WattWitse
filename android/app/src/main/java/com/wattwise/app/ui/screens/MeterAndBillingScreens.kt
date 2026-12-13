package com.wattwise.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wattwise.app.data.local.entity.RoomEntity
import com.wattwise.app.domain.model.CaptureMethod
import com.wattwise.app.domain.model.MeterType
import com.wattwise.app.domain.usecase.CalculateBillUseCase
import com.wattwise.app.scanner.OcrExtractionResult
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

@Composable
fun MeterReadingMethodScreen(
    rooms: List<RoomEntity>,
    selectedRoomId: Long?,
    onBack: () -> Unit,
    onAddRoom: () -> Unit,
    onStartCameraScan: (RoomEntity) -> Unit,
    onUploadGalleryPhoto: (RoomEntity, Uri) -> Unit,
    onStartManualEntry: (RoomEntity) -> Unit
) {
    var chosenRoom by remember(rooms, selectedRoomId) {
        mutableStateOf(rooms.firstOrNull { it.roomId == selectedRoomId } ?: rooms.firstOrNull())
    }
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val room = chosenRoom
        if (uri != null && room != null) {
            onUploadGalleryPhoto(room, uri)
        }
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
                                text = "Upload Meter Photo (Gallery OCR)",
                                onClick = {
                                    galleryPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                icon = Icons.Rounded.PhotoLibrary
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
    onImageCapturedForOcr: (Uri, Boolean) -> Unit,
    onAnalyzeLiveFrame: suspend (Bitmap) -> Result<OcrExtractionResult>,
    onUseLiveReading: (String, List<String>, String?) -> Unit,
    onRescanWithAi: () -> Unit,
    onProceedToConfirm: () -> Unit,
    onSwitchToManual: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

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

    var showPreviewControls by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showPreviewControls = false
            onImageCapturedForOcr(uri, false)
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
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(1f) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var liveDetectedResult by remember { mutableStateOf<OcrExtractionResult?>(null) }
    var capturedPreviewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val isLiveAnalyzing = remember { AtomicBoolean(false) }
    val lastLiveScanMs = remember { AtomicLong(0L) }
    val missedLiveFrames = remember { AtomicInteger(0) }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1100L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(flowState.capturedImageUri, flowState.isOcrProcessing) {
        if (flowState.capturedImageUri != null && !flowState.isOcrProcessing) {
            showPreviewControls = true
        }
    }

    LaunchedEffect(flowState.capturedImageUri) {
        val uri = flowState.capturedImageUri
        capturedPreviewBitmap = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                        ExifInterface(stream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL

                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    } ?: return@runCatching null

                    val degrees = when (orientation) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                    val upright = if (degrees == 0f) {
                        raw
                    } else {
                        val m = Matrix().apply { postRotate(degrees) }
                        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                            if (it !== raw) raw.recycle()
                        }
                    }
                    upright.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasCameraPermission && !showPreviewControls && !flowState.isOcrProcessing && flowState.capturedImageUri == null) {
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

        if (!showPreviewControls && !flowState.isOcrProcessing) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(previewViewRef, boundCamera) {
                        detectTapGestures { offset ->
                            val pv = previewViewRef ?: return@detectTapGestures
                            val cam = boundCamera ?: return@detectTapGestures
                            focusTapOffset = offset
                            val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                        }
                    },
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    previewViewRef = previewView
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .setTargetRotation(previewView.display?.rotation ?: Surface.ROTATION_0)
                            .build()
                        imageCapture = capture

                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            val now = System.currentTimeMillis()
                            if (showPreviewControls ||
                                flowState.isOcrProcessing ||
                                now - lastLiveScanMs.get() < 750L ||
                                !isLiveAnalyzing.compareAndSet(false, true)
                            ) {
                                imageProxy.close()
                                return@setAnalyzer
                            }
                            lastLiveScanMs.set(now)

                            val rotatedBitmap = runCatching {
                                imageProxyToUprightBitmap(imageProxy)
                            }.getOrNull()
                            imageProxy.close()

                            if (rotatedBitmap == null) {
                                isLiveAnalyzing.set(false)
                                return@setAnalyzer
                            }

                            coroutineScope.launch(Dispatchers.Default) {
                                try {
                                    onAnalyzeLiveFrame(rotatedBitmap).onSuccess { result ->
                                        if (!result.bestCandidate.isNullOrBlank()) {
                                            missedLiveFrames.set(0)
                                            withContext(Dispatchers.Main) {
                                                liveDetectedResult = result
                                            }
                                        } else if (missedLiveFrames.incrementAndGet() >= 3) {
                                            withContext(Dispatchers.Main) {
                                                liveDetectedResult = null
                                            }
                                        }
                                    }
                                } finally {
                                    if (!rotatedBitmap.isRecycled) {
                                        rotatedBitmap.recycle()
                                    }
                                    isLiveAnalyzing.set(false)
                                }
                            }
                        }

                        cameraProvider.unbindAll()
                        val cam = try {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture,
                                analysis
                            )
                        } catch (_: IllegalArgumentException) {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture
                            )
                        }
                        boundCamera = cam
                        hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                        maxZoomRatio = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
                        if (zoomRatio > 1f) {
                            cam.cameraControl.setZoomRatio(zoomRatio.coerceIn(1f, maxZoomRatio))
                        }
                        if (flashEnabled && hasFlashUnit) {
                            cam.cameraControl.enableTorch(true)
                        }

                        previewView.post {
                            if (previewView.width > 0 && previewView.height > 0) {
                                val centerPoint = previewView.meteringPointFactory.createPoint(
                                    previewView.width / 2f,
                                    previewView.height / 2f
                                )
                                val initialFocus = FocusMeteringAction.Builder(
                                    centerPoint,
                                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                ).build()
                                cam.cameraControl.startFocusAndMetering(initialFocus)
                            }
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // Tap-to-focus visual ring
            focusTapOffset?.let { tap ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (tap.x - 36f).roundToInt(),
                                (tap.y - 36f).roundToInt()
                            )
                        }
                        .size(72.dp)
                        .border(2.dp, CrispWhite, CircleShape)
                )
            }

            // Semi-transparent mask outside the clear meter reading window
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.075f)
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxSize()
                            .border(2.5.dp, CrispWhite, RoundedCornerShape(18.dp))
                    ) {
                        Text(
                            text = "Put ONLY the big kWh numbers inside this box",
                            color = CrispWhite,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.075f)
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier.padding(top = 14.dp, start = 20.dp, end = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val liveBest = liveDetectedResult?.bestCandidate
                        if (!liveBest.isNullOrBlank()) {
                            Surface(
                                onClick = {
                                    val res = liveDetectedResult ?: return@Surface
                                    onUseLiveReading(liveBest, res.allCandidates, res.rawText)
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = BrandMaroon,
                                border = BorderStroke(1.dp, CrispWhite)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = CrispWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Detected: $liveBest kWh  •  Tap to Use",
                                        color = CrispWhite,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = "Tap the numbers to focus • Zoom 2x if needed",
                                    color = CrispWhite,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            capturedPreviewBitmap?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = "Captured meter photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 180.dp)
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
                        Text("Enhancing & scanning meter digits...", style = MaterialTheme.typography.titleMedium)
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
                            ?: "Tap Review & Confirm to adjust or verify the reading before saving.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedTaupe
                    )
                    if (flowState.ocrCandidates.size > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Other numbers found: ${flowState.ocrCandidates.take(4).joinToString(" • ")}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = BrandMaroon
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    WhiteSecondaryPillButton(
                        text = "Smart AI Read (Online)",
                        onClick = onRescanWithAi,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Rounded.AutoAwesome
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WhiteSecondaryPillButton(
                            text = "Retake",
                            onClick = {
                                liveDetectedResult = null
                                showPreviewControls = false
                            },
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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (maxZoomRatio >= 1.5f) {
                        val zoomSteps = listOf(1f, 1.5f, 2f, 3f).filter { it <= maxZoomRatio + 0.05f }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            zoomSteps.forEach { targetZoom ->
                                val selected = kotlin.math.abs(zoomRatio - targetZoom) < 0.15f
                                Surface(
                                    onClick = {
                                        val clamped = targetZoom.coerceIn(1f, maxZoomRatio)
                                        zoomRatio = clamped
                                        boundCamera?.cameraControl?.setZoomRatio(clamped)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) BrandMaroon else Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, if (selected) CrispWhite else Color.White.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = if (targetZoom % 1f == 0f) "${targetZoom.toInt()}x" else "${targetZoom}x",
                                        color = CrispWhite,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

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
                                            onImageCapturedForOcr(Uri.fromFile(file), true)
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
}

private fun imageProxyToUprightBitmap(imageProxy: ImageProxy): Bitmap {
    val bitmap = imageProxy.toBitmap()
    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
    if (rotationDegrees == 0) return bitmap
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) {
        bitmap.recycle()
    }
    return rotated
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
