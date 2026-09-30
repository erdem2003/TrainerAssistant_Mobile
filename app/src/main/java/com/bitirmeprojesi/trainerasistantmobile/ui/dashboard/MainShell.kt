package com.bitirmeprojesi.trainerasistantmobile.ui.dashboard

import androidx.compose.ui.platform.LocalContext
import com.bitirmeprojesi.trainerasistantmobile.push.PushNavigation
import com.bitirmeprojesi.trainerasistantmobile.push.PushTarget
import com.bitirmeprojesi.trainerasistantmobile.reminder.rememberNotificationPermissionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.activity.compose.BackHandler
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBottomNav
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTab
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.components.AppTab
import com.bitirmeprojesi.trainerasistantmobile.ui.coworkout.CoWorkoutInviteBanner
import com.bitirmeprojesi.trainerasistantmobile.ui.coworkout.CoWorkoutInviteViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.home.HomeScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.social.NotificationBadgeViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.plan.PlanEditorDialog
import com.bitirmeprojesi.trainerasistantmobile.ui.schedule.ScheduleScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.settings.SettingsScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.social.SocialScreen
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
    /** 30 günlük meydan okumalar ekranı. */
    onOpenChallenges: () -> Unit = {},
    onOpenChatList: () -> Unit = {},
    onOpenChat: (conversationId: String, peerUserId: String, peerDisplayName: String) -> Unit = { _, _, _ -> },
    /** ADR 0014, Faz S7 — davet kabul edilince canlı antrenman ekranına gider. */
    onOpenLiveWorkout: (sessionId: String, peerUserId: String, exerciseId: String) -> Unit = { _, _, _ -> },
    coWorkoutInviteViewModel: CoWorkoutInviteViewModel = hiltViewModel(),
    notificationBadgeViewModel: NotificationBadgeViewModel = hiltViewModel(),
) {
    // rememberSaveable: sohbet/detay gibi bir ekrana gidip dönünce sekme korunur
    // (remember ile kabuk yeniden kurulunca hep Bugün'e dönülüyordu).
    var tab by rememberSaveable { mutableStateOf(AppTab.HOME) }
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

    // Sekme geçişi = sayfa geçişi: geçiş reklamı fırsatı (sıklık sınırı Ads'te).
    // İlk kompozisyon (kabuğa giriş) sayılmaz; yalnız kullanıcının sekme değiştirmesi.
    val shellActivity = LocalContext.current as? android.app.Activity
    var lastTab by rememberSaveable { mutableStateOf(tab) }
    LaunchedEffect(tab) {
        if (tab != lastTab) com.bitirmeprojesi.trainerasistantmobile.ads.Ads.onPageTransition(shellActivity)
        lastTab = tab
    }

    // Bildirime basılarak gelindiyse: sohbet doğrudan açılır, sosyal bildirimler
    // Sosyal sekmesinde (bölümü `SocialContent` seçip hedefi tüketir).
    val pushTarget = PushNavigation.pending
    LaunchedEffect(pushTarget) {
        when (pushTarget) {
            is PushTarget.Chat -> {
                PushNavigation.pending = null
                onOpenChat(pushTarget.conversationId, pushTarget.peerUserId, pushTarget.peerName)
            }
            PushTarget.SocialNotifications -> tab = AppTab.SOCIAL
            PushTarget.Progress -> {
                PushNavigation.pending = null
                tab = AppTab.STATISTIC
            }
            PushTarget.Workouts -> {
                PushNavigation.pending = null
                tab = AppTab.WORKOUTS
            }
            null -> Unit
        }
    }

    // Android 13+: bildirim izni ana ekrana ilk girişte BİR KEZ istenir (mesaj ve
    // arkadaşlık bildirimleri için). Reddedilirse bir daha sorulmaz; Ayarlar'daki
    // hatırlatma anahtarı yine isteyebilir.
    val notificationPermission = rememberNotificationPermissionState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("push", android.content.Context.MODE_PRIVATE)
        if (!notificationPermission.granted && !prefs.getBoolean("permission_asked", false)) {
            prefs.edit().putBoolean("permission_asked", true).apply()
            notificationPermission.request()
        }
    }
    BackHandler(enabled = tab == AppTab.SETTINGS) { tab = AppTab.HOME }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HacimTheme.colors.bgCanvas),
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
                        // Figma: Ayarlar/profil alt navigasyonda değil, avatardan açılıyor.
                        onOpenProfile = { tab = AppTab.SETTINGS },
                        onOpenNotifications = { tab = AppTab.SOCIAL },
                        onOpenTemplates = onOpenTemplates,
                        onOpenChallenges = onOpenChallenges,
                    )

                    AppTab.SCHEDULE -> ScheduleScreen(dashboard = viewModel, onOpenTemplates = onOpenTemplates)

                    AppTab.WORKOUTS -> WorkoutsScreen(
                        onStart = onStartWorkout,
                        onOpenHistory = onOpenHistory,
                        viewModel = viewModel,
                        onOpenTemplates = onOpenTemplates,
                        onOpenChallenges = onOpenChallenges,
                    )

                    // KENDI ViewModel'i var: donem secimi (Hafta/Ay/Tumu) ve 6
                    // aya kadar veri cekiyor. Kabuk ViewModel'ine koymak,
                    // Anasayfa'ya her donuste 6 aylik sorgu atmak demekti.
                    AppTab.STATISTIC -> StatisticScreen(
                        onOpenErrorDistribution = onOpenErrorDistribution,
                        onOpenBadges = onOpenBadges,
                        onStartWorkout = { tab = AppTab.WORKOUTS },
                    )

                    // KENDI ViewModel'i var (ADR 0014): sosyal graf tamamen ayrı
                    // bir servisten (`social-service`) geliyor, kabuğun
                    // antrenman/plan odaklı `viewModel`'iyle hiçbir ortak
                    // sorgusu yok — `ScheduleViewModel` ile aynı gerekçe.
                    AppTab.SOCIAL -> SocialScreen(
                        onOpenChatList = onOpenChatList,
                        onOpenChat = onOpenChat,
                        onOpenLiveWorkout = onOpenLiveWorkout,
                        onNotificationsOpened = notificationBadgeViewModel::markSeen,
                        // Feed'in "Antrenmanını paylaş" girişi buraya gider — paylaşım
                        // yalnızca bitmiş bir antrenmandan (özet/geçmiş) mümkün, Sosyal
                        // sekmesinde serbest metinle gönderi oluşturma YOK (ADR 0012:
                        // gönderi bir workout_id'ye bağlı, uydurma içerik VISIBLE olmaz).
                        onGoToWorkouts = { tab = AppTab.WORKOUTS },
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        onEditGoal = { goalDialog = true },
                        onLoggedOut = onLoggedOut,
                        viewModel = viewModel,
                        onOpenCalibration = onOpenCalibration,
                        onOpenMeasurements = onOpenMeasurements,
                        onOpenBadges = onOpenBadges,
                        onBack = { tab = AppTab.HOME },
                    )
                }
            }

            // Sekme başına tek banner, içeriğin altında (İlerleme'nin kendi banner'ı var).
            if (tab != AppTab.STATISTIC) {
                com.bitirmeprojesi.trainerasistantmobile.ads.BannerAd(
                    if (tab == AppTab.SETTINGS) Modifier.navigationBarsPadding() else Modifier,
                )
            }

            // Ayarlar bir alt sayfa: alt navigasyon gizlenir, geri tuşu Bugün'e döner.
            if (tab != AppTab.SETTINGS) {
                HacimBottomNav(
                    selected = tab.toHacimTab(),
                    onSelect = { tab = it.toAppTab() },
                    socialBadge = notificationBadgeViewModel.hasUnread,
                )
            }
        }

        // Sekmeden BAĞIMSIZ: kabuğun üzerine hiçbir şey çizilmez kuralının
        // (bkz. dosya başı KDoc) bilinçli istisnası — davet oturuma ait,
        // sekmeye değil (ADR 0014, Faz S7).
        CoWorkoutInviteBanner(
            invite = coWorkoutInviteViewModel.pendingInvite,
            onAccept = {
                coWorkoutInviteViewModel.consumeForAccept()?.let { invite ->
                    onOpenLiveWorkout(invite.sessionId, invite.fromUserId, invite.exerciseId)
                }
            },
            onDismiss = coWorkoutInviteViewModel::dismiss,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
        )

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

/** Figma'daki 5 sekme ↔ kabuğun sekme durumu. `SETTINGS` sekme değil, avatardan açılan alt sayfa. */
private fun AppTab.toHacimTab(): HacimTab = when (this) {
    AppTab.HOME, AppTab.SETTINGS -> HacimTab.Today
    AppTab.SCHEDULE -> HacimTab.Program
    AppTab.WORKOUTS -> HacimTab.Workout
    AppTab.STATISTIC -> HacimTab.Progress
    AppTab.SOCIAL -> HacimTab.Social
}

private fun HacimTab.toAppTab(): AppTab = when (this) {
    HacimTab.Today -> AppTab.HOME
    HacimTab.Program -> AppTab.SCHEDULE
    HacimTab.Workout -> AppTab.WORKOUTS
    HacimTab.Progress -> AppTab.STATISTIC
    HacimTab.Social -> AppTab.SOCIAL
}
