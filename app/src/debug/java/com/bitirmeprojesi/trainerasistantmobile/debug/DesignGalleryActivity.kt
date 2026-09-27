package com.bitirmeprojesi.trainerasistantmobile.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bitirmeprojesi.trainerasistant.core.workout.WorkoutRecord
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.ForgotPasswordContent
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.LoginContent
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.EmailLinkContent
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.OtpPurpose
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.RegisterContent
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.ResetPasswordContent
import com.bitirmeprojesi.trainerasistantmobile.ui.auth.WelcomeScreen
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDay
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanDayMark
import com.bitirmeprojesi.trainerasistantmobile.data.repository.PlanItem
import com.bitirmeprojesi.trainerasistantmobile.ui.schedule.ScheduleContent
import com.bitirmeprojesi.trainerasistantmobile.ui.schedule.ScheduleUi
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBottomNav
import com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimTab
import com.bitirmeprojesi.trainerasistantmobile.ui.home.HomeContent
import com.bitirmeprojesi.trainerasistantmobile.ui.home.HomeUi
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.AgeStepContent
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.GoalStepContent
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.MeasureStepContent
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.OnboardingSplashScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.SexStepContent
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.HacimTheme
import java.time.LocalDate
import java.time.LocalTime
import com.bitirmeprojesi.trainerasistantmobile.camera.CameraPermissionContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.ExerciseRowUi
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutSetupContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.FormGuideScreen
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutsContent
import com.bitirmeprojesi.trainerasistantmobile.ui.workout.WorkoutsUi

/**
 * YALNIZCA debug derlemesi: Hacim ekranlarını Figma'daki örnek verilerle doğrudan açar;
 * Figma ↔ Compose görsel karşılaştırması için. Giriş/ağ gerektirmez.
 *
 *   adb shell am start -n com.bitirmeprojesi.trainerasistantmobile/.debug.DesignGalleryActivity --es screen <ad>
 *
 * Ekran adları [SCREENS] içinde; her birinin karşılığı olan Figma düğümü yorumda.
 * Release APK'ya girmez (src/debug).
 */
class DesignGalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = intent.getStringExtra("screen").orEmpty()
        val dark = intent.getBooleanExtra("dark", false)
        setContent {
            HacimTheme(darkTheme = dark) {
                val content = SCREENS[screen] ?: EXTRA_SCREENS[screen] ?: GROUP_SCREENS.firstNotNullOfOrNull { it[screen] }
                if (content != null) content()
                else Box(Modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas)) { Text("Bilinmeyen ekran: $screen\n${SCREENS.keys.joinToString()}") }
            }
        }
    }
}

private val noop: () -> Unit = {}
private val noopS: (String) -> Unit = {}

