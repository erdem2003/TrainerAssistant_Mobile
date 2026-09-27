package com.bitirmeprojesi.trainerasistantmobile.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Kimlik ekranlarinin ViewModel'leri.
 *
 * DURUM `mutableStateOf` ILE TUTULUYOR (kullanicinin tercihi). Compose bu tipi
 * dogrudan gozlemleyebiliyor; `StateFlow` + `collectAsState` ara katmanina bu
 * olcekte gerek yok.
 *
 * HER EKRANIN KENDI ViewModel'i VAR, ortak bir "AuthViewModel" degil. Sebep:
 * ortak bir model tuttugunda giris ekraninin alanlari kayit ekranina sizar ve
 * "hangi ekran hangi alani temizler" sorusu her yeni ekranda buyur.
 *
 * HATA MESAJLARI KODA GORE SECILIYOR, sunucunun `message` alanina gore DEGIL.
 * `service-contract` §3: mesaj insan icin ve degisebilir; istemci `code`'a gore
 * dallanir. Sunucu metnini dogrudan basmak, sunucu metnini degistirince
 * uygulamanin davranisinin sessizce degismesi demek olurdu.
 */

/** Sunucu hata kodlarini kullaniciya gosterilecek Turkce metne cevirir. */
internal fun ApiResult.Failure.toUserMessage(): String = when (code) {
    "INVALID_CREDENTIALS" -> "E-posta veya parola hatalı"
    "EMAIL_NOT_VERIFIED" -> "E-posta adresin henüz doğrulanmadı"
    "EMAIL_ALREADY_REGISTERED" -> "Bu e-postaya ait bir hesap zaten var"
    "CODE_INVALID" -> "Doğrulama kodu hatalı"
    "CODE_EXPIRED" -> "Kodun süresi doldu, yeni kod iste"
    "CODE_INVALIDATED" -> "Çok fazla yanlış deneme yaptın, yeni kod iste"
    "CODE_NOT_FOUND" -> "Bekleyen bir doğrulama kodu yok"
    "INVALID_TOKEN" -> "Oturum geçersiz, tekrar giriş yap"
    "RATE_LIMITED" -> "Çok fazla deneme yaptın, biraz bekle"
    "VALIDATION_ERROR" -> "Girdiğin bilgileri kontrol et"
    "GOOGLE_UNAVAILABLE" -> "Google ile giriş şu an yapılamıyor"
    else -> message
}

internal const val NETWORK_MESSAGE =
    "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."

// ---------------------------------------------------------------------------

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Giris basarili olunca `true` — ekran buna bakip Feed'e gecer. */
    var success by mutableStateOf(false)
        private set

    /** Dogrulanmamis hesap: OTP ekranina yonlendirilecek. */
    var needsVerification by mutableStateOf(false)
        private set

    fun onEmailChange(value: String) { email = value; error = null }
    fun onPasswordChange(value: String) { password = value; error = null }
    fun consumeVerificationRedirect() { needsVerification = false }

    /** Google ile giriş (ADR 0019). Vazgeçme bir hata değil — sessizce biter. */
    fun signInWithGoogle(activityContext: android.content.Context) {
        if (loading) return
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.signInWithGoogle(activityContext)) {
                is ApiResult.Success -> success = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> if (result.code != "CANCELLED") error = result.toUserMessage()
            }
            loading = false
        }
    }

    fun submit() {
        if (loading) return
        if (email.isBlank() || password.isBlank()) {
            error = "E-posta ve parola boş olamaz"
            return
        }

        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.login(email, password, device = android.os.Build.MODEL)) {
                is ApiResult.Success -> success = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> {
                    // Parola DOGRU ama hesap dogrulanmamis: kullaniciyi kod
                    // ekranina gonder, tekrar kayit olmaya zorlama.
                    if (result.code == "EMAIL_NOT_VERIFIED") {
                        needsVerification = true
                    } else {
                        error = result.toUserMessage()
                    }
                }
            }
            loading = false
        }
    }
}

