package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistant.core.health.UnitSystem
import com.bitirmeprojesi.trainerasistantmobile.R
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.AgeWheel
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.ChoiceCard
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.GenderCard
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.SkipAnswerRow
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingScaffold
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingSubtitle
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.RulerPicker
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.SegmentedToggle
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingColors
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.OnboardingText
import com.bitirmeprojesi.trainerasistantmobile.ui.theme.Quicksand

/**
 * Kisisellestirme adimlari.
 *
 * FIGMA'DAKI DORT EKRAN + BIR TANE DAHA:
 *   Step1 (1:291) kilo · Step2 (1:374) boy · step3 (1:504) yas · Step4 (1:456) hedef
 *   + cinsiyet adimi — tasarimda karsiligi yok, Step4'un kart dilinde kuruldu.
 *
 * CINSIYET NEDEN ILK ADIM:
 * Tasarimda "Start Now" butonu Step4'te (hedef) ve akisin son adimi orasi.
 * Cinsiyeti sona koymak, tasarimin bitis ekranini ortadan kaldirirdi. Basa
 * koymak hem o yapiyi koruyor hem de en genel sorudan en ozele dogru bir sira
 * kuruyor.
 */
const val ONBOARDING_TOTAL_STEPS = 5

/**
 * 1. adim — cinsiyet.
 *
 * Fotografli kartlar ([GenderCard]). Once duz metinli [ChoiceCard] kullaniliyordu
 * ("tasarimda yok" notuyla); akisin ILK sorusu oldugu ve sonraki adimlarin
 * (yas tekerlegi, cetvel) zengin diliyle celistigi icin degistirildi.
 *
 * "Belirtmek istemiyorum" KART DEGIL, altta ayri bir satir: uc esit kart, bu
 * secenegi digerleriyle ayni agirlikta gosterirdi. Oysa o bir cevap degil,
 * cevaplamaktan kacinma — ve boyle olmasi bilincli, cunku `UNSPECIFIED` ile
 * hic secmemek sunucuda FARKLI seyler.
 */
@Composable
fun SexStep(
    viewModel: OnboardingViewModel,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingScaffold(
        currentStep = 0,
        totalSteps = ONBOARDING_TOTAL_STEPS,
        onNext = onNext,
        onBack = onBack,
        nextLabel = "Next",
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            OnboardingTitle("What is your\ngender?")

            Spacer(Modifier.height(15.dp))
            OnboardingSubtitle(
                "Bu bilgi antrenman özetlerini kişiselleştirmek için kullanılır.",
            )

            Spacer(Modifier.height(32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                GenderCard(
                    label = "Kadın",
                    symbol = "♀",
                    photo = R.drawable.gender_female,
                    selected = viewModel.sex == Sex.FEMALE,
                    onClick = { viewModel.onSexChange(Sex.FEMALE) },
                )
                GenderCard(
                    label = "Erkek",
                    symbol = "♂",
                    photo = R.drawable.gender_male,
                    selected = viewModel.sex == Sex.MALE,
                    onClick = { viewModel.onSexChange(Sex.MALE) },
                )
            }

            Spacer(Modifier.height(20.dp))
            // `UNSPECIFIED` ile hic secmemek FARKLI seyler: ilki "soruldu,
            // paylasmak istemedim", ikincisi "henuz sorulmadi". Sunucu ikisini
            // ayri sakliyor, o yuzden bu satir gercek bir cevap gonderiyor.
            SkipAnswerRow(
                text = "Belirtmek istemiyorum",
                selected = viewModel.sex == Sex.UNSPECIFIED,
                onClick = { viewModel.onSexChange(Sex.UNSPECIFIED) },
            )
        }
    }
}

/**
 * 2. adim — kilo. Figma node 1:291.
 *
 * Cetvel TAM SAYI ile calisiyor; gosterilen deger secili birime gore donusuyor,
 * saklanan deger her zaman kg (bkz. [OnboardingViewModel]).
 */
@Composable
fun WeightStep(
    viewModel: OnboardingViewModel,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingScaffold(
        currentStep = 1,
        totalSteps = ONBOARDING_TOTAL_STEPS,
        onNext = onNext,
        onBack = onBack,
        nextLabel = "Next",
        modifier = modifier,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OnboardingTitle("What is your\nweight?")

            Spacer(Modifier.height(40.dp))
            SegmentedToggle(
                options = listOf(UnitSystem.IMPERIAL, UnitSystem.METRIC),
                selected = viewModel.unitSystem,
                onSelect = viewModel::onUnitSystemChange,
                label = { if (it == UnitSystem.METRIC) "kg" else "lb" },
            )

            Spacer(Modifier.height(40.dp))
            RulerPicker(
                value = viewModel.displayedWeight,
                onValueChange = viewModel::onWeightChange,
                range = viewModel.weightRange,
                unitLabel = viewModel.weightUnitLabel,
            )
        }
    }
}

