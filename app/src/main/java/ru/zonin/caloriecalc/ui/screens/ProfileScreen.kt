package ru.zonin.caloriecalc.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.preferences.AppSettings
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DataSourceMode
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.notifications.ReminderNotificationManager
import ru.zonin.caloriecalc.notifications.ReminderTimeCalculator
import ru.zonin.caloriecalc.ui.components.BmiScaleCard
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import kotlin.math.roundToInt

private enum class ProfileEditField {
    NAME,
    GENDER,
    BIRTH_DATE,
    HEIGHT,
    WEIGHT,
    TARGET_WEIGHT,
    GOAL,
    ACTIVITY
}

/**
 * Экран «Личный кабинет и настройки» пользователя.
 *
 * Включает: прямое редактирование каждого параметра профиля в списке с автопересчётом ККБЖУ,
 * просмотр и калькулятор ИМТ, справку по формулам, повторный запуск мини-опроса,
 * настройку суточных норм и приёмов пищи, расписание локальных push-уведомлений (WorkManager),
 * выбор светлой/тёмной темы и параметры подключения к Spring Boot API.
 */
@Composable
fun ProfileScreen(
    user: UserEntity,
    settings: AppSettings,
    currentMealDistribution: Map<MealType, Int>,
    onRetakeSurvey: () -> Unit,
    onUpdateProfileParameters: (
        fullName: String?,
        gender: Gender?,
        birthDateIso: String?,
        heightCm: Int?,
        weightKg: Double?,
        targetWeightKg: Double?,
        goal: FitnessGoal?,
        activityLevel: ActivityLevel?,
        recalculateTargets: Boolean
    ) -> Unit,
    onUpdateMacroTargets: (calories: Int, protein: Int, fat: Int, carbs: Int, water: Int) -> Unit,
    onRecalculateAutoTargets: () -> Unit,
    onUpdateMealDistribution: (Map<MealType, Int>) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onUpdateNotifications: (NotificationPreferences) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenGuide: () -> Unit,
    onSetDataSourceConfig: (DataSourceMode, String) -> Unit,
    onTestSpringConnection: (String) -> Unit,
    onSyncSpringData: () -> Unit = {},
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val bmiResult = NutritionCalculator.calculateBmi(user.weightKg, user.heightCm)
    val ageYears = NutritionCalculator.calculateAgeYears(user.birthDateIso)

    var editingField by remember { mutableStateOf<ProfileEditField?>(null) }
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

        // Карточка аккаунта + прямое редактирование всех параметров
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider()

                    ProfileParameterRow(
                        label = "Имя и фамилия",
                        value = user.fullName,
                        testTag = "profile_row_name",
                        onClick = { editingField = ProfileEditField.NAME }
                    )
                    ProfileParameterRow(
                        label = "Пол",
                        value = user.gender.displayName,
                        testTag = "profile_row_gender",
                        onClick = { editingField = ProfileEditField.GENDER }
                    )
                    ProfileParameterRow(
                        label = "Дата рождения",
                        value = "${user.birthDateIso} ($ageYears л.)",
                        testTag = "profile_row_birthdate",
                        onClick = { editingField = ProfileEditField.BIRTH_DATE }
                    )
                    ProfileParameterRow(
                        label = "Рост",
                        value = "${user.heightCm} см",
                        testTag = "profile_row_height",
                        onClick = { editingField = ProfileEditField.HEIGHT }
                    )
                    ProfileParameterRow(
                        label = "Текущий вес",
                        value = "${user.weightKg} кг",
                        testTag = "profile_row_weight",
                        onClick = { editingField = ProfileEditField.WEIGHT }
                    )
                    ProfileParameterRow(
                        label = "Целевой вес",
                        value = "${user.targetWeightKg} кг",
                        testTag = "profile_row_target_weight",
                        onClick = { editingField = ProfileEditField.TARGET_WEIGHT }
                    )
                    ProfileParameterRow(
                        label = "Цель",
                        value = user.goal.displayName,
                        testTag = "profile_row_goal",
                        onClick = { editingField = ProfileEditField.GOAL }
                    )
                    ProfileParameterRow(
                        label = "Активность",
                        value = user.activityLevel.displayName,
                        testTag = "profile_row_activity",
                        onClick = { editingField = ProfileEditField.ACTIVITY }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onRetakeSurvey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_retake_survey_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Пройти мини-опрос целиком")
                    }
                }
            }
        }

        // ИМТ и калькулятор здоровья
        item {
            BmiScaleCard(bmiResult = bmiResult)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showBmiPlayground = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_bmi_calculator_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Калькулятор ИМТ")
                }
                OutlinedButton(
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_open_guide_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Подсказки")
                }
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
                        Text("Оформление и уведомления", style = MaterialTheme.typography.titleMedium)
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

                    val activeRemindersCount = listOf(
                        settings.notifications.breakfastEnabled,
                        settings.notifications.snackEnabled,
                        settings.notifications.lunchEnabled,
                        settings.notifications.dinnerEnabled,
                        settings.notifications.waterEnabled,
                        settings.notifications.activityEnabled,
                        settings.notifications.weighInEnabled
                    ).count { it }

                    OutlinedButton(
                        onClick = { showNotificationsDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_notifications_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Push-напоминания и e-mail (активно: $activeRemindersCount)")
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
                    val hasJwt = !settings.authToken.isNullOrBlank()
                    Text(
                        text = if (hasJwt) {
                            "JWT-сессия активна — данные синхронизируются с PostgreSQL"
                        } else {
                            "Для синхронизации с PostgreSQL выберите «Spring API» и выполните вход"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasJwt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                    if (settings.dataSourceMode == DataSourceMode.REMOTE_SPRING) {
                        OutlinedButton(
                            onClick = onSyncSpringData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_sync_spring_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Синхронизировать с Spring Boot")
                        }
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

    editingField?.let { field ->
        ProfileInlineEditDialog(
            field = field,
            user = user,
            onSave = { name, gender, birth, height, weight, targetWeight, goal, activity, recalc ->
                onUpdateProfileParameters(
                    name, gender, birth, height, weight, targetWeight, goal, activity, recalc
                )
                editingField = null
            },
            onDismiss = { editingField = null }
        )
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
            onSendTest = onSendTestNotification,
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
private fun ProfileParameterRow(
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Изменить $label",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileInlineEditDialog(
    field: ProfileEditField,
    user: UserEntity,
    onSave: (
        fullName: String?,
        gender: Gender?,
        birthDateIso: String?,
        heightCm: Int?,
        weightKg: Double?,
        targetWeightKg: Double?,
        goal: FitnessGoal?,
        activityLevel: ActivityLevel?,
        recalculateTargets: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by rememberSaveable {
        mutableStateOf(
            when (field) {
                ProfileEditField.NAME -> user.fullName
                ProfileEditField.BIRTH_DATE -> user.birthDateIso
                ProfileEditField.HEIGHT -> user.heightCm.toString()
                ProfileEditField.WEIGHT -> user.weightKg.toString()
                ProfileEditField.TARGET_WEIGHT -> user.targetWeightKg.toString()
                else -> ""
            }
        )
    }
    var selectedGender by rememberSaveable { mutableStateOf(user.gender) }
    var selectedGoal by rememberSaveable { mutableStateOf(user.goal) }
    var selectedActivity by rememberSaveable { mutableStateOf(user.activityLevel) }
    var recalcAuto by rememberSaveable { mutableStateOf(field != ProfileEditField.NAME && field != ProfileEditField.TARGET_WEIGHT) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val title = when (field) {
        ProfileEditField.NAME -> "Изменить имя"
        ProfileEditField.GENDER -> "Выбрать пол"
        ProfileEditField.BIRTH_DATE -> "Дата рождения"
        ProfileEditField.HEIGHT -> "Рост (см)"
        ProfileEditField.WEIGHT -> "Текущий вес (кг)"
        ProfileEditField.TARGET_WEIGHT -> "Целевой вес (кг)"
        ProfileEditField.GOAL -> "Основная цель"
        ProfileEditField.ACTIVITY -> "Уровень активности"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (field) {
                    ProfileEditField.NAME -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it; errorText = null },
                            label = { Text("Имя и фамилия") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("inline_edit_text_input")
                        )
                    }
                    ProfileEditField.BIRTH_DATE -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it; errorText = null },
                            label = { Text("Дата (ГГГГ-ММ-ДД)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("inline_edit_text_input")
                        )
                    }
                    ProfileEditField.HEIGHT -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it; errorText = null },
                            label = { Text("Рост (100–250 см)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("inline_edit_text_input")
                        )
                    }
                    ProfileEditField.WEIGHT, ProfileEditField.TARGET_WEIGHT -> {
                        OutlinedTextField(
                            value = textValue,
                            onValueChange = { textValue = it; errorText = null },
                            label = { Text("Вес (30–300 кг)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("inline_edit_text_input")
                        )
                    }
                    ProfileEditField.GENDER -> {
                        Gender.entries.forEach { g ->
                            FilterChip(
                                selected = selectedGender == g,
                                onClick = { selectedGender = g },
                                label = { Text(g.displayName) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ProfileEditField.GOAL -> {
                        FitnessGoal.entries.forEach { g ->
                            FilterChip(
                                selected = selectedGoal == g,
                                onClick = { selectedGoal = g },
                                label = { Text("${g.displayName} (${g.description})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ProfileEditField.ACTIVITY -> {
                        ActivityLevel.entries.forEach { a ->
                            FilterChip(
                                selected = selectedActivity == a,
                                onClick = { selectedActivity = a },
                                label = { Text("${a.displayName} (×${a.factor})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (field != ProfileEditField.NAME && field != ProfileEditField.TARGET_WEIGHT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = recalcAuto, onCheckedChange = { recalcAuto = it })
                        Text("Автоматически пересчитать ККБЖУ и воду", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (field) {
                        ProfileEditField.NAME -> {
                            val check = InputValidators.validateTitle(textValue, "Имя")
                            if (!check.isValid) { errorText = check.errorMessage; return@Button }
                            onSave(textValue, null, null, null, null, null, null, null, false)
                        }
                        ProfileEditField.BIRTH_DATE -> {
                            val check = InputValidators.validateBirthDateIso(textValue)
                            if (!check.isValid) { errorText = check.errorMessage; return@Button }
                            onSave(null, null, textValue.trim(), null, null, null, null, null, recalcAuto)
                        }
                        ProfileEditField.HEIGHT -> {
                            val check = InputValidators.validateHeightCm(textValue)
                            if (!check.isValid) { errorText = check.errorMessage; return@Button }
                            onSave(null, null, null, textValue.trim().toInt(), null, null, null, null, recalcAuto)
                        }
                        ProfileEditField.WEIGHT -> {
                            val check = InputValidators.validateWeightKg(textValue)
                            if (!check.isValid) { errorText = check.errorMessage; return@Button }
                            onSave(null, null, null, null, textValue.trim().replace(',', '.').toDouble(), null, null, null, recalcAuto)
                        }
                        ProfileEditField.TARGET_WEIGHT -> {
                            val check = InputValidators.validateWeightKg(textValue)
                            if (!check.isValid) { errorText = check.errorMessage; return@Button }
                            onSave(null, null, null, null, null, textValue.trim().replace(',', '.').toDouble(), null, null, false)
                        }
                        ProfileEditField.GENDER -> {
                            onSave(null, selectedGender, null, null, null, null, null, null, recalcAuto)
                        }
                        ProfileEditField.GOAL -> {
                            onSave(null, null, null, null, null, null, selectedGoal, null, recalcAuto)
                        }
                        ProfileEditField.ACTIVITY -> {
                            onSave(null, null, null, null, null, null, null, selectedActivity, recalcAuto)
                        }
                    }
                },
                modifier = Modifier.testTag("inline_edit_save_btn")
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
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

    var calText by rememberSaveable(user.dailyCaloriesTarget) { mutableStateOf(user.dailyCaloriesTarget.toString()) }
    var pPctText by rememberSaveable(initProtPct) { mutableStateOf(initProtPct.toString()) }
    var fPctText by rememberSaveable(initFatPct) { mutableStateOf(initFatPct.toString()) }
    var cPctText by rememberSaveable(initCarbsPct) { mutableStateOf(initCarbsPct.toString()) }
    var waterText by rememberSaveable(user.waterTargetMl) { mutableStateOf(user.waterTargetMl.toString()) }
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
    onSendTest: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ReminderNotificationManager.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            onSendTest()
        }
    }

    var breakfast by rememberSaveable { mutableStateOf(prefs.breakfastEnabled) }
    var breakfastTime by rememberSaveable { mutableStateOf(prefs.breakfastTime) }
    var snack by rememberSaveable { mutableStateOf(prefs.snackEnabled) }
    var snackTime by rememberSaveable { mutableStateOf(prefs.snackTime) }
    var lunch by rememberSaveable { mutableStateOf(prefs.lunchEnabled) }
    var lunchTime by rememberSaveable { mutableStateOf(prefs.lunchTime) }
    var dinner by rememberSaveable { mutableStateOf(prefs.dinnerEnabled) }
    var dinnerTime by rememberSaveable { mutableStateOf(prefs.dinnerTime) }
    var water by rememberSaveable { mutableStateOf(prefs.waterEnabled) }
    var waterTimes by rememberSaveable { mutableStateOf(prefs.waterTimesList) }
    var activity by rememberSaveable { mutableStateOf(prefs.activityEnabled) }
    var activityTime by rememberSaveable { mutableStateOf(prefs.activityTime) }
    var weigh by rememberSaveable { mutableStateOf(prefs.weighInEnabled) }
    var weighDay by rememberSaveable { mutableIntStateOf(prefs.weighInDayOfWeek.coerceIn(1, 7)) }
    var weighTime by rememberSaveable { mutableStateOf(prefs.weighInTime) }
    var email by rememberSaveable { mutableStateOf(prefs.emailDigestEnabled) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val dayShortNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun ensurePermissionIfNeeded() {
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Уведомления") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Разрешить уведомления Android")
                    }
                }

                Text("Приёмы пищи", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TimedNotifRow("Завтрак", breakfast, breakfastTime, { breakfast = it; if (it) ensurePermissionIfNeeded() }) {
                    breakfastTime = it; errorText = null
                }
                TimedNotifRow("Перекус", snack, snackTime, { snack = it; if (it) ensurePermissionIfNeeded() }) {
                    snackTime = it; errorText = null
                }
                TimedNotifRow("Обед", lunch, lunchTime, { lunch = it; if (it) ensurePermissionIfNeeded() }) {
                    lunchTime = it; errorText = null
                }
                TimedNotifRow("Ужин", dinner, dinnerTime, { dinner = it; if (it) ensurePermissionIfNeeded() }) {
                    dinnerTime = it; errorText = null
                }

                HorizontalDivider()
                Text("Вода", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Напоминания о воде", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = water, onCheckedChange = { water = it; if (it) ensurePermissionIfNeeded() })
                }
                if (water) {
                    waterTimes.forEachIndexed { idx, timeVal ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Вода #${idx + 1}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = timeVal,
                                onValueChange = { updated ->
                                    waterTimes = waterTimes.toMutableList().also { it[idx] = updated }
                                    errorText = null
                                },
                                singleLine = true,
                                label = { Text("ЧЧ:ММ") },
                                modifier = Modifier.width(96.dp)
                            )
                            if (waterTimes.size > 1) {
                                IconButton(onClick = {
                                    waterTimes = waterTimes.toMutableList().also { it.removeAt(idx) }
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Удалить время")
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (waterTimes.size < 12) {
                                val lastHour = waterTimes.lastOrNull()?.substringBefore(':')?.toIntOrNull() ?: 12
                                val nextHour = ((lastHour + 2) % 24).toString().padStart(2, '0')
                                waterTimes = waterTimes + "$nextHour:00"
                            }
                        },
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Добавить ещё")
                    }
                }

                HorizontalDivider()
                Text("Другие", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TimedNotifRow("Активность", activity, activityTime, { activity = it; if (it) ensurePermissionIfNeeded() }) {
                    activityTime = it; errorText = null
                }
                TimedNotifRow("Вес", weigh, weighTime, { weigh = it; if (it) ensurePermissionIfNeeded() }) {
                    weighTime = it; errorText = null
                }
                if (weigh) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..7).toList()) { dayIdx ->
                            FilterChip(
                                selected = weighDay == dayIdx,
                                onClick = { weighDay = dayIdx },
                                label = { Text(dayShortNames[dayIdx - 1]) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("E-mail сводки от Spring", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = email, onCheckedChange = { email = it })
                }

                OutlinedButton(
                    onClick = {
                        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSendTest()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notif_send_test_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Отправить тестовый push сейчас")
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val allTimes = listOf(breakfastTime, snackTime, lunchTime, dinnerTime, activityTime, weighTime) +
                        (if (water) waterTimes else emptyList())
                    val timesValid = allTimes.all { ReminderTimeCalculator.isValidTimeHhMm(it) }
                    if (!timesValid) {
                        errorText = "Укажите время в формате ЧЧ:ММ (например, 08:00)"
                        return@Button
                    }
                    val cleanedWater = waterTimes.map { it.trim() }.distinct().ifEmpty { listOf("12:00") }
                    onSave(
                        prefs.copy(
                            breakfastEnabled = breakfast,
                            breakfastTime = breakfastTime.trim(),
                            snackEnabled = snack,
                            snackTime = snackTime.trim(),
                            lunchEnabled = lunch,
                            lunchTime = lunchTime.trim(),
                            dinnerEnabled = dinner,
                            dinnerTime = dinnerTime.trim(),
                            waterEnabled = water,
                            waterTimesCsv = cleanedWater.joinToString(","),
                            activityEnabled = activity,
                            activityTime = activityTime.trim(),
                            weighInEnabled = weigh,
                            weighInDayOfWeek = weighDay.coerceIn(1, 7),
                            weighInTime = weighTime.trim(),
                            emailDigestEnabled = email
                        )
                    )
                },
                modifier = Modifier.testTag("notif_save_btn")
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun TimedNotifRow(
    label: String,
    checked: Boolean,
    timeHhMm: String,
    onCheckedChange: (Boolean) -> Unit,
    onTimeChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = timeHhMm,
            onValueChange = onTimeChange,
            enabled = checked,
            singleLine = true,
            label = { Text("ЧЧ:ММ") },
            modifier = Modifier.width(92.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
