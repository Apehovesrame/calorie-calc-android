package ru.zonin.caloriecalc.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.BmiScaleCard
import ru.zonin.caloriecalc.ui.components.CalorieHistoryBarChart
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.components.WeightTrendChart
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.AnalyticsUiState
import java.io.File
import kotlin.math.roundToInt

/**
 * Экран «История, аналитика, замеры тела и отчёты».
 */
@Composable
fun HistoryAnalyticsScreen(
    user: UserEntity,
    state: AnalyticsUiState,
    onSelectRangeDays: (Int) -> Unit,
    onSelectMealFilter: (MealType?) -> Unit,
    onAddMeasurement: (
        weightKg: Double,
        shoulders: Double?,
        chest: Double?,
        arms: Double?,
        waist: Double?,
        abdomen: Double?,
        hips: Double?,
        thigh: Double?
    ) -> Unit,
    onDeleteMeasurement: (Long) -> Unit,
    onGenerateReport: (isPdf: Boolean) -> Unit,
    onDownloadServerExcel: () -> Unit = {},
    onDownloadServerPdf: () -> Unit = {},
    onSendServerEmailDigest: () -> Unit = {},
    requestedSubTab: Int? = null,
    onConsumeRequestedSubTab: () -> Unit = {}
) {
    val colors = LocalNutritionColors.current
    val context = LocalContext.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = История, 1 = Замеры, 2 = Отчёты
    var showAddMeasurementDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(requestedSubTab) {
        if (requestedSubTab != null) {
            subTab = requestedSubTab.coerceIn(0, 2)
            onConsumeRequestedSubTab()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("История и аналитика", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("history_subtab_diary")
            ) { Text("Рацион") }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("history_subtab_measurements")
            ) { Text("Замеры") }
            SegmentedButton(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("history_subtab_reports")
            ) { Text("Отчёты") }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 14, 30).forEach { days ->
                                FilterChip(
                                    selected = state.rangeDays == days,
                                    onClick = { onSelectRangeDays(days) },
                                    label = { Text("$days дн.") }
                                )
                            }
                        }
                    }

                    item {
                        val avgKcal = if (state.dailySummaries.isNotEmpty()) {
                            state.dailySummaries.map { it.totalCalories }.average().roundToInt()
                        } else 0
                        val avgProt = if (state.dailySummaries.isNotEmpty()) {
                            state.dailySummaries.map { it.totalProtein }.average().roundToInt()
                        } else 0
                        val avgFat = if (state.dailySummaries.isNotEmpty()) {
                            state.dailySummaries.map { it.totalFat }.average().roundToInt()
                        } else 0
                        val avgCarbs = if (state.dailySummaries.isNotEmpty()) {
                            state.dailySummaries.map { it.totalCarbs }.average().roundToInt()
                        } else 0

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Динамика калорий за ${state.rangeDays} дн.", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Среднее: $avgKcal ккал/день (норма ${user.dailyCaloriesTarget} ккал)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                CalorieHistoryBarChart(
                                    rows = state.dailySummaries,
                                    targetCalories = user.dailyCaloriesTarget
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MacroPill("Ср. Б", "$avgProt г", colors.protein)
                                    MacroPill("Ср. Ж", "$avgFat г", colors.fat)
                                    MacroPill("Ср. У", "$avgCarbs г", colors.carbs)
                                }
                            }
                        }
                    }

                    item {
                        Text("История приёмов пищи", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = state.mealFilter == null,
                                    onClick = { onSelectMealFilter(null) },
                                    label = { Text("Все приёмы") }
                                )
                            }
                            items(MealType.entries) { meal ->
                                FilterChip(
                                    selected = state.mealFilter == meal,
                                    onClick = { onSelectMealFilter(if (state.mealFilter == meal) null else meal) },
                                    label = { Text(meal.displayName) }
                                )
                            }
                        }
                    }

                    if (state.historyEntries.isEmpty()) {
                        item {
                            Text(
                                "Записей за выбранный период не найдено.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(state.historyEntries, key = { it.id }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.itemName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${entry.dateIso} • ${entry.timeHhMm} • ${entry.mealType.displayName} • ${entry.weightGrams.roundToInt()} г",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        "${entry.calories.roundToInt()} ккал",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val latest = state.measurements.firstOrNull()
                val mergedLatest = mergeLatestKnownMeasurements(state.measurements, user.id, user.weightKg)
                val currentWeight = latest?.weightKg ?: user.weightKg
                val bmiResult = NutritionCalculator.calculateBmi(currentWeight, user.heightCm)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAddMeasurementDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_measurement_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить замер тела и вес")
                        }
                    }

                    item {
                        BmiScaleCard(bmiResult = bmiResult)
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Динамика веса", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Цель: ${user.targetWeightKg} кг",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                WeightTrendChart(measurements = state.measurements)
                            }
                        }
                    }

                    latest?.let {
                        item {
                            MeasurementMetricsGrid(measurement = mergedLatest)
                        }
                    }

                    item {
                        Text("Журнал замеров", style = MaterialTheme.typography.titleMedium)
                    }

                    items(state.measurements, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.dateIso} • Вес: ${m.weightKg} кг", style = MaterialTheme.typography.titleMedium)
                                    val details = listOfNotNull(
                                        m.waistCm?.let { "Талия $it" },
                                        m.chestCm?.let { "Грудь $it" },
                                        m.hipsCm?.let { "Бёдра $it" }
                                    ).joinToString(" • ")
                                    if (details.isNotBlank()) {
                                        Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteMeasurement(m.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(7, 14, 30).forEach { days ->
                                FilterChip(
                                    selected = state.rangeDays == days,
                                    onClick = { onSelectRangeDays(days) },
                                    label = { Text("За $days дн.") }
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp)),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Сводные отчёты", style = MaterialTheme.typography.titleLarge)
                                }
                                Text(
                                    "Сформируйте отчёт по рациону за ${state.rangeDays} дн. (записей: ${state.historyEntries.size}, дней с учётом: ${state.dailySummaries.size}).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { onGenerateReport(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_pdf_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("PDF-отчёт")
                                    }
                                    OutlinedButton(
                                        onClick = { onGenerateReport(false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_csv_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.TableChart, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("CSV (Excel)")
                                    }
                                }
                            }
                        }
                    }

                    state.lastExportedReport?.let { report ->
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Отчёт готов!", style = MaterialTheme.typography.titleMedium)
                                    Text("Файл: ${report.file.name}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Период: ${report.createdAtLabel}", style = MaterialTheme.typography.bodyMedium)
                                    Button(
                                        onClick = { shareExportedFile(context, report.file, report.isPdf) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Открыть / Поделиться")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Интеграция с Spring Boot (PostgreSQL)", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "Выгрузка серверных отчётов .xlsx (Apache POI) и .pdf из базы PostgreSQL, а также отправка суточной сводки на e-mail.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onDownloadServerExcel,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_server_xlsx_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.TableChart, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Серверный Excel (.xlsx)")
                                    }
                                    OutlinedButton(
                                        onClick = onDownloadServerPdf,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_server_pdf_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Серверный PDF")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onSendServerEmailDigest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("send_email_digest_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Email, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Сводка на e-mail (Spring)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMeasurementDialog) {
        val mergedForForm = mergeLatestKnownMeasurements(state.measurements, user.id, user.weightKg)
        AddMeasurementDialog(
            initialMeasurement = mergedForForm,
            onSave = { w, sh, ch, ar, wa, ab, hi, th ->
                onAddMeasurement(w, sh, ch, ar, wa, ab, hi, th)
                showAddMeasurementDialog = false
            },
            onDismiss = { showAddMeasurementDialog = false }
        )
    }
}

