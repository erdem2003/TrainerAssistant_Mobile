package com.bitirmeprojesi.trainerasistantmobile.ui.navigation

import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.currentBackStackEntryAsState
import com.bitirmeprojesi.trainerasistantmobile.ads.Ads
import com.bitirmeprojesi.trainerasistantmobile.ads.BannerAd
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.ForgotPasswordScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.LoginScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.OtpPurpose
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.OtpScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.RegisterScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.ResetPasswordScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.WelcomeScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.gate.AuthGateScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.AgeStep
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.GoalStep
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.HeightStep
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.OnboardingSplashScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.OnboardingViewModel
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.SexStep
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.WeightStep
import com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.MainShell
import com.bitirmeprojesi.trainerasistantmobile.ui.states.SessionExpiredContent
import com.bitirmeprojesi.trainerasistantmobile.ui.success.SuccessScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutDetailScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutHistoryScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutScreen
import kotlinx.coroutines.flow.Flow

/**
 * Gezinme grafigi.
 *
 * ROTA ADLARI SABIT OLARAK TUTULUYOR, ekranlarin icine dagitilmiyor: bir rotanin
 * adi degisince derleyicinin tek bir yerde uyarmasi gerekiyor.
 *
 * E-POSTA VE KOD ROTA ARGUMANI OLARAK TASINIYOR. Alternatif, paylasilan bir
 * "auth akisi" ViewModel'i tutmakti; o zaman akis yarim birakilip geri
 * donuldugunde bayat deger ekranda kalirdi. Argumanla tasindiginda her ekran
 * kendisine ne verildiyse onunla calisir.
 *
 * E-posta `@` ve `.` iceriyor; rotaya gomulmeden once `Uri.encode` ile
 * kacisliyor, okurken `Uri.decode` ile geri aliniyor.
 */
