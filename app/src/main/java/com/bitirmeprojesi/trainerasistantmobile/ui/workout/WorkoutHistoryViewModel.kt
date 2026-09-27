package com.bitirmeprojesi.trainerasistantmobile.ui.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutDetailDto
import com.bitirmeprojesi.trainerasistantmobile.data.remote.dto.WorkoutSummaryDto
import com.bitirmeprojesi.trainerasistantmobile.data.repository.SocialRepository
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * Antrenman gecmisi — cursor sayfalama ile.
 *
 * SAYFA IMLECI OPAK: icerigini ayristirmiyoruz, sunucudan geldigi gibi geri
 * gonderiyoruz. Bicimi degisirse istemci kirilmasin (service-contract §5).
 */
@HiltViewModel
class WorkoutHistoryViewModel @Inject constructor(
    private val repository: WorkoutRepository,
) : ViewModel() {

    val items = mutableStateListOf<WorkoutSummaryDto>()

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** `null` ise ya hic yuklenmedi ya da son sayfadayiz. */
    private var nextCursor: String? = null
    private var reachedEnd = false

    val isEmpty: Boolean get() = items.isEmpty() && !loading && error == null

    init {
        refresh()
    }

    fun refresh() {
        nextCursor = null
        reachedEnd = false
        items.clear()
        load()
    }

    /** Liste sonuna gelindiginde cagriliyor. Son sayfadaysak hicbir sey yapmaz. */
    fun loadMore() {
        if (reachedEnd || loading) return
        load()
    }

    private fun load() {
        if (loading) return
        loading = true
        error = null

        viewModelScope.launch {
            when (val result = repository.history(limit = PAGE_SIZE, cursor = nextCursor)) {
                is ApiResult.Success -> {
                    items.addAll(result.data.items)
                    nextCursor = result.data.nextCursor
                    reachedEnd = result.data.nextCursor == null
                }

                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."

                is ApiResult.Failure -> error = "Geçmiş alınamadı."
            }
            loading = false
        }
    }

    private companion object {
        const val PAGE_SIZE = 20
    }
}

/** Tek antrenmanin ayrintisi — set set tekrar dokumuyle. */
@HiltViewModel
class WorkoutDetailViewModel @Inject constructor(
    private val repository: WorkoutRepository,
    private val socialRepository: SocialRepository,
) : ViewModel() {

    var workout by mutableStateOf<WorkoutDetailDto?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    /** `null` = henüz paylaşılmadı, `true` = paylaşıldı (buton tekrar
     * gösterilmez — aynı workout_id ikinci kez paylaşılamaz, bkz.
     * social-service `posts_author_workout_idx`). */
    var sharing by mutableStateOf(false)
        private set
    var shared by mutableStateOf(false)
        private set
    var shareError by mutableStateOf<String?>(null)
        private set

    /**
     * Aynı egzersizin bir önceki antrenmanı — detaydaki kartların karşılaştırma
     * bağlamı (design-system §7). Bulunamazsa `null`, kart "ilk kez" der.
     */
    var previous by mutableStateOf<WorkoutSummaryDto?>(null)
        private set

    private var loadedId: String? = null

    /**
     * Ayni id icin tekrar cagrilmasi zararsiz.
     *
     * Compose bir composable'i birden cok kez calistirabilir; her seferinde ag
     * cagrisi atmak gereksiz trafik olurdu.
     */
    fun load(id: String) {
        if (loadedId == id && (workout != null || loading)) return
        loadedId = id
        loading = true
        error = null

        viewModelScope.launch {
            when (val result = repository.detail(id)) {
                is ApiResult.Success -> {
                    workout = result.data
                    // Karşılaştırma isteğe bağlı: hata olursa kartlar bağlamsız kalmaz, "ilk kez" yazar.
                    val page = repository.history(limit = PREVIOUS_LOOKUP)
                    previous = (page as? ApiResult.Success)?.data?.items
                        ?.filter { it.exerciseId == result.data.exerciseId && it.startedAt < result.data.startedAt }
                        ?.maxByOrNull { it.startedAt }
                }
                is ApiResult.NetworkError ->
                    error = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure ->
                    error = if (result.code == "NOT_FOUND") {
                        "Antrenman bulunamadı."
                    } else {
                        "Antrenman alınamadı."
                    }
            }
            loading = false
        }
    }

    fun retry() {
        val id = loadedId ?: return
        loadedId = null
        load(id)
    }

    /** Faz S4 (ADR 0014) — antrenmanı arkadaş feed'inde paylaşır. */
    fun share(note: String) {
        val workoutId = loadedId ?: return
        if (sharing || shared) return
        sharing = true
        shareError = null

        viewModelScope.launch {
            when (val result = socialRepository.createPost(UUID.randomUUID().toString(), workoutId, note)) {
                is ApiResult.Success -> shared = true
                is ApiResult.NetworkError ->
                    shareError = "Sunucuya ulaşılamıyor. İnternet bağlantını kontrol et."
                is ApiResult.Failure ->
                    shareError = if (result.code == "UNPROCESSABLE") {
                        "Paylaşmak için önce Sosyal sekmesinden kullanıcı adı almalısın."
                    } else {
                        "Paylaşılamadı, tekrar dene."
                    }
            }
            sharing = false
        }
    }

    fun dismissShareError() {
        shareError = null
    }

    private companion object {
        /** Son 50 antrenman; aynı egzersizin öncekini bulmaya yeter. */
        const val PREVIOUS_LOOKUP = 50
    }
}
