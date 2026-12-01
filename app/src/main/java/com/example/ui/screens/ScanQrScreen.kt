package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.qr.QrEngine
import com.example.ui.BiteQrUiState
import com.example.ui.ScanFeedback
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
fun ScanQrScreen(
    uiState: BiteQrUiState,
    onQrDetected: (String) -> Unit,
    onPhotoSelected: (android.graphics.Bitmap) -> Unit,
    onDismissFeedback: () -> Unit,
    onGoToOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    // Re-check camera permission when returning from system settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                if (bitmap != null) {
                    onPhotoSelected(bitmap)
                }
            } catch (_: Exception) {
                // Handled gracefully if URI cannot be decoded
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Scan Item QR to Order",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Point at any Bite fast-food sticker or Cart QR to load items straight into your tray.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Scan Confirmation Banner
        AnimatedVisibility(visible = uiState.latestScanFeedback != null) {
            uiState.latestScanFeedback?.let { feedback ->
                ScanFeedbackCard(
                    feedback = feedback,
                    onGoToOrder = onGoToOrder,
                    onDismiss = onDismissFeedback
                )
            }
        }

        // Camera Viewfinder or Permission Card
        if (hasCameraPermission) {
            CameraQrViewfinder(
                onQrDetected = onQrDetected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("camera_qr_viewfinder")
            )
        } else {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.camera_permission_title),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.camera_permission_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("grant_camera_button")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.grant_camera_permission))
                    }
                }
            }
        }

        // Zero-Permission Photo Picker QR Decoder
        OutlinedButton(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("scan_from_photo_button")
        ) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.scan_from_gallery))
        }

        // Quick Test Scan Strip (ideal for emulator testing & rapid counter demo)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Test Scan (Simulate Item QR)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Tap any item below to run its unique menu QR payload through the decoder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.allMenuItems.forEach { item ->
                        AssistChip(
                            onClick = {
                                val uri = QrEngine.buildOrderUri(
                                    item = item,
                                    tableTag = uiState.activeTableTag,
                                    modifier = item.defaultModifier,
                                    quantity = 1
                                )
                                onQrDetected(uri)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("${item.sku} • ${item.name}") },
                            modifier = Modifier.testTag("quick_test_scan_${item.sku.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanFeedbackCard(
    feedback: ScanFeedback,
    onGoToOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (feedback.isSuccess) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scan_feedback_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (feedback.isSuccess) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.ErrorOutline
                    },
                    contentDescription = null,
                    tint = if (feedback.isSuccess) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feedback.title,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = feedback.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
                if (feedback.isSuccess) {
                    Button(
                        onClick = onGoToOrder,
                        modifier = Modifier.testTag("view_scanned_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingBag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View Order")
                    }
                }
            }
        }
    }
}

private enum class CameraViewState {
    STARTING,
    STREAMING,
    UNAVAILABLE
}

