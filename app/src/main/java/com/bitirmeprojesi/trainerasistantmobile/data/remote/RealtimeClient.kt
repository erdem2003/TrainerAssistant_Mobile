package com.bitirmeprojesi.trainerasistantmobile.data.remote

import com.bitirmeprojesi.trainerasistantmobile.BuildConfig
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

/**
 * Tek gerçek zamanlı bağlantı: sohbet mesajları + sosyal bildirimler
 * (ADR 0014). `chat-service`'teki `GET /ws`'in istemci karşılığı.
 *
 * TEK DOĞRULUK KAYNAĞI: `chat-service/app/routers/realtime.py` ve ADR 0014
 * "Soket ömrü ve token süresi" bölümü.
 *
 * ★ SOKET YALNIZCA ALICIDIR ★ (ADR 0014 karar #6) — bu istemci mesaj
 * GÖNDERMEZ, yalnızca dinler. Gönderme her zaman HTTP'den (`ChatApi`, S6).
 *
 * ★ KESİNTİSİZ TOKEN ROTASYONU ★ `HELLO` çerçevesinden `expiresAt` okunur;
 * o andan 60 saniye önce YENİ bir soket açılır, yeni `HELLO` gelince ESKİSİ
 * kapatılır. İki soket kısa süre birlikte yaşar — alt akıştaki
 * `(conversationId, seq)` tekilleştirmesi (S6) bu çakışmayı zararsız kılar.
 */
enum class RealtimeState { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING, SESSION_ENDED }

sealed interface RealtimeFrame {
    data class Hello(val userId: String, val expiresAtEpochMs: Long) : RealtimeFrame

    /** `chat-service` (Faz S6) — bir mesaj alındı; gönderme her zaman HTTP'den. */
    data class Message(
        val conversationId: String,
        val messageId: String,
        val seq: Int,
        val senderId: String,
        val body: String?,
        val createdAtEpochMs: Long,
    ) : RealtimeFrame

    /** Karşı taraf `up_to_seq`'e kadar okudu (Faz S6). */
    data class Receipt(val conversationId: String, val readerId: String, val upToSeq: Int) : RealtimeFrame

    // --- Canlı ortak antrenman (Faz S7) — chat-service saf röle, kalıcı veri yok. ---

    data class SessionInvite(val sessionId: String, val fromUserId: String, val exerciseId: String) : RealtimeFrame
    data class SessionJoined(val sessionId: String, val fromUserId: String) : RealtimeFrame
    data class SessionProgress(val sessionId: String, val fromUserId: String, val reps: Int) : RealtimeFrame
    data class SessionEnded(val sessionId: String, val fromUserId: String) : RealtimeFrame

    /** `social-service`'in ürettiği, `chat-service`'in Redis üzerinden
     * ilettiği bildirim uyandırma sinyali (ADR 0014, Faz S8). */
    data class Notification(val notificationType: String, val actorId: String, val subjectId: String) : RealtimeFrame

    data class Unknown(val type: String, val raw: String) : RealtimeFrame
}

