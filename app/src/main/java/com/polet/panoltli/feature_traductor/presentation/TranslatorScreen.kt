package com.polet.panoltli.feature_traductor.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Environment
import android.util.Log
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private val BgColor = Color(0xFF0F0F13)
private val CardBg = Color(0xFF181820)
private val AccentLilac = Color(0xFFA78BFA)
private val TextMain = Color(0xFFF3F4F6)
private val TextMuted = Color(0xFF9CA3AF)
private val AccentRed = Color(0xFFEF4444)

@Composable
fun TranslatorScreen(viewModel: TranslatorViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsState()
    var hasCameraPermission by remember { mutableStateOf(false) }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recording by remember { mutableStateOf<Recording?>(null) }

    val coroutineScope = rememberCoroutineScope()
    var recordingJob by remember { mutableStateOf<Job?>(null) }

    // Modo "traducción en vivo" (foto JPEG en memoria cada 500ms)
    var isLive by remember { mutableStateOf(false) }
    var liveJob by remember { mutableStateOf<Job?>(null) }
    var captureInFlight by remember { mutableStateOf(false) }
    var calibrateWord by remember { mutableStateOf("Amor") }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        Log.d("FRONT_CAM", "Permiso de cámara: $isGranted")
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            hasCameraPermission = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Fuerza la conexión WebSocket al entrar a la pantalla (además del init del ViewModel)
    LaunchedEffect(Unit) {
        Log.d("WS", "🖥️ TranslatorScreen visible, forzando conexión...")
        viewModel.connect()
    }

    // Función para iniciar grabación (video sin audio)
    fun startRecording() {
        val name = "video_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.mp4"
        val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), name)

        val outputOptions = FileOutputOptions.Builder(file).build()

        recording = videoCapture?.output?.prepareRecording(context, outputOptions)
            ?.start(ContextCompat.getMainExecutor(context)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    if (!event.hasError()) {
                        Log.d("FRONT_CAM", "✅ Video guardado en: ${file.absolutePath}")
                        Toast.makeText(context, "Video guardado en la galería.", Toast.LENGTH_SHORT).show()
                        // El video NO se envía al backend: el traductor solo
                        // acepta fotos JPEG (un MP4 causa OOM y Broken Pipe).
                    } else {
                        Log.e("FRONT_CAM", "❌ Error al guardar video: ${event.error}")
                    }
                    isRecording = false
                }
            }
        isRecording = true
    }

    // Función para detener grabación
    fun stopRecording() {
        recording?.stop()
        isRecording = false
    }

    // Captura una foto JPEG en memoria (sin guardar archivo) y la envía al backend.
    // onFinished se llama siempre, haya éxito o error, para poder encadenar ráfagas.
    fun captureInMemoryFrame(onFinished: () -> Unit = {}) {
        if (captureInFlight) {
            onFinished()
            return
        }
        val capture = imageCapture
        if (capture == null) {
            onFinished()
            return
        }
        captureInFlight = true
        capture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        // Con formato JPEG, planes[0] trae los bytes JPEG completos.
                        // rewind() asegura leer el buffer desde el inicio.
                        val buffer = image.planes[0].buffer
                        buffer.rewind()
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        viewModel.sendFrameBytes(bytes)
                    } catch (e: Exception) {
                        Log.e("FRONT_CAM", "❌ Error leyendo frame en memoria", e)
                    } finally {
                        captureInFlight = false
                        image.close()
                        onFinished()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    captureInFlight = false
                    Log.e("FRONT_CAM", "❌ Error capturando frame en vivo", exception)
                    onFinished()
                }
            }
        )
    }

    // Foto: el backend recomienda una ráfaga de 3-5 JPEG (~150 ms entre cada uno)
    // y se queda con la primera/última respuesta EXITO. Se captura en memoria
    // para no depender del almacenamiento público (scoped storage en Android 10+).
    fun takePhoto() {
        if (!state.isConnected) {
            Toast.makeText(context, "Aún conectando al servidor...", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(context, "Enviando foto al backend...", Toast.LENGTH_SHORT).show()

        fun shoot(remaining: Int) {
            if (remaining <= 0) return
            captureInMemoryFrame {
                coroutineScope.launch {
                    delay(150)
                    shoot(remaining - 1)
                }
            }
        }

        shoot(4)
    }

    // Modo "traducción en vivo": foto JPEG en memoria cada 500ms, sin guardar archivos
    fun startLive() {
        if (isLive) return
        if (!state.isConnected) {
            Toast.makeText(context, "Aún conectando al servidor...", Toast.LENGTH_SHORT).show()
            return
        }
        isLive = true
        liveJob = coroutineScope.launch {
            Log.d("FRONT_CAM", "▶️ Traducción en vivo iniciada (foto cada 500ms)")
            try {
                while (true) {
                    captureInMemoryFrame()
                    delay(500)
                }
            } finally {
                Log.d("FRONT_CAM", "⏹️ Traducción en vivo detenida")
            }
        }
    }

    fun stopLive() {
        isLive = false
        liveJob?.cancel()
        liveJob = null
    }

    // Al salir de la pantalla se detiene el loop para no seguir enviando frames.
    DisposableEffect(Unit) {
        onDispose { stopLive() }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(BgColor).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Traductor en Vivo",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = AccentLilac,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Visor de Cámara
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).background(CardBg, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            imageCapture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                // El backend redimensiona a 640x480 de todos modos;
                                // enviar la resolución completa solo gasta ancho de banda.
                                .setTargetResolution(Size(640, 480))
                                .setJpegQuality(60)
                                .build()

                            val recorder = Recorder.Builder().build()
                            videoCapture = VideoCapture.withOutput(recorder)

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture,
                                    videoCapture
                                )
                                Log.d("FRONT_CAM", "Cámara lista")
                            } catch (e: Exception) {
                                Log.e("FRONT_CAM", "Error al iniciar cámara", e)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("Se necesitan permisos de cámara", color = TextMuted)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Panel de Resultado (Feedback del backend)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CardBg,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "Resultado:", fontSize = 12.sp, color = TextMuted)
                Text(
                    text = state.currentSign,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.isSuccess) Color.Green else TextMain,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                if (state.feedbackMessage.isNotEmpty()) {
                    Text(
                        text = state.feedbackMessage,
                        fontSize = 14.sp,
                        color = if (state.isSuccess) Color.Green else AccentLilac
                    )
                }
                if (!state.isConnected) {
                    Text(
                        text = if (state.errorMessage != null) {
                            "Sin conexión con el backend"
                        } else {
                            "Conectando al servidor..."
                        },
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    if (state.errorMessage != null) {
                        TextButton(onClick = { viewModel.connect() }) {
                            Text("Reintentar conexión", fontSize = 12.sp)
                        }
                    }
                }
                if (state.errorMessage != null) {
                    Text(text = state.errorMessage!!, color = Color.Red, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Calibración: envía comando de texto por el WS y luego usa frames en vivo.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = CardBg,
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Calibrar seña",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = calibrateWord,
                        onValueChange = { calibrateWord = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text("Palabra (ej. Amor)") }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (state.isCalibrating) {
                                viewModel.cancelCalibration()
                            } else {
                                viewModel.calibrate(calibrateWord, frames = 1)
                            }
                        },
                        enabled = state.isConnected,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isCalibrating) AccentRed else AccentLilac,
                            contentColor = Color.White
                        )
                    ) {
                        Text(if (state.isCalibrating) "Cancelar" else "Calibrar")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Conecta, inicia \"En vivo\", presiona Calibrar y mantén la seña hasta ver CALIBRADO.",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botón estilo TikTok
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (isRecording) 72.dp else 80.dp)
                    .background(if (isRecording) AccentRed else AccentLilac, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                var isHolding = true
                                val startTime = System.currentTimeMillis()

                                coroutineScope.launch {
                                    delay(300)
                                    if (isHolding) {
                                        Log.d("FRONT_CAM", "Iniciando video por presión larga")
                                        startRecording()
                                        recordingJob = coroutineScope.launch {
                                            delay(30000)
                                            if (isRecording) {
                                                Log.d("FRONT_CAM", "Límite de 30s alcanzado")
                                                stopRecording()
                                            }
                                        }
                                    }
                                }

                                try {
                                    awaitRelease()
                                } finally {
                                    isHolding = false
                                    val duration = System.currentTimeMillis() - startTime

                                    if (duration < 300) {
                                        Log.d("FRONT_CAM", "Pulsación corta, tomando foto")
                                        takePhoto()
                                    } else {
                                        if (isRecording) {
                                            Log.d("FRONT_CAM", "Deteniendo video")
                                            stopRecording()
                                            recordingJob?.cancel()
                                        }
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isRecording) "⏹️" else "📸",
                    fontSize = 30.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Botón de traducción en vivo (foto JPEG en memoria cada 500ms)
        Button(
            onClick = {
                if (isLive) stopLive() else startLive()
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isLive) AccentRed else AccentLilac,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isLive) "⏹ Detener traducción en vivo" else "▶ Iniciar traducción en vivo",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Toca para foto • Mantén presionado para video (máx 30s) • En vivo traduce cada 500ms",
            fontSize = 12.sp,
            color = TextMuted
        )
    }
}