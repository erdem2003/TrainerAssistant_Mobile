package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton

/** Doğrulama kodu — Figma `04 — Auth / Doğrulama kodu`. */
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
    OtpContent(
        email = email, code = viewModel.code, onCodeChange = viewModel::onCodeChange,
        loading = viewModel.loading, error = viewModel.error, info = viewModel.info,
        codeComplete = viewModel.codeComplete,
        onVerify = {
            when (purpose) {
                OtpPurpose.EMAIL_VERIFY -> viewModel.verify(email)
                OtpPurpose.PASSWORD_RESET -> if (viewModel.codeComplete) onDone(viewModel.code)
            }
        },
        onResend = { viewModel.resend(email, purpose) },
        showLogin = purpose == OtpPurpose.EMAIL_VERIFY,
        onLogin = onLoginClick, onBack = onBack,
    )
}

@Composable
fun OtpContent(
    email: String, code: String, onCodeChange: (String) -> Unit,
    loading: Boolean, error: String?, info: String?, codeComplete: Boolean,
    onVerify: () -> Unit, onResend: () -> Unit, showLogin: Boolean, onLogin: () -> Unit, onBack: () -> Unit,
    autoFocus: Boolean = true,
) {
    HacimAuthScaffold(
        title = "Kodu gir.",
        subtitle = "$email adresine 6 haneli kod gönderdik.",
        onBack = onBack,
        bottom = {
            HacimButton("Doğrula", onVerify, Modifier.fillMaxWidth(), enabled = codeComplete, loading = loading)
            if (showLogin) HacimFooterLink("Bu e-postayla hesabın var mı?", "Giriş yap", onLogin)
        },
    ) {
        HacimOtpRow(code, onCodeChange, OtpViewModel.CODE_LENGTH, enabled = !loading, autoFocus = autoFocus)
        HacimErrorText(error)
        HacimInfoText(info)
        HacimFooterLink("Kod gelmedi mi?", "Tekrar gönder", onResend)
    }
}
