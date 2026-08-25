package com.bitirmeprojesi.trainerasistantmobile.ui.gate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.UserRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.NabizPillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDisplay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kimlik dogrulandiktan SONRAKI yol ayrimi — Figma "Nabız · 13 — Auth Gate"
 * (node 72:41). Karar mantigi ([AuthGateViewModel]) DEGISMEDI, yalnizca gorsel
 * dil Nabiz'a tasindi.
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NabizColors.Background),
        contentAlignment = Alignment.Center,
    ) {
        if (viewModel.error == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "NABIZ",
                    color = NabizColors.OnDark,
                    fontFamily = NabizDisplay,
                    fontWeight = FontWeight.Black,
                    fontSize = 40.sp,
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .border(3.dp, NabizColors.Accent, CircleShape),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "yükleniyor…",
                    color = NabizColors.OnDark.copy(alpha = 0.4f),
                    fontFamily = NabizBody,
                    fontSize = 13.sp,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = NabizDimens.ScreenPadding),
            ) {
                Text(
                    text = viewModel.error.orEmpty(),
                    color = NabizColors.OnDark,
                    fontFamily = NabizBody,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                NabizPillButton(text = "TEKRAR DENE", onClick = viewModel::retry)
            }
        }
    }
}

@HiltViewModel
class AuthGateViewModel @Inject constructor(
    private val repository: UserRepository,
) : ViewModel() {

    enum class Decision { ONBOARDING, READY }

    var decision by mutableStateOf<Decision?>(null)
        private set
    var error by mutableStateOf<String?>(null)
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

                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."

                is ApiResult.Failure ->
                    error = "Profil bilgin alınamadı. Tekrar dene."
            }
        }
    }
}