private fun mergeLatestKnownMeasurements(
    measurements: List<BodyMeasurementEntity>,
    userId: Long,
    fallbackWeightKg: Double
): BodyMeasurementEntity {
    val first = measurements.firstOrNull()
    var shoulders: Double? = null
    var chest: Double? = null
    var arms: Double? = null
    var waist: Double? = null
    var abdomen: Double? = null
    var hips: Double? = null
    var thigh: Double? = null
    for (m in measurements) {
        if (shoulders == null) shoulders = m.shouldersCm
        if (chest == null) chest = m.chestCm
        if (arms == null) arms = m.armsCm
        if (waist == null) waist = m.waistCm
        if (abdomen == null) abdomen = m.abdomenCm
        if (hips == null) hips = m.hipsCm
        if (thigh == null) thigh = m.thighCm
    }
    return BodyMeasurementEntity(
        userId = userId,
        dateIso = first?.dateIso ?: "",
        weightKg = first?.weightKg ?: fallbackWeightKg,
        shouldersCm = shoulders,
        chestCm = chest,
        armsCm = arms,
        waistCm = waist,
        abdomenCm = abdomen,
        hipsCm = hips,
        thighCm = thigh
    )
}

@Composable
private fun MeasurementMetricsGrid(measurement: BodyMeasurementEntity) {
    val metrics = listOfNotNull(
        "Вес" to "${measurement.weightKg} кг",
        measurement.shouldersCm?.let { "Плечи" to "$it см" },
        measurement.chestCm?.let { "Грудь" to "$it см" },
        measurement.armsCm?.let { "Руки" to "$it см" },
        measurement.waistCm?.let { "Талия" to "$it см" },
        measurement.abdomenCm?.let { "Живот" to "$it см" },
        measurement.hipsCm?.let { "Бёдра" to "$it см" },
        measurement.thighCm?.let { "Ноги" to "$it см" }
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Актуальные параметры (${measurement.dateIso})", style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            metrics.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (label, value) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddMeasurementDialog(
    initialMeasurement: BodyMeasurementEntity,
    onSave: (Double, Double?, Double?, Double?, Double?, Double?, Double?, Double?) -> Unit,
    onDismiss: () -> Unit
) {
    fun fmt(v: Double?): String = v?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""

    var weight by rememberSaveable { mutableStateOf(fmt(initialMeasurement.weightKg)) }
    var shoulders by rememberSaveable { mutableStateOf(fmt(initialMeasurement.shouldersCm)) }
    var chest by rememberSaveable { mutableStateOf(fmt(initialMeasurement.chestCm)) }
    var arms by rememberSaveable { mutableStateOf(fmt(initialMeasurement.armsCm)) }
    var waist by rememberSaveable { mutableStateOf(fmt(initialMeasurement.waistCm)) }
    var abdomen by rememberSaveable { mutableStateOf(fmt(initialMeasurement.abdomenCm)) }
    var hips by rememberSaveable { mutableStateOf(fmt(initialMeasurement.hipsCm)) }
    var thigh by rememberSaveable { mutableStateOf(fmt(initialMeasurement.thighCm)) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    fun parseOpt(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый замер тела") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it; errorText = null },
                    label = { Text("Вес (кг) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shoulders, onValueChange = { shoulders = it },
                        label = { Text("Плечи (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = chest, onValueChange = { chest = it },
                        label = { Text("Грудь (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = arms, onValueChange = { arms = it },
                        label = { Text("Руки (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waist, onValueChange = { waist = it },
                        label = { Text("Талия (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = abdomen, onValueChange = { abdomen = it },
                        label = { Text("Живот (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hips, onValueChange = { hips = it },
                        label = { Text("Бёдра (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = thigh, onValueChange = { thigh = it },
                    label = { Text("Ноги / бедро (см)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val wCheck = InputValidators.validateWeightKg(weight)
                if (!wCheck.isValid) {
                    errorText = wCheck.errorMessage
                    return@Button
                }
                onSave(
                    weight.trim().replace(',', '.').toDouble(),
                    parseOpt(shoulders),
                    parseOpt(chest),
                    parseOpt(arms),
                    parseOpt(waist),
                    parseOpt(abdomen),
                    parseOpt(hips),
                    parseOpt(thigh)
                )
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun shareExportedFile(context: Context, file: File, isPdf: Boolean) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val mime = when (file.extension.lowercase()) {
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "pdf" -> "application/pdf"
        else -> if (isPdf) "application/pdf" else "text/csv"
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Отправить отчёт CalorieCalc"))
}
