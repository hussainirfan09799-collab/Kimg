package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.VisionImagePayload
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbOrangeButton
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.theme.LocalUltronPalette
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun VisionScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onSetVisionActive: (Boolean, String) -> Unit,
    onSendVisionFrame: (VisionImagePayload) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var cameraActive by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraActive = true
            onSetVisionActive(true, "Camera is active. Tap Ask ULTRON to send one still frame.")
        } else {
            cameraActive = false
            onSetVisionActive(false, "Camera permission denied. Allow Camera permission to capture.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val payload = encodeUriToVisionPayload(context, uri)
            if (payload != null) {
                cameraActive = false
                onSendVisionFrame(payload)
            } else {
                onSetVisionActive(false, "Could not read selected image.")
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 880.dp)) {
            GmbBackHeader(title = "👁️ ULTRON LIVE VISION", onBack = onBackHome)

            GmbPanel {
                Text(
                    text = "See what you share",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open your camera or pick a screenshot/image. ULTRON only receives one still frame when you tap Ask ULTRON. Sharing stops immediately after capture.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GmbOrangeButton(
                        text = "Pick Image / Screen",
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        testTag = "vision_pick_image_button",
                        modifier = Modifier.weight(1f)
                    )
                    GmbSecondaryButton(
                        text = "Open camera",
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                cameraActive = true
                                onSetVisionActive(true, "Camera is active. Tap Ask ULTRON to send one still frame.")
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        testTag = "vision_open_camera_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                GmbSecondaryButton(
                    text = "Stop sharing",
                    onClick = {
                        cameraActive = false
                        runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                        onSetVisionActive(false, "Sharing stopped. No capture is happening.")
                    },
                    testTag = "vision_stop_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    color = Color(0xFF030712),
                    border = BorderStroke(1.dp, palette.line)
                ) {
                    if (cameraActive) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val provider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder()
                                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                        .build()
                                    imageCapture = capture
                                    runCatching {
                                        provider.unbindAll()
                                        provider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            capture
                                        )
                                    }.onFailure { err ->
                                        onSetVisionActive(false, "Camera error: ${err.message}")
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Camera preview off",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GmbPrimaryButton(
                    text = "Ask ULTRON about this view",
                    enabled = cameraActive && imageCapture != null,
                    onClick = {
                        if (state.session == null) {
                            onSetVisionActive(cameraActive, "Sign in first to use ULTRON vision.")
                            return@GmbPrimaryButton
                        }
                        val capture = imageCapture ?: return@GmbPrimaryButton
                        capture.takePicture(
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val payload = imageProxyToVisionPayload(image)
                                    image.close()
                                    cameraActive = false
                                    runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                                    if (payload != null) {
                                        onSendVisionFrame(payload)
                                    } else {
                                        onSetVisionActive(false, "Failed to encode captured frame.")
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    onSetVisionActive(false, "Capture failed: ${exception.message}")
                                }
                            }
                        )
                    },
                    testTag = "vision_ask_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = state.visionStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            GmbPanel {
                Text(
                    text = "Hands-free controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Use Hey Ultron for supported in-app commands: open chat, tasks, memory, or vision; mute/unmute replies; stop listening. No silent background monitoring occurs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            }
        }
    }
}

private fun bitmapToScaledJpegPayload(bitmap: Bitmap): VisionImagePayload {
    val scale = min(1f, 1280f / bitmap.width.toFloat())
    val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
    val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
    val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    return VisionImagePayload(mimeType = "image/jpeg", base64Data = b64)
}

private fun imageProxyToVisionPayload(proxy: ImageProxy): VisionImagePayload? {
    val buffer = proxy.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = proxy.imageInfo.rotationDegrees
    val rotated = if (rotation != 0) {
        val m = Matrix().apply { postRotate(rotation.toFloat()) }
        Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
    } else rawBmp
    return bitmapToScaledJpegPayload(rotated)
}

private fun encodeUriToVisionPayload(context: Context, uri: Uri): VisionImagePayload? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bmp = BitmapFactory.decodeStream(stream) ?: return null
            bitmapToScaledJpegPayload(bmp)
        }
    }.getOrNull()
}