// ---------------------------------------------------------------------------

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var confirmPassword by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var registered by mutableStateOf(false)
        private set

    fun onEmailChange(value: String) { email = value; error = null }
    fun onPasswordChange(value: String) { password = value; error = null }
    fun onConfirmChange(value: String) { confirmPassword = value; error = null }

    /**
     * Ekran gezinmeyi tetikledikten HEMEN SONRA cagirmali (bkz. [LoginViewModel]'daki
     * ayni desen). `registered` tuketilmezse: kullanici kod ekranindan geri
     * basinca bu ekrana geri gelir, `LaunchedEffect(viewModel.registered)`
     * hala `true` gordugu icin YENIDEN tetiklenir ve kullaniciyi aninda kod
     * ekranina geri gonderir — geri tusu hicbir sey yapmiyormus gibi durur.
     */
    fun consumeRegistered() { registered = false }

    fun submit() {
        if (loading) return

        // Istemci tarafi dogrulama SUNUCUNUN YERINE GECMEZ, onu tekrarlar.
        // Amaci gereksiz ag turunu onlemek; sunucu ayni kurallari yine uyguluyor.
        if (email.isBlank() || password.isBlank()) {
            error = "E-posta ve parola boş olamaz"
            return
        }
        if (password.length < 8) {
            error = "Parola en az 8 karakter olmalı"
            return
        }
        if (password != confirmPassword) {
            error = "Parolalar eşleşmiyor"
            return
        }

        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.register(email, password)) {
                is ApiResult.Success -> registered = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                // "EMAIL_ALREADY_REGISTERED" da buradan geçer — ürün kararıyla
                // enumeration korumasından vazgeçildi, kullanıcı burada,
                // doğrudan kayıt ekranında bilgilendiriliyor (bkz. backend
                // errors.email_already_registered docstring'i).
                is ApiResult.Failure -> error = result.toUserMessage()
            }
            loading = false
        }
    }
}

// ---------------------------------------------------------------------------

/**
 * Kod ekrani iki farkli akista kullaniliyor ve DAVRANISLARI AYRI:
 *
 * - [EMAIL_VERIFY]: kod dogrulanir, sunucu token cifti doner, kullanici girer.
 * - [PASSWORD_RESET]: kod BURADA DOGRULANMAZ. Sunucunun `password-resets/confirm`
 *   ucu kodu ve yeni parolayi TEK CAGRIDA istiyor; kodu burada dogrulamak onu
 *   tuketir ve sonraki adim gecersiz kod hatasi alirdi. Kod bir sonraki ekrana
 *   tasinir, dogrulamayi sunucu orada yapar.
 */
enum class OtpPurpose { EMAIL_VERIFY, PASSWORD_RESET }

@HiltViewModel
class OtpViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var code by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var info by mutableStateOf<String?>(null)
        private set

    /** Yalnizca [OtpPurpose.EMAIL_VERIFY] akisinda dolar. */
    var verified by mutableStateOf(false)
        private set

    /** Bkz. [RegisterViewModel.consumeRegistered] — ayni geri-tusu dongusunu onler. */
    fun consumeVerified() { verified = false }

    fun onCodeChange(value: String) {
        // Yalnizca rakam, en fazla 6 hane — sunucudaki kural burada da geçerli.
        if (value.length <= CODE_LENGTH && value.all(Char::isDigit)) {
            code = value
            error = null
        }
    }

    val codeComplete: Boolean get() = code.length == CODE_LENGTH

    /** Firebase: kod yok; kullanıcının bağlantıya tıklayıp tıklamadığı tazelenerek sorulur. */
    fun verify(email: String) {
        if (loading) return

        loading = true
        error = null
        info = null
        viewModelScope.launch {
            when (val result = repository.verify(email, code)) {
                is ApiResult.Success -> verified = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> error = if (result.code == "EMAIL_NOT_VERIFIED") {
                    "Henüz doğrulanmadı. E-postadaki bağlantıya dokunduktan sonra tekrar dene."
                } else {
                    result.toUserMessage()
                }
            }
            loading = false
        }
    }

    fun resend(email: String, purpose: OtpPurpose) {
        if (loading) return
        loading = true
        error = null
        info = null
        viewModelScope.launch {
            val result = when (purpose) {
                OtpPurpose.EMAIL_VERIFY -> repository.resend(email)
                // Sifirlama kodunun "tekrar gonder" ucu yok; ayni istek yeniden
                // atilir, sunucu eski kodu gecersiz kilip yenisini uretir.
                OtpPurpose.PASSWORD_RESET -> repository.requestPasswordReset(email)
            }
            when (result) {
                is ApiResult.Success -> info = "Bağlantı yeniden gönderildi"
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> error = result.toUserMessage()
            }
            loading = false
        }
    }

    companion object {
        const val CODE_LENGTH = 6
    }
}

