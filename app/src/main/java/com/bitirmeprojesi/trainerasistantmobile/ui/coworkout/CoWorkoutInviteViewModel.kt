package com.bitirmeprojesi.trainerasistantmobile.ui.coworkout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeClient
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeFrame
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingCoWorkoutInvite(
    val sessionId: String,
    val fromUserId: String,
    val fromDisplayName: String,
    val exerciseId: String,
)

/**
 * Gelen "birlikte antrenman" davetini UYGULAMA GENELİNDE yakalar (ADR 0014,
 * Faz S7) — `MainShell` seviyesinde tutuluyor, tek bir sekmeye değil, çünkü
 * davet kullanıcı hangi sekmedeyse orada gelebilir (Sosyal sekmesinde
 * olması şart değil).
 */
@HiltViewModel
class CoWorkoutInviteViewModel @Inject constructor(
    private val socialRepository: SocialRepository,
    realtimeClient: RealtimeClient,
) : ViewModel() {

    var pendingInvite by mutableStateOf<PendingCoWorkoutInvite?>(null)
        private set

    init {
        viewModelScope.launch {
            realtimeClient.frames.collect { frame ->
                if (frame !is RealtimeFrame.SessionInvite) return@collect

                val displayName = when (val result = socialRepository.profile(frame.fromUserId)) {
                    is ApiResult.Success -> result.data.displayName
                    // Profil sorgusu başarısız olsa bile davet GÖSTERİLMELİ —
                    // isim eksikliği kabul etmeyi engellememeli.
                    is ApiResult.Failure -> "Bir arkadaşın"
                    is ApiResult.NetworkError -> "Bir arkadaşın"
                }

                pendingInvite = PendingCoWorkoutInvite(
                    sessionId = frame.sessionId,
                    fromUserId = frame.fromUserId,
                    fromDisplayName = displayName,
                    exerciseId = frame.exerciseId,
                )
            }
        }
    }

    fun dismiss() {
        pendingInvite = null
    }

    /** Kabul edildiğinde çağrılan taraf: davet nesnesi tüketilir, çağıran
     * (`MainShell`) navigasyonu tetikler. */
    fun consumeForAccept(): PendingCoWorkoutInvite? {
        val invite = pendingInvite
        pendingInvite = null
        return invite
    }
}
