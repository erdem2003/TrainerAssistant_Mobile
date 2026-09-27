package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Kayıt — Figma `04 — Auth / Kayıt`. */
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
    RegisterContent(
        email = viewModel.email, onEmailChange = viewModel::onEmailChange,
        password = viewModel.password, onPasswordChange = viewModel::onPasswordChange,
        confirm = viewModel.confirmPassword, onConfirmChange = viewModel::onConfirmChange,
        loading = viewModel.loading, error = viewModel.error,
        onSubmit = viewModel::submit, onLogin = onLoginClick, onBack = onBack,
    )
}

@Composable
fun RegisterContent(
    email: String, onEmailChange: (String) -> Unit,
    password: String, onPasswordChange: (String) -> Unit,
    confirm: String, onConfirmChange: (String) -> Unit,
    loading: Boolean, error: String?,
    onSubmit: () -> Unit, onLogin: () -> Unit, onBack: () -> Unit,
) {
    val c = HacimTheme.colors
    HacimAuthScaffold(
        title = "Hesabını oluştur.",
        subtitle = "E-postana 6 haneli bir doğrulama kodu göndereceğiz.",
        onBack = onBack,
        bottom = {
            Text("Devam ederek Kullanım Koşulları ve Gizlilik Politikası’nı kabul etmiş olursun.", style = HacimType.caption, color = c.textSecondary)
            HacimButton("Kodu gönder", onSubmit, Modifier.fillMaxWidth(), icon = HacimIcons.ArrowRight, loading = loading)
            HacimFooterLink("Zaten hesabın var mı?", "Giriş yap", onLogin)
        },
    ) {
        HacimTextField(email, onEmailChange, "E-posta", placeholder = "ornek@eposta.com", keyboardType = KeyboardType.Email, enabled = !loading)
        HacimTextField(
            password, onPasswordChange, "Şifre", placeholder = "En az 8 karakter", leadingIcon = HacimIcons.Lock,
            isPassword = true, helper = "En az 8 karakter, bir rakam", enabled = !loading,
        )
        HacimTextField(
            confirm, onConfirmChange, "Şifre tekrar", placeholder = "••••••••", leadingIcon = HacimIcons.Lock,
            isPassword = true, isError = error != null, helper = error, enabled = !loading,
        )
    }
}
