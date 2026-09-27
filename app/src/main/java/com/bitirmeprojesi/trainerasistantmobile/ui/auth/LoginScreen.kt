package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import com.bitirmeprojesi.trainerasistantmobile.R
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButtonStyle
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimType

/** Giriş — Figma `04 — Auth / Giriş` ve `Giriş · hata`. */
@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onNeedsVerification: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.success) { if (viewModel.success) onLoggedIn() }
    LaunchedEffect(viewModel.needsVerification) {
        if (viewModel.needsVerification) {
            val email = viewModel.email
            viewModel.consumeVerificationRedirect()
            onNeedsVerification(email)
        }
    }
    LoginContent(
        email = viewModel.email, onEmailChange = viewModel::onEmailChange,
        password = viewModel.password, onPasswordChange = viewModel::onPasswordChange,
        loading = viewModel.loading, error = viewModel.error,
        onSubmit = viewModel::submit, onForgot = onForgotPasswordClick,
        onRegister = onRegisterClick, onBack = onBack,
        // Credential Manager hesap seçiciyi Activity bağlamında açıyor.
        onGoogle = run {
            val context = androidx.compose.ui.platform.LocalContext.current
            { viewModel.signInWithGoogle(context) }
        },
    )
}

@Composable
fun LoginContent(
    email: String, onEmailChange: (String) -> Unit,
    password: String, onPasswordChange: (String) -> Unit,
    loading: Boolean, error: String?,
    onSubmit: () -> Unit, onForgot: () -> Unit, onRegister: () -> Unit, onBack: () -> Unit,
    onGoogle: (() -> Unit)? = null,
) {
    val c = HacimTheme.colors
    HacimAuthScaffold(
        title = "Tekrar hoş geldin.",
        subtitle = "Kaldığın yerden devam edelim.",
        onBack = onBack,
        bottom = {
            HacimButton("Giriş yap", onSubmit, Modifier.fillMaxWidth(), loading = loading)
            // Google hesabı yoksa ilk girişte oluşturulur; ayrı "Google ile kayıt" yok.
            if (onGoogle != null) HacimButton("Google ile devam et", onGoogle, Modifier.fillMaxWidth(), style = HacimButtonStyle.Secondary, enabled = !loading, leadingImage = painterResource(R.drawable.ic_google_g))
            HacimFooterLink("Hesabın yok mu?", "Kayıt ol", onRegister)
        },
    ) {
        if (error != null) HacimBanner(HacimBannerType.Error, title = error)
        HacimTextField(email, onEmailChange, "E-posta", placeholder = "ornek@eposta.com", keyboardType = KeyboardType.Email, enabled = !loading)
        HacimTextField(
            password, onPasswordChange, "Şifre", placeholder = "En az 8 karakter",
            leadingIcon = HacimIcons.Lock, isPassword = true, isError = error != null, enabled = !loading,
        )
        Text("Şifremi unuttum", style = HacimType.bodyMStrong, color = c.textBrand, modifier = Modifier.clickable(onClick = onForgot))
    }
}
