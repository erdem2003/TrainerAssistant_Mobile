package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppBottomNav
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppTab
import com.bitirmeprojesi.trainerasistantmobile.ui.home.HomeScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.plan.PlanEditorDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.schedule.ScheduleScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.SettingsScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.stats.StatisticScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.NabizColors
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutsScreen

/**
 * Sekmeli ana kabuk — alt gezinme ve bes sekmenin icerigi.
 *
 * NEDEN NAV GRAFIGI DEGIL, YEREL DURUM:
 * Sekmeler arasi gecis bir GEZINME degil, ayni ekranin farkli goruntusu. Nav
 * grafigine koysaydik her sekme geri yiginina girerdi ve kullanici geri tusuna
 * bastiginda uygulamadan cikmak yerine sekmeler arasinda gezerdi.
 *
 * ViewModel BURADA olusturuluyor ve dort sekmeye AYNI ornek veriliyor. Sebep
 * [DashboardViewModel]'in dosya basinda yazili: hepsi ayni iki kaynagi
 * (antrenman gecmisi + profil) okuyor. Sekme basina ornek olsaydi her gecis yeni
 * bir ag cagrisi baslatir ve sekmeler birbirinden farkli sayilar gosterebilirdi.
 *
 * Schedule'in KENDI ViewModel'i var: onun secili gun kavramindan (`ScheduleViewModel`)
 * kabuk haberdar olmamali — kullanici Schedule'da dune bakip Anasayfa'ya
 * dondugunde anasayfanin da dunu gostermesi istenmez.
 *
 * KABUGUN UZERINE HICBIR SEY CIZILMIYOR. Onceki halde "Antrenman gecmisi" dugmesi
 * `AppNavigation` icinde kabuğun ustune bir `Box` katmani olarak konuluyordu ve
 * bu yuzden Ayarlar sekmesinde bile gorunuyordu. Sekmeye ait bir sey sekmenin
 * ICINDE durur.
 */
@Composable
fun MainShell(
    onStartWorkout: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onLoggedOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
    onOpenErrorDistribution: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenCalibration: () -> Unit = {},
    onOpenMeasurements: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
) {
    var tab by remember { mutableStateOf(AppTab.HOME) }
    var goalDialog by remember { mutableStateOf(false) }
    var planDialog by remember { mutableStateOf(false) }

    // ★ HER SEKME GECISINDE VERI YENIDEN OKUNUYOR ★
    //
    // ViewModel sekme degisince OLMUYOR (kabuğun yasam dongusune bagli), bu yuzden
    // yalnizca `init`'te okumak bayat veri gosteriyordu: kullanici Anasayfa'da
    // programi 20'den 30'a cikardiginda Schedule elindeki 20'lik kopyayla kaliyordu.
    //
    // `tab` anahtar olarak veriliyor ama gecerli tek tetikleyici o degil: bu blok
    // MainShell her kez KOMPOZISYONA GIRDIGINDE de kosuyor — antrenman ekranindan
    // geri donuldugunde ilerlemenin guncellenmesi buna bagli.
    LaunchedEffect(tab) { viewModel.refresh() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NabizColors.Background),
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    AppTab.HOME -> HomeScreen(
                        // "Basla" ayri bir secim ekranina GITMIYOR, Antrenmanlar
                        // sekmesine geciyor: egzersiz listesi zaten orada duruyor
                        // ve ayni listeyi iki yerde tutmak ikisinin ayrismasiyla
                        // biterdi.
                        onStartWorkout = { tab = AppTab.WORKOUTS },
                        onEditGoal = { goalDialog = true },
                        onEditPlan = { planDialog = true },
                        viewModel = viewModel,
                    )

                    AppTab.SCHEDULE -> ScheduleScreen(dashboard = viewModel)

                    AppTab.WORKOUTS -> WorkoutsScreen(
                        onStart = onStartWorkout,
                        onOpenHistory = onOpenHistory,
                        viewModel = viewModel,
                        onOpenTemplates = onOpenTemplates,
                    )

                    // KENDI ViewModel'i var: donem secimi (Gun/Hafta/Ay) ve 6
                    // aya kadar veri cekiyor. Kabuk ViewModel'ine koymak,
                    // Anasayfa'ya her donuste 6 aylik sorgu atmak demekti.
                    AppTab.STATISTIC -> StatisticScreen(
                        onOpenErrorDistribution = onOpenErrorDistribution,
                        onOpenBadges = onOpenBadges,
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        onEditGoal = { goalDialog = true },
                        onLoggedOut = onLoggedOut,
                        viewModel = viewModel,
                        onOpenCalibration = onOpenCalibration,
                        onOpenMeasurements = onOpenMeasurements,
                    )
                }
            }

            AppBottomNav(
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.navigationBarsPadding(),
            )
        }

        // Diyaloglar kabuk seviyesinde: hedef diyalogunu hem Anasayfa hem Ayarlar
        // aciyor ve ikisi de ayni ViewModel'e yaziyor. Ekranlarin icine koysaydik
        // iki ayri kopya olurdu ve birinde kaydedilen digerinde eski kalirdi.
        if (goalDialog) {
            DailyGoalDialog(
                current = viewModel.dailyGoalReps,
                onConfirm = {
                    viewModel.setDailyGoal(it)
                    goalDialog = false
                },
                onDismiss = { goalDialog = false },
            )
        }

        if (planDialog) {
            PlanEditorDialog(
                current = viewModel.todayPlan?.items.orEmpty(),
                saving = viewModel.savingPlan,
                // Diyalog KAYIT BASARILI OLUNCA kapaniyor, dugmeye basilinca
                // degil: hemen kapatmak, sunucu hata dondurdugunde kullanicinin
                // yazdiklarini kaybetmesi demekti.
                onConfirm = { items -> viewModel.savePlan(items) { planDialog = false } },
                onDismiss = { planDialog = false },
            )
        }
    }
}
