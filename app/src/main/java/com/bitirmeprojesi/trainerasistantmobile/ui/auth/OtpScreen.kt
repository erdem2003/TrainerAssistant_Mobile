package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * Kod dogrulama — Figma "Nabız · 11 — Doğrulama Kodu" (node 72:13).
 *
 * IKI AKISTA DA AYNI EKRAN kullaniliyor ([OtpPurpose]) — eski davranis korundu.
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
    onLoginClick: () -> Unit = {},
    viewModel: OtpViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.verified) {
        if (viewModel.verified) {
            viewModel.consumeVerified()
            onDone(viewModel.code)
        }
    }

    NabizAuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = NabizDimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(55.dp))
            NabizBackButton(onClick = onBack)

            Spacer(Modifier.height(21.dp))
            NabizAuthTitle("Doğrulama\nkodu")

            Spacer(Modifier.height(22.dp))
            NabizBodyText("$email adresine 6 haneli bir kod gönderdik.")

            Spacer(Modifier.height(30.dp))
            NabizOtpRow(
                code = viewModel.code,
                onCodeChange = viewModel::onCodeChange,
                length = OtpViewModel.CODE_LENGTH,
                enabled = !viewModel.loading,
                modifier = Modifier.height(60.dp),
            )

            NabizErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))
            NabizInfoText(viewModel.info, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(28.dp))
            NabizPillButton(
                text = "DOĞRULA",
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

            Spacer(Modifier.height(28.dp))
            NabizFooterLink(
                prefix = "Kodu almadın mı? ",
                action = "Tekrar gönder",
                onClick = { viewModel.resend(email, purpose) },
            )

            // NOT: bu ipucu EMAIL_VERIFY akışında HERKESE aynı şekilde gösterilir —
            // e-postanın önceden kayıtlı olup olmadığına göre DEĞİŞMEZ. Backend
            // kayıt ucu enumeration korumasi icin her durumda ayni yaniti donuyor
            // (bkz. auth-service registrations.py); burada da durumu sızdırmayan,
            // ama zaten hesabı olan kullanıcıyı boş bir kod ekranında sonsuza kadar
            // bekletmek yerine çıkışa yönlendiren nötr bir metin gösteriliyor.
            if (purpose == OtpPurpose.EMAIL_VERIFY) {
                Spacer(Modifier.height(16.dp))
                NabizFooterLink(
                    prefix = "Bu e-postaya ait bir hesabın varsa ",
                    action = "giriş yap",
                    onClick = onLoginClick,
                )
            }

            Spacer(Modifier.height(184.dp))
        }
    }
}
