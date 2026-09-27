package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimButton
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimIcons
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTextField

/** Yeni şifre — Figma `04 — Auth / Yeni şifre`. */
@Composable
fun ResetPasswordScreen(
    email: String,
    code: String,
    onCompleted: () -> Unit,
    onCodeRejected: () -> Unit,
    onBack: () -> Unit,
    viewModel: ResetPasswordViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.completed) {
        if (viewModel.completed) {
            viewModel.consumeCompleted()
            onCompleted()
        }
    }
    LaunchedEffect(viewModel.codeRejected) {
        if (viewModel.codeRejected) {
            viewModel.consumeCodeRejected()
            onCodeRejected()
        }
    }
    ResetPasswordContent(
        newPassword = viewModel.newPassword, onNewChange = viewModel::onNewPasswordChange,
        confirm = viewModel.confirmPassword, onConfirmChange = viewModel::onConfirmChange,
        loading = viewModel.loading, error = viewModel.error,
        onSubmit = { viewModel.submit(email, code) }, onBack = onBack,
    )
}

@Composable
fun ResetPasswordContent(
    newPassword: String, onNewChange: (String) -> Unit,
    confirm: String, onConfirmChange: (String) -> Unit,
    loading: Boolean, error: String?, onSubmit: () -> Unit, onBack: () -> Unit,
) {
    HacimAuthScaffold(
        title = "Yeni şifreni belirle.",
        subtitle = null,
        onBack = onBack,
        bottom = { HacimButton("Şifreyi kaydet", onSubmit, Modifier.fillMaxWidth(), loading = loading, enabled = newPassword.isNotEmpty() && confirm.isNotEmpty()) },
    ) {
        HacimTextField(newPassword, onNewChange, "Yeni şifre", placeholder = "En az 8 karakter", leadingIcon = HacimIcons.Lock, isPassword = true, enabled = !loading)
        HacimTextField(
            confirm, onConfirmChange, "Yeni şifre tekrar", placeholder = "••••••••", leadingIcon = HacimIcons.Lock,
            isPassword = true, isError = error != null, helper = error, enabled = !loading,
        )
    }
}
