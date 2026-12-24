package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.FaceSignatureMatcher
import com.example.data.model.StudentMasterRecord
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

enum class CameraScanMode(val label: String) {
    QR_ONLY("QR Code"),
    FACE_ONLY("Deteksi Wajah"),
    DUAL_QR_FACE("QR + Wajah")
}

/**
 * Reusable live CameraX + ML Kit scanner supporting real-time QR Code scanning,
 * ML Kit Face Detection landmark extraction, or both simultaneously.
 */
@Composable
fun LiveQrAndFaceScannerView(
    mode: CameraScanMode,
    useFrontCamera: Boolean = false,
    allowCameraSwitch: Boolean = true,
    onQrScanned: (String) -> Unit = {},
    onFaceVector: (vector: FloatArray, face: Face, statusHint: String, isLiveReady: Boolean) -> Unit = { _, _, _, _ -> },
    onFaceCountChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var frontCam by remember(useFrontCamera) { mutableStateOf(useFrontCamera) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            cameraError = "Izin kamera diperlukan untuk memindai QR Code dan mendeteksi wajah siswa."
        } else {
            cameraError = null
        }
    }

    if (!hasPermission) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Izin kamera",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Aktifkan Kamera untuk Scan QR & Wajah",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    cameraError ?: "Kamera hanya dipakai di perangkat untuk membaca QR kartu & verifikasi wajah siswa. Tidak ada foto yang diunggah ke cloud.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.testTag("camera_permission_btn")
                ) {
                    Text("Izinkan Kamera")
                }
            }
        }
        return
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val opts = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(opts)
    }
    val faceDetector = remember {
        val opts = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .build()
        FaceDetection.getClient(opts)
    }
    val isBusy = remember { AtomicBoolean(false) }

    val latestOnQr = remember { mutableStateOf(onQrScanned) }.apply { value = onQrScanned }
    val latestOnFace = remember { mutableStateOf(onFaceVector) }.apply { value = onFaceVector }
    val latestOnCount = remember { mutableStateOf(onFaceCountChanged) }.apply { value = onFaceCountChanged }
    val latestMode = remember { mutableStateOf(mode) }.apply { value = mode }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, frontCam) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        val listener = Runnable {
            runCatching {
                val provider = cameraProviderFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(analyzerExecutor) { imageProxy ->
                    processCameraFrame(
                        imageProxy = imageProxy,
                        mode = latestMode.value,
                        barcodeScanner = barcodeScanner,
                        faceDetector = faceDetector,
                        isBusy = isBusy,
                        mainExecutor = mainExecutor,
                        onQr = { raw -> latestOnQr.value(raw) },
                        onFace = { vec, face, hint, ready -> latestOnFace.value(vec, face, hint, ready) },
                        onFaceCount = { cnt -> latestOnCount.value(cnt) }
                    )
                }
                val preferredSelector = if (frontCam) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val selector = when {
                    provider.hasCamera(preferredSelector) -> preferredSelector
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    else -> CameraSelector.DEFAULT_FRONT_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                cameraError = null
            }.onFailure { err ->
                Log.e("QrFaceScanner", "Camera bind failed", err)
                cameraError = "Kamera tidak tersedia pada perangkat ini (${err.localizedMessage ?: "error"})."
            }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching { boundProvider?.unbindAll() }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { barcodeScanner.close() }
            runCatching { faceDetector.close() }
            runCatching { analyzerExecutor.shutdown() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0F172A))
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Visual scanning guide overlay
        Box(
            modifier = Modifier
                .size(if (mode == CameraScanMode.FACE_ONLY) 190.dp else 210.dp)
                .align(Alignment.Center)
                .border(
                    width = 2.5.dp,
                    color = Color.White.copy(alpha = 0.85f),
                    shape = if (mode == CameraScanMode.FACE_ONLY) CircleShape else RoundedCornerShape(22.dp)
                )
        )

        // Top-left mode badge
        Surface(
            color = Color.Black.copy(alpha = 0.62f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = if (mode == CameraScanMode.QR_ONLY) Icons.Filled.QrCodeScanner else Icons.Filled.Face,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Text(mode.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }

        if (allowCameraSwitch) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                IconButton(
                    onClick = { frontCam = !frontCam },
                    modifier = Modifier.testTag("camera_switch_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = "Ganti kamera depan/belakang",
                        tint = Color.White
                    )
                }
            }
        }

        if (cameraError != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = cameraError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@SuppressLint("UnsafeOptInUsageError")
private fun processCameraFrame(
    imageProxy: ImageProxy,
    mode: CameraScanMode,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    faceDetector: com.google.mlkit.vision.face.FaceDetector,
    isBusy: AtomicBoolean,
    mainExecutor: java.util.concurrent.Executor,
    onQr: (String) -> Unit,
    onFace: (FloatArray, Face, String, Boolean) -> Unit,
    onFaceCount: (Int) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null || !isBusy.compareAndSet(false, true)) {
        imageProxy.close()
        return
    }
    val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

    fun finish() {
        isBusy.set(false)
        imageProxy.close()
    }

    val runQr = mode == CameraScanMode.QR_ONLY || mode == CameraScanMode.DUAL_QR_FACE
    val runFace = mode == CameraScanMode.FACE_ONLY || mode == CameraScanMode.DUAL_QR_FACE

    fun executeFaceDetection() {
        if (!runFace) {
            finish()
            return
        }
        faceDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                mainExecutor.execute { onFaceCount(faces.size) }
                val primary = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                if (primary != null) {
                    val (liveReady, hint) = FaceSignatureMatcher.isFaceCenteredAndLive(primary)
                    val vec = FaceSignatureMatcher.extractVector(primary)
                    if (vec != null) {
                        mainExecutor.execute { onFace(vec, primary, hint, liveReady) }
                    }
                }
            }
            .addOnCompleteListener { finish() }
    }

    if (runQr) {
        barcodeScanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                if (!raw.isNullOrBlank()) {
                    mainExecutor.execute { onQr(raw) }
                }
            }
            .addOnCompleteListener {
                if (runFace) executeFaceDetection() else finish()
            }
    } else {
        executeFaceDetection()
    }
}

