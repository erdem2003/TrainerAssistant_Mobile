package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField

/** Şifremi unuttum — Figma `04 — Auth / Şifremi unuttum`. */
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
    ForgotPasswordContent(
        email = viewModel.email, onEmailChange = viewModel::onEmailChange,
        loading = viewModel.loading, error = viewModel.error,
        onSubmit = viewModel::requestCode, onLogin = onLoginClick, onBack = onBack,
    )
}

@Composable
fun ForgotPasswordContent(
    email: String, onEmailChange: (String) -> Unit, loading: Boolean, error: String?,
    onSubmit: () -> Unit, onLogin: () -> Unit, onBack: () -> Unit,
) {
    HacimAuthScaffold(
        title = "Şifreni sıfırlayalım.",
        subtitle = "Hesabının e-postasını yaz, sıfırlama kodunu gönderelim.",
        onBack = onBack,
        bottom = {
            HacimButton("Sıfırlama kodu gönder", onSubmit, Modifier.fillMaxWidth(), loading = loading)
            HacimFooterLink("Şifreni hatırladın mı?", "Giriş yap", onLogin)
        },
    ) {
        HacimTextField(
            email, onEmailChange, "E-posta", placeholder = "ornek@eposta.com", keyboardType = KeyboardType.Email,
            isError = error != null, helper = error ?: "Doğrulama kodu bu adrese gelecek.", enabled = !loading,
        )
    }
}
