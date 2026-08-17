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
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppLogo
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.ErrorText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FigmaTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FooterLink
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens

/**
 * Kayit — Figma node 3:1341.
 *
 * TASARIMDAKI DIKEY KONUMLAR:
 *   geri 36 · logo 113 · baslik 180 · kullanici adi 281 · e-posta 352
 *   parola 423 · parola tekrar 494 · Register butonu 580 · alt metin 765
 *
 * ★ TASARIMDAN SAPMA: KULLANICI ADI ALANI YOK ★
 * Tasarimda var ama `auth-service` yalnizca e-posta ve parola aliyor — profil
 * bilgisi `user-service`'in isi (ADR 0005) ve o servis henuz kurulmadi. Girileni
 * hicbir yere gondermeyen bir alan, kullaniciya adinin kaydedildigini soyleyip
 * kaydetmemek olurdu. Alan `user-service` geldiginde geri eklenecek.
 *
 * Kalan alanlar tasarimdaki yerlerine kayiyor: e-posta 281, parola 352,
 * parola tekrar 423. Aradaki 15dp'lik ritim ve buton oncesi 30dp korundu.
 */
@Composable
fun RegisterScreen(
    onRegistered: (String) -> Unit,
    onLoginClick: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.registered) {
        if (viewModel.registered) onRegistered(viewModel.email)
    }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FigmaDimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(36.dp))
            BackButton(onClick = onBack)

            Spacer(Modifier.height(33.dp))   // 113 - (36 + 44)
            AppLogo()

            Spacer(Modifier.height(20.dp))   // 180 - (113 + 47)
            AuthTitle("Hello! Register to get started")

            Spacer(Modifier.height(23.dp))   // 281 - 258
            FigmaTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "Email",
                keyboardType = KeyboardType.Email,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(15.dp))
            FigmaTextField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                placeholder = "Password",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(15.dp))
            FigmaTextField(
                value = viewModel.confirmPassword,
                onValueChange = viewModel::onConfirmChange,
                placeholder = "Confirm password",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            ErrorText(viewModel.error, modifier = Modifier.padding(top = 10.dp))

            Spacer(Modifier.height(20.dp))   // tasarimdaki son alan → buton araligi 30
            PillButton(
                text = "Register",
                onClick = viewModel::submit,
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(185.dp))
            FooterLink(
                prefix = "Already have an account? ",
                action = "Login Now",
                onClick = onLoginClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