/**
 * Dialog to enroll a student's on-device geometric face signature with explicit consent.
 * Stores normalized ML Kit landmark ratios only (no raw photos saved or uploaded).
 */
@Composable
fun FaceEnrollmentDialog(
    student: StudentMasterRecord,
    onEnrolled: (templateJson: String) -> Unit,
    onDismiss: () -> Unit
) {
    var consentChecked by remember { mutableStateOf(student.faceConsentAccepted) }
    var captureRequested by remember { mutableStateOf(false) }
    var statusHint by remember { mutableStateOf("Centang persetujuan lalu arahkan wajah ${student.name} lurus ke kamera.") }
    var faceCount by remember { mutableIntStateOf(0) }
    val samples = remember { mutableStateListOf<FloatArray>() }
    var enrolledDone by remember { mutableStateOf(false) }
    val requiredSamples = 3

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Daftar Wajah Siswa", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${student.name} • NIS ${student.nis.ifBlank { student.nisn.ifBlank { "-" } }} (${student.className})",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                )
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = { consentChecked = it },
                        modifier = Modifier.testTag("face_consent_checkbox")
                    )
                    Text(
                        "Saya / orang tua menyetujui perekaman rasio titik wajah secara lokal di perangkat (tanpa menyimpan/mengunggah foto) khusus untuk absensi & keamanan portal siswa.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (consentChecked) {
                    LiveQrAndFaceScannerView(
                        mode = CameraScanMode.FACE_ONLY,
                        useFrontCamera = true,
                        onFaceCountChanged = { faceCount = it },
                        onFaceVector = { vec, _, hint, isLiveReady ->
                            if (enrolledDone) return@LiveQrAndFaceScannerView
                            statusHint = if (!isLiveReady) hint else "Wajah siap (${samples.size}/$requiredSamples sampel)."
                            if (captureRequested && isLiveReady) {
                                captureRequested = false
                                samples.add(vec)
                                if (samples.size >= requiredSamples) {
                                    val avg = FaceSignatureMatcher.averageVectors(samples)
                                    if (avg != null) {
                                        enrolledDone = true
                                        val json = FaceSignatureMatcher.encodeTemplate(avg)
                                        statusHint = "Pendaftaran wajah berhasil disimpan!"
                                        onEnrolled(json)
                                    }
                                } else {
                                    statusHint = "Sampel ${samples.size}/$requiredSamples tersimpan. Ketuk Rekam Sampel lagi."
                                }
                            }
                        }
                    )
                    LinearProgressIndicator(
                        progress = { samples.size / requiredSamples.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        if (faceCount == 0) "Arahkan wajah ke tengah lingkaran..." else statusHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enrolledDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { captureRequested = true },
                enabled = consentChecked && !enrolledDone,
                modifier = Modifier.testTag("face_enroll_capture_btn")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Rekam Sampel (${samples.size}/$requiredSamples)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

/**
 * Face verification gate shown when a student logs into Portal Siswa.
 * Parents checking remotely can choose the audited parent-fallback action.
 */
@Composable
fun FaceVerificationDialog(
    student: StudentMasterRecord,
    allowParentFallback: Boolean = true,
    onVerified: (similarityScore: Float) -> Unit,
    onContinueAsParent: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val targetVec = remember(student.faceTemplateJson) {
        FaceSignatureMatcher.decodeTemplate(student.faceTemplateJson)
    }
    var statusText by remember { mutableStateOf("Posisikan wajah ${student.name} lurus ke kamera depan.") }
    var bestScore by remember { mutableFloatStateOf(0f) }
    var verified by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Verifikasi Wajah Siswa", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Untuk keamanan Portal Siswa atas nama ${student.name}, lakukan pemindaian wajah singkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (targetVec == null) {
                    Text(
                        "Template wajah belum tersedia. Anda dapat melanjutkan sebagai Orang Tua/Wali.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    LiveQrAndFaceScannerView(
                        mode = CameraScanMode.FACE_ONLY,
                        useFrontCamera = true,
                        onFaceVector = { liveVec, _, hint, isLiveReady ->
                            if (verified) return@LiveQrAndFaceScannerView
                            if (!isLiveReady) {
                                statusText = hint
                                return@LiveQrAndFaceScannerView
                            }
                            val score = FaceSignatureMatcher.similarity(liveVec, targetVec)
                            if (score > bestScore) bestScore = score
                            val pct = (score * 100).toInt()
                            if (score >= FaceSignatureMatcher.DEFAULT_MATCH_THRESHOLD) {
                                verified = true
                                statusText = "Wajah cocok ($pct%)! Membuka Portal Siswa..."
                                onVerified(score)
                            } else {
                                statusText = "Memverifikasi wajah... kecocokan $pct% (min 80%)."
                            }
                        }
                    )
                    LinearProgressIndicator(
                        progress = { (bestScore / FaceSignatureMatcher.DEFAULT_MATCH_THRESHOLD).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (allowParentFallback) {
                OutlinedButton(
                    onClick = onContinueAsParent,
                    modifier = Modifier.testTag("face_verify_parent_fallback_btn")
                ) {
                    Text("Masuk sebagai Ortu")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Simple dialog displaying a scannable QR code bitmap for a student card.
 */
@Composable
fun StudentQrPreviewDialog(
    student: StudentMasterRecord,
    qrPayload: String,
    schoolName: String,
    onSendWhatsApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val qrBitmap: Bitmap? = remember(qrPayload) {
        QrCodeGenerator.encodeToBitmap(qrPayload, sizePx = 560)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Kartu QR Absensi Siswa") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(schoolName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (qrBitmap != null) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code ${student.name}",
                            modifier = Modifier.size(220.dp).padding(10.dp)
                        )
                    }
                }
                Text(student.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                Text(
                    "NIS: ${student.nis.ifBlank { student.nisn.ifBlank { "-" } }} • Kelas ${student.className}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onSendWhatsApp) { Text("Kirim WA Ortu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
