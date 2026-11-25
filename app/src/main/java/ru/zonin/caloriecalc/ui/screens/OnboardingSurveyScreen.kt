package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.BmiScaleCard
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors

/**
 * Пошаговый мини-опрос пользователя для расчёта индивидуальной нормы ККБЖУ,
 * выбора цели (похудеть / поддержать / набрать) и оценки ИМТ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingSurveyScreen(
    user: UserEntity,
    canCancel: Boolean,
    onCancel: () -> Unit,
    onFinish: (
        gender: Gender,
        birthDateIso: String,
        heightCm: Int,
        weightKg: Double,
        targetWeightKg: Double,
        goal: FitnessGoal,
        activityLevel: ActivityLevel
    ) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var selectedGoal by rememberSaveable { mutableStateOf(user.goal) }
    var selectedGender by rememberSaveable { mutableStateOf(user.gender) }
    var birthDateIso by rememberSaveable { mutableStateOf(user.birthDateIso) }
    var heightText by rememberSaveable { mutableStateOf(user.heightCm.toString()) }
    var weightText by rememberSaveable { mutableStateOf(user.weightKg.toString()) }
    var targetWeightText by rememberSaveable { mutableStateOf(user.targetWeightKg.toString()) }
    var selectedActivity by rememberSaveable { mutableStateOf(user.activityLevel) }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedHeight = heightText.trim().toIntOrNull()?.coerceIn(100, 250) ?: user.heightCm
    val parsedWeight = weightText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(30.0, 300.0) ?: user.weightKg
    val parsedTargetWeight = targetWeightText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(30.0, 300.0) ?: parsedWeight
    val ageYears = NutritionCalculator.calculateAgeYears(birthDateIso)
    val bmiPreview = NutritionCalculator.calculateBmi(parsedWeight, parsedHeight)
    val targetsPreview = NutritionCalculator.calculateDailyTargets(
        gender = selectedGender,
        ageYears = ageYears,
        heightCm = parsedHeight,
        weightKg = parsedWeight,
        activityLevel = selectedActivity,
        goal = selectedGoal
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Персональная настройка (${step + 1}/4)",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (step > 0 || canCancel) {
                        IconButton(onClick = {
                            if (step > 0) {
                                step--
                                validationError = null
                            } else {
                                onCancel()
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (step + 1) / 4f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (step) {
                        0 -> {
                            Text(
                                text = "Какая у вас основная цель?",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "На основе цели алгоритм настроит целевую калорийность и соотношение Б/Ж/У. Цель можно изменить позже в профиле.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FitnessGoal.entries.forEach { goal ->
                                val isSelected = goal == selectedGoal
                                Card(
                                    onClick = { selectedGoal = goal },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("survey_goal_${goal.name}"),
                                    shape = RoundedCornerShape(16.dp),
                                    border = if (isSelected) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = when (goal) {
                                                FitnessGoal.LOSE_WEIGHT -> Icons.Rounded.MonitorWeight
                                                FitnessGoal.MAINTAIN -> Icons.AutoMirrored.Rounded.DirectionsRun
                                                FitnessGoal.GAIN_MUSCLE -> Icons.Rounded.FitnessCenter
                                            },
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column {
                                            Text(
                                                text = goal.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = goal.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "Ваши параметры тела",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Данные нужны для формулы Миффлина — Сан Жеора и расчёта вашего индекса массы тела (ИМТ).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                Gender.entries.forEachIndexed { idx, g ->
                                    SegmentedButton(
                                        selected = selectedGender == g,
                                        onClick = { selectedGender = g },
                                        shape = SegmentedButtonDefaults.itemShape(idx, Gender.entries.size)
                                    ) {
                                        Text(g.displayName)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = birthDateIso,
                                onValueChange = { birthDateIso = it },
                                label = { Text("Дата рождения (ГГГГ-ММ-ДД)") },
                                supportingText = { Text("Определённый возраст: $ageYears лет") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = heightText,
                                    onValueChange = { heightText = it },
                                    label = { Text("Рост (см)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("survey_height_input")
                                )
                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it },
                                    label = { Text("Вес (кг)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("survey_weight_input")
                                )
                            }

                            OutlinedTextField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it },
                                label = { Text("Целевой вес (кг)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            BmiScaleCard(bmiResult = bmiPreview)
                        }

                        2 -> {
                            Text(
                                text = "Уровень физической активности",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Определяет коэффициент суточного расхода энергии (TDEE).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ActivityLevel.entries.forEach { level ->
                                val isSelected = level == selectedActivity
                                Card(
                                    onClick = { selectedActivity = level },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("survey_activity_${level.name}"),
                                    shape = RoundedCornerShape(16.dp),
                                    border = if (isSelected) {
                                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(level.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                level.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "×${level.factor}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            val colors = LocalNutritionColors.current
                            Text(
                                text = "Ваш расчётный план ККБЖУ",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = "Базовый обмен (BMR): ${targetsPreview.bmr} ккал • Расход (TDEE): ${targetsPreview.tdee} ккал",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Рекомендуемая норма",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${targetsPreview.caloriesTarget} ккал / день",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        MacroSummaryChip("Белки", "${targetsPreview.proteinTargetG} г", colors.protein)
                                        MacroSummaryChip("Жиры", "${targetsPreview.fatTargetG} г", colors.fat)
                                        MacroSummaryChip("Углеводы", "${targetsPreview.carbsTargetG} г", colors.carbs)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.WaterDrop,
                                            contentDescription = null,
                                            tint = colors.water
                                        )
                                        Text(
                                            text = " Вода: ${targetsPreview.waterTargetMl} мл / день",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            BmiScaleCard(bmiResult = bmiPreview)
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                step--
                                validationError = null
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Назад")
                        }
                    }
                    Button(
                        onClick = {
                            if (step == 1) {
                                val birthCheck = InputValidators.validateBirthDateIso(birthDateIso)
                                val hCheck = InputValidators.validateHeightCm(heightText)
                                val wCheck = InputValidators.validateWeightKg(weightText)
                                val twCheck = InputValidators.validateWeightKg(targetWeightText)
                                val firstError = listOf(birthCheck, hCheck, wCheck, twCheck)
                                    .firstOrNull { !it.isValid }?.errorMessage
                                if (firstError != null) {
                                    validationError = firstError
                                    return@Button
                                }
                            }
                            validationError = null
                            if (step < 3) {
                                step++
                            } else {
                                onFinish(
                                    selectedGender,
                                    birthDateIso.trim(),
                                    parsedHeight,
                                    parsedWeight,
                                    parsedTargetWeight,
                                    selectedGoal,
                                    selectedActivity
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("survey_next_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (step < 3) "Далее" else "Сохранить и начать")
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroSummaryChip(title: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = color)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