@Singleton
class RealtimeClient @Inject constructor(
    @Named("ws") private val client: OkHttpClient,
    private val tokenStore: TokenStore,
    private val gson: Gson,
) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val connectMutex = Mutex()

    private val _frames = MutableSharedFlow<RealtimeFrame>(extraBufferCapacity = 64)
    val frames: SharedFlow<RealtimeFrame> = _frames.asSharedFlow()

    private val _state = MutableSharedFlow<RealtimeState>(replay = 1, extraBufferCapacity = 8)
    val state: SharedFlow<RealtimeState> = _state.asSharedFlow()

    private var currentSocket: WebSocket? = null
    private var rotationJob: Job? = null
    private var backoffJob: Job? = null
    private var backoffMs = INITIAL_BACKOFF_MS
    private var wantsConnection = false

    /** `MainActivity.onStart`'tan çağrılır. Zaten bağlıysa hiçbir şey yapmaz. */
    fun connect() {
        wantsConnection = true
        scope.launch { connectMutex.withLock { openSocketIfNeeded() } }
    }

    /** `MainActivity.onStop`'tan çağrılır — arka planda soket açık tutulmuyor (pil). */
    fun disconnect() {
        wantsConnection = false
        rotationJob?.cancel()
        backoffJob?.cancel()
        currentSocket?.close(NORMAL_CLOSURE, "istemci ayrıldı")
        currentSocket = null
        emitState(RealtimeState.DISCONNECTED)
    }

    private suspend fun openSocketIfNeeded() {
        if (currentSocket != null) return

        val token = tokenStore.currentAccess()
        if (token == null) {
            // Token yok — giriş yapılmamış. Bağlantı denemenin anlamı yok,
            // `AuthGateScreen` zaten giriş ekranına yönlendirecek.
            emitState(RealtimeState.SESSION_ENDED)
            return
        }

        emitState(RealtimeState.CONNECTING)

        val request = Request.Builder()
            .url(BuildConfig.WS_BASE_URL)
            .header("Authorization", "Bearer $token")
            .build()

        currentSocket = client.newWebSocket(request, Listener())
    }

    /**
     * `HELLO` çerçevesinde gelen `expiresAt`'e göre kesintisiz rotasyon planlar.
     *
     * `-60s`'DE NEDEN: istemcinin token'ı zaten tazelemiş olması gereken an
     * (erişim token'ı 15 dk, `TokenAuthenticator` normal HTTP akışında bunu
     * çoktan yenilemiş oluyor). 60 saniyelik pay, yeni soketin `HELLO`
     * alması için yeterli.
     */
    private fun scheduleRotation(expiresAtEpochMs: Long) {
        rotationJob?.cancel()
        rotationJob = scope.launch {
            val delayMs = (expiresAtEpochMs - System.currentTimeMillis()) - ROTATE_BEFORE_EXPIRY_MS
            if (delayMs > 0) delay(delayMs)
            if (!wantsConnection) return@launch

            val old = currentSocket
            val token = tokenStore.currentAccess() ?: return@launch

            val request = Request.Builder()
                .url(BuildConfig.WS_BASE_URL)
                .header("Authorization", "Bearer $token")
                .build()

            // ★ ÖNCE YENİYİ AÇ, HELLO GELİNCE ESKİYİ KAPAT ★ — Listener.onOpen
            // yeni soketi `currentSocket`'e atayınca eskisi 1000 ile kapanır.
            // Ters sıra (önce kapat) kısa bir kesinti penceresi açardı.
            client.newWebSocket(request, Listener(previousSocket = old))
        }
    }

    private fun emitState(newState: RealtimeState) {
        scope.launch { _state.emit(newState) }
    }

    private fun scheduleReconnect() {
        if (!wantsConnection) return
        backoffJob?.cancel()
        backoffJob = scope.launch {
            emitState(RealtimeState.RECONNECTING)
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(MAX_BACKOFF_MS)
            connectMutex.withLock { openSocketIfNeeded() }
        }
    }

    private inner class Listener(private val previousSocket: WebSocket? = null) : WebSocketListener() {

        override fun onOpen(webSocket: WebSocket, response: Response) {
            previousSocket?.close(NORMAL_CLOSURE, "token rotasyonu")
            currentSocket = webSocket
            backoffMs = INITIAL_BACKOFF_MS
            emitState(RealtimeState.CONNECTED)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val frame = parseFrame(text) ?: return
            if (frame is RealtimeFrame.Hello) {
                scheduleRotation(frame.expiresAtEpochMs)
            }
            scope.launch { _frames.emit(frame) }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            if (webSocket !== currentSocket) return // rotasyondan kapanan eski soket
            currentSocket = null
            if (code == CLOSE_TOKEN_EXPIRED) {
                // `X-Token-Exp` sunucu tarafında da doldu (rotasyon kaçırıldı —
                // ornegin uygulama arka plandaydı). Hemen yeniden bağlan, token
                // zaten `TokenAuthenticator` tarafından tazelenmiş olmalı.
                scope.launch { connectMutex.withLock { openSocketIfNeeded() } }
            } else if (wantsConnection) {
                scheduleReconnect()
            } else {
                emitState(RealtimeState.DISCONNECTED)
            }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            if (webSocket !== currentSocket && previousSocket == null) return
            currentSocket = null
            if (response?.code == 401) {
                // El sıkışma reddedildi — token geçersiz/süresi dolmuş. Otomatik
                // Authenticator YOK (bkz. NetworkModule): burada BİLEREK yeniden
                // deniyoruz, `tokenStore.currentAccess()` bir sonraki HTTP
                // isteğinde zaten tazelenmiş olacak.
                scheduleReconnect()
            } else if (wantsConnection) {
                scheduleReconnect()
            }
        }
    }

    private fun parseFrame(text: String): RealtimeFrame? = runCatching {
        val obj = gson.fromJson(text, JsonObject::class.java)
        when (obj.get("type")?.asString) {
            "HELLO" -> RealtimeFrame.Hello(
                userId = obj.get("user_id")?.asString.orEmpty(),
                expiresAtEpochMs = obj.get("expires_at")?.asLong ?: return null,
            )
            "MESSAGE" -> RealtimeFrame.Message(
                conversationId = obj.get("conversation_id")?.asString ?: return null,
                messageId = obj.get("id")?.asString ?: return null,
                seq = obj.get("seq")?.asInt ?: return null,
                senderId = obj.get("sender_id")?.asString.orEmpty(),
                body = obj.get("body")?.takeIf { !it.isJsonNull }?.asString,
                createdAtEpochMs = obj.get("created_at")?.asLong ?: return null,
            )
            "RECEIPT" -> RealtimeFrame.Receipt(
                conversationId = obj.get("conversation_id")?.asString ?: return null,
                readerId = obj.get("reader_id")?.asString.orEmpty(),
                upToSeq = obj.get("up_to_seq")?.asInt ?: return null,
            )
            "SESSION_INVITE" -> RealtimeFrame.SessionInvite(
                sessionId = obj.get("session_id")?.asString ?: return null,
                fromUserId = obj.get("from_user_id")?.asString.orEmpty(),
                exerciseId = obj.get("exercise_id")?.asString.orEmpty(),
            )
            "SESSION_JOINED" -> RealtimeFrame.SessionJoined(
                sessionId = obj.get("session_id")?.asString ?: return null,
                fromUserId = obj.get("from_user_id")?.asString.orEmpty(),
            )
            "SESSION_PROGRESS" -> RealtimeFrame.SessionProgress(
                sessionId = obj.get("session_id")?.asString ?: return null,
                fromUserId = obj.get("from_user_id")?.asString.orEmpty(),
                reps = obj.get("reps")?.asInt ?: return null,
            )
            "SESSION_ENDED" -> RealtimeFrame.SessionEnded(
                sessionId = obj.get("session_id")?.asString ?: return null,
                fromUserId = obj.get("from_user_id")?.asString.orEmpty(),
            )
            "NOTIFICATION" -> RealtimeFrame.Notification(
                notificationType = obj.get("notification_type")?.asString ?: return null,
                actorId = obj.get("actor_id")?.asString.orEmpty(),
                subjectId = obj.get("subject_id")?.asString.orEmpty(),
            )
            else -> RealtimeFrame.Unknown(obj.get("type")?.asString ?: "?", text)
        }
    }.getOrNull()

    private companion object {
        const val NORMAL_CLOSURE = 1000
        const val CLOSE_TOKEN_EXPIRED = 4401

        const val ROTATE_BEFORE_EXPIRY_MS = 60_000L
        const val INITIAL_BACKOFF_MS = 1_000L
        const val MAX_BACKOFF_MS = 30_000L
    }
}
