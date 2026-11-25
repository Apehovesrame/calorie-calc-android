package ru.zonin.caloriecalc.domain.validation

import ru.zonin.caloriecalc.domain.model.MealType
import java.time.LocalDate
import java.time.Period

/**
 * Результат клиентской валидации поля или формы.
 *
 * @property isValid `true`, если данные соответствуют требованиям формата и диапазона.
 * @property errorMessage Сообщение об ошибке для отображения пользователю.
 */
data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
) {
    companion object {
        fun ok(): ValidationResult = ValidationResult(true, null)
        fun error(message: String): ValidationResult = ValidationResult(false, message)
    }
}

/**
 * Клиентские валидаторы входных данных.
 *
 * Обеспечивают проверку форматов и допустимых границ до сохранения в SQLite
 * и перед отправкой запросов на сервер Spring Boot.
 */
object InputValidators {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /** Проверяет корректность адреса электронной почты. */
    fun validateEmail(email: String): ValidationResult {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Введите email")
            !EMAIL_REGEX.matches(trimmed) -> ValidationResult.error("Некорректный формат email")
            else -> ValidationResult.ok()
        }
    }

    /** Проверяет пароль (не менее 6 символов, хотя бы одна буква и цифра). */
    fun validatePassword(password: String): ValidationResult {
        return when {
            password.length < 6 -> ValidationResult.error("Минимум 6 символов")
            !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
                ValidationResult.error("Пароль должен содержать буквы и цифры")
            else -> ValidationResult.ok()
        }
    }

    /** Проверяет имя пользователя или название позиции. */
    fun validateTitle(text: String, fieldLabel: String = "Название", minLength: Int = 2): ValidationResult {
        val trimmed = text.trim()
        return when {
            trimmed.length < minLength ->
                ValidationResult.error("$fieldLabel должно содержать не менее $minLength симв.")
            trimmed.length > 100 ->
                ValidationResult.error("$fieldLabel не должно превышать 100 символов")
            else -> ValidationResult.ok()
        }
    }

    /** Проверяет рост в сантиметрах (100–250 см). */
    fun validateHeightCm(text: String): ValidationResult {
        val value = text.trim().toIntOrNull()
            ?: return ValidationResult.error("Введите целое число (см)")
        return if (value in 100..250) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Рост должен быть от 100 до 250 см")
        }
    }

    /** Проверяет вес в килограммах (30–300 кг). */
    fun validateWeightKg(text: String): ValidationResult {
        val normalized = text.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull()
            ?: return ValidationResult.error("Введите число (кг)")
        return if (value in 30.0..300.0) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Вес должен быть от 30 до 300 кг")
        }
    }

    /** Проверяет дату рождения в формате ISO `yyyy-MM-dd` и возраст 12–110 лет. */
    fun validateBirthDateIso(dateIso: String): ValidationResult {
        val date = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull()
            ?: return ValidationResult.error("Формат даты: ГГГГ-ММ-ДД")
        val age = Period.between(date, LocalDate.now()).years
        return if (age in 12..110) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Возраст должен быть от 12 до 110 лет")
        }
    }

    /** Проверяет массу порции или ингредиента в граммах (1–5000 г). */
    fun validateGrams(text: String): ValidationResult {
        val normalized = text.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull()
            ?: return ValidationResult.error("Введите граммовку числом")
        return if (value in 1.0..5000.0) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Масса должна быть от 1 до 5000 г")
        }
    }

    /** Проверяет калорийность продукта на 100 г (0–950 ккал). */
    fun validateCaloriesPer100g(text: String): ValidationResult {
        val normalized = text.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull()
            ?: return ValidationResult.error("Введите калорийность")
        return if (value in 0.0..950.0) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Калорийность на 100 г: от 0 до 950 ккал")
        }
    }

    /** Проверяет значение макронутриента на 100 г продукта (0–100 г). */
    fun validateMacroPer100g(text: String, fieldName: String): ValidationResult {
        val normalized = text.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull()
            ?: return ValidationResult.error("Введите число для поля «$fieldName»")
        return if (value in 0.0..100.0) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("$fieldName на 100 г: от 0 до 100 г")
        }
    }

    /** Проверяет, что сумма долей Б/Ж/У равна 100%. */
    fun validateMacroPercentages(proteinPct: Int, fatPct: Int, carbsPct: Int): ValidationResult {
        if (proteinPct < 0 || fatPct < 0 || carbsPct < 0) {
            return ValidationResult.error("Проценты не могут быть отрицательными")
        }
        val sum = proteinPct + fatPct + carbsPct
        return if (sum == 100) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Сумма процентов БЖУ должна быть 100% (сейчас $sum%)")
        }
    }

    /** Проверяет, что распределение калорий по приёмам пищи даёт 100%. */
    fun validateMealDistribution(distribution: Map<MealType, Int>): ValidationResult {
        val values = MealType.entries.map { distribution[it] ?: 0 }
        if (values.any { it < 0 || it > 100 }) {
            return ValidationResult.error("Доля каждого приёма пищи должна быть 0–100%")
        }
        val sum = values.sum()
        return if (sum == 100) {
            ValidationResult.ok()
        } else {
            ValidationResult.error("Сумма долей приёмов пищи должна быть 100% (сейчас $sum%)")
        }
    }
}
