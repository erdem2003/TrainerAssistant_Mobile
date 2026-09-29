package com.bitirmeprojesi.trainerasistantmobile.ui.rewards

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.ReferralDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.RewardsRepository
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonSize
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.hacimCard
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimRadius
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimSpacing
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Davet sayfası adresi (Firebase Hosting) — kod sorgu parametresinde. */
private const val INVITE_URL = "https://nabiz-trainer.web.app/davet?kod="

/**
 * Davet et, kazan: arkadaş kodu girip ilk antrenmanını bitirince İKİ tarafa
 * da Nabız+ (sunucu `referral_consumer`). Ödeme yok; ödül reklamsız kullanım.
 */
@HiltViewModel
class ReferralViewModel @Inject constructor(
    private val repository: RewardsRepository,
) : ViewModel() {

    var referral by mutableStateOf<ReferralDto?>(null)
        private set
    var redeeming by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            (repository.referral() as? ApiResult.Success)?.let { referral = it.data }
        }
    }

    fun redeem(code: String) {
        if (redeeming || code.isBlank()) return
        redeeming = true
        viewModelScope.launch {
            when (val result = repository.redeemReferral(code)) {
                is ApiResult.Success -> {
                    referral = result.data
                    message = "Kod kabul edildi. İlk antrenmanını bitirince ikiniz de ${result.data.rewardDays} gün Nabız+ kazanacaksınız."
                }
                is ApiResult.Failure -> message = result.message
                is ApiResult.NetworkError -> message = "Bağlantı kurulamadı."
            }
            redeeming = false
        }
    }
}

@Composable
fun ReferralCard(modifier: Modifier = Modifier, viewModel: ReferralViewModel = hiltViewModel()) {
    val c = HacimTheme.colors
    val context = LocalContext.current
    val referral = viewModel.referral ?: return
    var code by remember { mutableStateOf("") }
    Column(
        modifier.fillMaxWidth().hacimCard(HacimRadius.xl, c.bgSurface).padding(HacimSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(HacimSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(HacimSpacing.sm)) {
            Icon(HacimIcons.Share, null, Modifier.size(22.dp), tint = c.iconBrand)
            Text("Arkadaşını davet et", style = HacimType.h3, color = c.textPrimary)
        }
        Text(
            "Arkadaşın kodunla katılıp ilk antrenmanını bitirince ikiniz de ${referral.rewardDays} gün Nabız+ kazanırsınız.",
            style = HacimType.bodyM, color = c.textSecondary,
        )
        Text(referral.code, style = HacimType.h1, color = c.textBrand)
        Text(
            "${referral.invited} kişi katıldı · ${referral.completed} ödül kazanıldı",
            style = HacimType.caption, color = c.textSecondary,
        )
        HacimButton(
            "Davet kodunu paylaş", { shareInvite(context, referral.code) }, Modifier.fillMaxWidth(),
            size = HacimButtonSize.M, icon = HacimIcons.Share,
        )
        if (!referral.referred) {
            HacimTextField(
                code, { code = it.uppercase().take(10) }, "Davet kodun var mı?",
                placeholder = "ör. K7M2QXA", leadingIcon = null,
            )
            HacimButton(
                "Kodu kullan", { viewModel.redeem(code) }, Modifier.fillMaxWidth(),
                style = HacimButtonStyle.Secondary, size = HacimButtonSize.M,
                enabled = code.length >= 4, loading = viewModel.redeeming,
            )
        }
        viewModel.message?.let { Text(it, style = HacimType.caption, color = c.textBrand) }
    }
}

private fun shareInvite(context: Context, code: String) {
    val text = "Nabız'da benimle antrenman yap! Kamera tekrarlarını sayıyor, formunu düzeltiyor. " +
        "Davet kodum: $code — ilk antrenmanında ikimiz de Nabız+ kazanıyoruz. $INVITE_URL$code"
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(intent, "Davet kodunu paylaş"))
}
