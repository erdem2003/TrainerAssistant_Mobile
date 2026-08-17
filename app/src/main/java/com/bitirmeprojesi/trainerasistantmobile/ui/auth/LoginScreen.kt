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
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppLogo
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthBackground
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AuthTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.components.BackButton
import com.bitirmeprojesi.trainerasistantmobile.ui.components.ErrorText
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FigmaTextField
import com.bitirmeprojesi.trainerasistantmobile.ui.components.FooterLink
import com.bitirmeprojesi.trainerasistantmobile.ui.components.PillButton
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaDimens
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.FigmaText
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.MontserratAlternates

/**
 * Giris — Figma node 3:1316.
 *
 * TASARIMDAKI DIKEY KONUMLAR (390x844 cerceve, hepsi `top`):
 *   geri butonu 36 · logo 171 · baslik 242 · e-posta 352 · parola 423
 *   "Forgot Password?" 496 · Login butonu 543 · alt metin 765
 *
 * MUTLAK KONUM YERINE BOSLUK KULLANILIYOR: tasarim tek bir ekran boyu icin
 * cizilmis, uygulama her boyda calismak zorunda. Asagidaki `Spacer` degerleri
 * ardisik iki ogenin tasarimdaki farkindan hesaplandi, yani goreli mesafeler
 * birebir korunuyor.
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

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FigmaDimens.ScreenPadding),
        ) {
            Spacer(Modifier.height(36.dp))
            BackButton(onClick = onBack)

            Spacer(Modifier.height(91.dp))   // 171 - (36 + 44)
            AppLogo()

            Spacer(Modifier.height(24.dp))   // 242 - (171 + 47)
            AuthTitle("Welcome back! Glad to see you, Again!")

            Spacer(Modifier.height(32.dp))   // 352 - 320
            FigmaTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                placeholder = "Enter your email",
                keyboardType = KeyboardType.Email,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(15.dp))   // 423 - (352 + 56)
            FigmaTextField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                placeholder = "Enter your password",
                isPassword = true,
                enabled = !viewModel.loading,
            )

            Spacer(Modifier.height(17.dp))   // 496 - (423 + 56)
            Text(
                text = "Forgot Password?",
                color = FigmaColors.OnDark,
                fontFamily = MontserratAlternates,
                fontWeight = FontWeight.SemiBold,
                fontSize = FigmaText.LinkSize,
                modifier = Modifier
                    .align(Alignment.End)
                    .clickable(onClick = onForgotPasswordClick),
            )

            ErrorText(viewModel.error, modifier = Modifier.padding(top = 10.dp))

            Spacer(Modifier.height(17.dp))   // 543 - 511 eksi hata satiri payi
            PillButton(
                text = "Login",
                onClick = viewModel::submit,
                loading = viewModel.loading,
            )

            // Alt metin tasarimda 765'te, buton 599'da biter → 166dp.
            // `weight(1f)` kullanilamaz: bu Column kaydirilabilir ve kaydirilabilir
            // bir konteynerde yukseklik sinirsizdir, agirlik anlamsiz kalir.
            Spacer(Modifier.height(166.dp))
            FooterLink(
                prefix = "Don't have an account? ",
                action = "Register Now",
                onClick = onRegisterClick,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
