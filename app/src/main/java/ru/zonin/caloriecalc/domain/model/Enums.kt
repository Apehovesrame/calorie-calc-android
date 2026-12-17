package ru.zonin.caloriecalc.domain.model

/**
 * Роль пользователя в системе «Сервис расчёта калорийности блюд».
 *
 * Определяет доступный интерфейс и права (обычный пользователь или администратор),
 * синхронизировано с ролевой моделью Spring-бэкенда.
 *
 * @property displayName Отображаемое название роли на русском языке.
 */
enum class UserRole(val displayName: String) {
    USER("Пользователь"),
    ADMIN("Администратор")
}

/**
 * Пол пользователя, используемый в формуле Миффлина — Сан Жеора для расчёта базового метаболизма.
 *
 * @property displayName Отображаемое название.
 */
enum class Gender(val displayName: String) {
    MALE("Мужской"),
    FEMALE("Женский")
}

/**
 * Цель пользователя по изменению веса и телосложения.
 *
 * @property displayName Название цели для отображения в интерфейсе и опросе.
 * @property description Краткое пояснение влияния на суточную калорийность.
 * @property calorieMultiplier Множитель корректировки суточной нормы относительно TDEE.
 */
enum class FitnessGoal(
    val displayName: String,
    val description: String,
    val calorieMultiplier: Double
) {
    LOSE_WEIGHT(
        displayName = "Похудеть",
        description = "Умеренный дефицит −15% для безопасного снижения веса",
        calorieMultiplier = 0.85
    ),
    MAINTAIN(
        displayName = "Поддерживать форму",
        description = "Баланс калорий для сохранения текущего веса",
        calorieMultiplier = 1.0
    ),
    GAIN_MUSCLE(
        displayName = "Набрать мышечную массу",
        description = "Профицит +15% с повышенным акцентом на белок",
        calorieMultiplier = 1.15
    )
}

/**
 * Уровень физической активности пользователя.
 *
 * @property displayName Краткое название уровня активности.
 * @property description Описание недельной нагрузки.
 * @property factor Коэффициент PAL для расчёта общего расхода энергии (TDEE).
 */
enum class ActivityLevel(
    val displayName: String,
    val description: String,
    val factor: Double
) {
    SEDENTARY("Минимальная", "Сидячая работа, без регулярного спорта", 1.2),
    LIGHT("Лёгкая", "Лёгкие тренировки 1–3 раза в неделю", 1.375),
    MODERATE("Средняя", "Умеренные тренировки 3–5 раз в неделю", 1.55),
    ACTIVE("Высокая", "Интенсивный спорт 6–7 раз в неделю", 1.725),
    VERY_ACTIVE("Экстремальная", "Спорт 2 раза в день или тяжёлый труд", 1.9)
}

/**
 * Приёмы пищи в дневнике питания.
 *
 * @property displayName Локализованное название приёма пищи.
 * @property defaultPercent Доля суточной нормы калорий по умолчанию (в сумме 100%).
 */
enum class MealType(
    val displayName: String,
    val defaultPercent: Int
) {
    BREAKFAST("Завтрак", 30),
    SECOND_BREAKFAST("Второй завтрак", 0),
    LUNCH("Обед", 40),
    AFTERNOON_SNACK("Полдник", 0),
    DINNER("Ужин", 20),
    SNACK("Перекус", 10);

    companion object {
        val defaultEnabledSet: Set<MealType> = setOf(BREAKFAST, LUNCH, DINNER, SNACK)
    }
}

/**
 * Тип категории в базе данных.
 */
enum class CategoryType {
    PRODUCT,
    RECIPE
}

/**
 * Тип элемента, добавленного в дневник питания.
 */
enum class DiaryItemType {
    PRODUCT,
    RECIPE,
    QUICK
}

/**
 * Виды физической активности и метаболический эквивалент (MET) для расчёта потраченных калорий.
 */
enum class WorkoutType(
    val displayName: String,
    val met: Double
) {
    WALKING("Ходьба", 3.8),
    RUNNING("Бег", 8.5),
    GYM("Силовая / Зал", 5.5),
    CYCLING("Велосипед", 6.8),
    SWIMMING("Плавание", 7.0),
    CARDIO("Кардио / HIIT", 9.0),
    YOGA("Йога / Растяжка", 3.0),
    OTHER("Другая тренировка", 5.0)
}

/**
 * Интенсивность нагрузки для пользовательской («Другой») тренировки.
 */
enum class WorkoutIntensity(
    val displayName: String,
    val met: Double
) {
    LIGHT("Лёгкая", 3.0),
    MODERATE("Средняя", 5.0),
    HIGH("Высокая", 8.0)
}

/**
 * Настроение и самочувствие в заметке к дню.
 */
enum class MoodLevel(
    val displayName: String,
    val emoji: String
) {
    STRESSED("Очень плохое", "😣"),
    TIRED("Плохое", "😕"),
    NEUTRAL("Нормальное", "😐"),
    GOOD("Неплохое", "😌"),
    GREAT("Отличное", "😄")
}

/**
 * Режим оформления темы интерфейса.
 *
 * @property displayName Название режима темы.
 */
enum class AppThemeMode(val displayName: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

/**
 * Режим источника данных приложения.
 *
 * Позволяет работать автономно с локальной SQLite БД (Room) или переключаться
 * на REST API Spring-бэкенда с PostgreSQL.
 *
 * @property displayName Название режима источника данных.
 */
enum class DataSourceMode(val displayName: String) {
    LOCAL_SQL("Локальная БД SQL (Room)"),
    REMOTE_SPRING("Сервер Spring Boot (REST API)")
}
