package com.goalpet.finance.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goalpet.finance.data.local.PetSpecies
import com.goalpet.finance.domain.AppCurrency
import com.goalpet.finance.domain.formatMoney
import com.goalpet.finance.ui.components.VirtualPetAvatar
import com.goalpet.finance.ui.i18n.AppStrings
import com.goalpet.finance.ui.i18n.LocalAppCurrency
import com.goalpet.finance.ui.i18n.LocalAppStrings

data class OnboardingGoalDraft(
    val name: String,
    val targetAmount: Long,
    val months: Int,
    val petSpecies: PetSpecies,
    val petName: String
)

@Composable
fun OnboardingScreen(
    onComplete: (
        mainBal: Long,
        spendingBal: Long,
        savingsBal: Long,
        investmentBal: Long,
        firstGoal: OnboardingGoalDraft?
    ) -> Unit,
    onSkip: () -> Unit
) {
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current

    var currentStep by remember { mutableIntStateOf(0) }

    // Step 2: Opening balances (all optional, default 0)
    var mainBalInput by remember { mutableStateOf("") }
    var spendingBalInput by remember { mutableStateOf("") }
    var savingsBalInput by remember { mutableStateOf("") }
    var investmentBalInput by remember { mutableStateOf("") }

    // Step 3: First goal + Pet (optional)
    var goalName by remember { mutableStateOf("") }
    var targetAmountInput by remember { mutableStateOf("") }
    var monthsInput by remember { mutableStateOf("6") }
    var selectedSpecies by remember { mutableStateOf(PetSpecies.MOCHI) }
    var petName by remember { mutableStateOf(PetSpecies.MOCHI.defaultName) }
    var petNameCustomized by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: Step indicator + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(s.onboardingStepLabel, currentStep + 1),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onSkip) {
                    Text(
                        text = s.onboardingSkip,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3-step horizontal progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(3) { index ->
                    val active = index <= currentStep
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

            // Step content with horizontal slide transition
            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState > initialState
                    if (forward) {
                        (slideInHorizontally(animationSpec = tween(260)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(260)) { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(animationSpec = tween(260)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(260)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                label = "onboarding_steps"
            ) { step ->
                when (step) {
                    0 -> OnboardingWelcomeStep(s = s)
                    1 -> OnboardingBalancesStep(
                        s = s,
                        currency = currency,
                        mainBalInput = mainBalInput,
                        onMainBalChange = { mainBalInput = digitsOnly(it) },
                        spendingBalInput = spendingBalInput,
                        onSpendingBalChange = { spendingBalInput = digitsOnly(it) },
                        savingsBalInput = savingsBalInput,
                        onSavingsBalChange = { savingsBalInput = digitsOnly(it) },
                        investmentBalInput = investmentBalInput,
                        onInvestmentBalChange = { investmentBalInput = digitsOnly(it) }
                    )
                    else -> OnboardingFirstGoalStep(
                        s = s,
                        currency = currency,
                        goalName = goalName,
                        onGoalNameChange = { goalName = it },
                        targetAmountInput = targetAmountInput,
                        onTargetAmountChange = { targetAmountInput = digitsOnly(it) },
                        monthsInput = monthsInput,
                        onMonthsChange = { monthsInput = digitsOnly(it).take(3) },
                        selectedSpecies = selectedSpecies,
                        onSpeciesSelect = { species ->
                            selectedSpecies = species
                            if (!petNameCustomized) {
                                petName = species.defaultName
                            }
                        },
                        petName = petName,
                        onPetNameChange = {
                            petName = it
                            petNameCustomized = it.isNotBlank()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom navigation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = s.onboardingBack)
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < 2) {
                            currentStep += 1
                        } else {
                            val mainBal = mainBalInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                            val spendingBal = spendingBalInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                            val savingsBal = savingsBalInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                            val investmentBal = investmentBalInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

                            val trimmedName = goalName.trim()
                            val parsedTarget = targetAmountInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                            val parsedMonths = (monthsInput.toIntOrNull() ?: 6).coerceIn(1, 120)
                            val effectivePetName = petName.trim().ifEmpty { selectedSpecies.defaultName }

                            val draft = if (trimmedName.isNotEmpty() && parsedTarget > 0L) {
                                OnboardingGoalDraft(
                                    name = trimmedName,
                                    targetAmount = parsedTarget,
                                    months = parsedMonths,
                                    petSpecies = selectedSpecies,
                                    petName = effectivePetName
                                )
                            } else {
                                null
                            }
                            onComplete(mainBal, spendingBal, savingsBal, investmentBal, draft)
                        }
                    },
                    modifier = Modifier
                        .weight(if (currentStep > 0) 1.5f else 1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (currentStep < 2) s.onboardingNext else s.onboardingFinish,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomeStep(s: AppStrings) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        VirtualPetAvatar(
            species = PetSpecies.MOCHI,
            stage = 2,
            size = 112.dp,
            interactive = true
        )

        Text(
            text = s.onboardingWelcomeTitle,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = s.onboardingWelcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(4.dp))

        TrustCard(
            emoji = "🔒",
            title = s.onboardingTrustLocalTitle,
            description = s.onboardingTrustLocalDesc
        )
        TrustCard(
            emoji = "📝",
            title = s.onboardingTrustSelfReportedTitle,
            description = s.onboardingTrustSelfReportedDesc
        )
        TrustCard(
            emoji = "💚",
            title = s.onboardingTrustPetTitle,
            description = s.onboardingTrustPetDesc
        )
    }
}

@Composable
private fun TrustCard(
    emoji: String,
    title: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, style = MaterialTheme.typography.titleMedium)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OnboardingBalancesStep(
    s: AppStrings,
    currency: AppCurrency,
    mainBalInput: String,
    onMainBalChange: (String) -> Unit,
    spendingBalInput: String,
    onSpendingBalChange: (String) -> Unit,
    savingsBalInput: String,
    onSavingsBalChange: (String) -> Unit,
    investmentBalInput: String,
    onInvestmentBalChange: (String) -> Unit
) {
    val totalPreview = (mainBalInput.toLongOrNull() ?: 0L) +
        (spendingBalInput.toLongOrNull() ?: 0L) +
        (savingsBalInput.toLongOrNull() ?: 0L) +
        (investmentBalInput.toLongOrNull() ?: 0L)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.onboardingBalancesTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = s.onboardingBalancesSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = s.totalAssetsTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatMoney(totalPreview, currency),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        BalanceField(
            label = "🏦 ${s.walletMainLabel}",
            value = mainBalInput,
            onValueChange = onMainBalChange,
            currencyCode = currency.code
        )
        BalanceField(
            label = "🛍️ ${s.walletSpendingLabel}",
            value = spendingBalInput,
            onValueChange = onSpendingBalChange,
            currencyCode = currency.code
        )
        BalanceField(
            label = "🌱 ${s.walletSavingsLabel}",
            value = savingsBalInput,
            onValueChange = onSavingsBalChange,
            currencyCode = currency.code
        )
        BalanceField(
            label = "📈 ${s.walletInvestmentLabel}",
            value = investmentBalInput,
            onValueChange = onInvestmentBalChange,
            currencyCode = currency.code
        )

        Text(
            text = s.onboardingBalancesOptionalNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun BalanceField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    currencyCode: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("0") },
        suffix = { Text(currencyCode, style = MaterialTheme.typography.labelMedium) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun OnboardingFirstGoalStep(
    s: AppStrings,
    currency: AppCurrency,
    goalName: String,
    onGoalNameChange: (String) -> Unit,
    targetAmountInput: String,
    onTargetAmountChange: (String) -> Unit,
    monthsInput: String,
    onMonthsChange: (String) -> Unit,
    selectedSpecies: PetSpecies,
    onSpeciesSelect: (PetSpecies) -> Unit,
    petName: String,
    onPetNameChange: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = s.onboardingGoalTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = s.onboardingGoalSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Live Virtual Pet preview card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VirtualPetAvatar(
                    species = selectedSpecies,
                    stage = 2,
                    size = 76.dp,
                    interactive = true
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = petName.trim().ifEmpty { selectedSpecies.defaultName },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = speciesLabelFor(selectedSpecies, s),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val parsedTarget = targetAmountInput.toLongOrNull() ?: 0L
                    if (parsedTarget > 0L) {
                        Text(
                            text = "${s.targetLabel}: ${formatMoney(parsedTarget, currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Species selector row
        Text(
            text = s.onboardingPickSpeciesLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PetSpecies.entries.forEach { species ->
                val isSelected = species == selectedSpecies
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSpeciesSelect(species) }
                        .border(
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VirtualPetAvatar(
                            species = species,
                            stage = 2,
                            size = 44.dp
                        )
                        Text(
                            text = species.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = speciesLabelFor(species, s),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = goalName,
            onValueChange = onGoalNameChange,
            label = { Text(s.goalNameLabel) },
            placeholder = { Text(s.goalNamePlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = targetAmountInput,
                onValueChange = onTargetAmountChange,
                label = { Text(s.targetAmountLabel) },
                placeholder = { Text("0") },
                suffix = { Text(currency.code, style = MaterialTheme.typography.labelMedium) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.7f)
            )
            OutlinedTextField(
                value = monthsInput,
                onValueChange = onMonthsChange,
                label = { Text(s.monthsLabel) },
                placeholder = { Text("6") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = petName,
            onValueChange = onPetNameChange,
            label = { Text(s.petNameLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = s.onboardingGoalOptionalNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun speciesLabelFor(species: PetSpecies, s: AppStrings): String = when (species) {
    PetSpecies.MOCHI -> s.onboardingSpeciesMochiLabel
    PetSpecies.KITSUNE -> s.onboardingSpeciesKitsuneLabel
    PetSpecies.POKO -> s.onboardingSpeciesPokoLabel
}

private fun digitsOnly(input: String): String = input.filter { it.isDigit() }
