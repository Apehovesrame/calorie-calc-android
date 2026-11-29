package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ru.zonin.caloriecalc.data.preferences.AppSettings
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DataSourceMode
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.BmiScaleCard
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import kotlin.math.roundToInt

/**
 * Экран «Личный кабинет и настройки» пользователя.
 *
 * Включает: просмотр и пересчёт ИМТ (калькулятор здоровья), запуск мини-опроса/смены цели,
 * ручную и автоматическую настройку суточных норм КБЖУ и распределения приёмов пищи,
 * управление уведомлениями, выбор светлой/тёмной темы и параметры подключения к Spring API.
 */
@Composable
fun ProfileScreen(
    user: UserEntity,
    settings: AppSettings,
    currentMealDistribution: Map<MealType, Int>,
    onRetakeSurvey: () -> Unit,
    onUpdateMacroTargets: (calories: Int, protein: Int, fat: Int, carbs: Int, water: Int) -> Unit,
    onRecalculateAutoTargets: () -> Unit,
    onUpdateMealDistribution: (Map<MealType, Int>) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onUpdateNotifications: (NotificationPreferences) -> Unit,
    onSetDataSourceConfig: (DataSourceMode, String) -> Unit,
    onTestSpringConnection: (String) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val bmiResult = NutritionCalculator.calculateBmi(user.weightKg, user.heightCm)
    val ageYears = NutritionCalculator.calculateAgeYears(user.birthDateIso)

    var showMacroDialog by rememberSaveable { mutableStateOf(false) }
    var showMealDistDialog by rememberSaveable { mutableStateOf(false) }
    var showBmiPlayground by rememberSaveable { mutableStateOf(false) }
    var showNotificationsDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var springUrlText by rememberSaveable { mutableStateOf(settings.springBaseUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("profile_list"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Личный кабинет", style = MaterialTheme.typography.headlineMedium)
        }

        // Карточка аккаунта
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = user.role.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider()
                    Text(
                        text = "Пол: ${user.gender.displayName} • Возраст: $ageYears л. • Рост: ${user.heightCm} см • Вес: ${user.weightKg} кг",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Цель: ${user.goal.displayName} • Активность: ${user.activityLevel.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )

                    Button(
                        onClick = onRetakeSurvey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_retake_survey_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Изменить цель / пройти опрос заново")
                    }
                }
            }
        }

        // ИМТ и калькулятор здоровья
        item {
            BmiScaleCard(bmiResult = bmiResult)
        }

        item {
            OutlinedButton(
                onClick = { showBmiPlayground = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_bmi_calculator_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Calculate, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Калькулятор ИМТ и идеального веса")
            }
        }

        // Суточные нормы и приёмы пищи
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Суточные нормы КБЖУ", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "${user.dailyCaloriesTarget} ккал • Белки ${user.proteinTargetG} г • Жиры ${user.fatTargetG} г • Углеводы ${user.carbsTargetG} г • Вода ${user.waterTargetMl} мл",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMacroDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Настроить КБЖУ") }
                        OutlinedButton(
                            onClick = { showMealDistDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Приёмы пищи") }
                    }
                }
            }
        }

        // Тема оформления и уведомления
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Оформление (Material 3)", style = MaterialTheme.typography.titleMedium)
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, AppThemeMode.entries.size)
                            ) {
                                Text(mode.displayName)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showNotificationsDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Настройки уведомлений и e-mail")
                    }
                }
            }
        }

        // Подключение к Spring Boot API (PostgreSQL)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Бэкенд Spring Boot (PostgreSQL)", style = MaterialTheme.typography.titleMedium)
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        DataSourceMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = settings.dataSourceMode == mode,
                                onClick = { onSetDataSourceConfig(mode, springUrlText) },
                                shape = SegmentedButtonDefaults.itemShape(idx, DataSourceMode.entries.size)
                            ) {
                                Text(if (mode == DataSourceMode.LOCAL_SQL) "SQLite (Лок.)" else "Spring API")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = springUrlText,
                        onValueChange = { springUrlText = it },
                        label = { Text("URL сервера Spring Boot") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onSetDataSourceConfig(settings.dataSourceMode, springUrlText) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Сохранить URL") }
                        Button(
                            onClick = { onTestSpringConnection(springUrlText) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Проверить") }
                    }
                }
            }
        }

        // Выход / удаление аккаунта
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_logout_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Выйти")
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Удалить")
                }
            }
        }
    }

    if (showBmiPlayground) {
        BmiCalculatorDialog(
            initialWeight = user.weightKg,
            initialHeight = user.heightCm,
            onDismiss = { showBmiPlayground = false }
        )
    }

    if (showMacroDialog) {
        EditMacroTargetsDialog(
            user = user,
            onRecalculateAuto = {
                onRecalculateAutoTargets()
                showMacroDialog = false
            },
            onSave = { cal, p, f, c, w ->
                onUpdateMacroTargets(cal, p, f, c, w)
                showMacroDialog = false
            },
            onDismiss = { showMacroDialog = false }
        )
    }

    if (showMealDistDialog) {
        MealDistributionDialog(
            dailyCalories = user.dailyCaloriesTarget,
            currentDistribution = currentMealDistribution,
            onSave = { dist ->
                onUpdateMealDistribution(dist)
                showMealDistDialog = false
            },
            onDismiss = { showMealDistDialog = false }
        )
    }

    if (showNotificationsDialog) {
        NotificationSettingsDialog(
            prefs = settings.notifications,
            onSave = {
                onUpdateNotifications(it)
                showNotificationsDialog = false
            },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить учётную запись?") },
            text = { Text("Все локальные записи дневника, рецепты и замеры этого профиля будут удалены.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun BmiCalculatorDialog(
    initialWeight: Double,
    initialHeight: Int,
    onDismiss: () -> Unit
) {
    var weightText by rememberSaveable { mutableStateOf(initialWeight.toString()) }
    var heightText by rememberSaveable { mutableStateOf(initialHeight.toString()) }
    val w = weightText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(30.0, 300.0) ?: initialWeight
    val h = heightText.trim().toIntOrNull()?.coerceIn(100, 250) ?: initialHeight
    val result = NutritionCalculator.calculateBmi(w, h)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Калькулятор ИМТ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Рост (см)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Вес (кг)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                BmiScaleCard(bmiResult = result)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun EditMacroTargetsDialog(
    user: UserEntity,
    onRecalculateAuto: () -> Unit,
    onSave: (cal: Int, prot: Int, fat: Int, carbs: Int, water: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialTotalKcal = (user.proteinTargetG * 4 + user.fatTargetG * 9 + user.carbsTargetG * 4).coerceAtLeast(1)
    val initProtPct = ((user.proteinTargetG * 4.0 / initialTotalKcal) * 100.0).roundToInt().coerceIn(5, 80)
    val initFatPct = ((user.fatTargetG * 9.0 / initialTotalKcal) * 100.0).roundToInt().coerceIn(5, 80)
    val initCarbsPct = (100 - initProtPct - initFatPct).coerceIn(5, 80)

    var calText by rememberSaveable { mutableStateOf(user.dailyCaloriesTarget.toString()) }
    var pPctText by rememberSaveable { mutableStateOf(initProtPct.toString()) }
    var fPctText by rememberSaveable { mutableStateOf(initFatPct.toString()) }
    var cPctText by rememberSaveable { mutableStateOf(initCarbsPct.toString()) }
    var waterText by rememberSaveable { mutableStateOf(user.waterTargetMl.toString()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val cal = calText.toIntOrNull() ?: user.dailyCaloriesTarget
    val pPct = pPctText.toIntOrNull() ?: 30
    val fPct = fPctText.toIntOrNull() ?: 30
    val cPct = cPctText.toIntOrNull() ?: 40
    val (pG, fG, cG) = NutritionCalculator.calculateMacrosFromCaloriesAndPercent(cal, pPct, fPct, cPct)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Суточные нормы КБЖУ") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = calText,
                    onValueChange = { calText = it; errorText = null },
                    label = { Text("Калории (ккал)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = pPctText, onValueChange = { pPctText = it; errorText = null },
                        label = { Text("Б %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fPctText, onValueChange = { fPctText = it; errorText = null },
                        label = { Text("Ж %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cPctText, onValueChange = { cPctText = it; errorText = null },
                        label = { Text("У %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Text("Граммы: Б $pG г • Ж $fG г • У $cG г", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = waterText,
                    onValueChange = { waterText = it },
                    label = { Text("Норма воды (мл)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                TextButton(onClick = onRecalculateAuto) {
                    Text("Сбросить к авторасчёту по профилю")
                }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val safeCal = calText.toIntOrNull()
                if (safeCal == null || safeCal !in 1000..6000) {
                    errorText = "Калорийность должна быть 1000–6000 ккал"
                    return@Button
                }
                val pctCheck = InputValidators.validateMacroPercentages(pPct, fPct, cPct)
                if (!pctCheck.isValid) {
                    errorText = pctCheck.errorMessage
                    return@Button
                }
                val water = (waterText.toIntOrNull() ?: user.waterTargetMl).coerceIn(1000, 5000)
                onSave(safeCal, pG, fG, cG, water)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun MealDistributionDialog(
    dailyCalories: Int,
    currentDistribution: Map<MealType, Int>,
    onSave: (Map<MealType, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var bPct by rememberSaveable { mutableIntStateOf(currentDistribution[MealType.BREAKFAST] ?: 30) }
    var lPct by rememberSaveable { mutableIntStateOf(currentDistribution[MealType.LUNCH] ?: 40) }
    var dPct by rememberSaveable { mutableIntStateOf(currentDistribution[MealType.DINNER] ?: 20) }
    var sPct by rememberSaveable { mutableIntStateOf(currentDistribution[MealType.SNACK] ?: 10) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val totalPct = bPct + lPct + dPct + sPct

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Распределение по приёмам пищи") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Всего: $totalPct% (должно быть 100%)", fontWeight = FontWeight.SemiBold)
                MealPctField("Завтрак %", bPct, dailyCalories) { bPct = it; errorText = null }
                MealPctField("Обед %", lPct, dailyCalories) { lPct = it; errorText = null }
                MealPctField("Ужин %", dPct, dailyCalories) { dPct = it; errorText = null }
                MealPctField("Перекус %", sPct, dailyCalories) { sPct = it; errorText = null }
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val map = mapOf(
                    MealType.BREAKFAST to bPct,
                    MealType.LUNCH to lPct,
                    MealType.DINNER to dPct,
                    MealType.SNACK to sPct
                )
                val check = InputValidators.validateMealDistribution(map)
                if (!check.isValid) {
                    errorText = check.errorMessage
                } else {
                    onSave(map)
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun MealPctField(
    label: String,
    pct: Int,
    dailyCalories: Int,
    onChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = pct.toString(),
            onValueChange = { onChange((it.toIntOrNull() ?: 0).coerceIn(0, 100)) },
            label = { Text(label) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Text("${(dailyCalories * (pct / 100.0)).roundToInt()} ккал", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NotificationSettingsDialog(
    prefs: NotificationPreferences,
    onSave: (NotificationPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    var current by rememberSaveable { mutableStateOf(prefs) }
    // Convert NotificationPreferences manual flags if not Parcelable by individual booleans
    var breakfast by rememberSaveable { mutableStateOf(prefs.breakfastEnabled) }
    var lunch by rememberSaveable { mutableStateOf(prefs.lunchEnabled) }
    var dinner by rememberSaveable { mutableStateOf(prefs.dinnerEnabled) }
    var snack by rememberSaveable { mutableStateOf(prefs.snackEnabled) }
    var water by rememberSaveable { mutableStateOf(prefs.waterEnabled) }
    var weigh by rememberSaveable { mutableStateOf(prefs.weighInEnabled) }
    var email by rememberSaveable { mutableStateOf(prefs.emailDigestEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Уведомления и e-mail") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NotifRow("Завтрак (08:30)", breakfast) { breakfast = it }
                NotifRow("Обед (13:00)", lunch) { lunch = it }
                NotifRow("Ужин (19:00)", dinner) { dinner = it }
                NotifRow("Перекус (16:00)", snack) { snack = it }
                NotifRow("Напоминание о воде", water) { water = it }
                NotifRow("Еженедельное взвешивание", weigh) { weigh = it }
                NotifRow("E-mail сводки от Spring-сервера", email) { email = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    current.copy(
                        breakfastEnabled = breakfast,
                        lunchEnabled = lunch,
                        dinnerEnabled = dinner,
                        snackEnabled = snack,
                        waterEnabled = water,
                        weighInEnabled = weigh,
                        emailDigestEnabled = email
                    )
                )
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun NotifRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
