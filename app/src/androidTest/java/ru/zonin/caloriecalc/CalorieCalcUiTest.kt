package ru.zonin.caloriecalc

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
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
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("auth_submit_button").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithTag("nav_profile").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithTag("profile_list").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_logout_button"))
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
        composeRule.onNodeWithTag("auth_tab_register").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_fullname_input").performScrollTo().performTextInput("Тест Студент")
        composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput(uniqueEmail)
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("Test123")
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()

        // Шаг 1: Выбор цели
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("survey_goal_LOSE_WEIGHT").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("survey_goal_LOSE_WEIGHT").performScrollTo().performClick()
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 2: Параметры тела и ИМТ
        composeRule.onNodeWithTag("survey_height_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("survey_height_input").performScrollTo().performTextInput("178")
        composeRule.onNodeWithTag("survey_weight_input").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("survey_weight_input").performScrollTo().performTextInput("76")
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 3: Активность
        composeRule.onNodeWithTag("survey_activity_MODERATE").performScrollTo().performClick()
        composeRule.onNodeWithTag("survey_next_button").performClick()

        // Шаг 4: Сохранение и переход в Дневник
        composeRule.onNodeWithTag("survey_next_button").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("nav_diary").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasText("Приёмы пищи"))
        composeRule.onNodeWithText("Приёмы пищи").assertIsDisplayed()
    }

    @Test
    fun demoUserCanTrackWaterAddFoodFilterCatalogAndBuildRecipe() {
        ensureLoggedOutToAuthScreen()
        composeRule.onNodeWithTag("demo_user_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("water_add_250").fetchSemanticsNodes().isNotEmpty()
        }

        // Добавляем воду
        composeRule.onNodeWithTag("water_add_250").performClick()

        // Прокручиваем ниже, чтобы при возврате к Ужину карточка была выше нижней FAB, и открываем карточку
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_weight_card"))
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("meal_card_DINNER"))
        composeRule.onNodeWithTag("meal_card_DINNER").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_food_tab_quick").fetchSemanticsNodes().isNotEmpty()
        }
        // Нажимаем на продукт -> открывается подробная карточка еды с граммовкой и блоком «Детально»
        composeRule.onNodeWithTag("add_food_search_input").performTextInput("Бана")
        composeRule.onNodeWithTag("add_food_search_input").performImeAction()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Банан").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_food_list").performScrollToNode(hasText("Банан"))
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Банан").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("portion_grams_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Детально").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("portion_confirm_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("food_detail_back_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_food_tab_quick").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_food_tab_quick").performScrollTo().performClick()
        composeRule.onNodeWithTag("quick_cal_input").performScrollTo().performTextInput("450")
        composeRule.onNodeWithTag("quick_cal_input").performImeAction()
        composeRule.onNodeWithTag("add_food_quick_submit").performScrollTo().performClick()

        // Открываем заполненную карточку Ужина -> нажимаем «⋮» -> Копировать -> подтверждаем на календаре
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("meal_card_DINNER").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("meal_card_DINNER").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("meal_detail_more_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("meal_detail_more_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("meal_detail_copy_action").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("meal_detail_copy_action").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("copy_calendar_confirm_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("copy_calendar_confirm_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("meal_detail_close_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("meal_detail_close_btn").performClick()

        // Прокручиваем до конца ленты, открываем строку «Активность» и добавляем тренировку
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_weight_card"))
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_activity_row"))
        composeRule.onNodeWithTag("diary_activity_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("diary_add_activity_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("diary_add_activity_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("activity_save_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("activity_save_btn").performClick()
        composeRule.onNodeWithText("Закрыть").performClick()

        // Записываем заметку о самочувствии
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_weight_card"))
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_edit_note_btn"))
        composeRule.onNodeWithTag("diary_edit_note_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("daily_note_text_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("daily_note_mood_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("daily_note_text_input").performScrollTo().performTextInput("Good mood")
        composeRule.onNodeWithTag("daily_note_save_btn").performScrollTo().performClick()

        // Проверяем таймер интервального голодания, шаги и сон в карточке «Активность»
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_weight_card"))
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("fasting_toggle_btn"))
        composeRule.onNodeWithTag("fasting_toggle_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Завершить голодание").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("fasting_toggle_btn").performClick()
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_steps_card"))
        composeRule.onNodeWithTag("diary_steps_card").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_list").performScrollToNode(hasTestTag("diary_sleep_row"))
        composeRule.onNodeWithTag("diary_sleep_row").assertIsDisplayed()

        // Переходим в каталог и тестируем поиск по штрихкоду + обычный поиск + конструктор рецептов
        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catalog_barcode_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_barcode_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("barcode_manual_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("barcode_manual_input").performTextInput("4607025390011")
        composeRule.onNodeWithTag("barcode_lookup_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("portion_grams_input").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Овсяные хлопья Геркулес").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("food_detail_back_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catalog_product_search").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_product_search").performTextInput("Борщ")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Борщ с говядиной").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_product_search").performTextClearance()
        composeRule.onNodeWithTag("catalog_product_search").performTextInput("Яблоко")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Яблоко").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_product_search").performTextClearance()

        // Открываем конструктор блюд
        composeRule.onNodeWithTag("open_recipe_builder_fab").performClick()
        composeRule.onNodeWithTag("builder_name_input").performScrollTo().performTextInput("Тестовый ПП боул")
        composeRule.onNodeWithTag("builder_add_ingredient_btn").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("builder_ingredient_search").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("builder_ingredient_search").performTextInput("Овсяные")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Овсяные хлопья Геркулес").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Овсяные хлопья Геркулес").onFirst().performClick()
        composeRule.onNodeWithTag("builder_ingredient_confirm_btn").performClick()
        composeRule.onNodeWithTag("builder_save_button").performClick()

        composeRule.onNodeWithTag("catalog_tab_recipes").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catalog_recipe_search").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_recipe_search").performTextInput("Тестовый ПП")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Тестовый ПП боул").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun adminRoleUnlocksAdminCabinetSqlConsoleAndProductCrud() {
        ensureLoggedOutToAuthScreen()
        composeRule.onNodeWithTag("demo_admin_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("nav_admin").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_admin").performClick()

        // Добавление продукта через SQL DAO
        composeRule.onNodeWithTag("admin_add_product_btn").performClick()
        composeRule.onNodeWithTag("admin_product_name_input").performScrollTo().performTextInput("Кефир 1% Тест")
        composeRule.onNodeWithTag("admin_product_cal_input").performScrollTo().performTextInput("40")
        composeRule.onNodeWithTag("admin_product_prot_input").performScrollTo().performTextInput("3.0")
        composeRule.onNodeWithTag("admin_product_fat_input").performScrollTo().performTextInput("1.0")
        composeRule.onNodeWithTag("admin_product_carbs_input").performScrollTo().performTextInput("4.0")
        composeRule.onNodeWithTag("admin_product_save_btn").performClick()

        // Выполнение SELECT-запроса в SQL-консоли
        composeRule.onNodeWithTag("admin_tab_sql").performClick()
        composeRule.onNodeWithTag("admin_run_sql_btn").performScrollTo().performClick()

        // Переход на вкладку История -> Отчёты и проверка PDF-экспорта
        composeRule.onNodeWithTag("nav_history").performClick()
        composeRule.onNodeWithTag("history_subtab_reports").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("export_pdf_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("export_pdf_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Отчёт готов!").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun profileInlineEditingGuideAndNotificationsScheduleWork() {
        ensureLoggedOutToAuthScreen()
        composeRule.onNodeWithTag("demo_user_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("diary_guide_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("diary_guide_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Подсказки и формулы расчёта").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Понятно").performClick()

        composeRule.onNodeWithTag("diary_settings_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("diary_settings_theme_row").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("diary_settings_dashboard_row").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_settings_trackers_row").assertIsDisplayed()
        composeRule.onNodeWithTag("diary_settings_meals_row").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("meals_default_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("meal_switch_SNACK").performScrollTo().performClick()
        composeRule.onNodeWithTag("meals_default_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("meals_save_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("diary_settings_goal_row").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("diary_settings_close_btn").performClick()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("profile_list").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_row_height"))
        composeRule.onNodeWithTag("profile_row_height").performClick()
        composeRule.onNodeWithTag("inline_edit_text_input").performTextClearance()
        composeRule.onNodeWithTag("inline_edit_text_input").performTextInput("184")
        composeRule.onNodeWithTag("inline_edit_save_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("184 см").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("profile_list").performScrollToNode(hasTestTag("profile_notifications_btn"))
        composeRule.onNodeWithTag("profile_notifications_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("notif_save_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("notif_save_btn").performClick()
    }
}
