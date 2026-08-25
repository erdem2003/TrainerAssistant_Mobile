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
 * Parola sifirlama — 1. adim, Figma "Nabız · 10 — Şifremi Unuttum" (node 72:2).
 */
@Composable
fun ForgotPasswordScreen(
    onCodeSent: (String) -> Unit,
    onLoginClick: () -> Unit,
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.codeSent) {
        if (viewModel.codeSent) {
            viewModel.consumeCodeSent()
            onCodeSent(viewModel.email)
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
            NabizAuthTitle("Şifreni mi\nunuttun?")

            Spacer(Modifier.height(22.dp))
            NabizBodyText("E-postanı gir, sana bir doğrulama kodu gönderelim.")

            Spacer(Modifier.height(20.dp))
            NabizFieldLabel("E-POSTA")
            Spacer(Modifier.height(6.dp))
            NabizTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "ornek@eposta.com",
                keyboardType = KeyboardType.Email,
                enabled = !viewModel.loading,
            )

            NabizErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(24.dp))
            NabizPillButton(
                text = "KOD GÖNDER",
                onClick = viewModel::requestCode,
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(360.dp))
            NabizFooterLink(
                prefix = "Şifreni hatırladın mı? ",
                action = "Giriş yap",
                onClick = onLoginClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
