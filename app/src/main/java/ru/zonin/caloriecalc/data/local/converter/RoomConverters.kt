package ru.zonin.caloriecalc.data.local.converter

import androidx.room.TypeConverter
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.model.WorkoutType

/**
 * Конвертеры перечислимых типов Kotlin для хранения в столбцах SQLite (Room).
 */
class RoomConverters {
    @TypeConverter fun fromUserRole(value: UserRole): String = value.name
    @TypeConverter fun toUserRole(value: String): UserRole = UserRole.valueOf(value)

    @TypeConverter fun fromGender(value: Gender): String = value.name
    @TypeConverter fun toGender(value: String): Gender = Gender.valueOf(value)

    @TypeConverter fun fromFitnessGoal(value: FitnessGoal): String = value.name
    @TypeConverter fun toFitnessGoal(value: String): FitnessGoal = FitnessGoal.valueOf(value)

    @TypeConverter fun fromActivityLevel(value: ActivityLevel): String = value.name
    @TypeConverter fun toActivityLevel(value: String): ActivityLevel = ActivityLevel.valueOf(value)

    @TypeConverter fun fromMealType(value: MealType): String = value.name
    @TypeConverter fun toMealType(value: String): MealType = MealType.valueOf(value)

    @TypeConverter fun fromCategoryType(value: CategoryType): String = value.name
    @TypeConverter fun toCategoryType(value: String): CategoryType = CategoryType.valueOf(value)

    @TypeConverter fun fromDiaryItemType(value: DiaryItemType): String = value.name
    @TypeConverter fun toDiaryItemType(value: String): DiaryItemType = DiaryItemType.valueOf(value)

    @TypeConverter fun fromWorkoutType(value: WorkoutType): String = value.name
    @TypeConverter fun toWorkoutType(value: String): WorkoutType = runCatching { WorkoutType.valueOf(value) }.getOrDefault(WorkoutType.OTHER)
}
