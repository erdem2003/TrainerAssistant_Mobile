package com.bitirmeprojesi.trainerasistantmobile.ui.gate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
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
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Urbanist
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kimlik dogrulandiktan SONRAKI yol ayrimi.
 *
 * TEK SORUYU CEVAPLIYOR: bu kullanici profilini doldurmus mu?
 *   hayir → kisisellestirme akisi (splash → adimlar)
 *   evet  → dogrudan Feed
 *
 * NEDEN AYRI BIR EKRAN, giris ekraninin icinde degil:
 * Bu karar UC AYRI YERDEN sonra veriliyor — giris, kod dogrulama ve parola
 * sifirlama. Ucune de ayni sorguyu koymak, uc kopya ve birini guncellemeyi
 * unutma riski demekti. Ayrica uygulama SOGUK ACILISTA da (token varken) ayni
 * karari vermek zorunda; bu ekran o dorduncu yol.
 *
 * SORGU BASARISIZ OLURSA FEED'E GECILMIYOR: ag yoksa profilin dolu olup
 * olmadigini BILMIYORUZ. Varsayip gecmek, profilini doldurmamis kullaniciyi
 * bos bir Feed'e birakirdi. Bunun yerine tekrar deneme sunuluyor.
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

    AuthBackground {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (viewModel.error == null) {
                CircularProgressIndicator(
                    color = FigmaColors.OnDark,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = FigmaDimens.ScreenPadding),
                ) {
                    Text(
                        text = viewModel.error.orEmpty(),
                        color = FigmaColors.OnDark,
                        fontFamily = Urbanist,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    PillButton(text = "Tekrar dene", onClick = viewModel::retry)
                }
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
