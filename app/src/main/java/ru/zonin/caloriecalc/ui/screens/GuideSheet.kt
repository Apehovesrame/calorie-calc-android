package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors

/**
 * Экран-справочник с подсказками по алгоритмам расчёта ККБЖУ, шкале ИМТ,
 * конструктору рецептов и работе локальных уведомлений.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionGuideSheet(
    user: UserEntity,
    onDismiss: () -> Unit
) {
    val age = NutritionCalculator.calculateAgeYears(user.birthDateIso)
    val calc = NutritionCalculator.calculateDailyTargets(
        gender = user.gender,
        ageYears = age,
        heightCm = user.heightCm,
        weightKg = user.weightKg,
        activityLevel = user.activityLevel,
        goal = user.goal
    )
    val bmi = NutritionCalculator.calculateBmi(user.weightKg, user.heightCm)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
                .testTag("guide_sheet_content"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Подсказки и формулы расчёта", style = MaterialTheme.typography.headlineMedium)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Ваш текущий расчёт (${user.fullName})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Базовый метаболизм (BMR): ${calc.bmr} ккал\n" +
                            "Суточный расход с активностью ×${user.activityLevel.factor} (TDEE): ${calc.tdee} ккал\n" +
                            "Цель «${user.goal.displayName}» (×${user.goal.calorieMultiplier}): ${calc.caloriesTarget} ккал/день\n" +
                            "Текущий ИМТ: ${bmi.bmi} (${bmi.category.title})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            GuideSectionCard(
                icon = Icons.Rounded.Calculate,
                title = "1. Формула Миффлина — Сан Жеора",
                body = "Для мужчин: BMR = 10 × вес(кг) + 6.25 × рост(см) − 5 × возраст + 5.\n" +
                    "Для женщин: BMR = 10 × вес(кг) + 6.25 × рост(см) − 5 × возраст − 161.\n" +
                    "Затем BMR умножается на коэффициент активности (1.2–1.9), а цель корректирует норму: −15% для похудения, 0% для поддержания и +15% для набора массы. Белки/углеводы = 4 ккал/г, жиры = 9 ккал/г."
            )

            GuideSectionCard(
                icon = Icons.Rounded.MonitorWeight,
                title = "2. Индекс массы тела (ИМТ)",
                body = "ИМТ = вес(кг) / (рост(м))².\n" +
                    "• < 18.5 — недостаточная масса\n" +
                    "• 18.5–24.9 — норма\n" +
                    "• 25.0–29.9 — избыточная масса\n" +
                    "• ≥ 30.0 — ожирение I–III степени.\n" +
                    "Любой параметр тела можно редактировать напрямую в «Личном кабинете» без повторного прохождения всего опроса."
            )

            GuideSectionCard(
                icon = Icons.Rounded.Restaurant,
                title = "3. Конструктор рецептов",
                body = "При добавлении ингредиентов в конструктор суммируются масса и КБЖУ каждой позиции (пропорционально граммам от значений на 100 г). Итоговая таблица показывает КБЖУ всего блюда, одной порции и в пересчёте на 100 г."
            )

            GuideSectionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "4. Напоминания и отчёты",
                body = "В профиле можно задать точное время (ЧЧ:ММ) для завтрака, обеда, ужина, перекуса и взвешивания, а также интервал воды. Задачи планируются локально через Android WorkManager и NotificationManager. Во вкладке «История → Отчёты» доступен экспорт в PDF и CSV (Excel)."
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Понятно")
            }
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    val colors = LocalNutritionColors.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
