package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizBody
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizDimens

/**
 * Giris — Figma "Nabız · 08 — Giriş" (node 71:4).
 */
@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onNeedsVerification: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.success) {
        if (viewModel.success) onLoggedIn()
    }
    LaunchedEffect(viewModel.needsVerification) {
        if (viewModel.needsVerification) {
            val email = viewModel.email
            viewModel.consumeVerificationRedirect()
            onNeedsVerification(email)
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

            Spacer(Modifier.height(21.dp))   // 100 - (55 + 24)
            NabizAuthTitle("Tekrar hoş\ngeldin.")

            Spacer(Modifier.height(22.dp))   // 190 - (100 + ~68)
            NabizBodyText("Devam etmek için giriş yap.")

            Spacer(Modifier.height(24.dp))   // 240 - (190 + 26)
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
                placeholder = "••••••••",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Şifremi unuttum",
                color = NabizColors.Accent,
                fontFamily = NabizBody,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(onClick = onForgotPasswordClick),
            )

            NabizErrorText(viewModel.error, modifier = Modifier.padding(top = 10.dp))

            Spacer(Modifier.height(18.dp))
            NabizPillButton(
                text = "GİRİŞ YAP",
                onClick = viewModel::submit,
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(200.dp))
            NabizFooterLink(
                prefix = "Hesabın yok mu? ",
                action = "Kayıt ol",
                onClick = onRegisterClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
