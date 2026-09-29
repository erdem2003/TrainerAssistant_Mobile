package com.bitirmeprojesi.trainerasistantmobile.ui.chat

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ChatLiveUpdates
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeClient
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeFrame
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatMessage
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Conversation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Konuşma listesi (ADR 0014, Faz S6).
 *
 * Okunmamış rozeti burada tutulur — `SocialScreen`'in Sosyal sekmesindeki
 * rozetle aynı veri kaynağı (`conversations()`), ayrı bir sorgu değil.
 */
@HiltViewModel
class ConversationListViewModel @Inject constructor(
    private val repository: ChatRepository,
    realtimeClient: RealtimeClient,
    liveUpdates: ChatLiveUpdates,
) : ViewModel() {

    var conversations = mutableStateListOf<Conversation>()
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        refresh()
        // Başka bir sekmede/ekranda alınan bir mesaj listedeki önizlemeyi ve
        // rozeti GÜNCEL TUTMALI — kullanıcı sohbeti açmadan da "1 okunmamış"
        // görmeli. Sohbeti kendisi açıksa `ChatViewModel` ayrıca dinliyor;
        // ikisi aynı akışı paylaşır ama farklı state'e yazar (çakışma yok).
        viewModelScope.launch {
            realtimeClient.frames.collect { frame ->
                if (frame is RealtimeFrame.Message) refresh()
            }
        }
        // ADR 0019: mesajlar artık soketten gelmiyor — konuşma dokümanları
        // değişince (yeni mesaj, okundu) liste ve okunmamış sayıları tazelenir.
        viewModelScope.launch {
            liveUpdates.anyConversationChanged().drop(1).collect { refresh() }
        }
    }

    fun refresh() {
        loading = true
        viewModelScope.launch {
            when (val result = repository.conversations()) {
                is ApiResult.Success -> {
                    conversations.clear()
                    conversations.addAll(result.data)
                    error = null
                }
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = "Bağlantı kurulamadı."
            }
            loading = false
        }
    }

    fun startConversation(peerUserId: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.createConversation(peerUserId)) {
                is ApiResult.Success -> onCreated(result.data.id)
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = "Bağlantı kurulamadı."
            }
        }
    }
}

