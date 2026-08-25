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
 * Parola sifirlama — 2. adim, Figma "Nabız · 12 — Yeni Şifre" (node 72:29).
 *
 * [email] ve [code] gezinme argumani olarak geliyor; ekran ikisini de
 * gostermiyor, yalnizca sunucuya gonderiyor.
 */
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
        // Kod olmus; kullaniciyi parola girmeye devam ettirmenin anlami yok,
        // bastan kod istemesi gerekiyor.
        if (viewModel.codeRejected) {
            viewModel.consumeCodeRejected()
            onCodeRejected()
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
            NabizAuthTitle("Yeni şifre\nbelirle.")

            Spacer(Modifier.height(22.dp))
            NabizBodyText("Hesabına giriş için yeni bir şifre oluştur.")

            Spacer(Modifier.height(20.dp))
            NabizFieldLabel("YENİ ŞİFRE")
            Spacer(Modifier.height(6.dp))
            NabizTextField(
                value = viewModel.newPassword,
                onValueChange = viewModel::onNewPasswordChange,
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

            NabizErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(24.dp))
            NabizPillButton(
                text = "ŞİFREYİ GÜNCELLE",
                onClick = { viewModel.submit(email, code) },
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}