val SCREENS: Map<String, @Composable () -> Unit> = linkedMapOf(
    // 08 — Antrenman
    "form_guide_squat" to { FormGuideScreen(WorkoutRecord.SQUAT, onProceed = noop, onBack = noop) },      // 74:542
    "form_guide_pushup" to { FormGuideScreen(WorkoutRecord.PUSH_UP, onProceed = noop, onBack = noop) },   // 74:592
    // 04 — Auth
    "auth_welcome" to { WelcomeScreen(onLoginClick = noop, onRegisterClick = noop) },                      // 27:2
    "auth_login" to {                                                                                      // 27:53
        LoginContent("deniz@", noopS, "", noopS, loading = false, error = null, onSubmit = noop, onForgot = noop, onRegister = noop, onBack = noop)
    },
    "auth_login_error" to {                                                                                // 27:117
        LoginContent("deniz@ornek.com", noopS, "wrongpass", noopS, loading = false, error = "E-posta ya da şifre hatalı", onSubmit = noop, onForgot = noop, onRegister = noop, onBack = noop)
    },
    "auth_register" to {                                                                                   // 27:194
        RegisterContent("deniz@ornek.com", noopS, "sifre12345", noopS, "sifr", noopS, loading = false, error = null, onSubmit = noop, onLogin = noop, onBack = noop)
    },
    "auth_otp" to {                                                                                        // 27:256
        EmailLinkContent("deniz@ornek.com", OtpPurpose.EMAIL_VERIFY, loading = false, error = null, info = null, onConfirm = noop, onResend = noop, onLogin = noop, onBack = noop)
    },
    "auth_forgot" to {                                                                                     // 27:295
        ForgotPasswordContent("deniz@ornek.com", noopS, loading = true, error = null, onSubmit = noop, onLogin = noop, onBack = noop)
    },
    "auth_reset" to {                                                                                      // 27:330
        ResetPasswordContent("sifre12345", noopS, "sifre1234", noopS, loading = false, error = "Şifreler eşleşmiyor.", onSubmit = noop, onBack = noop)
    },
    // 05 — Onboarding
    "onb_intro" to { OnboardingSplashScreen(onStart = noop) },                                               // 28:2
    "onb_sex" to { SexStepContent(Sex.FEMALE, {}, noop, noop) },                                             // 28:32
    "onb_weight" to { MeasureStepContent(2, "Kilon kaç?", 72, {}, 20..350, "kg" to "lb", true, {}, noop, noop) },   // 28:69
    "onb_height" to { MeasureStepContent(3, "Boyun kaç?", 178, {}, 80..260, "cm" to "inç", true, {}, noop, noop) }, // 28:149
    "onb_age" to { AgeStepContent(25, {}, noop, noop) },                                                     // 28:229
    "onb_goal" to { GoalStepContent(FitnessGoal.MUSCLE_GAIN, {}, loading = false, error = null, onFinish = noop, onBack = noop) }, // 28:260
    "onb_goal_none" to { GoalStepContent(null, {}, loading = false, error = null, onFinish = noop, onBack = noop) },               // 28:304
    // 06 — Bugün
    "home_normal" to { HomeGallery(homeSample()) },                                                          // 30:2
    "home_loading" to { HomeGallery(homeSample().copy(loading = true)) },                                    // 30:230
    "home_empty" to { HomeGallery(homeSample().copy(plan = emptyList(), weekReps = 0, streakDays = 0, todayReps = 0)) }, // 30:297
    "home_error" to { HomeGallery(homeSample().copy(error = "timeout")) },                                   // 30:474
    // 07 — Program
    "prog_today" to {                                                                                       // 33:2
        ProgramGallery(scheduleSample(PROG_TODAY, PlanDay(PROG_TODAY, listOf(
            PlanItem("1", WorkoutRecord.PUSH_UP, 45, 45, LocalTime.of(7, 30), true),
            PlanItem("2", WorkoutRecord.SQUAT, 60, 0, LocalTime.of(19, 0), false)), completed = false)))
    },
    "prog_completed" to {                                                                                   // 33:130
        val d = LocalDate.of(2026, 9, 25)
        ProgramGallery(scheduleSample(d, PlanDay(d, listOf(
            PlanItem("1", WorkoutRecord.SIT_UP, 40, 40, LocalTime.of(8, 0), true),
            PlanItem("2", WorkoutRecord.SQUAT, 60, 62, LocalTime.of(18, 30), true)), completed = true)))
    },
    "prog_missed" to {                                                                                      // 33:229
        val d = LocalDate.of(2026, 9, 24)
        ProgramGallery(scheduleSample(d, PlanDay(d, listOf(PlanItem("1", WorkoutRecord.BENCH_PRESS, 32, 0, LocalTime.of(19, 0), false)), completed = false)))
    },
    "prog_empty" to { val d = LocalDate.of(2026, 9, 28); ProgramGallery(scheduleSample(d, PlanDay(d, emptyList(), false))) }, // 33:309
    "prog_loading" to { ProgramGallery(scheduleSample(PROG_TODAY, null)) },                                 // 33:416
    // 08 — Antrenman
    "workout_tab" to {                                                                                      // 35:2
        val ex = listOf(
            WorkoutRowSample(WorkoutRecord.PUSH_UP, "Şınav", false, "Son: 45 tekrar · %94 temiz"),
            WorkoutRowSample(WorkoutRecord.SIT_UP, "Mekik", false, "Son: 40 tekrar · %88 temiz"),
            WorkoutRowSample(WorkoutRecord.SQUAT, "Squat", false, "Son: 62 tekrar · %91 temiz"),
            WorkoutRowSample(WorkoutRecord.BENCH_PRESS, "Bench press", true, null),
            WorkoutRowSample(WorkoutRecord.DEADLIFT, "Deadlift", true, null),
        )
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas)) {
            androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { WorkoutsContent(WorkoutsUi(45, 80, ex), {}, noop, noop) }
            HacimBottomNav(HacimTab.Workout, {}, socialBadge = true)
        }
    },
)

