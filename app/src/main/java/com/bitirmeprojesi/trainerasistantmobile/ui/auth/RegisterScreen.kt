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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * Kayit — Figma "Nabız · 09 — Kayıt Ol" (node 71:19).
 *
 * ★ TASARIMDAN SAPMA: "AD SOYAD" ALANI YOK ★
 * Tasarimda var ama `auth-service` yalnizca e-posta ve parola aliyor (bkz.
 * eski RegisterScreen'deki ayni not) — profil bilgisi `user-service`'in isi
 * ve bu tur onu degistirmiyor. Girileni hicbir yere gondermeyen bir alan
 * kullaniciyi yanlis bilgilendirirdi.
 */
@Composable
fun RegisterScreen(
    onRegistered: (String) -> Unit,
    onLoginClick: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.registered) {
        if (viewModel.registered) {
            viewModel.consumeRegistered()
            onRegistered(viewModel.email)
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
            NabizAuthTitle("Hesap\noluştur.")

            Spacer(Modifier.height(22.dp))
            NabizBodyText("Birkaç adımda başla.")

            Spacer(Modifier.height(24.dp))
            NabizFieldLabel("E-POSTA")
            Spacer(Modifier.height(6.dp))
            NabizTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "ornek@eposta.com",
                keyboardType = KeyboardType.Email,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(14.dp))
            NabizFieldLabel("ŞİFRE")
            Spacer(Modifier.height(6.dp))
            NabizTextField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                placeholder = "En az 8 karakter",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(14.dp))
            NabizFieldLabel("ŞİFREYİ TEKRARLA")
            Spacer(Modifier.height(6.dp))
            NabizTextField(
                value = viewModel.confirmPassword,
                onValueChange = viewModel::onConfirmChange,
                placeholder = "••••••••",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            NabizErrorText(viewModel.error, modifier = Modifier.padding(top = 10.dp))

            Spacer(Modifier.height(20.dp))
            NabizPillButton(
                text = "KAYIT OL",
                onClick = viewModel::submit,
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(180.dp))
            NabizFooterLink(
                prefix = "Zaten hesabın var mı? ",
                action = "Giriş yap",
                onClick = onLoginClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
