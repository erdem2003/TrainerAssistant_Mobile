package com.bitirmeprojesi.trainerasistantmobile.data.repository

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.bitirmeprojesi.trainerasistantmobile.data.local.isActive
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.AuthApi
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.MeDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.safeApiCall
import com.bitirmeprojesi.trainerasistantmobile.push.PushRegistrar
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.gson.Gson
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kimlik işlemlerinin tek giriş noktası — Firebase Auth (ADR 0019).
 *
 * Hata kodları ESKİ sunucu kodlarıyla aynı (`INVALID_CREDENTIALS`,
 * `EMAIL_NOT_VERIFIED`…): ekranlar `toUserMessage()` ile dallanmaya devam ediyor,
 * kimlik sağlayıcısı değişti diye ekran mantığı değişmedi.
 *
 * DOĞRULAMA KODU YOK: Firebase e-posta doğrulamasını ve parola sıfırlamayı
 * BAĞLANTI ile yapıyor. Kod ekranı "bağlantıya tıkla, sonra Doğruladım" akışına
 * çevrildi; `verify()` artık kod değil, kullanıcının doğrulanıp doğrulanmadığını
 * sunucudan tazeleyerek bakıyor.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val api: AuthApi,
    private val tokenStore: TokenStore,
    private val gson: Gson,
    private val pushRegistrar: PushRegistrar,
) {
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    val isLoggedIn: Flow<Boolean> = tokenStore.isLoggedIn

    suspend fun register(email: String, password: String): ApiResult<Unit> = firebase {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        result.user?.sendEmailVerification()?.await()
    }

    /** Doğrulama bağlantısına tıklandı mı? Kullanıcıyı tazeler, doğrulandıysa oturum açık sayılır. */
    suspend fun verify(@Suppress("UNUSED_PARAMETER") email: String, @Suppress("UNUSED_PARAMETER") code: String = ""): ApiResult<Unit> = firebase {
        val user = auth.currentUser ?: throw FirebaseAuthInvalidUserException("NO_USER", "")
        user.reload().await()
        if (!auth.currentUser.isActive()) throw NotVerified()
        user.getIdToken(true).await()
        tokenStore.markSignedIn()
    }

    suspend fun resend(@Suppress("UNUSED_PARAMETER") email: String): ApiResult<Unit> = firebase {
        auth.currentUser?.sendEmailVerification()?.await() ?: throw FirebaseAuthInvalidUserException("NO_USER", "")
    }

    suspend fun login(email: String, password: String, @Suppress("UNUSED_PARAMETER") device: String?): ApiResult<Unit> = firebase {
        val user = auth.signInWithEmailAndPassword(email.trim(), password).await().user
        if (!user.isActive()) throw NotVerified()
        tokenStore.markSignedIn()
    }

    /**
     * Google ile giriş — Credential Manager + Firebase.
     *
     * `serverClientId` Firebase'in WEB istemci kimliği (`default_web_client_id`,
     * google-services eklentisi üretiyor). Android istemci kimliği değil: Firebase
     * ID token'ı web istemcisi için imzalanmış bekliyor.
     */
    suspend fun signInWithGoogle(activityContext: Context): ApiResult<Unit> = firebase {
        val idToken = googleIdToken(activityContext, authorizedOnly = false)
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        tokenStore.markSignedIn()
    }

    /** Credential Manager ile Google hesabı seçtirip ID token'ını döner. */
    private suspend fun googleIdToken(activityContext: Context, authorizedOnly: Boolean): String {
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(activityContext.getString(R.string.default_web_client_id))
            .setFilterByAuthorizedAccounts(authorizedOnly)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val manager = CredentialManager.create(activityContext)
        // ★ TEK YENİDEN DENEME ★ Google Play Hizmetleri soğukken (cihaz yeni açılmış,
        // uzun süre kullanılmamış) sağlayıcı 3 sn'lik süreyi kaçırıp zaman aşımı veriyor;
        // ikinci istek aynı saniyede başarılı oluyor (emülatörlerde ölçüldü). Kullanıcı
        // vazgeçtiyse (Cancellation) tekrar sorulmaz.
        val response = try {
            manager.getCredential(activityContext, request)
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            delay(800)
            manager.getCredential(activityContext, request)
        }
        val credential = response.credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw FirebaseAuthInvalidCredentialsException("GOOGLE", "")
        }
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }

    /** Hesap e-posta/şifre ile mi açıldı? Google hesabının şifresi yok. */
    fun hasPassword(): Boolean =
        auth.currentUser?.providerData?.any { it.providerId == "password" } == true

    suspend fun requestPasswordReset(email: String): ApiResult<Unit> = firebase {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun me(): ApiResult<MeDto> {
        val user = auth.currentUser ?: return ApiResult.Failure("INVALID_TOKEN", "Oturum yok", 401)
        return ApiResult.Success(
            MeDto(
                id = user.uid,
                email = user.email.orEmpty(),
                emailVerified = user.isEmailVerified,
                status = "ACTIVE",
                createdAt = user.metadata?.creationTimestamp ?: 0L,
            ),
        )
    }

    /** Google hesabının parolası yok; bu uç yalnızca e-posta/parola hesabında anlamlı. */
    suspend fun changePassword(current: String, new: String): ApiResult<Unit> = firebase {
        val user = auth.currentUser ?: throw FirebaseAuthInvalidUserException("NO_USER", "")
        user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), current)).await()
        user.updatePassword(new).await()
    }

    /**
     * Hesabı kalıcı siler.
     *
     * SIRA: (1) kimliği parola ile tazele — Firebase hassas işlemler için yakın
     * zamanlı giriş istiyor; (2) SUNUCU tüm servislerdeki veriyi siler ve Firebase
     * kullanıcısını Admin SDK ile kaldırır (`DELETE /v1/auth/account`); (3) yerel
     * oturum kapanır. Önce Firebase kullanıcısı silinseydi sunucu artık token'ı
     * doğrulayamaz ve veri geride kalırdı.
     */
    /**
     * Kalıcı işlem: önce YENİDEN kimlik doğrulama (Firebase'in "yakın zamanda giriş"
     * kuralı). Şifreli hesap şifreyle, Google hesabı Google hesap seçimiyle doğrular —
     * Google kullanıcısının şifresi olmadığı için şifre istemek silmeyi imkânsız kılıyordu.
     */
    suspend fun deleteAccount(password: String, activityContext: Context): ApiResult<Unit> {
        val user = auth.currentUser ?: return ApiResult.Failure("INVALID_TOKEN", "Oturum yok", 401)
        val reauth = firebase {
            if (hasPassword()) {
                user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), password)).await()
            } else if (user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }) {
                val idToken = googleIdToken(activityContext, authorizedOnly = true)
                user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
            }
        }
        if (reauth !is ApiResult.Success) return reauth
        val result = safeApiCall(gson) { api.deleteAccount() }
        if (result is ApiResult.Success) tokenStore.clear()
        return result
    }

    /** Çıkış: sunucuda iptal edilecek bir refresh token yok, Firebase oturumu kapanır. */
    suspend fun logout() {
        // Önce token bırakılır: bu telefona artık eski hesabın bildirimi gitmesin.
        pushRegistrar.unregister()
        tokenStore.clear()
    }

    private class NotVerified : RuntimeException()

    /** Firebase istisnalarını sözleşmedeki hata kodlarına çevirir. */
    private suspend fun firebase(block: suspend () -> Unit): ApiResult<Unit> = try {
        block()
        ApiResult.Success(Unit)
    } catch (e: NotVerified) {
        ApiResult.Failure("EMAIL_NOT_VERIFIED", "E-posta doğrulanmadı", 403)
    } catch (e: GetCredentialCancellationException) {
        ApiResult.Failure("CANCELLED", "Vazgeçildi", 0)
    } catch (e: GetCredentialException) {
        ApiResult.Failure("GOOGLE_UNAVAILABLE", "Google ile giriş şu an yapılamıyor", 0)
    } catch (e: FirebaseAuthUserCollisionException) {
        ApiResult.Failure("EMAIL_ALREADY_REGISTERED", "Bu e-postaya ait bir hesap zaten var", 409)
    } catch (e: FirebaseAuthWeakPasswordException) {
        ApiResult.Failure("VALIDATION_ERROR", "Parola çok zayıf", 400)
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        ApiResult.Failure("INVALID_CREDENTIALS", "E-posta veya parola hatalı", 401)
    } catch (e: FirebaseAuthInvalidUserException) {
        ApiResult.Failure("INVALID_CREDENTIALS", "E-posta veya parola hatalı", 401)
    } catch (e: FirebaseTooManyRequestsException) {
        ApiResult.Failure("RATE_LIMITED", "Çok fazla deneme", 429)
    } catch (e: FirebaseNetworkException) {
        ApiResult.NetworkError(e)
    } catch (e: IOException) {
        ApiResult.NetworkError(e)
    }
}
