package ru.zonin.caloriecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNutritionRow
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.model.MealType
import java.io.File
import java.time.LocalDate

/**
 * Результат экспорта локального отчёта (PDF или CSV).
 */
data class ExportedReportInfo(
    val file: File,
    val isPdf: Boolean,
    val createdAtLabel: String
)

/**
 * Состояние экрана истории приёмов пищи, графиков КБЖУ, замеров тела и отчётов.
 */
data class AnalyticsUiState(
    val rangeDays: Int = 7,
    val mealFilter: MealType? = null,
    val dailySummaries: List<DailyNutritionRow> = emptyList(),
    val historyEntries: List<DiaryEntryEntity> = emptyList(),
    val measurements: List<BodyMeasurementEntity> = emptyList(),
    val lastExportedReport: ExportedReportInfo? = null,
    val statusMessage: String? = null
)

/**
 * ViewModel истории питания, аналитических графиков, замеров тела и генерации отчётов.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsAndTrackingViewModel(private val repository: CalorieRepository) : ViewModel() {

    private val currentUserState = MutableStateFlow<UserEntity?>(null)
    private val rangeDaysFlow = MutableStateFlow(7)
    private val mealFilterFlow = MutableStateFlow<MealType?>(null)
    private val exportedReportFlow = MutableStateFlow<ExportedReportInfo?>(null)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    private val summariesFlow = combine(currentUserState, rangeDaysFlow) { user, days ->
        user?.id to days
    }.flatMapLatest { (userId, days) ->
        if (userId == null) flowOf(emptyList())
        else {
            val end = LocalDate.now()
            val start = end.minusDays((days - 1).toLong())
            repository.observeDailySummaries(userId, start.toString(), end.toString())
        }
    }

    private val entriesFlow = combine(currentUserState, rangeDaysFlow) { user, days ->
        user?.id to days
    }.flatMapLatest { (userId, days) ->
        if (userId == null) flowOf(emptyList())
        else {
            val end = LocalDate.now()
            val start = end.minusDays((days - 1).toLong())
            repository.observeEntriesInRange(userId, start.toString(), end.toString())
        }
    }

    private val measurementsFlow = currentUserState.flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.observeMeasurements(user.id)
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        rangeDaysFlow,
        mealFilterFlow,
        summariesFlow,
        entriesFlow,
        measurementsFlow,
        exportedReportFlow,
        statusMessageFlow
    ) { values ->
        val days = values[0] as Int
        val mealFilter = values[1] as MealType?
        @Suppress("UNCHECKED_CAST")
        val summaries = values[2] as List<DailyNutritionRow>
        @Suppress("UNCHECKED_CAST")
        val allEntries = values[3] as List<DiaryEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val measurements = values[4] as List<BodyMeasurementEntity>
        val exported = values[5] as ExportedReportInfo?
        val status = values[6] as String?

        val filteredEntries = if (mealFilter == null) {
            allEntries
        } else {
            allEntries.filter { it.mealType == mealFilter }
        }

        AnalyticsUiState(
            rangeDays = days,
            mealFilter = mealFilter,
            dailySummaries = summaries,
            historyEntries = filteredEntries,
            measurements = measurements,
            lastExportedReport = exported,
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalyticsUiState()
    )

    fun bindUser(user: UserEntity?) {
        currentUserState.value = user
    }

    fun setRangeDays(days: Int) {
        rangeDaysFlow.value = days
    }

    fun setMealFilter(mealType: MealType?) {
        mealFilterFlow.value = mealType
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    fun addMeasurement(
        weightKg: Double,
        shouldersCm: Double?,
        chestCm: Double?,
        armsCm: Double?,
        waistCm: Double?,
        abdomenCm: Double?,
        hipsCm: Double?,
        thighCm: Double?
    ) {
        val userId = currentUserState.value?.id ?: return
        viewModelScope.launch {
            repository.addMeasurement(
                BodyMeasurementEntity(
                    userId = userId,
                    dateIso = LocalDate.now().toString(),
                    weightKg = weightKg,
                    shouldersCm = shouldersCm,
                    chestCm = chestCm,
                    armsCm = armsCm,
                    waistCm = waistCm,
                    abdomenCm = abdomenCm,
                    hipsCm = hipsCm,
                    thighCm = thighCm
                )
            )
            statusMessageFlow.value = "Замер и текущий вес ($weightKg кг) сохранены"
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteMeasurement(id)
            statusMessageFlow.value = "Запись замера удалена"
        }
    }

    fun generateReport(isPdf: Boolean) {
        val user = currentUserState.value ?: return
        val days = rangeDaysFlow.value
        val end = LocalDate.now()
        val start = end.minusDays((days - 1).toLong())
        viewModelScope.launch {
            runCatching {
                repository.generateLocalReport(
                    user = user,
                    startDateIso = start.toString(),
                    endDateIso = end.toString(),
                    isPdf = isPdf
                )
            }.onSuccess { file ->
                exportedReportFlow.value = ExportedReportInfo(
                    file = file,
                    isPdf = isPdf,
                    createdAtLabel = "${start} — $end"
                )
                statusMessageFlow.value = "Отчёт сохранён: ${file.name}"
            }.onFailure { err ->
                statusMessageFlow.value = "Ошибка генерации отчёта: ${err.localizedMessage}"
            }
        }
    }

    /** Скачивает серверный Excel (`.xlsx`) или PDF-отчёт с бэкенда Spring Boot. */
    fun downloadServerReport(format: String) {
        val days = rangeDaysFlow.value
        val end = LocalDate.now()
        val start = end.minusDays((days - 1).toLong())
        viewModelScope.launch {
            repository.downloadServerReport(
                startDateIso = start.toString(),
                endDateIso = end.toString(),
                format = format
            ).onSuccess { file ->
                exportedReportFlow.value = ExportedReportInfo(
                    file = file,
                    isPdf = format.equals("pdf", ignoreCase = true),
                    createdAtLabel = "$start — $end (Spring)"
                )
                statusMessageFlow.value = "Серверный отчёт (${format.uppercase()}) скачан: ${file.name}"
            }.onFailure { err ->
                statusMessageFlow.value = err.message ?: "Ошибка загрузки серверного отчёта"
            }
        }
    }

    /** Запрашивает отправку суточной e-mail сводки на бэкенде Spring Boot. */
    fun sendServerEmailDigest() {
        viewModelScope.launch {
            val todayIso = LocalDate.now().toString()
            repository.sendServerEmailDigest(todayIso)
                .onSuccess { status ->
                    statusMessageFlow.value = "${status.message} (${status.recipientEmail})"
                }
                .onFailure { err ->
                    statusMessageFlow.value = err.message ?: "Ошибка отправки e-mail уведомления"
                }
        }
    }
}
