package com.bitirmeprojesi.trainerasistantmobile.ui.gate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.states.GeneralErrorContent
import com.bitirmeprojesi.trainerasistantmobile.ui.states.OfflineContent
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kimlik dogrulandiktan SONRAKI yol ayrimi. Karar mantigi ([AuthGateViewModel])
 * degismedi; gorsel dil Hacim (Figma `13 — Durumlar`):
 *  - yukleniyor: zemin + marka rengi gosterge (sorgu milisaniyeler suruyor),
 *  - sunucu hatasi: `Durum / Genel hata` (51:82),
 *  - baglanti yok: `Durum / Cevrimdisi` (51:56) — antrenman cevrimdisi de baslar.
 */
@Composable
fun AuthGateScreen(
    onNeedsOnboarding: () -> Unit,
    onReady: () -> Unit,
    viewModel: AuthGateViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.decision) {
        when (viewModel.decision) {
            AuthGateViewModel.Decision.ONBOARDING -> onNeedsOnboarding()
            AuthGateViewModel.Decision.READY -> onReady()
            null -> Unit
        }
    }

    HacimTheme {
        when (viewModel.error) {
            null -> HacimScreen {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HacimTheme.colors.bgBrand, strokeWidth = 3.dp)
                }
            }
            AuthGateViewModel.GateError.OFFLINE -> OfflineContent(onStartWorkout = onReady, onRetry = viewModel::retry)
            AuthGateViewModel.GateError.SERVER -> GeneralErrorContent(onRetry = viewModel::retry, onHome = null)
        }
    }
}

@HiltViewModel
class AuthGateViewModel @Inject constructor(
    private val repository: UserRepository,
) : ViewModel() {

    enum class Decision { ONBOARDING, READY }
    enum class GateError { OFFLINE, SERVER }

    var decision by mutableStateOf<Decision?>(null)
        private set
    var error by mutableStateOf<GateError?>(null)
        private set

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        error = null
        viewModelScope.launch {
            when (val result = repository.getProfile()) {
                is ApiResult.Success -> {
                    decision = if (result.data.onboardingCompleted) {
                        Decision.READY
                    } else {
                        Decision.ONBOARDING
                    }
                }

                is ApiResult.NetworkError -> error = GateError.OFFLINE

                is ApiResult.Failure -> error = GateError.SERVER
            }
        }
    }
}
