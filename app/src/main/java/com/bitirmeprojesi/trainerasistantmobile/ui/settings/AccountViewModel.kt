package com.bitirmeprojesi.trainerasistantmobile.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.BadgeDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.AuthRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.FeatureRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.MySocialProfile
import com.bitirmeprojesi.trainerasistantmobile.data.repository.Post
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Kullanıcı adı alanının canlı durumu (Figma 50:111 / 50:176). */
enum class UsernameState { IDLE, CHECKING, AVAILABLE, TAKEN, INVALID }

/**
 * Profilim + Profili düzenle + hesap işlemleri (parola, silme).
 *
 * Görünen ad ve kullanıcı adı `social_db`'de (ADR 0014) — düzenleme sosyal
 * profilin `POST /profiles/username` ucuyla yapılıyor; sunucu kendi adını
 * "alınmış" saymıyor, yani aynı uç yeniden adlandırma için de doğru.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val social: SocialRepository,
    private val features: FeatureRepository,
) : ViewModel() {

    var socialProfile by mutableStateOf<MySocialProfile?>(null)
        private set
    var badges by mutableStateOf<List<BadgeDto>>(emptyList())
        private set
    var myPosts by mutableStateOf<List<Post>>(emptyList())
        private set

    var usernameState by mutableStateOf(UsernameState.IDLE)
        private set
    var suggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var savingProfile by mutableStateOf(false)
        private set
    var profileSaved by mutableStateOf(false)
        private set

    var changingPassword by mutableStateOf(false)
        private set
    var passwordError by mutableStateOf<String?>(null)
        private set
    var passwordChanged by mutableStateOf(false)
        private set

    var deleting by mutableStateOf(false)
        private set
    var deleteError by mutableStateOf<String?>(null)
        private set

    private var checkJob: Job? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val me = social.myProfile()
            if (me is ApiResult.Success) {
                socialProfile = me.data
                if (me.data.socialEnabled) {
                    // Akış herkese açık (ADR 0017); ilk sayfadaki kendi gönderilerim.
                    val feed = social.feed()
                    if (feed is ApiResult.Success) myPosts = feed.data.items.filter { it.authorUserId == me.data.userId }
                }
            }
        }
        viewModelScope.launch {
            val result = features.badges()
            if (result is ApiResult.Success) badges = result.data
        }
    }

    /** Yazarken, 400 ms bekleyip arar; tam eşleşme varsa (ve ben değilsem) alınmış. */
    fun checkUsername(value: String) {
        checkJob?.cancel()
        profileSaved = false
        suggestions = emptyList()
        val name = value.trim().lowercase()
        if (name == socialProfile?.username) { usernameState = UsernameState.AVAILABLE; return }
        if (!USERNAME.matches(name)) { usernameState = if (name.isEmpty()) UsernameState.IDLE else UsernameState.INVALID; return }
        usernameState = UsernameState.CHECKING
        checkJob = viewModelScope.launch {
            delay(400)
            val result = social.search(name)
            usernameState = when {
                result !is ApiResult.Success -> UsernameState.IDLE
                result.data.any { it.username.equals(name, ignoreCase = true) && it.userId != socialProfile?.userId } -> {
                    suggestions = suggest(name, result.data.map { it.username.lowercase() }.toSet())
                    UsernameState.TAKEN
                }
                else -> UsernameState.AVAILABLE
            }
        }
    }

    fun saveProfile(username: String, displayName: String) {
        if (savingProfile) return
        savingProfile = true
        viewModelScope.launch {
            when (val result = social.claimUsername(username.trim().lowercase(), displayName.trim())) {
                is ApiResult.Success -> { socialProfile = result.data; profileSaved = true }
                is ApiResult.Failure -> if (result.httpStatus == 409) {
                    usernameState = UsernameState.TAKEN
                    suggestions = suggest(username.trim().lowercase(), emptySet())
                }
                is ApiResult.NetworkError -> Unit
            }
            savingProfile = false
        }
    }

    fun changePassword(current: String, new: String) {
        if (changingPassword) return
        changingPassword = true
        passwordError = null
        viewModelScope.launch {
            when (val result = auth.changePassword(current, new)) {
                is ApiResult.Success -> passwordChanged = true
                is ApiResult.Failure -> passwordError = if (result.httpStatus == 401) "Mevcut şifre hatalı." else result.message
                is ApiResult.NetworkError -> passwordError = "Bağlantı kurulamadı."
            }
            changingPassword = false
        }
    }

    fun resetPasswordState() {
        passwordChanged = false
        passwordError = null
    }

    /** Şifresiz (Google) hesapta silme penceresi şifre yerine Google onayı ister. */
    val hasPassword: Boolean get() = auth.hasPassword()

    /** Başarılıysa token'lar silinir; gezinme oturum kapandığı için karşılamaya döner. */
    fun deleteAccount(password: String, activityContext: Context) {
        if (deleting) return
        deleting = true
        deleteError = null
        viewModelScope.launch {
            when (val result = auth.deleteAccount(password, activityContext)) {
                is ApiResult.Success -> Unit
                is ApiResult.Failure -> deleteError = when {
                    result.code == "CANCELLED" -> null
                    result.httpStatus == 401 -> if (hasPassword) "Şifre hatalı." else "Google hesabı doğrulanamadı."
                    else -> result.message
                }
                is ApiResult.NetworkError -> deleteError = "Bağlantı kurulamadı."
            }
            deleting = false
        }
    }

    fun clearDeleteError() {
        deleteError = null
    }

    private companion object {
        val USERNAME = Regex("^[a-z0-9_]{3,20}$")

        /** Öneriler DENETLENMİŞ değil — kaydederken yine kontrol edilir. */
        fun suggest(base: String, known: Set<String>): List<String> =
            listOf("${base}_${(10..99).random()}", "${base}s", "${base}fit")
                .map { it.take(20) }
                .filter { it !in known }
    }
}
