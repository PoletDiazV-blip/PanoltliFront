package com.polet.panoltli.feature_traductor.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.polet.panoltli.core.data.AppConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString.Companion.toByteString
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class MotionResponse(
    val motion: Boolean = false,
    val score: Double = 0.0,
    val status: String = "AJUSTANDO",
    val message: String = "",
    val detectedSign: String? = null
)

data class TranslatorState(
    val isLoading: Boolean = false,
    val isConnected: Boolean = false,
    val currentSign: String = "Esperando seña...",
    val feedbackMessage: String = "Coloca tu mano frente a la cámara",
    val isSuccess: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class TranslatorViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(TranslatorState())
    val state: StateFlow<TranslatorState> = _state.asStateFlow()

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // Sin timeout para WebSockets
        .build()

    private var webSocket: WebSocket? = null
    private val gson = Gson()

    // ✅ Usa la IP unificada desde AppConfig
    private val wsUrl = AppConfig.WS_URL

    // Alcance propio para los reintentos (no depende de lifecycle-viewmodel-ktx)
    private val retryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var connecting = false

    init {
        Log.d("WS", "🟢 TranslatorViewModel CREADO — init() corriendo, URL: $wsUrl")
        connectWebSocket()
    }

    /**
     * Fuerza la conexión. Es seguro llamarla varias veces:
     * si ya está conectado o conectando, no hace nada.
     * La pantalla la llama desde un LaunchedEffect.
     */
    fun connect() {
        Log.d("WS", "🖥️ connect() llamado desde la pantalla")
        connectWebSocket()
    }

    private fun connectWebSocket() {
        if (_state.value.isConnected || connecting) {
            Log.d("WS", "⏭️ Ya conectado o conectando, no se crea otro socket")
            return
        }
        connecting = true
        try {
            val request = Request.Builder().url(wsUrl).build()
            Log.d("WS", "🔌 Intentando conectar a: $wsUrl")

            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
                    connecting = false
                    Log.d("WS", "✅ Conectado al servidor WebSocket (HTTP ${response.code})")
                    _state.update { it.copy(isConnected = true, errorMessage = null) }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        val response = gson.fromJson(text, MotionResponse::class.java)
                        Log.d("WS", "📩 Backend dice: ${response.message}")
                        _state.update {
                            it.copy(
                                currentSign = response.detectedSign ?: "Esperando seña...",
                                feedbackMessage = response.message,
                                isSuccess = response.status == "EXITO"
                            )
                        }
                    } catch (e: Exception) {
                        Log.e("WS", "❌ Error parseando JSON: $e")
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                    connecting = false
                    Log.e("WS", "❌ Fallo de WebSocket: ${t::class.java.simpleName}: ${t.message} | HTTP: ${response?.code}", t)
                    _state.update { it.copy(isConnected = false, errorMessage = "Error: ${t.message}") }
                    scheduleRetry()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    connecting = false
                    Log.d("WS", "🔌 Cerrado: código=$code razón=$reason")
                    _state.update { it.copy(isConnected = false) }
                    if (code != 1000) scheduleRetry()
                }
            })
        } catch (e: Exception) {
            connecting = false
            Log.e("WS", "❌ No se pudo crear el WebSocket: $e", e)
            _state.update { it.copy(isConnected = false, errorMessage = "Error: ${e.message}") }
            scheduleRetry()
        }
    }

    private fun scheduleRetry() {
        retryScope.launch {
            Log.d("WS", "🔄 Reintentando conexión en 3 segundos...")
            delay(3000)
            connectWebSocket()
        }
    }

    // ✅ Envía un frame JPEG (foto) al backend
    fun sendFrame(file: File) {
        if (webSocket != null && _state.value.isConnected) {
            try {
                val bytes = file.readBytes()
                Log.d("WS", "📤 Enviando frame de ${bytes.size} bytes")
                webSocket?.send(bytes.toByteString())
            } catch (e: Exception) {
                Log.e("WS", "❌ Error al leer el frame: $e")
            }
        } else {
            Log.e("WS", "⛔ No se puede enviar. WebSocket no conectado.")
        }
    }

    // ✅ Envía un frame JPEG ya en memoria (sin archivo) al backend.
    // Lo usa el modo "traducción en vivo" de la pantalla: captura con
    // ImageCapture.OnImageCapturedCallback y manda los bytes tal cual.
    fun sendFrameBytes(bytes: ByteArray) {
        if (webSocket != null && _state.value.isConnected) {
            try {
                Log.d("WS", "📤 Enviando frame en memoria de ${bytes.size} bytes")
                webSocket?.send(bytes.toByteString())
            } catch (e: Exception) {
                Log.e("WS", "❌ Error al enviar frame en memoria: $e")
            }
        } else {
            Log.e("WS", "⛔ No se puede enviar. WebSocket no conectado.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        retryScope.cancel()
        webSocket?.close(1000, "ViewModel cerrado")
        client.dispatcher.executorService.shutdown()
    }
}