object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"

    /** Yenileme reddedilince gosterilen "Guvenlik icin tekrar giris yap" ekrani. */
    const val SESSION_EXPIRED = "session-expired"

    /** Kimlik dogrulandiktan sonraki yol ayrimi — bkz. `AuthGateScreen`. */
    const val GATE = "gate"

    /**
     * Kisisellestirme akisi. Yalnizca profilini doldurmamis kullanici gorur;
     * doldurmus olan dogrudan [FEED]'e gider.
     */
    const val ONBOARDING_SPLASH = "onboarding/splash"
    const val ONBOARDING_SEX = "onboarding/sex"
    const val ONBOARDING_WEIGHT = "onboarding/weight"
    const val ONBOARDING_HEIGHT = "onboarding/height"
    const val ONBOARDING_AGE = "onboarding/age"
    const val ONBOARDING_GOAL = "onboarding/goal"

    /** Akisin tamami tek bir Hilt ViewModel'i paylassin diye ortak ust rota. */
    const val ONBOARDING_GRAPH = "onboarding"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot-password"
    const val FEED = "feed"
    const val WORKOUT_HISTORY = "workout/history"

    // Yeni özellik ekranları — hepsi FEED'den açılan tekil (parametresiz) rotalar.
    const val ERROR_DISTRIBUTION = "stats/errors"
    const val BADGES = "stats/badges"
    const val CALIBRATION = "settings/calibration"
    const val MEASUREMENTS = "settings/measurements"
    const val PROGRAM_TEMPLATES = "workout/templates"
    const val THIRTY_DAY = "workout/thirty-day"

    /** ADR 0014, Faz S6 — sohbet listesi ve tekil sohbet. */
    const val CHAT_LIST = "chat/list"

    private const val CHAT_BASE = "chat/conversation"
    const val CHAT = "$CHAT_BASE/{conversationId}/{peerUserId}/{peerDisplayName}"

    fun chat(conversationId: String, peerUserId: String, peerDisplayName: String) =
        "$CHAT_BASE/${Uri.encode(conversationId)}/${Uri.encode(peerUserId)}/${Uri.encode(peerDisplayName)}"

    /** ADR 0014, Faz S7 — canlı ortak antrenman. Normal `WORKOUT_SESSION`'ın
     * üç ek argümanlı hali; ayrı tutulmasının sebebi normal antrenmanın bu
     * argümanları hiç bilmemesi gerekmesi (opsiyonel parametre yerine ayrı rota,
     * `WorkoutScreen`'in imzasını tek egzersiz kimliğiyle sade tutuyor). */
    private const val LIVE_WORKOUT_BASE = "workout/live-session"
    const val LIVE_WORKOUT_SESSION = "$LIVE_WORKOUT_BASE/{exerciseId}/{sessionId}/{peerUserId}"

    fun liveWorkoutSession(exerciseId: String, sessionId: String, peerUserId: String) =
        "$LIVE_WORKOUT_BASE/${Uri.encode(exerciseId)}/${Uri.encode(sessionId)}/${Uri.encode(peerUserId)}"

    /** Misafir modu — hesapsız deneme antrenmanı (oturum gerektirmez): seçim → kurulum → oturum. */
    const val GUEST_PICK = "guest/pick"
    const val GUEST_SETUP = "guest/setup/{exerciseId}"
    const val GUEST_SESSION = "guest/session/{exerciseId}"

    fun guestSetup(exerciseId: String) = "guest/setup/$exerciseId"
    fun guestSession(exerciseId: String) = "guest/session/$exerciseId"

    private const val WORKOUT_SETUP_BASE = "workout/setup"
    const val WORKOUT_SETUP = "$WORKOUT_SETUP_BASE/{exerciseId}"

    fun workoutSetup(exerciseId: String) = "$WORKOUT_SETUP_BASE/$exerciseId"

    /** Kurulumdan önce doğru formu gösteren rehber (Blender animasyonu). */
    private const val FORM_GUIDE_BASE = "workout/form-guide"
    const val FORM_GUIDE = "$FORM_GUIDE_BASE/{exerciseId}"

    fun formGuide(exerciseId: String) = "$FORM_GUIDE_BASE/$exerciseId"

    private const val WORKOUT_SESSION_BASE = "workout/session"
    const val WORKOUT_SESSION = "$WORKOUT_SESSION_BASE/{exerciseId}"

    fun workoutSession(exerciseId: String) = "$WORKOUT_SESSION_BASE/$exerciseId"

    private const val WORKOUT_DETAIL_BASE = "workout/detail"
    const val WORKOUT_DETAIL = "$WORKOUT_DETAIL_BASE/{workoutId}"

    fun workoutDetail(id: String) = "$WORKOUT_DETAIL_BASE/$id"

    /** Gunun programi tamamlandiginda acilan kutlama ekrani. */
    private const val SUCCESS_BASE = "success"
    const val SUCCESS = "$SUCCESS_BASE/{totalReps}"

    fun success(totalReps: Int) = "$SUCCESS_BASE/$totalReps"

    private const val OTP_BASE = "otp"
    private const val RESET_BASE = "reset-password"

    const val OTP = "$OTP_BASE/{email}/{purpose}"
    const val RESET_PASSWORD = "$RESET_BASE/{email}/{code}"

    fun otp(email: String, purpose: OtpPurpose) =
        "$OTP_BASE/${Uri.encode(email)}/${purpose.name}"

    fun resetPassword(email: String, code: String) =
        "$RESET_BASE/${Uri.encode(email)}/$code"
}

/**
 * Oturum gerektirmeyen rotalar. Bunlarin disindaki her ekran gecerli bir
 * oturum varsayar.
 */
private val PUBLIC_ROUTES = setOf(
    Routes.WELCOME,
    Routes.SESSION_EXPIRED,
    Routes.LOGIN,
    Routes.REGISTER,
    Routes.FORGOT_PASSWORD,
    Routes.OTP,
    Routes.RESET_PASSWORD,
    Routes.GUEST_PICK,
    Routes.GUEST_SETUP,
    Routes.GUEST_SESSION,
)