// ---------------------------------------------------------------------------

/** "Forgot Password?" ekrani — yalnizca e-posta alir ve kod gonderilmesini ister. */
@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var email by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** Kod istendi → kod ekranina gecilir. */
    var codeSent by mutableStateOf(false)
        private set

    /** Bkz. [RegisterViewModel.consumeRegistered] — ayni geri-tusu dongusunu onler. */
    fun consumeCodeSent() { codeSent = false }

    fun onEmailChange(value: String) { email = value; error = null }

    fun requestCode() {
        if (loading) return
        if (email.isBlank()) {
            error = "E-posta boş olamaz"
            return
        }
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = repository.requestPasswordReset(email)) {
                // Yine her durumda 202: e-postanin kayitli olup olmadigi
                // sizdirilmiyor. Kayitli degilse kod da gelmez ve kullanici
                // sonraki adimda hata alir — kabul edilmis bir bedel.
                is ApiResult.Success -> codeSent = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> error = result.toUserMessage()
            }
            loading = false
        }
    }
}

// ---------------------------------------------------------------------------

/**
 * "Create new password" ekrani.
 *
 * E-posta ve kod bu ekrana GEZINME ARGUMANI olarak geliyor, kullanici tekrar
 * girmiyor. Sunucunun `password-resets/confirm` ucu ucunu birden istedigi icin
 * asil cagri burada atiliyor — yani kodun dogru olup olmadigi ilk kez burada
 * anlasiliyor.
 */
@HiltViewModel
class ResetPasswordViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {

    var newPassword by mutableStateOf("")
        private set
    var confirmPassword by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var completed by mutableStateOf(false)
        private set

    /** Kod tukendi/gecersiz kaldi — kullaniciyi bastan baslatmak gerekiyor. */
    var codeRejected by mutableStateOf(false)
        private set

    /** Bkz. [RegisterViewModel.consumeRegistered] — ayni geri-tusu dongusunu onler. */
    fun consumeCompleted() { completed = false }

    /** Bkz. [RegisterViewModel.consumeRegistered] — ayni geri-tusu dongusunu onler. */
    fun consumeCodeRejected() { codeRejected = false }

    fun onNewPasswordChange(value: String) { newPassword = value; error = null }
    fun onConfirmChange(value: String) { confirmPassword = value; error = null }

    fun submit(email: String, code: String) {
        if (loading) return
        if (newPassword.length < 8) {
            error = "Parola en az 8 karakter olmalı"
            return
        }
        if (newPassword != confirmPassword) {
            error = "Parolalar eşleşmiyor"
            return
        }

        loading = true
        error = null
        viewModelScope.launch {
            // Firebase'de yeni parola e-postadaki bağlantının açtığı sayfada
            // belirleniyor; bu ekran artık gezinmede kullanılmıyor (ADR 0019).
            // Buraya bir şekilde düşülürse bağlantıyı yeniden göndeririz.
            when (val result = repository.requestPasswordReset(email)) {
                is ApiResult.Success -> codeRejected = true
                is ApiResult.NetworkError -> error = NETWORK_MESSAGE
                is ApiResult.Failure -> error = result.toUserMessage()
            }
            loading = false
        }
    }

    private companion object {
        /** Bu kodlardan sonra elde gecerli bir kod kalmaz. */
        val CODE_DEAD = setOf("CODE_EXPIRED", "CODE_INVALIDATED", "CODE_NOT_FOUND")
    }
}
