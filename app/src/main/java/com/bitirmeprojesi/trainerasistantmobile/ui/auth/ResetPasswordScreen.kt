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
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBodyText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.ErrorText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FigmaTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens

/**
 * Parola sifirlama — 2. adim, Figma node 3:1389.
 *
 * TASARIMDAKI DIKEY KONUMLAR:
 *   geri 36 · baslik 134 · aciklama 224 · yeni parola 291 · tekrar 366
 *   Reset Password 476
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
        if (viewModel.completed) onCompleted()
    }
    LaunchedEffect(viewModel.codeRejected) {
        // Kod olmus; kullaniciyi parola girmeye devam ettirmenin anlami yok,
        // bastan kod istemesi gerekiyor.
        if (viewModel.codeRejected) onCodeRejected()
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
            AuthTitle("Create new password")

            Spacer(Modifier.height(12.dp))   // 224 - 212
            AuthBodyText("Your new password must be unique from those previously used.")

            Spacer(Modifier.height(27.dp))   // 291 - 264
            FigmaTextField(
                value = viewModel.newPassword,
                onValueChange = viewModel::onNewPasswordChange,
                placeholder = "New Password",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(19.dp))   // 366 - (291 + 56)
            FigmaTextField(
                value = viewModel.confirmPassword,
                onValueChange = viewModel::onConfirmChange,
                placeholder = "Confirm Password",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            ErrorText(viewModel.error, modifier = Modifier.padding(top = 12.dp))

            Spacer(Modifier.height(42.dp))   // 476 - (366 + 56) eksi hata satiri payi
            PillButton(
                text = "Reset Password",
                onClick = { viewModel.submit(email, code) },
                loading = viewModel.loading,
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}
