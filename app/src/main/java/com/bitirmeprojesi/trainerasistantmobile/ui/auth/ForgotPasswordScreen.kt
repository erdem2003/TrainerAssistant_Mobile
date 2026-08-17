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
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBodyText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.ErrorText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FigmaTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FooterLink
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens

/**
 * Parola sifirlama — 1. adim, Figma node 3:1374.
 *
 * TASARIMDAKI DIKEY KONUMLAR:
 *   geri 36 · baslik 134 · aciklama 186 · e-posta 259 · Send Code 375
 *   alt metin 765
 */
@Composable
fun ForgotPasswordScreen(
    onCodeSent: (String) -> Unit,
    onLoginClick: () -> Unit,
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.codeSent) {
        if (viewModel.codeSent) onCodeSent(viewModel.email)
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

            Spacer(Modifier.height(54.dp))   // 134 - (36 + 44)
            AuthTitle("Forgot Password?")

            Spacer(Modifier.height(13.dp))   // 186 - 173
            AuthBodyText(
                "Don't worry! It occurs. Please enter the email address linked with your account.",
            )

            Spacer(Modifier.height(34.dp))   // 259 - 225
            FigmaTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "Email",
                keyboardType = KeyboardType.Email,
                enabled = !viewModel.loading,
            )

            ErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(48.dp))   // 375 - (259 + 56) eksi hata satiri payi
            PillButton(
                text = "Send Code",
                onClick = viewModel::requestCode,
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(334.dp))  // 765 - (375 + 56)
            FooterLink(
                prefix = "Remember Password? ",
                action = "Login",
                onClick = onLoginClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
