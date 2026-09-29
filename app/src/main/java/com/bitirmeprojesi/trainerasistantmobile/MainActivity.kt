package com.bitirmeprojesi.trainerasistantmobile

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bitirmeprojesi.trainerasistantmobile.data.local.GuestWorkout
import com.bitirmeprojesi.trainerasistantmobile.data.local.TokenStore
import com.bitirmeprojesi.trainerasistantmobile.data.remote.ApiResult
import com.bitirmeprojesi.trainerasistantmobile.data.repository.WorkoutRepository
import com.bitirmeprojesi.trainerasistantmobile.data.remote.RealtimeClient
import com.bitirmeprojesi.trainerasistantmobile.data.repository.AuthRepository
import com.bitirmeprojesi.trainerasistantmobile.dataset.DatasetAutoRunner
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import com.bitirmeprojesi.trainerasistantmobile.push.PushRegistrar
import com.bitirmeprojesi.trainerasistantmobile.ui.navigation.AppNavigation
import com.bitirmeprojesi.trainerasistantmobile.ui.navigation.Routes
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.TrainerAsistantMobileTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Uygulamanin tek Activity'si.
 *
 * `@AndroidEntryPoint` zorunlu: Hilt, ViewModel'leri ancak isaretlenmis bir
 * Activity'nin altinda enjekte edebiliyor. Isaretlenmezse hata derleme aninda
 * degil, ilk `hiltViewModel()` cagrisinda calisma aninda cikar.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: RootViewModel by viewModels()

    /**
     * Gerçek zamanlı bağlantı (ADR 0014, Faz S1) — Activity yaşam döngüsüne
     * BAĞLI, `ProcessLifecycleOwner`'a DEĞİL. İkincisi `androidx.lifecycle:
     * lifecycle-process` bağımlılığı ister; `.claude/CLAUDE.md` §5 yeni
     * dependency'yi önce sormayı şart koşuyor. `onStart`/`onStop` tek
     * Activity'li bu uygulamada aynı işi görüyor.
     */
    @Inject
    lateinit var realtimeClient: RealtimeClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Gozetimsiz veri seti hazirlama (adb ile tetiklenir):
        //   adb shell am start -n <paket>/.MainActivity --ez auto_dataset true
        // 173 videonun islenmesi yarim saati bulabiliyor; dugmeye basacak biri
        // olmayabilir.
        if (intent?.getBooleanExtra("auto_dataset", false) == true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val runner = DatasetAutoRunner(applicationContext)
            Thread { runner.run() }.start()
        }

        // Bildirime basılarak açıldıysa hedef ekran (sohbet / bildirimler).
        PushNavigation.fromIntent(intent)?.let { PushNavigation.pending = it }

        com.bitirmeprojesi.trainerasistantmobile.ui.theme.Appearance.init(applicationContext)
        // Reklam onayı (UMP) + AdMob — onay gelmeden reklam isteği atılmaz.
        com.bitirmeprojesi.trainerasistantmobile.ads.Ads.start(this)
        setContent {
            TrainerAsistantMobileTheme {
                // Hacim renkleri uygulama genelinde tema tercihinden (Ayarlar > Görünüm).
                com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme {
                AppRoot(startDestination = viewModel.startDestination, isLoggedIn = viewModel.isLoggedIn, sessionExpired = viewModel::sessionExpired)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        PushNavigation.fromIntent(intent)?.let { PushNavigation.pending = it }
    }

    override fun onStart() {
        super.onStart()
        realtimeClient.connect()
    }

    override fun onStop() {
        realtimeClient.disconnect()
        super.onStop()
    }
}

/**
 * Baslangic rotasi belli olana kadar bos zemin gosterilir.
 *
 * NEDEN DOGRUDAN GIRIS EKRANI ILE BASLAMIYORUZ:
 * Token'lar DataStore'da, yani diskten okunuyor ve bu okuma asenkron. Once giris
 * ekranini gosterip sonra Feed'e atlamak, oturumu ACIK olan kullaniciya her
 * acilista giris ekranini bir an gostermek olurdu. Bos bir kare, yanlis bir
 * ekrandan iyidir — okuma zaten milisaniyeler suruyor.
 */
@Composable
private fun AppRoot(startDestination: String?, isLoggedIn: Flow<Boolean>, sessionExpired: () -> Boolean, modifier: Modifier = Modifier) {
    if (startDestination == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(NabizColors.Background),
        )
        return
    }

    AppNavigation(startDestination = startDestination, isLoggedIn = isLoggedIn, sessionExpired = sessionExpired, modifier = modifier)
}

/**
 * Acilista tek bir sey karar veriyor: kullanici giris yapmis mi?
 *
 * `isLoggedIn` bir `Flow` ama burada `first()` ile TEK DEGER okunuyor. Surekli
 * dinlenseydi, kullanici cikis yaptigi anda grafigin baslangic rotasi degisir ve
 * NavHost kendini sifirlardi — cikis akisi gezinme grafiginin isi, acilisin degil.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    repository: AuthRepository,
    private val tokenStore: TokenStore,
    pushRegistrar: PushRegistrar,
    workoutRepository: WorkoutRepository,
) : ViewModel() {

    /**
     * Surekli dinlenen oturum durumu — baslangic rotasini DEGIL, oturum
     * bittiginde karsilamaya donusu suruyor (bkz. `AppNavigation`).
     */
    val isLoggedIn: Flow<Boolean> = repository.isLoggedIn

    /** Son oturum sonu bir sure dolmasi miydi — bkz. [TokenStore.expired]. */
    fun sessionExpired(): Boolean = tokenStore.expired

    /** `null` = disk okumasi henuz bitmedi. */
    var startDestination by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            // Oturum acikken Welcome/Login/Register HIC gosterilmiyor.
            //
            // Ama dogrudan Feed'e de gidilmiyor: kullanicinin profilini doldurup
            // doldurmadigi yalnizca sunucudan ogrenilebilir. `GATE` o sorguyu
            // yapip kisisellestirme akisina ya da Feed'e yonlendiriyor —
            // giris/kayit/sifirlama sonrasindaki ayni ayrimin dorduncu yolu.
            startDestination = if (repository.isLoggedIn.first()) {
                Routes.GATE
            } else {
                Routes.WELCOME
            }
        }
        // Push: her oturum açılışında (ve uygulama açılışında) cihaz bu hesaba bağlanır.
        viewModelScope.launch {
            repository.isLoggedIn.distinctUntilChanged().filter { it }.collect {
                pushRegistrar.register()
                // Misafir modunda yapılan deneme antrenmanı hesap açılınca ilk kayıt olur.
                GuestWorkout.take()?.let { record ->
                    if (workoutRepository.upload(record) is ApiResult.NetworkError) GuestWorkout.pending = record
                }
            }
        }
    }
}