/**
 * 3. adim — boy. Figma node 1:374.
 *
 * Step1 ile AYNI yapida; tasarimda da oyle. Ayni bilesenler farkli veriyle
 * kullaniliyor, ekran kopyalanmiyor.
 */
@Composable
fun HeightStep(
    viewModel: OnboardingViewModel,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingScaffold(
        currentStep = 2,
        totalSteps = ONBOARDING_TOTAL_STEPS,
        onNext = onNext,
        onBack = onBack,
        nextLabel = "Next",
        modifier = modifier,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            OnboardingTitle("What is your\nheight?")

            Spacer(Modifier.height(40.dp))
            SegmentedToggle(
                options = listOf(UnitSystem.IMPERIAL, UnitSystem.METRIC),
                selected = viewModel.unitSystem,
                onSelect = viewModel::onUnitSystemChange,
                label = { if (it == UnitSystem.METRIC) "cm" else "inches" },
            )

            Spacer(Modifier.height(40.dp))
            RulerPicker(
                value = viewModel.displayedHeight,
                onValueChange = viewModel::onHeightChange,
                range = viewModel.heightRange,
                unitLabel = viewModel.heightUnitLabel,
            )
        }
    }
}

/**
 * 4. adim — yas. Figma node 1:504 ("step3").
 *
 * BU EKRAN DIGERLERINDEN AYRI CIZILMIS ve farkli bir tipografi kullaniyor:
 * baslik Quicksand Bold 30sp, rakamlar Kurale, secili deger turuncu bir kutuda.
 * Digerlerinde Montserrat Alternates ve sari kart var. Tutarsizlik tasarimda
 * mevcut; oldugu gibi uygulandi.
 */
@Composable
fun AgeStep(
    viewModel: OnboardingViewModel,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OnboardingScaffold(
        currentStep = 3,
        totalSteps = ONBOARDING_TOTAL_STEPS,
        onNext = onNext,
        onBack = onBack,
        nextLabel = "Next",
        modifier = modifier,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "What's your Age?",
                color = OnboardingColors.Tick,
                fontFamily = Quicksand,
                fontWeight = FontWeight.Bold,
                fontSize = OnboardingText.AgeTitleSize,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(20.dp))
            AgeWheel(
                value = viewModel.age,
                onValueChange = viewModel::onAgeChange,
                // Sunucudaki CHECK kisiti ile ayni: 13-120.
                range = 13..120,
            )
        }
    }
}

/**
 * 5. adim — hedef. Figma node 1:456 ("Step4").
 *
 * AKISIN SON ADIMI: butonu "Start Now" ve basildiginda profil sunucuya
 * yaziliyor. Tasarim da bu ekrani bitis olarak kurgulamis.
 */
@Composable
fun GoalStep(
    viewModel: OnboardingViewModel,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(viewModel.completed) {
        if (viewModel.completed) onCompleted()
    }

    OnboardingScaffold(
        currentStep = 4,
        totalSteps = ONBOARDING_TOTAL_STEPS,
        onNext = onFinish,
        onBack = onBack,
        nextLabel = "Start Now",
        // Hedef secilmeden ilerlenemiyor: tasarim bu ekrani "antrenman
        // programini etkiler" diye tanitiyor, bos birakmak o vaadi bozardi.
        nextEnabled = viewModel.goal != null,
        loading = viewModel.loading,
        error = viewModel.error,
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            OnboardingTitle("What do you want to\nacheive?")

            Spacer(Modifier.height(15.dp))
            OnboardingSubtitle(
                "What you are going to select will effect your workout program",
            )

            Spacer(Modifier.height(40.dp))
            Column(verticalArrangement = Arrangement.spacedBy(25.dp)) {
                GOAL_OPTIONS.forEach { (goal, label) ->
                    ChoiceCard(
                        text = label,
                        selected = viewModel.goal == goal,
                        onClick = { viewModel.onGoalChange(goal) },
                    )
                }
            }
        }
    }
}

/**
 * Hedef secenekleri — metinler tasarimdan BIREBIR (node 1:497-1:500),
 * yazim hatasi dahil ("acheive"). Cevrilmediler cunku tasarim Ingilizce;
 * i18n geldiginde bu liste kaynak metin olarak kalir.
 */
private val GOAL_OPTIONS = listOf(
    FitnessGoal.MUSCLE_GAIN to "Strength Training for Muscle Gain",
    FitnessGoal.FAT_LOSS_HIIT to "High-Intensity Interval Training for Fat Loss",
    FitnessGoal.FAT_LOSS_CARDIO to "Cardiovascular Exercise for Fat Loss",
    FitnessGoal.FUNCTIONAL to "Functional Training for Overall Fitness",
)
