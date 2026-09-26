package com.bitirmeprojesi.trainerasistantmobile.ui.social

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

/**
 * Sosyal sekmesinin okunmamış bildirim rozeti (ADR 0014, Faz S8).
 *
 * `MainShell` SEVİYESİNDE tutulur, `SocialScreen`'in kendi `SocialViewModel`'i
 * İÇİNDE değil — `AppBottomNav` kabuğun dışında (üstünde) yaşıyor ve sekme
 * içeriğinin ViewModel'ine erişemiyor. `ScheduleViewModel`/`SocialViewModel`
 * ayrımıyla aynı gerekçe: farklı yaşam döngüsü, farklı sorgu.
 */
@HiltViewModel
class NotificationBadgeViewModel @Inject constructor(
    private val repository: SocialRepository,
    realtimeClient: RealtimeClient,
) : ViewModel() {

    var hasUnread by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            when (val result = repository.notifications()) {
                is ApiResult.Success -> hasUnread = result.data.unreadCount > 0
                is ApiResult.Failure -> Unit
                is ApiResult.NetworkError -> Unit
            }
        }
        viewModelScope.launch {
            realtimeClient.frames.collect { frame ->
                if (frame is RealtimeFrame.Notification) hasUnread = true
            }
        }
    }

    /** `SocialScreen`'in Bildirimler bölümü açılıp sunucuda tümü okundu
     * işaretlendiğinde çağrılır — bkz. `SocialViewModel.markAllNotificationsRead`. */
    fun markSeen() {
        hasUnread = false
    }
}
