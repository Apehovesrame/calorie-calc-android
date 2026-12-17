package ru.zonin.caloriecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.preferences.AppSettings
import ru.zonin.caloriecalc.data.preferences.DiarySettings
import ru.zonin.caloriecalc.data.preferences.FastingState
import ru.zonin.caloriecalc.data.preferences.NotificationPreferences
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.AppThemeMode
import ru.zonin.caloriecalc.domain.model.DataSourceMode
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.notifications.ReminderScheduler

/**
 * Состояние глобальной сессии приложения (авторизация, онбординг, пользователь, настройки).
 */
data class SessionUiState(
    val isInitializing: Boolean = true,
    val currentUser: UserEntity? = null,
    val settings: AppSettings = AppSettings(),
    val authError: String? = null,
    val statusMessage: String? = null,
    val forceSurveyMode: Boolean = false
)

/**
 * ViewModel управления авторизацией, мини-опросом пользователя, нормами ККБЖУ,
 * темой оформления и настройками подключения к Spring Boot API.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val repository: CalorieRepository,
    private val reminderScheduler: ReminderScheduler? = null
) : ViewModel() {

    private val isInitialized = MutableStateFlow(false)
    private val authError = MutableStateFlow<String?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val forceSurveyMode = MutableStateFlow(false)

    private val currentUserFlow = repository.settingsFlow.flatMapLatest { settings ->
        val userId = settings.currentUserId
        if (userId == null) flowOf(null) else repository.observeUser(userId)
    }

    val sessionState: StateFlow<SessionUiState> = combine(
        isInitialized,
        currentUserFlow,
        repository.settingsFlow,
        authError,
        statusMessage,
        forceSurveyMode
    ) { values ->
        val initialized = values[0] as Boolean
        val user = values[1] as UserEntity?
        val settings = values[2] as AppSettings
        val err = values[3] as String?
        val msg = values[4] as String?
        val survey = values[5] as Boolean
        SessionUiState(
            isInitializing = !initialized,
            currentUser = user,
            settings = settings,
            authError = err,
            statusMessage = msg,
            forceSurveyMode = survey
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SessionUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val settings = repository.settingsFlow.first()
            reminderScheduler?.syncSchedules(settings.notifications)
            isInitialized.value = true
        }
    }

    fun clearMessages() {
        authError.value = null
        statusMessage.value = null
    }

    fun login(email: String, password: String) {
        val emailCheck = InputValidators.validateEmail(email)
        if (!emailCheck.isValid) {
            authError.value = emailCheck.errorMessage
            return
        }
        if (password.isBlank()) {
            authError.value = "Введите пароль"
            return
        }
        viewModelScope.launch {
            authError.value = null
            repository.login(email, password).onFailure {
                authError.value = it.message ?: "Ошибка авторизации"
            }
        }
    }

    fun register(fullName: String, email: String, password: String) {
        val nameCheck = InputValidators.validateTitle(fullName, "Имя")
        if (!nameCheck.isValid) {
            authError.value = nameCheck.errorMessage
            return
        }
        val emailCheck = InputValidators.validateEmail(email)
        if (!emailCheck.isValid) {
            authError.value = emailCheck.errorMessage
            return
        }
        val passCheck = InputValidators.validatePassword(password)
        if (!passCheck.isValid) {
            authError.value = passCheck.errorMessage
            return
        }
        viewModelScope.launch {
            authError.value = null
            repository.register(email, password, fullName).onFailure {
                authError.value = it.message ?: "Не удалось создать аккаунт"
            }
        }
    }

    fun quickDemoLogin(role: UserRole) {
        viewModelScope.launch {
            authError.value = null
            repository.quickDemoLogin(role).onFailure {
                authError.value = it.message
            }
        }
    }

    fun openOnboardingSurveyAgain() {
        forceSurveyMode.value = true
    }

    fun cancelSurveyReplay() {
        forceSurveyMode.value = false
    }

    fun completeOnboardingSurvey(
        userId: Long,
        gender: Gender,
        birthDateIso: String,
        heightCm: Int,
        weightKg: Double,
        targetWeightKg: Double,
        goal: FitnessGoal,
        activityLevel: ActivityLevel
    ) {
        viewModelScope.launch {
            repository.saveOnboardingAndCalculateTargets(
                userId = userId,
                gender = gender,
                birthDateIso = birthDateIso,
                heightCm = heightCm,
                weightKg = weightKg,
                targetWeightKg = targetWeightKg,
                goal = goal,
                activityLevel = activityLevel
            )
            forceSurveyMode.value = false
            statusMessage.value = "Индивидуальная норма ККБЖУ рассчитана и сохранена"
        }
    }

    fun updateManualMacroTargets(
        userId: Long,
        caloriesTarget: Int,
        proteinTargetG: Int,
        fatTargetG: Int,
        carbsTargetG: Int,
        waterTargetMl: Int
    ) {
        viewModelScope.launch {
            repository.updateManualMacroTargets(
                userId = userId,
                caloriesTarget = caloriesTarget,
                proteinTargetG = proteinTargetG,
                fatTargetG = fatTargetG,
                carbsTargetG = carbsTargetG,
                waterTargetMl = waterTargetMl
            )
            statusMessage.value = "Суточные нормы обновлены"
        }
    }

    fun recalculateTargetsFromProfile(user: UserEntity) {
        val age = NutritionCalculator.calculateAgeYears(user.birthDateIso)
        val result = NutritionCalculator.calculateDailyTargets(
            gender = user.gender,
            ageYears = age,
            heightCm = user.heightCm,
            weightKg = user.weightKg,
            activityLevel = user.activityLevel,
            goal = user.goal
        )
        updateManualMacroTargets(
            userId = user.id,
            caloriesTarget = result.caloriesTarget,
            proteinTargetG = result.proteinTargetG,
            fatTargetG = result.fatTargetG,
            carbsTargetG = result.carbsTargetG,
            waterTargetMl = result.waterTargetMl
        )
    }

    fun updateMealDistribution(userId: Long, distribution: Map<MealType, Int>) {
        val check = InputValidators.validateMealDistribution(distribution)
        if (!check.isValid) {
            statusMessage.value = check.errorMessage
            return
        }
        viewModelScope.launch {
            repository.updateMealDistribution(userId, distribution)
            statusMessage.value = "Распределение приёмов пищи сохранено"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun updateDiarySettings(diarySettings: DiarySettings) {
        viewModelScope.launch {
            val prevSettings = sessionState.value.settings
            val prevMeals = prevSettings.diarySettings.visibleMeals
            repository.updateDiarySettings(diarySettings)
            if (prevMeals != diarySettings.visibleMeals) {
                var updatedNotif = prevSettings.notifications
                MealType.entries.forEach { meal ->
                    if (meal !in diarySettings.visibleMeals && updatedNotif.isMealEnabled(meal)) {
                        updatedNotif = updatedNotif.withMeal(meal, false, updatedNotif.mealTime(meal))
                    }
                }
                if (updatedNotif != prevSettings.notifications) {
                    repository.updateNotifications(updatedNotif)
                }
                reminderScheduler?.syncSchedules(updatedNotif, diarySettings.visibleMeals)
            }
        }
    }

    fun updateFastingState(state: FastingState) {
        viewModelScope.launch {
            repository.setFastingState(state)
            statusMessage.value = if (state.active) {
                "Интервальное голодание ${state.protocol} запущено"
            } else {
                "Интервал голодания завершён"
            }
        }
    }

    fun addManualSteps(delta: Int) {
        viewModelScope.launch {
            repository.addManualSteps(delta)
        }
    }

    fun setDailyStepGoal(goalSteps: Int) {
        viewModelScope.launch {
            repository.setDailyStepGoal(goalSteps)
            statusMessage.value = "Цель по шагам: $goalSteps"
        }
    }

    fun setDataSourceConfig(mode: DataSourceMode, baseUrl: String) {
        viewModelScope.launch {
            repository.setDataSourceConfig(mode, baseUrl)
            statusMessage.value = "Режим данных: ${mode.displayName}"
        }
    }

    fun testSpringConnection(baseUrl: String) {
        viewModelScope.launch {
            val result = repository.testSpringBackendConnection(baseUrl)
            statusMessage.value = result.getOrElse {
                "Сервер Spring недоступен (${it.localizedMessage ?: "нет соединения"}). Работает локальная SQL БД."
            }
        }
    }

    fun syncSpringData() {
        viewModelScope.launch {
            statusMessage.value = repository.syncSpringData().getOrElse {
                it.message ?: "Не удалось выполнить синхронизацию с Spring Boot"
            }
        }
    }

    fun updateProfileParameters(
        userId: Long,
        fullName: String? = null,
        gender: Gender? = null,
        birthDateIso: String? = null,
        heightCm: Int? = null,
        weightKg: Double? = null,
        targetWeightKg: Double? = null,
        goal: FitnessGoal? = null,
        activityLevel: ActivityLevel? = null,
        recalculateTargets: Boolean = true
    ) {
        viewModelScope.launch {
            repository.updateProfileParameters(
                userId = userId,
                fullName = fullName,
                gender = gender,
                birthDateIso = birthDateIso,
                heightCm = heightCm,
                weightKg = weightKg,
                targetWeightKg = targetWeightKg,
                goal = goal,
                activityLevel = activityLevel,
                recalculateTargets = recalculateTargets
            )
            statusMessage.value = if (recalculateTargets) {
                "Параметр обновлён, норма ККБЖУ пересчитана"
            } else {
                "Профиль обновлён"
            }
        }
    }

    fun updateNotifications(notifications: NotificationPreferences) {
        viewModelScope.launch {
            val visibleMeals = sessionState.value.settings.diarySettings.visibleMeals
            var sanitized = notifications
            MealType.entries.forEach { meal ->
                if (meal !in visibleMeals && sanitized.isMealEnabled(meal)) {
                    sanitized = sanitized.withMeal(meal, false, sanitized.mealTime(meal))
                }
            }
            repository.updateNotifications(sanitized)
            reminderScheduler?.syncSchedules(sanitized, visibleMeals)
            statusMessage.value = "Расписание системных уведомлений обновлено"
        }
    }

    fun sendTestReminderNotification() {
        val sent = reminderScheduler?.sendTestNotificationNow() ?: false
        statusMessage.value = if (sent) {
            "Тестовое системное уведомление отправлено"
        } else {
            "Разрешите отправку уведомлений в настройках Android"
        }
    }

    fun logout() {
        viewModelScope.launch {
            forceSurveyMode.value = false
            repository.logout()
        }
    }

    fun deleteAccount(userId: Long) {
        viewModelScope.launch {
            forceSurveyMode.value = false
            repository.deleteAccount(userId)
            statusMessage.value = "Аккаунт удалён"
        }
    }
}

/**
 * Фабрика создания ViewModel с передачей [CalorieRepository] и [ReminderScheduler].
 */
class CalorieViewModelFactory(
    private val repository: CalorieRepository,
    private val reminderScheduler: ReminderScheduler? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AppViewModel::class.java) -> AppViewModel(repository, reminderScheduler) as T
            modelClass.isAssignableFrom(DiaryViewModel::class.java) -> DiaryViewModel(repository) as T
            modelClass.isAssignableFrom(CatalogAndRecipeViewModel::class.java) -> CatalogAndRecipeViewModel(repository) as T
            modelClass.isAssignableFrom(AnalyticsAndTrackingViewModel::class.java) -> AnalyticsAndTrackingViewModel(repository) as T
            modelClass.isAssignableFrom(AdminViewModel::class.java) -> AdminViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
