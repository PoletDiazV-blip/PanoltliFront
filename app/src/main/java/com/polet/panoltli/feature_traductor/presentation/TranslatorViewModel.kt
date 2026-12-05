package com.polet.panoltli.feature_traductor.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.polet.panoltli.core.data.AppConfig
import com.polet.panoltli.core.data.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString.Companion.toByteString
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Respuesta del backend por cada frame.
 *
 * Los campos se declaran nullables porque Gson no respeta los valores por
 * defecto de Kotlin: si una clave falta en el JSON, el campo queda null.
 */
data class MotionResponse(
    val motion: Boolean = false,
    val score: Double = 0.0,
    val status: String? = null,
    val message: String? = null,
    val detectedSign: String? = null
)

data class TranslatorState(
    val isLoading: Boolean = false,
    val isConnected: Boolean = false,
    val currentSign: String = "Esperando seña...",
    val feedbackMessage: String = "Coloca tu mano frente a la cámara",
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val isCalibrating: Boolean = false
)

@HiltViewModel
class TranslatorViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(TranslatorState())
    val state: StateFlow<TranslatorState> = _state.asStateFlow()

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // Sin timeout para WebSockets
        .connectTimeout(5, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)    // detecta redes muertas en silencio
        .build()

    private var webSocket: WebSocket? = null
    private val gson = Gson()

    // ✅ Usa la IP unificada desde AppConfig
    private val wsUrl = AppConfig.WS_URL

    @Volatile
    private var connecting = false

    init {
        Log.d("WS", "🟢 TranslatorViewModel CREADO — init() corriendo, URL: $wsUrl")
        connectWebSocket()
    }

    /**
     * Fuerza la conexión. Es seguro llamarla varias veces:
     * si ya está conectado o conectando, no hace nada.
     * La pantalla la llama desde un LaunchedEffect y el botón "Reintentar".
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
            val token = tokenManager.getToken()
            val requestBuilder = Request.Builder().url(wsUrl)

            // El backend guarda historial solo si el handshake lleva JWT.
            // Sin token la conexión es anónima (traduce, pero no guarda).
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }

            val request = requestBuilder.build()
            Log.d("WS", "🔌 Intentando conectar a: $wsUrl (auth=${!token.isNullOrBlank()})")

            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: okhttp3.Response) {
                    connecting = false
                    Log.d("WS", "✅ Conectado al servidor WebSocket (HTTP ${response.code})")
                    _state.update { it.copy(isConnected = true, errorMessage = null) }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        val response = gson.fromJson(text, MotionResponse::class.java) ?: return
                        val status = response.status ?: "AJUSTANDO"
                        val isSuccess = status == "EXITO"
                        val isCalibrated = status == "CALIBRADO"
                        val isCalibrating = status == "CALIBRANDO"

                        Log.d(
                            "WS",
                            "📩 Backend dice: status=$status seña=${response.detectedSign} mensaje=${response.message}"
                        )

                        _state.update { current ->
                            current.copy(
                                // Conserva la última seña reconocida: AJUSTANDO/ERROR no la borran.
                                currentSign = when {
                                    isSuccess && !response.detectedSign.isNullOrBlank() -> response.detectedSign
                                    (isCalibrating || isCalibrated) && !response.detectedSign.isNullOrBlank() -> response.detectedSign
                                    else -> current.currentSign
                                },
                                feedbackMessage = response.message
                                    ?.takeIf { it.isNotBlank() }
                                    ?: current.feedbackMessage,
                                isSuccess = isSuccess || isCalibrated,
                                isCalibrating = isCalibrating,
                                errorMessage = if (status == "ERROR") {
                                    response.message ?: "Error al procesar el frame"
                                } else {
                                    null
                                }
                            )
                        }
                    } catch (e: Exception) {
                        Log.e("WS", "❌ Error parseando JSON: $e")
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                    connecting = false
                    this@TranslatorViewModel.webSocket = null
                    Log.e(
                        "WS",
                        "❌ Fallo de WebSocket: ${t::class.java.simpleName}: ${t.message} | HTTP: ${response?.code}",
                        t
                    )
                    _state.update {
                        it.copy(isConnected = false, errorMessage = "Error: ${t.message}")
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    connecting = false
                    this@TranslatorViewModel.webSocket = null
                    Log.d("WS", "🔌 Cerrado: código=$code razón=$reason")
                    _state.update {
                        it.copy(
                            isConnected = false,
                            errorMessage = if (code == 1000) {
                                "Conexión cerrada"
                            } else {
                                "Conexión cerrada ($code): $reason"
                            }
                        )
                    }
                }
            })
        } catch (e: Exception) {
            connecting = false
            webSocket = null
            Log.e("WS", "❌ No se pudo crear el WebSocket: $e", e)
            _state.update { it.copy(isConnected = false, errorMessage = "Error: ${e.message}") }
        }
    }

    // ✅ Envía un comando de calibración como texto JSON por el mismo WebSocket.
    // El backend espera: {"command":"calibrate","word":"Amor","frames":1}
    fun calibrate(word: String, frames: Int = 1) {
        val ws = webSocket
        if (ws == null || !_state.value.isConnected) {
            Log.e("WS", "⛔ No se puede calibrar. WebSocket no conectado.")
            _state.update { it.copy(errorMessage = "Conecta el WebSocket antes de calibrar") }
            return
        }
        val safeWord = word.trim()
        if (safeWord.isEmpty()) {
            _state.update { it.copy(errorMessage = "Escribe el nombre de la seña a calibrar") }
            return
        }

        val payload = gson.toJson(
            linkedMapOf(
                "command" to "calibrate",
                "word" to safeWord,
                "frames" to frames
            )
        )
        Log.d("WS", "📤 Enviando comando calibración: $payload")
        if (!ws.send(payload)) {
            Log.e("WS", "❌ No se pudo enviar comando de calibración")
            _state.update { it.copy(errorMessage = "No se pudo enviar el comando de calibración") }
        } else {
            _state.update {
                it.copy(
                    feedbackMessage = "Calibrando $safeWord...",
                    isSuccess = false,
                    isCalibrating = true,
                    errorMessage = null
                )
            }
        }
    }

    fun cancelCalibration() {
        val ws = webSocket ?: return
        val payload = """{"command":"cancel"}"""
        Log.d("WS", "📤 Cancelando calibración")
        ws.send(payload)
        _state.update { it.copy(isCalibrating = false, feedbackMessage = "Calibración cancelada") }
    }

    // ✅ Envía un frame JPEG ya en memoria (modo en vivo / foto).
    // El backend espera exactamente un mensaje binario por JPEG.
    fun sendFrameBytes(bytes: ByteArray) {
        val ws = webSocket
        if (ws == null || !_state.value.isConnected) {
            Log.e("WS", "⛔ No se puede enviar. WebSocket no conectado.")
            return
        }
        try {
            Log.d("WS", "📤 Enviando frame en memoria de ${bytes.size} bytes")
            if (!ws.send(bytes.toByteString())) {
                Log.e("WS", "❌ send() rechazado: la cola interna de OkHttp está llena")
            }
        } catch (e: Exception) {
            Log.e("WS", "❌ Error al enviar frame en memoria: $e")
        }
    }

    override fun onCleared() {
        super.onCleared()
        webSocket?.close(1000, "ViewModel cerrado")
        webSocket = null
        client.dispatcher.executorService.shutdown()
    }
}