@Composable
private fun CameraQrViewfinder(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current

    var useFrontCamera by remember { mutableStateOf(false) }
    var canSwitchCamera by remember { mutableStateOf(false) }
    var hasTorch by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var viewState by remember { mutableStateOf(CameraViewState.STARTING) }
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var activePreviewUseCase by remember { mutableStateOf<Preview?>(null) }
    var activeAnalysisUseCase by remember { mutableStateOf<ImageAnalysis?>(null) }

    val coordinateTransformer = remember(surfaceRequest) { MutableCoordinateTransformer() }
    val lastDecodedValue = remember { AtomicReference("") }
    val lastDecodedAtMillis = remember { AtomicLong(0L) }
    val lastAnalyzeAtMillis = remember { AtomicLong(0L) }

    // Keep Preview and ImageAnalysis rotation in sync with current display rotation
    LaunchedEffect(configuration, activePreviewUseCase, activeAnalysisUseCase) {
        if (!view.isInEditMode) {
            val rotation = view.display?.rotation ?: Surface.ROTATION_0
            activePreviewUseCase?.targetRotation = rotation
            activeAnalysisUseCase?.targetRotation = rotation
        }
    }

    LaunchedEffect(lifecycleOwner, useFrontCamera, retryCounter) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var isCancelled = false
        var activeProvider: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        var boundAnalysis: ImageAnalysis? = null

        viewState = CameraViewState.STARTING
        surfaceRequest = null
        boundCamera = null

        try {
            val cameraProvider = awaitCameraProvider(context)
            activeProvider = cameraProvider

            val hasBack = runCatching {
                cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            }.getOrDefault(false)
            val hasFront = runCatching {
                cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            }.getOrDefault(false)

            canSwitchCamera = hasBack && hasFront

            val selectedSelector = when {
                useFrontCamera && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                !useFrontCamera && hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                else -> cameraProvider.availableCameraInfos.firstOrNull()?.cameraSelector
            }

            if (selectedSelector == null) {
                viewState = CameraViewState.UNAVAILABLE
                return@LaunchedEffect
            }

            val displayRotation = if (!view.isInEditMode) {
                view.display?.rotation ?: Surface.ROTATION_0
            } else {
                Surface.ROTATION_0
            }

            val previewResolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1280, 720),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val analysisResolutionSelector = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(960, 720),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val preview = Preview.Builder()
                .setResolutionSelector(previewResolutionSelector)
                .setTargetRotation(displayRotation)
                .build()
                .also { previewUseCase ->
                    previewUseCase.setSurfaceProvider { request ->
                        surfaceRequest = request
                        viewState = CameraViewState.STREAMING
                    }
                }

            val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(analysisResolutionSelector)
                .setTargetRotation(displayRotation)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysisUseCase ->
                    analysisUseCase.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val now = System.currentTimeMillis()
                            // Throttle QR decoding (~6 fps) so camera preview stays completely smooth
                            val prevAttempt = lastAnalyzeAtMillis.get()
                            if (now - prevAttempt >= 160L) {
                                lastAnalyzeAtMillis.set(now)
                                val decoded = decodeImageProxyQr(imageProxy)
                                if (!decoded.isNullOrBlank()) {
                                    val prev = lastDecodedValue.get()
                                    val prevTime = lastDecodedAtMillis.get()
                                    if (decoded != prev || now - prevTime > 1800L) {
                                        lastDecodedValue.set(decoded)
                                        lastDecodedAtMillis.set(now)
                                        mainExecutor.execute {
                                            if (!isCancelled) {
                                                onQrDetected(decoded)
                                            }
                                        }
                                    }
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }
                }

            boundPreview = preview
            boundAnalysis = imageAnalysis
            activePreviewUseCase = preview
            activeAnalysisUseCase = imageAnalysis

            cameraProvider.unbindAll()
            val camera = try {
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selectedSelector,
                    preview,
                    imageAnalysis
                )
            } catch (_: IllegalArgumentException) {
                // Fallback for constrained hardware/virtual cameras that only allow Preview
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selectedSelector,
                    preview
                )
            }

            boundCamera = camera
            hasTorch = camera.cameraInfo.hasFlashUnit()
            torchEnabled = false

            awaitCancellation()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            viewState = CameraViewState.UNAVAILABLE
        } finally {
            isCancelled = true
            boundCamera = null
            activePreviewUseCase = null
            activeAnalysisUseCase = null
            surfaceRequest = null
            boundAnalysis?.clearAnalyzer()
            runCatching {
                val useCases = listOfNotNull(boundPreview, boundAnalysis)
                if (useCases.isNotEmpty()) {
                    activeProvider?.unbind(*useCases.toTypedArray())
                } else {
                    activeProvider?.unbindAll()
                }
            }
            analysisExecutor.shutdownNow()
        }
    }

    Box(modifier = modifier.background(Color(0xFF151210))) {
        val currentSurfaceRequest = surfaceRequest
        if (currentSurfaceRequest != null && viewState != CameraViewState.UNAVAILABLE) {
            CameraXViewfinder(
                surfaceRequest = currentSurfaceRequest,
                implementationMode = ImplementationMode.EMBEDDED,
                coordinateTransformer = coordinateTransformer,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentSurfaceRequest, boundCamera) {
                        detectTapGestures { tapOffset ->
                            val camera = boundCamera ?: return@detectTapGestures
                            val transformed = with(coordinateTransformer) {
                                tapOffset.transform()
                            }
                            val factory = SurfaceOrientedMeteringPointFactory(
                                currentSurfaceRequest.resolution.width.toFloat(),
                                currentSurfaceRequest.resolution.height.toFloat()
                            )
                            val point = factory.createPoint(transformed.x, transformed.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            camera.cameraControl.startFocusAndMetering(action)
                        }
                    }
            )
        }

        if (viewState == CameraViewState.STARTING) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC151210)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "Starting camera…",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        if (viewState == CameraViewState.UNAVAILABLE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE1A1412))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Camera Unavailable on This Device",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Use Scan QR from Photo or Quick Test Scan below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFDCD0C6),
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = { retryCounter++ },
                        modifier = Modifier.testTag("retry_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry Camera", color = Color.White)
                    }
                }
            }
        } else {
            // Reticle overlay
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(190.dp)
                    .border(3.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(20.dp))
            )

            // Top-right Camera Controls (Torch & Switch Camera)
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasTorch) {
                    FilledTonalIconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            boundCamera?.cameraControl?.enableTorch(next)
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("camera_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Toggle flashlight"
                        )
                    }
                }
                if (canSwitchCamera) {
                    FilledTonalIconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("camera_switch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch camera"
                        )
                    }
                }
            }

            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Text(
                    text = "Align Bite QR code inside frame",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private suspend fun awaitCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    if (continuation.isActive) {
                        continuation.resume(future.get())
                    }
                } catch (e: Exception) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

private fun decodeImageProxyQr(imageProxy: ImageProxy): String? {
    val yPlane = imageProxy.planes.firstOrNull() ?: return null
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null

    val rowStride = yPlane.rowStride
    val pixelStride = yPlane.pixelStride
    val buffer = yPlane.buffer
    buffer.rewind()

    // Extract a clean tightly packed luma array (handles padded rowStride & pixelStride safely)
    val luma = ByteArray(width * height)
    if (pixelStride == 1 && rowStride == width && buffer.remaining() >= luma.size) {
        buffer.get(luma)
    } else {
        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val toRead = minOf(rowStride, remaining)
            buffer.get(rowBuffer, 0, toRead)
            val destOffset = row * width
            if (pixelStride == 1) {
                val copyLen = minOf(width, toRead)
                System.arraycopy(rowBuffer, 0, luma, destOffset, copyLen)
            } else {
                for (col in 0 until width) {
                    val srcIdx = col * pixelStride
                    if (srcIdx < toRead) {
                        luma[destOffset + col] = rowBuffer[srcIdx]
                    }
                }
            }
        }
    }

    return QrEngine.decodeQrFromLumaPlane(
        lumaBytes = luma,
        width = width,
        height = height,
        rowStride = width,
        tryHarder = false
    )
}
