package com.bitirmeprojesi.trainerasistantmobile.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bitirmeprojesi.trainerasistant.core.health.FitnessGoal
import com.bitirmeprojesi.trainerasistant.core.health.Sex
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.ChoiceCard
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingCta
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingError
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingScaffold
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.OnboardingTitle
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.RulerPicker
import com.bitirmeprojesi.trainerasistantmobile.ui.onboarding.components.SkipAnswerRow

/**
 * Kisisellestirme adimlari — Nabiz redesign (Figma node 74:8-74:160, sayfa
 * "07 · Redesign — Nabiz"). Onceki (terk edilmis) Ingilizce/acik-tema
 * tasarimin yerini aldi; hepsi artik Turkce ve tek koyu tema (CLAUDE.md §7).
 *
 * CINSIYET NEDEN ILK ADIM: Figma'daki "Onboarding·Cinsiyet" ilerleme
 * gostergesinde 1. nokta aktif — akisin ilk sorusu.
 *
 * BIRIM SECICI (kg/lb, cm/inch) KALDIRILDI: Nabiz tasarimi Kilo/Boy
 * ekranlarinda boyle bir secici GOSTERMIYOR, dogrudan kg/cm. ViewModel'in
 * `unitSystem` alani varsayilan METRIC'te kalir (bkz. `OnboardingViewModel`),
 * bu yuzden `displayedWeight`/`weightUnitLabel` zaten dogru degeri donduruyor
 * — hicbir donusum/state mantigi degismedi, yalnizca degistirme UI'i cizilmiyor.
 */
const val ONBOARDING_TOTAL_STEPS = 5

/** 1. adim — cinsiyet. Figma node 74:8. */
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
        onBack = onBack,
        modifier = modifier,
    ) {
        OnboardingTitle("Cinsiyetin nedir?")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 200.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ChoiceCard(
                text = "Kadın",
                selected = viewModel.sex == Sex.FEMALE,
                onClick = { viewModel.onSexChange(Sex.FEMALE) },
            )
            ChoiceCard(
                text = "Erkek",
                selected = viewModel.sex == Sex.MALE,
                onClick = { viewModel.onSexChange(Sex.MALE) },
            )
            // `UNSPECIFIED` ile hic secmemek FARKLI seyler: ilki "soruldu,
            // paylasmak istemedim", ikincisi "henuz sorulmadi". Sunucu ikisini
            // ayri sakliyor, o yuzden bu satir gercek bir cevap gonderiyor.
            SkipAnswerRow(
                text = "Belirtmek istemiyorum",
                selected = viewModel.sex == Sex.UNSPECIFIED,
                onClick = { viewModel.onSexChange(Sex.UNSPECIFIED) },
            )
        }

        OnboardingCta(
            label = "DEVAM ET",
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/** 2. adim — kilo. Figma node 74:23. */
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
        onBack = onBack,
        modifier = modifier,
    ) {
        OnboardingTitle("Kilon kaç?")

        RulerPicker(
            value = viewModel.displayedWeight,
            onValueChange = viewModel::onWeightChange,
            range = viewModel.weightRange,
            unitLabel = viewModel.weightUnitLabel,
            modifier = Modifier.offset(y = 220.dp),
        )

        OnboardingCta(
            label = "DEVAM ET",
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/** 3. adim — boy. Figma node 74:63 — Step1 (kilo) ile AYNI yapida, farkli veri. */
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
        onBack = onBack,
        modifier = modifier,
    ) {
        OnboardingTitle("Boyun kaç?")

        RulerPicker(
            value = viewModel.displayedHeight,
            onValueChange = viewModel::onHeightChange,
            range = viewModel.heightRange,
            unitLabel = viewModel.heightUnitLabel,
            modifier = Modifier.offset(y = 220.dp),
        )

        OnboardingCta(
            label = "DEVAM ET",
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/**
 * 4. adim — yas. Figma node 74:103.
 *
 * ONCEKI (terk edilmis) tasarimda bu ekran Quicksand/Kurale ile AYRI cizilmis
 * ve bir tekerlek (`AgeWheel`) kullaniyordu. Nabiz'de artik Kilo/Boy ile AYNI
 * cetvel bicimi ve tipografi — tasarimin kendi icindeki eski tutarsizlik
 * ortadan kalkti, `AgeWheel` bu yuzden kaldirildi.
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
        onBack = onBack,
        modifier = modifier,
    ) {
        OnboardingTitle("Yaşın kaç?")

        RulerPicker(
            value = viewModel.age,
            onValueChange = viewModel::onAgeChange,
            // Sunucudaki CHECK kisiti ile ayni: 13-120.
            range = 13..120,
            unitLabel = "yaş",
            modifier = Modifier.offset(y = 220.dp),
        )

        OnboardingCta(
            label = "DEVAM ET",
            onClick = onNext,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/**
 * 5. adim — hedef. Figma node 74:143.
 *
 * AKISIN SON ADIMI: butonu "BAŞLAT" ve basildiginda profil sunucuya
 * yaziliyor.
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
        onBack = onBack,
        modifier = modifier,
    ) {
        OnboardingTitle("Neyi\nhedefliyorsun?")

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 230.dp)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GOAL_OPTIONS.forEach { (goal, label) ->
                ChoiceCard(
                    text = label,
                    selected = viewModel.goal == goal,
                    onClick = { viewModel.onGoalChange(goal) },
                )
            }
        }

        OnboardingError(
            viewModel.error,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp),
        )
        // Hedef secilmeden ilerlenemiyor: tasarim bu ekrani "antrenman
        // programini etkiler" diye tanitiyor, bos birakmak o vaadi bozardi.
        OnboardingCta(
            label = "BAŞLAT",
            onClick = onFinish,
            enabled = viewModel.goal != null,
            loading = viewModel.loading,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

/**
 * Hedef secenekleri — metinler Figma'dan BIREBIR (node 74:152/154/156/158),
 * artik Turkce (onceki Ingilizce tasarimin yazim hatasi da bu vesileyle gitti).
 */
private val GOAL_OPTIONS = listOf(
    FitnessGoal.MUSCLE_GAIN to "Kas kütlesi için kuvvet antrenmanı",
    FitnessGoal.FAT_LOSS_HIIT to "Yağ yakımı için HIIT",
    FitnessGoal.FAT_LOSS_CARDIO to "Yağ yakımı için kardiyo",
    FitnessGoal.FUNCTIONAL to "Genel fitness için fonksiyonel antrenman",
)
