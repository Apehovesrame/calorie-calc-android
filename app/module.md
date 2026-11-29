# Module app

Мобильное приложение **CalorieCalc — «Сервис расчёта калорийности блюд»** (Android, Kotlin, Jetpack Compose, Material 3).

## Архитектура проекта

Приложение построено по многослойной архитектуре **MVVM + Repository**:

- **Domain (`ru.zonin.caloriecalc.domain`)** — перечисления ролей и целей (`UserRole`, `FitnessGoal`, `ActivityLevel`, `MealType`), калькулятор суточных норм по формуле Миффлина — Сан Жеора, расчёт ИМТ, калькулятор рецептов (`NutritionCalculator`) и клиентские валидаторы (`InputValidators`).
- **Data (`ru.zonin.caloriecalc.data`)** — локальная SQL-база Room (`CalorieDatabase`, сущности и DAO с явными SQL-запросами `SELECT`/`INSERT`/`UPDATE`/`DELETE`/`JOIN`), стартовые данные (`SeedData`), DataStore настроек (`AppPreferences`), генератор PDF/CSV отчётов (`ReportExporter`), а также Retrofit-контракт (`SpringCalorieApi`) для интеграции с Spring Boot и PostgreSQL.
- **UI (`ru.zonin.caloriecalc.ui`)** — адаптивный интерфейс Material 3 (светлая и тёмная темы, `NavigationBar` для смартфонов и `NavigationRail` для планшетов) и набор `StateFlow` ViewModel.