private val EXTRA_SCREENS: Map<String, @Composable () -> Unit> = mapOf(
    "home_offline" to { HomeGallery(homeSample().copy(offline = true)) },                                        // 30:375
    "home_invite" to {                                                                                            // 30:132
        androidx.compose.foundation.layout.Box {
            HomeGallery(homeSample())
            com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBanner(
                com.bitirmeprojesi.trainerasistantmobile.ui.hacim.HacimBannerType.CoWorkoutInvite, "Mert canlı antrenmanda", "Şınav · seni bekliyor",
                modifier = Modifier.androidxStatusPad(), actionLabel = "Katıl", onAction = noop, onClose = noop,
            )
        }
    },
    "home_goal_sheet" to { HomeGallery(homeSample()); com.bitirmeprojesi.trainerasistantmobile.ui.dashboard.DailyGoalDialog(80, {}, noop) }, // 30:542
    "prog_plan_editor" to {                                                                                       // 33:499
        ProgramGallery(scheduleSample(PROG_TODAY, PlanDay(PROG_TODAY, homeSample().plan!!, false)))
        com.bitirmeprojesi.trainerasistantmobile.ui.plan.PlanEditorDialog(homeSample().plan!!.take(1), false, {}, noop)
    },
    "prog_templates" to { TabGallery(HacimTab.Program) { com.bitirmeprojesi.trainerasistantmobile.ui.workout.ProgramTemplatesContent(null, null, {}, noop) } }, // 33:608
    "prog_template_apply" to { TabGallery(HacimTab.Program) { com.bitirmeprojesi.trainerasistantmobile.ui.workout.ProgramTemplatesContent(null, null, {}, noop, initiallyConfirming = "beginner") } }, // 33:696
    "home_water_sheet" to {                                                                                  // 30:575
        HomeGallery(homeSample())
        com.bitirmeprojesi.trainerasistantmobile.ui.home.WaterSheet(1200, false, {}, {}, {})
    },
    "home_sleep_sheet" to {                                                                                  // 30:605
        HomeGallery(homeSample())
        com.bitirmeprojesi.trainerasistantmobile.ui.home.SleepSheet(400, 415, false, {}, {})
    },
    "workout_setup_squat" to { WorkoutSetupContent("Squat", com.bitirmeprojesi.trainerasistantmobile.R.drawable.setup_squat, null, noop, noop) }, // 35:156
    "camera_permission" to { CameraPermissionContent(denied = false, onPrimary = noop, onSecondary = noop) },                                    // 35:231
    "camera_denied" to { CameraPermissionContent(denied = true, onPrimary = noop, onSecondary = noop) },                                        // 35:263
)

@Suppress("FunctionName")
private fun WorkoutRowSample(id: String, title: String, equipment: Boolean, last: String?) = ExerciseRowUi(
    id, title, equipment,
    when (id) { WorkoutRecord.BENCH_PRESS -> "Yan görüş · barbell + bench"; WorkoutRecord.DEADLIFT -> "Yan görüş · barbell"; else -> "Yan görüş · ekipman yok" },
    last,
)

private val PROG_TODAY = LocalDate.of(2026, 9, 26)
private fun scheduleSample(selected: LocalDate, day: PlanDay?) = ScheduleUi(
    today = PROG_TODAY, selected = selected, weekStart = LocalDate.of(2026, 9, 21),
    marks = mapOf(
        LocalDate.of(2026, 9, 22) to PlanDayMark(LocalDate.of(2026, 9, 22), 1, 1, true),
        LocalDate.of(2026, 9, 23) to PlanDayMark(LocalDate.of(2026, 9, 23), 1, 1, true),
        LocalDate.of(2026, 9, 24) to PlanDayMark(LocalDate.of(2026, 9, 24), 1, 0, false),
        LocalDate.of(2026, 9, 25) to PlanDayMark(LocalDate.of(2026, 9, 25), 2, 2, true),
        LocalDate.of(2026, 9, 26) to PlanDayMark(LocalDate.of(2026, 9, 26), 2, 1, false),
        LocalDate.of(2026, 9, 27) to PlanDayMark(LocalDate.of(2026, 9, 27), 1, 0, false),
    ),
    day = day, error = null,
)

@Composable
private fun ProgramGallery(ui: ScheduleUi) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas)) {
        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { ScheduleContent(ui, {}, {}, noop, noop) }
        HacimBottomNav(HacimTab.Program, {}, socialBadge = true)
    }
}

private fun homeSample() = HomeUi(
    date = LocalDate.of(2026, 9, 25), greetingName = "Deniz", initials = "DK", todayReps = 45, goalReps = 80,
    plan = listOf(
        PlanItem("1", WorkoutRecord.PUSH_UP, targetReps = 45, doneReps = 45, scheduledTime = LocalTime.of(7, 30), completed = true),
        PlanItem("2", WorkoutRecord.SQUAT, targetReps = 60, doneReps = 0, scheduledTime = LocalTime.of(19, 0), completed = false),
    ),
    weekReps = 142, streakDays = 4, loading = false, error = null,
    previousWeekReps = 124, bestStreak = 9, waterMl = 1200, sleepMinutes = 400,
)

@Composable
private fun HomeGallery(ui: HomeUi) {
    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(HacimTheme.colors.bgCanvas)) {
        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) { HomeContent(ui, noop, noop, noop, noop, noop, noop) }
        HacimBottomNav(HacimTab.Today, {}, socialBadge = true)
    }
}

private fun Modifier.androidxStatusPad() = this.statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp)
