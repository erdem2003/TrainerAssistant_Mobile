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
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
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
) : ViewModel() {

    var workout by mutableStateOf<WorkoutDetailDto?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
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
                is ApiResult.Success -> workout = result.data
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
}
