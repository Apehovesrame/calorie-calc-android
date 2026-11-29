package ru.zonin.caloriecalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Автоматизированные UI-тесты ключевых пользовательских сценариев приложения CalorieCalc.
 */
@RunWith(AndroidJUnit4::class)
class CalorieCalcUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun ensureLoggedOutToAuthScreen() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("auth_submit_button").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("nav_profile").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("profile_logout_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("profile_logout_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("auth_submit_button").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun userRegistrationAndOnboardingSurveyCalculatesTargetsAndOpensDiary() {
        ensureLoggedOutToAuthScreen()

        val uniqueEmail = "student_${System.currentTimeMillis()}@mail.ru"
        composeRule.onNodeWithTag("auth_tab_register").performClick()
        composeRule.onNodeWithTag("auth_fullname_input").performTextInput("Тест Студент")
        composeRule.onNodeWithTag("auth_email_input").performTextInput(uniqueEmail)
        composeRule.onNodeWithTag("auth_password_input").performTextInput("Test123")
        composeRule.onNodeWithTag("auth_submit_button").performClick()

        // Шаг 1: Выбор цели
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("survey_goal_LOSE_WEIGHT").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("survey_goal_LOSE_WEIGHT").performClick()
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 2: Параметры тела и ИМТ
        composeRule.onNodeWithTag("survey_height_input").performTextClearance()
        composeRule.onNodeWithTag("survey_height_input").performTextInput("178")
        composeRule.onNodeWithTag("survey_weight_input").performTextClearance()
        composeRule.onNodeWithTag("survey_weight_input").performTextInput("76")
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 3: Активность
        composeRule.onNodeWithTag("survey_activity_MODERATE").performClick()
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 4: Сохранение и переход в Дневник
        composeRule.onNodeWithTag("survey_next_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_diary").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Приёмы пищи").assertIsDisplayed()
    }

    @Test
    fun demoUserCanTrackWaterAddFoodFilterCatalogAndBuildRecipe() {
        ensureLoggedOutToAuthScreen()
        composeRule.onNodeWithTag("demo_user_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("water_add_250").fetchSemanticsNodes().isNotEmpty()
        }

        // Добавляем воду
        composeRule.onNodeWithTag("water_add_250").performClick()

        // Переходим в каталог и тестируем поиск + конструктор рецептов
        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.onNodeWithTag("catalog_product_search").performTextInput("Яблоко")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Яблоко").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_product_search").performTextClearance()

        // Открываем конструктор блюд
        composeRule.onNodeWithTag("open_recipe_builder_fab").performClick()
        composeRule.onNodeWithTag("builder_name_input").performTextInput("Тестовый ПП боул")
        composeRule.onNodeWithTag("builder_add_ingredient_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Овсяные хлопья Геркулес").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Овсяные хлопья Геркулес").onFirst().performClick()
        composeRule.onNodeWithTag("builder_ingredient_confirm_btn").performClick()
        composeRule.onNodeWithTag("builder_save_button").performClick()

        composeRule.onNodeWithTag("catalog_tab_recipes").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Тестовый ПП боул").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun adminRoleUnlocksAdminCabinetSqlConsoleAndProductCrud() {
        ensureLoggedOutToAuthScreen()
        composeRule.onNodeWithTag("demo_admin_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_admin").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_admin").performClick()

        // Добавление продукта через SQL DAO
        composeRule.onNodeWithTag("admin_add_product_btn").performClick()
        composeRule.onNodeWithTag("admin_product_name_input").performTextInput("Кефир 1% Тест")
        composeRule.onNodeWithTag("admin_product_cal_input").performTextInput("40")
        composeRule.onNodeWithTag("admin_product_prot_input").performTextInput("3.0")
        composeRule.onNodeWithTag("admin_product_fat_input").performTextInput("1.0")
        composeRule.onNodeWithTag("admin_product_carbs_input").performTextInput("4.0")
        composeRule.onNodeWithTag("admin_product_save_btn").performClick()

        // Выполнение SELECT-запроса в SQL-консоли
        composeRule.onNodeWithTag("admin_tab_sql").performClick()
        composeRule.onNodeWithTag("admin_run_sql_btn").performClick()

        // Переход на вкладку История -> Отчёты и проверка PDF-экспорта
        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.onNodeWithTag("history_subtab_reports").performClick()
        composeRule.onNodeWithTag("export_pdf_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Отчёт готов!").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
