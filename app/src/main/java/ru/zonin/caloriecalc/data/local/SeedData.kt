package ru.zonin.caloriecalc.data.local

import android.content.Context
import com.google.gson.JsonParser
import ru.zonin.caloriecalc.data.local.entity.ActivityLogEntity
import ru.zonin.caloriecalc.data.local.entity.BodyMeasurementEntity
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DailyNoteEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeIngredientEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.local.entity.WaterLogEntity
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.calculator.NutritionSummary
import ru.zonin.caloriecalc.domain.model.ActivityLevel
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.FitnessGoal
import ru.zonin.caloriecalc.domain.model.Gender
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.model.WorkoutType
import java.security.MessageDigest
import java.time.LocalDate

/**
 * Утилита криптографического хеширования паролей для локального хранилища.
 */
object PasswordHasher {
    /** Возвращает SHA-256 хеш пароля в шестнадцатеричном формате. */
    fun sha256(plainPassword: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(plainPassword.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Начальное наполнение базы данных SQLite демонстрационными пользователями,
 * категориями, продуктами, рецептами, историей приёмов пищи и замерами тела.
 */
object SeedData {

    suspend fun populateIfEmpty(database: CalorieDatabase) {
        val userDao = database.userDao()
        if (userDao.countUsers() > 0) return

        val today = LocalDate.now()

        // 1. Пользователи (Обычный пользователь + Администратор)
        val demoTargets = NutritionCalculator.calculateDailyTargets(
            gender = Gender.MALE,
            ageYears = 23,
            heightCm = 181,
            weightKg = 78.5,
            activityLevel = ActivityLevel.MODERATE,
            goal = FitnessGoal.MAINTAIN
        )

        val userId = userDao.insertUser(
            UserEntity(
                email = "m.zonin@mail.ru",
                passwordHash = PasswordHasher.sha256("User123"),
                fullName = "Михаил Зонин",
                role = UserRole.USER,
                gender = Gender.MALE,
                birthDateIso = "2003-02-05",
                heightCm = 181,
                weightKg = 78.5,
                targetWeightKg = 75.0,
                goal = FitnessGoal.MAINTAIN,
                activityLevel = ActivityLevel.MODERATE,
                dailyCaloriesTarget = demoTargets.caloriesTarget,
                proteinTargetG = demoTargets.proteinTargetG,
                fatTargetG = demoTargets.fatTargetG,
                carbsTargetG = demoTargets.carbsTargetG,
                waterTargetMl = demoTargets.waterTargetMl,
                onboardingCompleted = true,
                isActive = true,
                createdAtIso = today.minusDays(14).toString()
            )
        )

        val adminTargets = NutritionCalculator.calculateDailyTargets(
            gender = Gender.FEMALE,
            ageYears = 28,
            heightCm = 168,
            weightKg = 60.0,
            activityLevel = ActivityLevel.LIGHT,
            goal = FitnessGoal.MAINTAIN
        )

        userDao.insertUser(
            UserEntity(
                email = "admin@caloriecalc.ru",
                passwordHash = PasswordHasher.sha256("Admin123"),
                fullName = "Администратор системы",
                role = UserRole.ADMIN,
                gender = Gender.FEMALE,
                birthDateIso = "1998-06-15",
                heightCm = 168,
                weightKg = 60.0,
                targetWeightKg = 60.0,
                goal = FitnessGoal.MAINTAIN,
                activityLevel = ActivityLevel.LIGHT,
                dailyCaloriesTarget = adminTargets.caloriesTarget,
                proteinTargetG = adminTargets.proteinTargetG,
                fatTargetG = adminTargets.fatTargetG,
                carbsTargetG = adminTargets.carbsTargetG,
                waterTargetMl = adminTargets.waterTargetMl,
                onboardingCompleted = true,
                isActive = true,
                createdAtIso = today.minusDays(30).toString()
            )
        )

        // 2. Категории продуктов и рецептов
        val categoryDao = database.categoryDao()
        val catGrains = categoryDao.insertCategory(CategoryEntity(name = "Крупы и злаки", type = CategoryType.PRODUCT, iconKey = "grain"))
        val catMeat = categoryDao.insertCategory(CategoryEntity(name = "Мясо и птица", type = CategoryType.PRODUCT, iconKey = "meat"))
        val catFish = categoryDao.insertCategory(CategoryEntity(name = "Рыба и морепродукты", type = CategoryType.PRODUCT, iconKey = "fish"))
        val catDairy = categoryDao.insertCategory(CategoryEntity(name = "Молочные и яйца", type = CategoryType.PRODUCT, iconKey = "dairy"))
        val catVeggies = categoryDao.insertCategory(CategoryEntity(name = "Овощи и зелень", type = CategoryType.PRODUCT, iconKey = "veg"))
        val catFruits = categoryDao.insertCategory(CategoryEntity(name = "Фрукты и ягоды", type = CategoryType.PRODUCT, iconKey = "fruit"))
        val catNutsOil = categoryDao.insertCategory(CategoryEntity(name = "Орехи, масла, соусы", type = CategoryType.PRODUCT, iconKey = "oil"))
        val catBakery = categoryDao.insertCategory(CategoryEntity(name = "Хлеб и выпечка", type = CategoryType.PRODUCT, iconKey = "bakery"))
        val catDrinks = categoryDao.insertCategory(CategoryEntity(name = "Напитки", type = CategoryType.PRODUCT, iconKey = "drink"))

        val recCatBreakfast = categoryDao.insertCategory(CategoryEntity(name = "Завтраки", type = CategoryType.RECIPE, iconKey = "breakfast"))
        val recCatMain = categoryDao.insertCategory(CategoryEntity(name = "Основные блюда", type = CategoryType.RECIPE, iconKey = "main"))
        val recCatSalad = categoryDao.insertCategory(CategoryEntity(name = "Салаты", type = CategoryType.RECIPE, iconKey = "salad"))
        val recCatSoup = categoryDao.insertCategory(CategoryEntity(name = "Супы", type = CategoryType.RECIPE, iconKey = "soup"))
        val recCatDessert = categoryDao.insertCategory(CategoryEntity(name = "ПП-десерты и смузи", type = CategoryType.RECIPE, iconKey = "dessert"))

        // 3. Справочник продуктов (~36 позиций с реальным КБЖУ на 100 г)
        val productsList = listOf(
            // Крупы и злаки
            ProductEntity(name = "Овсяные хлопья Геркулес", categoryId = catGrains, caloriesPer100g = 352.0, proteinPer100g = 12.3, fatPer100g = 6.2, carbsPer100g = 61.8, fiberPer100g = 8.0, defaultServingG = 60, barcode = "4607025390011"),
            ProductEntity(name = "Гречневая крупа (сухая)", categoryId = catGrains, caloriesPer100g = 313.0, proteinPer100g = 12.6, fatPer100g = 3.3, carbsPer100g = 62.1, fiberPer100g = 11.3, defaultServingG = 80),
            ProductEntity(name = "Рис варёный", categoryId = catGrains, caloriesPer100g = 116.0, proteinPer100g = 2.8, fatPer100g = 0.4, carbsPer100g = 24.6, fiberPer100g = 0.4, defaultServingG = 200),
            ProductEntity(name = "Макароны из твёрдых сортов (варёные)", categoryId = catGrains, caloriesPer100g = 131.0, proteinPer100g = 4.5, fatPer100g = 0.8, carbsPer100g = 26.2, fiberPer100g = 1.5, defaultServingG = 200),
            ProductEntity(name = "Киноа варёная", categoryId = catGrains, caloriesPer100g = 120.0, proteinPer100g = 4.4, fatPer100g = 1.9, carbsPer100g = 21.3, fiberPer100g = 2.8, defaultServingG = 150),

            // Мясо и птица
            ProductEntity(name = "Куриное филе (грудка)", categoryId = catMeat, caloriesPer100g = 113.0, proteinPer100g = 23.6, fatPer100g = 1.9, carbsPer100g = 0.4, fiberPer100g = 0.0, defaultServingG = 150),
            ProductEntity(name = "Филе индейки", categoryId = catMeat, caloriesPer100g = 115.0, proteinPer100g = 24.0, fatPer100g = 1.5, carbsPer100g = 0.2, fiberPer100g = 0.0, defaultServingG = 150),
            ProductEntity(name = "Говядина нежирная (вырезка)", categoryId = catMeat, caloriesPer100g = 158.0, proteinPer100g = 22.2, fatPer100g = 7.1, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 150),
            ProductEntity(name = "Куриное бедро без кожи", categoryId = catMeat, caloriesPer100g = 148.0, proteinPer100g = 19.5, fatPer100g = 7.8, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 140),

            // Рыба и морепродукты
            ProductEntity(name = "Лосось (сёмга) свежий", categoryId = catFish, caloriesPer100g = 208.0, proteinPer100g = 20.4, fatPer100g = 13.4, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 150),
            ProductEntity(name = "Тунец консервированный в с/с", categoryId = catFish, caloriesPer100g = 96.0, proteinPer100g = 21.0, fatPer100g = 1.0, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 120),
            ProductEntity(name = "Треска филе", categoryId = catFish, caloriesPer100g = 78.0, proteinPer100g = 17.5, fatPer100g = 0.7, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 180),
            ProductEntity(name = "Креветки отварные", categoryId = catFish, caloriesPer100g = 95.0, proteinPer100g = 20.5, fatPer100g = 1.3, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 120),

            // Молочные и яйца
            ProductEntity(name = "Яйцо куриное", categoryId = catDairy, caloriesPer100g = 147.0, proteinPer100g = 12.6, fatPer100g = 9.9, carbsPer100g = 0.8, fiberPer100g = 0.0, defaultServingG = 100),
            ProductEntity(name = "Творог 5%", categoryId = catDairy, caloriesPer100g = 121.0, proteinPer100g = 17.2, fatPer100g = 5.0, carbsPer100g = 1.8, fiberPer100g = 0.0, defaultServingG = 180),
            ProductEntity(name = "Йогурт греческий 2%", categoryId = catDairy, caloriesPer100g = 67.0, proteinPer100g = 8.0, fatPer100g = 2.0, carbsPer100g = 4.2, fiberPer100g = 0.0, defaultServingG = 150),
            ProductEntity(name = "Молоко 2.5%", categoryId = catDairy, caloriesPer100g = 52.0, proteinPer100g = 2.9, fatPer100g = 2.5, carbsPer100g = 4.7, fiberPer100g = 0.0, defaultServingG = 200, barcode = "4607025390028"),
            ProductEntity(name = "Сыр Моцарелла лёгкий", categoryId = catDairy, caloriesPer100g = 215.0, proteinPer100g = 22.0, fatPer100g = 13.0, carbsPer100g = 1.5, fiberPer100g = 0.0, defaultServingG = 40),

            // Овощи и зелень
            ProductEntity(name = "Помидоры свежие", categoryId = catVeggies, caloriesPer100g = 20.0, proteinPer100g = 0.9, fatPer100g = 0.2, carbsPer100g = 3.9, fiberPer100g = 1.2, defaultServingG = 150),
            ProductEntity(name = "Огурцы свежие", categoryId = catVeggies, caloriesPer100g = 15.0, proteinPer100g = 0.8, fatPer100g = 0.1, carbsPer100g = 2.8, fiberPer100g = 0.7, defaultServingG = 150),
            ProductEntity(name = "Брокколи", categoryId = catVeggies, caloriesPer100g = 34.0, proteinPer100g = 2.8, fatPer100g = 0.4, carbsPer100g = 6.6, fiberPer100g = 2.6, defaultServingG = 150),
            ProductEntity(name = "Авокадо", categoryId = catVeggies, caloriesPer100g = 160.0, proteinPer100g = 2.0, fatPer100g = 14.7, carbsPer100g = 1.8, fiberPer100g = 6.7, defaultServingG = 80),
            ProductEntity(name = "Картофель запечённый", categoryId = catVeggies, caloriesPer100g = 93.0, proteinPer100g = 2.5, fatPer100g = 0.1, carbsPer100g = 21.1, fiberPer100g = 2.2, defaultServingG = 200),
            ProductEntity(name = "Салат айсберг / микс зелени", categoryId = catVeggies, caloriesPer100g = 14.0, proteinPer100g = 0.9, fatPer100g = 0.1, carbsPer100g = 2.9, fiberPer100g = 1.2, defaultServingG = 70),
            ProductEntity(name = "Перец болгарский", categoryId = catVeggies, caloriesPer100g = 27.0, proteinPer100g = 1.3, fatPer100g = 0.1, carbsPer100g = 5.3, fiberPer100g = 1.7, defaultServingG = 120),

            // Фрукты и ягоды
            ProductEntity(name = "Банан", categoryId = catFruits, caloriesPer100g = 89.0, proteinPer100g = 1.1, fatPer100g = 0.3, carbsPer100g = 22.8, fiberPer100g = 2.6, defaultServingG = 120, barcode = "4607025390035"),
            ProductEntity(name = "Яблоко", categoryId = catFruits, caloriesPer100g = 47.0, proteinPer100g = 0.4, fatPer100g = 0.4, carbsPer100g = 9.8, fiberPer100g = 2.4, defaultServingG = 160),
            ProductEntity(name = "Черника / голубика", categoryId = catFruits, caloriesPer100g = 57.0, proteinPer100g = 0.7, fatPer100g = 0.3, carbsPer100g = 12.1, fiberPer100g = 2.4, defaultServingG = 80),
            ProductEntity(name = "Клубника свежая", categoryId = catFruits, caloriesPer100g = 33.0, proteinPer100g = 0.7, fatPer100g = 0.3, carbsPer100g = 7.7, fiberPer100g = 2.0, defaultServingG = 120),

            // Орехи, масла, соусы
            ProductEntity(name = "Масло оливковое Extra Virgin", categoryId = catNutsOil, caloriesPer100g = 884.0, proteinPer100g = 0.0, fatPer100g = 100.0, carbsPer100g = 0.0, fiberPer100g = 0.0, defaultServingG = 10),
            ProductEntity(name = "Миндаль", categoryId = catNutsOil, caloriesPer100g = 579.0, proteinPer100g = 21.2, fatPer100g = 49.9, carbsPer100g = 13.0, fiberPer100g = 12.5, defaultServingG = 25),
            ProductEntity(name = "Грецкий орех", categoryId = catNutsOil, caloriesPer100g = 654.0, proteinPer100g = 15.2, fatPer100g = 65.2, carbsPer100g = 7.0, fiberPer100g = 6.7, defaultServingG = 25),
            ProductEntity(name = "Арахисовая паста без сахара", categoryId = catNutsOil, caloriesPer100g = 588.0, proteinPer100g = 25.0, fatPer100g = 50.0, carbsPer100g = 14.0, fiberPer100g = 6.0, defaultServingG = 20),

            // Хлеб и выпечка
            ProductEntity(name = "Хлеб цельнозерновой", categoryId = catBakery, caloriesPer100g = 247.0, proteinPer100g = 13.0, fatPer100g = 3.4, carbsPer100g = 41.3, fiberPer100g = 7.0, defaultServingG = 50),
            ProductEntity(name = "Хлебцы ржаные", categoryId = catBakery, caloriesPer100g = 310.0, proteinPer100g = 11.2, fatPer100g = 2.2, carbsPer100g = 60.0, fiberPer100g = 14.0, defaultServingG = 25),

            // Напитки
            ProductEntity(name = "Капучино на молоке 2.5% (без сахара)", categoryId = catDrinks, caloriesPer100g = 35.0, proteinPer100g = 2.0, fatPer100g = 1.7, carbsPer100g = 3.1, fiberPer100g = 0.0, defaultServingG = 250),
            ProductEntity(name = "Сок апельсиновый свежевыжатый", categoryId = catDrinks, caloriesPer100g = 45.0, proteinPer100g = 0.7, fatPer100g = 0.2, carbsPer100g = 10.4, fiberPer100g = 0.2, defaultServingG = 200)
        )

        val productDao = database.productDao()
        val productIds = productDao.insertProducts(productsList)
        val productsByName = productsList.mapIndexed { idx, p -> p.name to p.copy(id = productIds[idx]) }.toMap()

        // 4. Рецепты с ингредиентами
        val recipeDao = database.recipeDao()

        suspend fun insertSeedRecipe(
            name: String,
            description: String,
            categoryId: Long,
            servings: Int,
            cookingTimeMin: Int,
            isSystem: Boolean,
            isFavorite: Boolean,
            ingredients: List<Pair<String, Double>>
        ): RecipeEntity {
            val calcPairs = ingredients.mapNotNull { (prodName, grams) ->
                val p = productsByName[prodName] ?: return@mapNotNull null
                NutritionSummary(p.caloriesPer100g, p.proteinPer100g, p.fatPer100g, p.carbsPer100g, p.fiberPer100g) to grams
            }
            val nutrition = NutritionCalculator.calculateRecipeNutrition(calcPairs, servings)
            val entity = RecipeEntity(
                name = name,
                description = description,
                categoryId = categoryId,
                authorUserId = userId,
                isSystem = isSystem,
                isFavorite = isFavorite,
                servingsCount = servings,
                cookingTimeMin = cookingTimeMin,
                totalWeightG = nutrition.total.weightGrams,
                totalCalories = nutrition.total.calories,
                totalProtein = nutrition.total.protein,
                totalFat = nutrition.total.fat,
                totalCarbs = nutrition.total.carbs,
                totalFiber = nutrition.total.fiber
            )
            val recipeId = recipeDao.insertRecipe(entity)
            val ingredientEntities = ingredients.mapNotNull { (prodName, grams) ->
                val p = productsByName[prodName] ?: return@mapNotNull null
                RecipeIngredientEntity(recipeId = recipeId, productId = p.id, weightGrams = grams)
            }
            recipeDao.insertIngredients(ingredientEntities)
            return entity.copy(id = recipeId)
        }

        val oatmealRecipe = insertSeedRecipe(
            name = "Овсяная каша с бананом и ягодами",
            description = "Сварите овсяные хлопья на молоке 5–7 минут, добавьте нарезанный банан и свежую голубику.",
            categoryId = recCatBreakfast,
            servings = 1,
            cookingTimeMin = 10,
            isSystem = true,
            isFavorite = true,
            ingredients = listOf(
                "Овсяные хлопья Геркулес" to 60.0,
                "Молоко 2.5%" to 180.0,
                "Банан" to 90.0,
                "Черника / голубика" to 50.0
            )
        )

        val chickenBowlRecipe = insertSeedRecipe(
            name = "Куриное филе с рисом и брокколи",
            description = "Запечённая грудка с отварным рисом, брокколи на пару и сбрызгиванием оливковым маслом.",
            categoryId = recCatMain,
            servings = 2,
            cookingTimeMin = 25,
            isSystem = true,
            isFavorite = true,
            ingredients = listOf(
                "Куриное филе (грудка)" to 300.0,
                "Рис варёный" to 320.0,
                "Брокколи" to 200.0,
                "Масло оливковое Extra Virgin" to 10.0
            )
        )

        val tunaSaladRecipe = insertSeedRecipe(
            name = "Белковый салат с тунцом и яйцом",
            description = "Смешайте листья салата, томаты, огурцы, варёные яйца и тунец в собственном соку.",
            categoryId = recCatSalad,
            servings = 1,
            cookingTimeMin = 10,
            isSystem = true,
            isFavorite = false,
            ingredients = listOf(
                "Тунец консервированный в с/с" to 120.0,
                "Яйцо куриное" to 100.0,
                "Помидоры свежие" to 120.0,
                "Огурцы свежие" to 100.0,
                "Салат айсберг / микс зелени" to 60.0,
                "Масло оливковое Extra Virgin" to 5.0
            )
        )

        val omeletteRecipe = insertSeedRecipe(
            name = "Омлет с моцареллой и томатами",
            description = "Взбейте яйца с молоком, обжарьте с томатами и добавьте тёртую моцареллу.",
            categoryId = recCatBreakfast,
            servings = 1,
            cookingTimeMin = 12,
            isSystem = false,
            isFavorite = true,
            ingredients = listOf(
                "Яйцо куриное" to 150.0,
                "Молоко 2.5%" to 60.0,
                "Сыр Моцарелла лёгкий" to 35.0,
                "Помидоры свежие" to 90.0
            )
        )

        val salmonDinnerRecipe = insertSeedRecipe(
            name = "Лосось запечённый с киноа и авокадо",
            description = "Филе лосося в духовке с отварной киноа и дольками авокадо.",
            categoryId = recCatMain,
            servings = 2,
            cookingTimeMin = 30,
            isSystem = true,
            isFavorite = false,
            ingredients = listOf(
                "Лосось (сёмга) свежий" to 280.0,
                "Киноа варёная" to 280.0,
                "Авокадо" to 100.0,
                "Перец болгарский" to 120.0
            )
        )

        val smoothieRecipe = insertSeedRecipe(
            name = "Йогуртовый смузи с клубникой и бананом",
            description = "Взбейте в блендере греческий йогурт, клубнику, банан и немного молока.",
            categoryId = recCatDessert,
            servings = 1,
            cookingTimeMin = 5,
            isSystem = false,
            isFavorite = false,
            ingredients = listOf(
                "Йогурт греческий 2%" to 150.0,
                "Клубника свежая" to 100.0,
                "Банан" to 80.0,
                "Молоко 2.5%" to 80.0
            )
        )

        // 5. Предзаполненная история приёмов пищи за последние 7 дней
        val diaryDao = database.diaryDao()
        val entries = mutableListOf<DiaryEntryEntity>()

        fun productEntry(daysAgo: Long, meal: MealType, time: String, productName: String, grams: Double): DiaryEntryEntity {
            val p = productsByName.getValue(productName)
            val calc = NutritionCalculator.calculateFoodPortion(
                p.caloriesPer100g, p.proteinPer100g, p.fatPer100g, p.carbsPer100g, p.fiberPer100g, grams
            )
            return DiaryEntryEntity(
                userId = userId,
                dateIso = today.minusDays(daysAgo).toString(),
                timeHhMm = time,
                mealType = meal,
                itemType = DiaryItemType.PRODUCT,
                productId = p.id,
                itemName = p.name,
                weightGrams = grams,
                calories = calc.calories,
                protein = calc.protein,
                fat = calc.fat,
                carbs = calc.carbs,
                fiber = calc.fiber
            )
        }

        fun recipeEntry(daysAgo: Long, meal: MealType, time: String, recipe: RecipeEntity, grams: Double): DiaryEntryEntity {
            val factor = grams / recipe.totalWeightG.coerceAtLeast(1.0)
            return DiaryEntryEntity(
                userId = userId,
                dateIso = today.minusDays(daysAgo).toString(),
                timeHhMm = time,
                mealType = meal,
                itemType = DiaryItemType.RECIPE,
                recipeId = recipe.id,
                itemName = recipe.name,
                weightGrams = grams,
                calories = ((recipe.totalCalories * factor) * 10).toInt() / 10.0,
                protein = ((recipe.totalProtein * factor) * 10).toInt() / 10.0,
                fat = ((recipe.totalFat * factor) * 10).toInt() / 10.0,
                carbs = ((recipe.totalCarbs * factor) * 10).toInt() / 10.0,
                fiber = ((recipe.totalFiber * factor) * 10).toInt() / 10.0
            )
        }

        // Сегодня: завтрак + обед (чтобы пользователь видел живой прогресс)
        entries += recipeEntry(0, MealType.BREAKFAST, "08:30", oatmealRecipe, oatmealRecipe.totalWeightG)
        entries += productEntry(0, MealType.BREAKFAST, "08:40", "Капучино на молоке 2.5% (без сахара)", 250.0)
        entries += recipeEntry(0, MealType.LUNCH, "13:15", chickenBowlRecipe, chickenBowlRecipe.totalWeightG / 2.0)

        // Прошлые 6 дней для графиков аналитики и истории
        for (day in 1L..6L) {
            entries += recipeEntry(day, MealType.BREAKFAST, "08:20", if (day % 2L == 0L) oatmealRecipe else omeletteRecipe, if (day % 2L == 0L) oatmealRecipe.totalWeightG else omeletteRecipe.totalWeightG)
            entries += recipeEntry(day, MealType.LUNCH, "13:10", if (day % 2L == 0L) chickenBowlRecipe else salmonDinnerRecipe, (if (day % 2L == 0L) chickenBowlRecipe.totalWeightG else salmonDinnerRecipe.totalWeightG) / 2.0)
            entries += recipeEntry(day, MealType.DINNER, "19:00", tunaSaladRecipe, tunaSaladRecipe.totalWeightG)
            entries += productEntry(day, MealType.SNACK, "16:15", "Творог 5%", 180.0)
            entries += productEntry(day, MealType.SNACK, "16:20", if (day % 2L == 0L) "Миндаль" else "Банан", if (day % 2L == 0L) 25.0 else 110.0)
        }
        diaryDao.insertEntries(entries)

        // 6. Вода и замеры тела за несколько дней
        val trackingDao = database.healthTrackingDao()
        trackingDao.insertWaterLogs(
            listOf(
                WaterLogEntity(userId = userId, dateIso = today.toString(), amountMl = 250, timeHhMm = "08:15"),
                WaterLogEntity(userId = userId, dateIso = today.toString(), amountMl = 500, timeHhMm = "12:00"),
                WaterLogEntity(userId = userId, dateIso = today.minusDays(1).toString(), amountMl = 1800, timeHhMm = "20:00"),
                WaterLogEntity(userId = userId, dateIso = today.minusDays(2).toString(), amountMl = 2100, timeHhMm = "21:00")
            )
        )

        trackingDao.insertMeasurements(
            listOf(
                BodyMeasurementEntity(
                    userId = userId,
                    dateIso = today.minusDays(21).toString(),
                    weightKg = 80.2,
                    shouldersCm = 114.0,
                    chestCm = 99.0,
                    armsCm = 32.5,
                    waistCm = 91.0,
                    abdomenCm = 95.5,
                    hipsCm = 100.0,
                    thighCm = 61.0
                ),
                BodyMeasurementEntity(
                    userId = userId,
                    dateIso = today.minusDays(10).toString(),
                    weightKg = 79.3,
                    shouldersCm = 113.5,
                    chestCm = 98.5,
                    armsCm = 32.0,
                    waistCm = 90.0,
                    abdomenCm = 94.5,
                    hipsCm = 99.5,
                    thighCm = 60.5
                ),
                BodyMeasurementEntity(
                    userId = userId,
                    dateIso = today.toString(),
                    weightKg = 78.5,
                    shouldersCm = 113.0,
                    chestCm = 98.0,
                    armsCm = 32.0,
                    waistCm = 89.0,
                    abdomenCm = 94.0,
                    hipsCm = 99.0,
                    thighCm = 60.0
                )
            )
        )

        // Удалить предупреждение о неиспользуемом smoothieRecipe — добавим его в вчерашний перекус или оставим в каталоге
        if (smoothieRecipe.id > 0) {
            diaryDao.insertEntry(recipeEntry(1, MealType.SNACK, "11:10", smoothieRecipe, smoothieRecipe.totalWeightG))
        }

        trackingDao.insertActivity(
            ActivityLogEntity(
                userId = userId,
                dateIso = today.toString(),
                timeHhMm = "18:30",
                activityType = WorkoutType.WALKING,
                title = "Вечерняя прогулка",
                durationMin = 35,
                caloriesBurned = NutritionCalculator.calculateActivityCalories(WorkoutType.WALKING, 35, 78.5)
            )
        )
        trackingDao.upsertDailyNote(
            DailyNoteEntity(
                userId = userId,
                dateIso = today.toString(),
                sleepHours = 7.5,
                energyLevel = 4,
                mood = "GOOD",
                noteText = "Хорошее самочувствие, держу баланс воды и клетчатки."
            )
        )
    }

    /**
     * Идемпотентно дополняет локальную базу расширенным справочником продуктов из `assets/products_catalog_ru.json`
     * и проставляет недостающие штрихкоды базовым позициям при обновлении существующих установок.
     */
    suspend fun syncBundledCatalogFromAssets(database: CalorieDatabase, context: Context?) {
        if (context == null) return
        val categoryDao = database.categoryDao()
        val productDao = database.productDao()

        val categoriesMap = categoryDao.getAllCategories()
            .filter { it.type == CategoryType.PRODUCT }
            .associateBy { it.name.trim().lowercase() }
            .toMutableMap()

        val existingProducts = productDao.getAllProducts()
        val byName = existingProducts.associateBy { it.name.trim().lowercase() }.toMutableMap()
        val usedBarcodes = existingProducts.mapNotNull { it.barcode?.trim()?.takeIf(String::isNotBlank) }.toMutableSet()

        val coreBarcodes = mapOf(
            "овсяные хлопья геркулес" to "4607025390011",
            "молоко 2.5%" to "4607025390028",
            "банан" to "4607025390035"
        )
        for ((nameKey, code) in coreBarcodes) {
            val existing = byName[nameKey] ?: continue
            if (existing.barcode.isNullOrBlank() && usedBarcodes.add(code)) {
                productDao.updateProduct(existing.copy(barcode = code))
            }
        }

        val jsonText = runCatching {
            context.assets.open("products_catalog_ru.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return

        val array = runCatching { JsonParser.parseString(jsonText).asJsonArray }.getOrNull() ?: return
        val toInsert = mutableListOf<ProductEntity>()

        for (el in array) {
            if (!el.isJsonObject) continue
            val obj = el.asJsonObject
            val name = obj.get("name")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            val catName = obj.get("category")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
            if (name.isEmpty() || catName.isEmpty()) continue

            val barcode = obj.get("barcode")?.takeIf { !it.isJsonNull }?.asString?.trim()?.takeIf { it.isNotEmpty() }
            val nameKey = name.lowercase()
            val existing = byName[nameKey]
            if (existing != null) {
                if (barcode != null && existing.barcode.isNullOrBlank() && usedBarcodes.add(barcode)) {
                    productDao.updateProduct(existing.copy(barcode = barcode))
                }
                continue
            }
            if (barcode != null && barcode in usedBarcodes) continue

            val catKey = catName.lowercase()
            val category = categoriesMap[catKey] ?: run {
                val created = CategoryEntity(name = catName, type = CategoryType.PRODUCT, iconKey = iconKeyForCategory(catKey))
                val newId = categoryDao.insertCategory(created)
                created.copy(id = newId).also { categoriesMap[catKey] = it }
            }

            val entity = ProductEntity(
                name = name,
                categoryId = category.id,
                caloriesPer100g = obj.get("calories")?.asDouble ?: 0.0,
                proteinPer100g = obj.get("protein")?.asDouble ?: 0.0,
                fatPer100g = obj.get("fat")?.asDouble ?: 0.0,
                carbsPer100g = obj.get("carbs")?.asDouble ?: 0.0,
                fiberPer100g = obj.get("fiber")?.asDouble ?: 0.0,
                defaultServingG = (obj.get("serving")?.asInt ?: 100).coerceIn(1, 2000),
                barcode = barcode,
                isVerified = true
            )
            toInsert += entity
            byName[nameKey] = entity
            if (barcode != null) usedBarcodes += barcode
        }

        if (toInsert.isNotEmpty()) {
            productDao.insertProducts(toInsert)
        }
    }

    private fun iconKeyForCategory(lowerName: String): String = when {
        "хлеб" in lowerName -> "bakery"
        "напит" in lowerName -> "drink"
        "бобов" in lowerName || "гриб" in lowerName -> "legumes"
        "слад" in lowerName || "перекус" in lowerName -> "sweets"
        "готов" in lowerName || "блюд" in lowerName -> "dish"
        else -> "category"
    }
}