@Composable
fun AppNavigation(
    startDestination: String,
    isLoggedIn: Flow<Boolean>,
    sessionExpired: () -> Boolean,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // Oturum HERHANGI bir yerden bitebilir: `TokenAuthenticator` yenileme
    // reddedilince token'lari siliyor (refresh token'in suresi dolmus ya da
    // aile iptal edilmis). Bu gozlemci olmadan kullanici o an hangi ekrandaysa
    // orada kaliyordu — ornegin kapida "Profil bilgin alinamadi" ile, "Tekrar
    // dene" her seferinde yine 401 alarak. Kural: oturum yoksa ve korumali bir
    // ekrandaysak karsilamaya don.
    //
    // Baslangic rotasi yine `RootViewModel`'de BIR KEZ okunuyor (bkz. oradaki
    // not) — burasi grafigi sifirlamiyor, yalnizca gezinme yapiyor. Acik cikista
    // (`onLoggedOut`) ikinci bir `toWelcome()` gelir; `popUpTo(0)` +
    // `launchSingleTop` ile zararsiz.
    LaunchedEffect(navController, isLoggedIn) {
        isLoggedIn.collect { loggedIn ->
            val route = navController.currentDestination?.route
            if (!loggedIn && route != null && route !in PUBLIC_ROUTES) {
                // Sure dolduysa nedenini soyleyen ekran (Figma 51:108); kendi
                // cikisinda dogrudan karsilama.
                if (sessionExpired()) {
                    navController.navigate(Routes.SESSION_EXPIRED) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    navController.toWelcome()
                }
            }
        }
    }

    // ★ HER SAYFADA TEK BANNER (sahip kararı 2026-09-29) ★ Gezinme seviyesinde,
    // içeriğin ALTINDA. İstisnalar: kabuk (kendi banner'ı alt navigasyonun
    // üstünde), kamera oturumları (kullanıcı ekrana dokunamaz, design-system §1)
    // ve sohbet (yazma alanının dibinde yanlışlıkla tıklama). Klavye açıkken de
    // gizli: form alanına bitişik reklam AdMob'da "yanlışlıkla tıklama" ihlali.
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    // Geçiş reklamı: bir ALT SAYFADAN ana kabuğa dönüş doğal bir mola (sıklık
    // sınırı `Ads.onPageTransition`'da). Kamera/kurulum/giriş dönüşleri sayılmaz.
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    val previousRoute = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    LaunchedEffect(currentRoute) {
        if (currentRoute == Routes.FEED && previousRoute.value in INTERSTITIAL_EXIT_ROUTES) Ads.onPageTransition(activity)
        previousRoute.value = currentRoute
    }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showBanner = currentRoute != null && currentRoute !in NO_BANNER_ROUTES && !imeVisible &&
        Ads.canRequestAds && !Ads.plusActive

    Column(modifier.fillMaxSize()) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        // Banner varken sistem çubuğu boşluğunu banner üstleniyor; ekranlar
        // kendi `navigationBarsPadding`'iyle çift boşluk bırakmasın.
        modifier = Modifier.weight(1f).then(
            if (showBanner) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier,
        ),
    ) {
        // Grafigin koku (oturum yoksa). Login ve Register buradan aciliyor, bu
        // yuzden o ekranlarda geri tusu artik uygulamadan CIKMIYOR — Welcome'a
        // donuyor.
        composable(Routes.SESSION_EXPIRED) {
            HacimTheme {
                // Karsilama altta kalsin: girisin geri tusu uygulamadan cikmasin.
                SessionExpiredContent(onLogin = {
                    navController.toWelcome()
                    navController.navigate(Routes.LOGIN)
                })
            }
        }

        composable(Routes.WELCOME) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(Routes.LOGIN) },
                onRegisterClick = { navController.navigate(Routes.REGISTER) },
                onTryClick = { navController.navigate(Routes.GUEST_PICK) },
            )
        }

        composable(Routes.GUEST_PICK) {
            com.bitirmeprojesi.trainerasistantmobile.ui.workout.GuestExercisePickScreen(
                onPick = { id -> navController.navigate(Routes.guestSetup(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.GUEST_SETUP,
            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
        ) { entry ->
            val exerciseId = entry.arguments?.getString("exerciseId") ?: WorkoutRecord.PUSH_UP
            com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutSetupScreen(
                exerciseId = exerciseId,
                onProceed = {
                    navController.navigate(Routes.guestSession(exerciseId)) {
                        popUpTo(Routes.GUEST_SETUP) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.GUEST_SESSION,
            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
        ) { entry ->
            WorkoutScreen(
                exerciseId = entry.arguments?.getString("exerciseId") ?: WorkoutRecord.PUSH_UP,
                onBack = { navController.popBackStack(Routes.WELCOME, inclusive = false) },
                onPlanCompleted = {},
                onGuestSignUp = {
                    navController.navigate(Routes.REGISTER) { popUpTo(Routes.WELCOME) }
                },
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = { navController.toGate() },
                onRegisterClick = {
                    navController.navigate(Routes.REGISTER) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                },
                onForgotPasswordClick = { navController.navigate(Routes.FORGOT_PASSWORD) },
                onNeedsVerification = { email ->
                    navController.navigate(Routes.otp(email, OtpPurpose.EMAIL_VERIFY))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onRegistered = { email ->
                    navController.navigate(Routes.otp(email, OtpPurpose.EMAIL_VERIFY))
                },
                // "Already have an account? Login Now" — Welcome'a kadar geri
                // sarip Login'i aciyor. Duz `navigate` olsaydi kullanici
                // Login↔Register arasinda gidip geldikce yigin buyur ve geri
                // tusu ayni iki ekrani tekrar tekrar gosterirdi.
                onLoginClick = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.OTP,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType },
                navArgument("purpose") { type = NavType.StringType },
            ),
        ) { entry ->
            val email = Uri.decode(entry.arguments?.getString("email").orEmpty())
            val purpose = OtpPurpose.valueOf(
                entry.arguments?.getString("purpose") ?: OtpPurpose.EMAIL_VERIFY.name,
            )

            OtpScreen(
                email = email,
                purpose = purpose,
                onDone = { code ->
                    when (purpose) {
                        // Kod dogrulandi ve token alindi → dogrudan uygulamaya.
                        OtpPurpose.EMAIL_VERIFY -> navController.toGate()
                        // Kod yalnizca tasiniyor, dogrulamayi sonraki ekran yapacak.
                        OtpPurpose.PASSWORD_RESET ->
                            navController.navigate(Routes.resetPassword(email, code))
                    }
                },
                onBack = { navController.popBackStack() },
                // Bkz. RegisterScreen.onLoginClick — ayni "Welcome'a kadar geri
                // sar, Login'i ac" deseni: kod ekraninda tikanan (aslinda zaten
                // hesabi olan) kullaniciya cikis yolu.
                onLoginClick = {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.WELCOME)
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onCodeSent = { email ->
                    navController.navigate(Routes.otp(email, OtpPurpose.PASSWORD_RESET))
                },
                onLoginClick = { navController.popBackStack(Routes.LOGIN, inclusive = false) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.RESET_PASSWORD,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType },
                navArgument("code") { type = NavType.StringType },
            ),
        ) { entry ->
            ResetPasswordScreen(
                email = Uri.decode(entry.arguments?.getString("email").orEmpty()),
                code = entry.arguments?.getString("code").orEmpty(),
                // Sifirlama da oturum aciyor (auth-service token cifti donuyor),
                // yeniden giris istemeye gerek yok.
                onCompleted = { navController.toGate() },
                onCodeRejected = {
                    navController.popBackStack(Routes.FORGOT_PASSWORD, inclusive = false)
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.GATE) {
            AuthGateScreen(
                onNeedsOnboarding = {
                    navController.navigate(Routes.ONBOARDING_GRAPH) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onReady = { navController.toFeed() },
            )
        }

        // --- Kisisellestirme akisi ---
        //
        // IC ICE GRAFIK (`navigation { }`) KULLANILIYOR cunku dort ekran TEK
        // `OnboardingViewModel`'i paylasmak zorunda: kilo 1. adimda, boy 2.
        // adimda giriliyor ve sunucuya TEK `PUT` ile birlikte yaziliyorlar.
        // `hiltViewModel()` varsayilan olarak EKRAN BASINA ayri ornek uretir;
        // ust rotanin `NavBackStackEntry`'sine baglanmak, ornegi akis boyunca
        // ortak tutmanin standart yolu.
        navigation(
            route = Routes.ONBOARDING_GRAPH,
            startDestination = Routes.ONBOARDING_SPLASH,
        ) {
            composable(Routes.ONBOARDING_SPLASH) {
                OnboardingSplashScreen(
                    onStart = { navController.navigate(Routes.ONBOARDING_SEX) },
                )
            }

            composable(Routes.ONBOARDING_SEX) { entry ->
                SexStep(
                    viewModel = entry.sharedOnboardingViewModel(navController),
                    onNext = { navController.navigate(Routes.ONBOARDING_WEIGHT) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.ONBOARDING_WEIGHT) { entry ->
                WeightStep(
                    viewModel = entry.sharedOnboardingViewModel(navController),
                    onNext = { navController.navigate(Routes.ONBOARDING_HEIGHT) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.ONBOARDING_HEIGHT) { entry ->
                HeightStep(
                    viewModel = entry.sharedOnboardingViewModel(navController),
                    onNext = { navController.navigate(Routes.ONBOARDING_AGE) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.ONBOARDING_AGE) { entry ->
                AgeStep(
                    viewModel = entry.sharedOnboardingViewModel(navController),
                    onNext = { navController.navigate(Routes.ONBOARDING_GOAL) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable(Routes.ONBOARDING_GOAL) { entry ->
                val viewModel = entry.sharedOnboardingViewModel(navController)
                GoalStep(
                    viewModel = viewModel,
                    onFinish = viewModel::finish,
                    onBack = { navController.popBackStack() },
                    // Profil yazildi; akis bitti ve geri donulemez olmali.
                    onCompleted = { navController.toFeed() },
                )
            }
        }

        // Sekmeli ana kabuk — bes sekme kendi icinde.
        //
        // KABUGUN UZERINE ARTIK HICBIR SEY CIZILMIYOR. Onceki halde burada bir
        // `Box` katmani ve icinde "Antrenman gecmisi" dugmesi vardi; kabuğun
        // ustunde durdugu icin BES sekmenin hepsinde gorunuyordu. Gecmis bir
        // antrenman islevi ve artik Antrenmanlar sekmesinin icinde.
        //
        // Egzersiz secimi de ayri bir rota DEGIL: Antrenmanlar sekmesinin kendisi.
        // Ayri tutuldugunda ayni egzersiz listesi iki ekranda duruyordu.
        composable(Routes.FEED) {
            MainShell(
                onStartWorkout = { id ->
                    // Doğrudan kurulum: form rehberi araya girmiyor (sahip geri
                    // bildirimi — bir ek dokunuş, tekrar eden kullanıcı için gereksiz).
                    navController.navigate(Routes.workoutSetup(id))
                },
                onOpenHistory = { navController.navigate(Routes.WORKOUT_HISTORY) },
                onLoggedOut = { navController.toWelcome() },
                onOpenErrorDistribution = { navController.navigate(Routes.ERROR_DISTRIBUTION) },
                onOpenBadges = { navController.navigate(Routes.BADGES) },
                onOpenCalibration = { navController.navigate(Routes.CALIBRATION) },
                onOpenMeasurements = { navController.navigate(Routes.MEASUREMENTS) },
                onOpenTemplates = { navController.navigate(Routes.PROGRAM_TEMPLATES) },
                onOpenChallenges = { navController.navigate(Routes.THIRTY_DAY) },
                onOpenChatList = { navController.navigate(Routes.CHAT_LIST) },
                onOpenChat = { conversationId, peerUserId, peerDisplayName ->
                    navController.navigate(Routes.chat(conversationId, peerUserId, peerDisplayName))
                },
                onOpenLiveWorkout = { sessionId, peerUserId, exerciseId ->
                    navController.navigate(Routes.liveWorkoutSession(exerciseId, sessionId, peerUserId))
                },
            )
        }

        composable(
            route = Routes.LIVE_WORKOUT_SESSION,
            arguments = listOf(
                navArgument("exerciseId") { type = NavType.StringType },
                navArgument("sessionId") { type = NavType.StringType },
                navArgument("peerUserId") { type = NavType.StringType },
            ),
        ) { entry ->
            WorkoutScreen(
                exerciseId = Uri.decode(entry.arguments?.getString("exerciseId").orEmpty()),
                onBack = { navController.popBackStack() },
                onPlanCompleted = { reps ->
                    navController.navigate(Routes.success(reps)) {
                        popUpTo(Routes.LIVE_WORKOUT_SESSION) { inclusive = true }
                    }
                },
                liveSessionId = Uri.decode(entry.arguments?.getString("sessionId").orEmpty()),
                livePeerUserId = Uri.decode(entry.arguments?.getString("peerUserId").orEmpty()),
            )
        }

        composable(Routes.THIRTY_DAY) {
            com.bitirmeprojesi.trainerasistantmobile.ui.challenges.ThirtyDayChallengesScreen(
                onBack = { navController.popBackStack() },
                onStartWorkout = { id -> navController.navigate(Routes.workoutSetup(id)) },
            )
        }

        composable(Routes.CHAT_LIST) {
            com.bitirmeprojesi.trainerasistantmobile.ui.chat.ConversationListScreen(
                onOpenConversation = { conversationId, peerUserId, peerDisplayName, _ ->
                    navController.navigate(Routes.chat(conversationId, peerUserId, peerDisplayName))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.CHAT,
            arguments = listOf(
                navArgument("conversationId") { type = NavType.StringType },
                navArgument("peerUserId") { type = NavType.StringType },
                navArgument("peerDisplayName") { type = NavType.StringType },
            ),
        ) { entry ->
            com.bitirmeprojesi.trainerasistantmobile.ui.chat.ChatScreen(
                conversationId = Uri.decode(entry.arguments?.getString("conversationId").orEmpty()),
                peerUserId = Uri.decode(entry.arguments?.getString("peerUserId").orEmpty()),
                peerDisplayName = Uri.decode(entry.arguments?.getString("peerDisplayName").orEmpty()),
                onBack = { navController.popBackStack() },
                onOpenLiveWorkout = { sessionId, peerUserId, exerciseId ->
                    navController.navigate(Routes.liveWorkoutSession(exerciseId, sessionId, peerUserId))
                },
            )
        }

        composable(Routes.ERROR_DISTRIBUTION) {
            com.bitirmeprojesi.trainerasistantmobile.ui.stats.ErrorDistributionScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.BADGES) {
            com.bitirmeprojesi.trainerasistantmobile.ui.stats.BadgesScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.CALIBRATION) {
            com.bitirmeprojesi.trainerasistantmobile.ui.settings.CalibrationScreen(
                onBack = { navController.popBackStack() },
                onStartWorkout = { id -> navController.navigate(Routes.workoutSession(id)) },
            )
        }

        composable(Routes.MEASUREMENTS) {
            com.bitirmeprojesi.trainerasistantmobile.ui.settings.MeasurementsScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.PROGRAM_TEMPLATES) {
            com.bitirmeprojesi.trainerasistantmobile.ui.workout.ProgramTemplatesScreen(
                onBack = { navController.popBackStack() },
                onApplied = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.FORM_GUIDE,
            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
        ) { entry ->
            val exerciseId = entry.arguments?.getString("exerciseId").orEmpty()
            com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme {
                com.bitirmeprojesi.trainerasistantmobile.ui.workout.FormGuideScreen(
                    exerciseId = exerciseId,
                    onProceed = {
                        navController.navigate(Routes.workoutSetup(exerciseId)) {
                            popUpTo(Routes.FORM_GUIDE) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }

        composable(
            route = Routes.WORKOUT_SETUP,
            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
        ) { entry ->
            val exerciseId = entry.arguments?.getString("exerciseId").orEmpty()
            com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutSetupScreen(
                exerciseId = exerciseId,
                onProceed = {
                    navController.navigate(Routes.workoutSession(exerciseId)) {
                        popUpTo(Routes.WORKOUT_SETUP) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.WORKOUT_SESSION,
            arguments = listOf(navArgument("exerciseId") { type = NavType.StringType }),
        ) { entry ->
            WorkoutScreen(
                exerciseId = entry.arguments?.getString("exerciseId").orEmpty(),
                onBack = { navController.popBackStack() },
                onPlanCompleted = { reps ->
                    // Kutlama ekrani antrenman oturumunun YERINE geciyor:
                    // geri tusu bitirilmis bir antrenmanin kamerasina
                    // donmemeli.
                    navController.navigate(Routes.success(reps)) {
                        popUpTo(Routes.WORKOUT_SESSION) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.SUCCESS,
            arguments = listOf(navArgument("totalReps") { type = NavType.IntType }),
        ) { entry ->
            SuccessScreen(
                totalReps = entry.arguments?.getInt("totalReps") ?: 0,
                // Kabuğa donuluyor; kutlama ekrani da yiginda kalmiyor.
                onContinue = {
                    navController.popBackStack(Routes.FEED, inclusive = false)
                },
            )
        }

        composable(Routes.WORKOUT_HISTORY) {
            WorkoutHistoryScreen(
                onOpenWorkout = { id -> navController.navigate(Routes.workoutDetail(id)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.WORKOUT_DETAIL,
            arguments = listOf(navArgument("workoutId") { type = NavType.StringType }),
        ) { entry ->
            WorkoutDetailScreen(
                workoutId = entry.arguments?.getString("workoutId").orEmpty(),
                onBack = { navController.popBackStack() },
            )
        }
    }
    if (showBanner) BannerAd(Modifier.navigationBarsPadding())
    }
}

/** Buradan kabuğa dönüş geçiş reklamı fırsatı sayılır (içerik sayfaları). */
private val INTERSTITIAL_EXIT_ROUTES = setOf(
    Routes.THIRTY_DAY,
    Routes.CHAT_LIST,
    Routes.ERROR_DISTRIBUTION,
    Routes.BADGES,
    Routes.PROGRAM_TEMPLATES,
    Routes.WORKOUT_HISTORY,
    Routes.WORKOUT_DETAIL,
    Routes.MEASUREMENTS,
)

/** Global banner'ın GÖSTERİLMEDİĞİ rotalar — gerekçe `AppNavigation`'daki not. */
private val NO_BANNER_ROUTES = setOf(
    Routes.FEED,
    Routes.WORKOUT_SESSION,
    Routes.LIVE_WORKOUT_SESSION,
    Routes.GUEST_SESSION,
    Routes.CHAT,
)

/**
 * Onboarding akisinin ortak ViewModel'i.
 *
 * `hiltViewModel()` normalde cagirildigi ekranin yasam dongusune baglanir ve her
 * adim KENDI ornegini alir — o durumda 1. adimda girilen kilo, 3. adimda
 * kaydedilirken elde olmazdi. Ust rotanin `NavBackStackEntry`'sini sahip olarak
 * vermek, ornegi akis boyunca tek tutuyor ve akis bitince (grafik yigindan
 * dusunce) temizliyor.
 */
@Composable
private fun NavBackStackEntry.sharedOnboardingViewModel(
    navController: NavHostController,
): OnboardingViewModel {
    val parentEntry = remember(this) {
        navController.getBackStackEntry(Routes.ONBOARDING_GRAPH)
    }
    return hiltViewModel(parentEntry)
}

/**
 * Kimlik dogrulandiktan sonra KAPIYA gecis.
 *
 * Dogrudan Feed'e gitmiyoruz: kullanicinin profilini doldurup doldurmadigi
 * heniz bilinmiyor. Kapi o sorguyu yapip yolu secer.
 *
 * `popUpTo(0)` ile tum gecmis siliniyor — giris yapmis kullanici geri tusuyla
 * giris ekranina donememeli.
 */
private fun NavHostController.toGate() {
    navigate(Routes.GATE) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Giris sonrasi Feed'e gecis.
 *
 * `popUpTo(0)` ile TUM gecmis siliniyor: kullanici giris yaptiktan sonra geri
 * tusuna basip giris ekranina donememeli — o ekranda artik bir isi yok ve
 * "cikis yaptim mi?" sorusunu dogurur.
 */
private fun NavHostController.toFeed() {
    navigate(Routes.FEED) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Cikis sonrasi karsilama ekranina donus.
 *
 * `popUpTo(0)` ile TUM gecmis siliniyor: cikis yapan kullanici geri tusuyla
 * ana ekrana donememeli. Token'lar zaten silinmis olurdu, yani donse de bos bir
 * ekran ve 401 hatalari gorurdu — geri yiginini birakmak o ekrani ERISILEBILIR
 * gosterip yalnizca kirik hissettirirdi.
 */
private fun NavHostController.toWelcome() {
    navigate(Routes.WELCOME) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}
