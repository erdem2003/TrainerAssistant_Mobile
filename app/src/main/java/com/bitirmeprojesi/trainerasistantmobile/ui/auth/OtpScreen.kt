package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBodyText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.ErrorText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FooterLink
import com.bitirmeprojesi.trainerasistantmobile.ui.components.OtpRow
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaText
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Urbanist

/**
 * Kod dogrulama — Figma node 3:1406.
 *
 * TASARIMDAKI DIKEY KONUMLAR:
 *   geri 36 · baslik 134 · aciklama 186 · kutular 262 · Verify butonu 375
 *   alt metin 765
 *
 * IKI AKISTA DA AYNI EKRAN kullaniliyor ([OtpPurpose]); tek fark butona
 * basildiginda ne oldugu. Iki ayri ekran yazmak, ayni tasarimin iki kopyasini
 * bakima muhtac birakirdi.
 *
 * @param onDone dogrulama akisinda kod dogrulandiktan (ve token alindiktan)
 *   sonra, sifirlama akisinda kod bir sonraki ekrana tasinirken cagrilir.
 */
@Composable
fun OtpScreen(
    email: String,
    purpose: OtpPurpose,
    onDone: (code: String) -> Unit,
    onBack: () -> Unit,
    viewModel: OtpViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.verified) {
        if (viewModel.verified) onDone(viewModel.code)
    }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FigmaDimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(36.dp))
            BackButton(onClick = onBack)

            Spacer(Modifier.height(54.dp))   // 134 - (36 + 44)
            AuthTitle("OTP Verification")

            Spacer(Modifier.height(13.dp))   // 186 - 173
            AuthBodyText(
                "Enter the verification code we just sent on your email address.",
            )

            // Kullanici hangi adrese kod geldigini gormeli: yanlis adres girdiyse
            // kodu bosuna beklemesin.
            Spacer(Modifier.height(6.dp))
            Text(
                text = email,
                color = FigmaColors.Accent,
                fontFamily = Urbanist,
                fontWeight = FontWeight.Bold,
                fontSize = FigmaText.BodySize,
            )

            Spacer(Modifier.height(31.dp))   // 262 - 231
            OtpRow(
                code = viewModel.code,
                onCodeChange = viewModel::onCodeChange,
                length = OtpViewModel.CODE_LENGTH,
                enabled = !viewModel.loading,
            )

            ErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))
            InfoText(viewModel.info, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(41.dp))   // 375 - (262 + 60) eksi mesaj payi
            PillButton(
                text = "Verify",
                onClick = {
                    when (purpose) {
                        OtpPurpose.EMAIL_VERIFY -> viewModel.verify(email)
                        // Sifirlamada kod BURADA DOGRULANMAZ — bkz. OtpPurpose.
                        OtpPurpose.PASSWORD_RESET ->
                            if (viewModel.codeComplete) onDone(viewModel.code)
                    }
                },
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(278.dp))  // 765 - (375 + 56), mesaj payi dusuldu
            FooterLink(
                prefix = "Didn't received code? ",
                action = "Resend",
                onClick = { viewModel.resend(email, purpose) },
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

/** "Yeni kod gönderildi" gibi olumlu bildirimler — hata degil, vurgu rengiyle. */
@Composable
private fun InfoText(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Text(
        text = message,
        color = FigmaColors.Accent,
        fontFamily = Urbanist,
        fontWeight = FontWeight.Medium,
        fontSize = FigmaText.BodySize,
        modifier = modifier,
    )
}