/**
 * Tek bir sohbet ekranı (ADR 0014, Faz S6).
 *
 * ★ TAMPON-SONRA-SENKRONİZE-SONRA-BOŞALT ★ Soket açıldığı anda gelen
 * çerçeveler `pendingFrames`'e biriktirilir; HTTP geçmişi yüklenince
 * (`syncedUpToSeq`) tamponda `seq <= syncedUpToSeq` olanlar ATILIR (zaten
 * geçmişte var), kalanlar eklenir. Bu sıra olmadan: soket geçmişten ÖNCE bir
 * mesaj teslim ederse ya kaybolur ya da geçmiş yüklenince İKİNCİ KEZ eklenir.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val repository: ChatRepository,
    private val realtimeClient: RealtimeClient,
    private val liveUpdates: ChatLiveUpdates,
) : ViewModel() {

    var messages = mutableStateListOf<ChatMessage>()
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var sending by mutableStateOf(false)
        private set
    var peerReadUpToSeq by mutableStateOf(0)
        private set

    private var conversationId: String? = null
    private var synced = false
    private val pendingFrames = mutableListOf<RealtimeFrame.Message>()
    private val seenIds = mutableSetOf<String>()

    fun open(conversationId: String) {
        if (this.conversationId == conversationId) return
        this.conversationId = conversationId
        synced = false
        messages.clear()
        seenIds.clear()
        pendingFrames.clear()

        viewModelScope.launch {
            realtimeClient.frames.collect { frame ->
                when {
                    frame is RealtimeFrame.Message && frame.conversationId == conversationId -> {
                        if (!synced) {
                            pendingFrames.add(frame)
                        } else {
                            appendIfNew(frame.toDomain())
                        }
                    }
                    frame is RealtimeFrame.Receipt && frame.conversationId == conversationId -> {
                        peerReadUpToSeq = maxOf(peerReadUpToSeq, frame.upToSeq)
                    }
                }
            }
        }

        loadHistory(conversationId)

        // ★ ANLIK YOL (ADR 0019) ★ Konuşma dokümanı her mesajda `next_seq`'i,
        // her okumada `reads`'i değiştiriyor. Yeni mesaj varsa son sayfa API'den
        // çekilir (`appendIfNew` id ile tekilleştiriyor), karşı tarafın okuması
        // "görüldü" işaretini günceller.
        viewModelScope.launch {
            val me = liveUpdates.myUserId()
            var knownNextSeq: Long? = null
            liveUpdates.conversation(conversationId).collect { signal ->
                signal.readUpToSeq.filterKeys { it != me }.values.maxOrNull()?.let {
                    peerReadUpToSeq = maxOf(peerReadUpToSeq, it.toInt())
                }
                val previous = knownNextSeq
                knownNextSeq = signal.nextSeq
                if (previous != null && signal.nextSeq > previous) refreshLatest(conversationId)
            }
        }
    }

    private fun refreshLatest(conversationId: String) {
        viewModelScope.launch {
            val result = repository.messages(conversationId)
            if (result is ApiResult.Success && this@ChatViewModel.conversationId == conversationId) {
                result.data.items.forEach { appendIfNew(it) }
            }
        }
    }

    private fun loadHistory(conversationId: String) {
        loading = true
        viewModelScope.launch {
            when (val result = repository.messages(conversationId)) {
                is ApiResult.Success -> {
                    result.data.items.forEach { appendIfNew(it) }
                    synced = true
                    // Tampondaki çerçeveler: geçmişte YOKSA eklenir. `seenIds`
                    // zaten tekilleştiriyor, sıra burada TEKRAR kontrol
                    // edilmiyor çünkü `appendIfNew` id bazlı çalışıyor.
                    pendingFrames.forEach { appendIfNew(it.toDomain()) }
                    pendingFrames.clear()
                    error = null
                }
                is ApiResult.Failure -> error = result.message
                is ApiResult.NetworkError -> error = "Bağlantı kurulamadı."
            }
            loading = false
        }
    }

    private fun appendIfNew(message: ChatMessage) {
        if (!seenIds.add(message.id)) return
        val insertAt = messages.indexOfFirst { it.seq > message.seq }
        if (insertAt == -1) messages.add(message) else messages.add(insertAt, message)
    }

    /** Gönderilemeyen mesajlar — balon altında "Gönderilemedi · tekrar dene". */
    var failed = mutableStateListOf<FailedMessage>()
        private set

    /**
     * Arkadaşlık bitti: sunucu yazmayı 422 ile reddediyor (geçmiş okunabilir kalır).
     * İstemci boş/uzun gövdeyi zaten göndermediği için gönderimde 422'nin tek
     * anlamı bu — mesaja göre değil HTTP durumuna göre dallanılıyor.
     */
    var friendshipEnded by mutableStateOf(false)
        private set

    fun send(body: String) = send(FailedMessage(UUID.randomUUID().toString(), body.trim(), System.currentTimeMillis()))

    /** Aynı id ile yeniden gönderir — sunucu idempotent (aynı id+içerik = 200). */
    fun retry(message: FailedMessage) {
        failed.remove(message)
        send(message)
    }

    private fun send(message: FailedMessage) {
        val cid = conversationId ?: return
        if (message.body.isBlank() || sending) return
        sending = true

        viewModelScope.launch {
            when (val result = repository.sendMessage(cid, message.id, message.body)) {
                is ApiResult.Success -> appendIfNew(result.data)
                is ApiResult.Failure -> if (result.httpStatus == 422) friendshipEnded = true else failed.add(message)
                is ApiResult.NetworkError -> failed.add(message)
            }
            sending = false
        }
    }

    /** Birlikte antrenman daveti (ADR 0014, Faz S7) — sohbet başlığındaki alev. */
    fun inviteLive(peerUserId: String, exerciseId: String, onReady: (sessionId: String) -> Unit) {
        viewModelScope.launch {
            when (val result = repository.inviteLiveSession(peerUserId, exerciseId)) {
                is ApiResult.Success -> onReady(result.data)
                is ApiResult.Failure -> if (result.httpStatus == 422 || result.httpStatus == 403) friendshipEnded = true else error = result.message
                is ApiResult.NetworkError -> error = "Bağlantı kurulamadı."
            }
        }
    }

    fun markRead() {
        val cid = conversationId ?: return
        val maxSeq = messages.maxOfOrNull { it.seq } ?: return
        viewModelScope.launch { repository.markRead(cid, maxSeq) }
    }
}

private fun RealtimeFrame.Message.toDomain() = ChatMessage(
    id = messageId,
    conversationId = conversationId,
    seq = seq,
    senderId = senderId,
    body = body,
    redacted = false,
    createdAtEpochMs = createdAtEpochMs,
)

/** Sunucuya ulaşmamış mesaj; `id` yeniden denemede aynı kalır. */
data class FailedMessage(val id: String, val body: String, val createdAtEpochMs: Long)
