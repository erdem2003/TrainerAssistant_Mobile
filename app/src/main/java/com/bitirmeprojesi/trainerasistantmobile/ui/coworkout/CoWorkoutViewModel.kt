package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeClient
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeFrame
import com.bitirmeprojesi.trainerasistantmobile.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Canlı ortak antrenman oturumunun durumu (ADR 0014, Faz S7).
 *
 * `WorkoutScreen`/`CameraPreview`'a girildiğinde bir `sessionId` varsa
 * kullanılır. `chat-service` kalıcı bir oturum kaydı TUTMUYOR (app/routers/
 * live.py, "saf röle") — bu ViewModel'in kendisi de sohbet gibi durumu
 * saklamıyor, yalnızca ekran açıkken gelen çerçeveleri yansıtıyor.
 */
@HiltViewModel
class CoWorkoutViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val realtimeClient: RealtimeClient,
) : ViewModel() {

    var peerReps by mutableStateOf(0)
        private set
    var peerJoined by mutableStateOf(false)
        private set
    var peerLeft by mutableStateOf(false)
        private set

    private var activeSessionId: String? = null

    init {
        viewModelScope.launch {
            realtimeClient.frames.collect { frame ->
                val sessionId = activeSessionId ?: return@collect
                when {
                    frame is RealtimeFrame.SessionJoined && frame.sessionId == sessionId -> peerJoined = true
                    frame is RealtimeFrame.SessionProgress && frame.sessionId == sessionId -> peerReps = frame.reps
                    frame is RealtimeFrame.SessionEnded && frame.sessionId == sessionId -> peerLeft = true
                }
            }
        }
    }

    /** `WorkoutScreen`'e bir `sessionId` ile girildiğinde ÇAĞRILIR — kim
     * davet etti kim katıldı fark etmeksizin: her iki taraf da ekrana
     * girdiğinde "buradayım" bildirir (server bu röle'de rol ayrımı yapmıyor,
     * app/routers/live.py). */
    fun join(sessionId: String, peerUserId: String) {
        activeSessionId = sessionId
        peerReps = 0
        peerJoined = false
        peerLeft = false
        viewModelScope.launch { chatRepository.joinLiveSession(sessionId, peerUserId) }
    }

    /** `readout.session.repCount` her değiştiğinde çağrılır — bu sinyal zaten
     * TEKRAR BAŞINA (kare başına değil) değiştiği için ek bir hız sınırlaması
     * gerekmiyor (plan dosyasının "saniyede en fazla 1" notuyla aynı sonuç,
     * farklı mekanizma: kaynağın kendisi zaten seyrek). */
    fun sendProgress(sessionId: String, peerUserId: String, reps: Int) {
        viewModelScope.launch { chatRepository.sendLiveProgress(sessionId, peerUserId, reps) }
    }

    fun end(sessionId: String, peerUserId: String) {
        activeSessionId = null
        viewModelScope.launch { chatRepository.endLiveSession(sessionId, peerUserId) }
    }
}
