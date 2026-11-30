package ru.zonin.caloriecalc.data.remote

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ru.zonin.caloriecalc.data.sensor.StepCounterCalculator

class OpenFoodFactsAndStepsTest {

    @Test
    fun parseOpenFoodFactsProductParsesMacrosAndRussianName() {
        val json = """
            {
              "status": 1,
              "product": {
                "product_name": "Oatmeal",
                "product_name_ru": "Овсяные хлопья",
                "brands": "Геркулес",
                "serving_quantity": 50,
                "nutriments": {
                  "energy-kcal_100g": 352.4,
                  "proteins_100g": 12.3,
                  "fat_100g": 6.2,
                  "carbohydrates_100g": 61.8,
                  "fiber_100g": 8.0
                }
              }
            }
        """.trimIndent()
        val parsed = OpenFoodFactsClient.parseProductJson(
            "4607025390011",
            JsonParser.parseString(json).asJsonObject
        )
        assertNotNull(parsed)
        assertEquals("Овсяные хлопья (Геркулес)", parsed!!.name)
        assertEquals(352.4, parsed.caloriesPer100g, 0.1)
        assertEquals(12.3, parsed.proteinPer100g, 0.1)
        assertEquals(6.2, parsed.fatPer100g, 0.1)
        assertEquals(61.8, parsed.carbsPer100g, 0.1)
        assertEquals(8.0, parsed.fiberPer100g, 0.1)
        assertEquals(50, parsed.defaultServingG)
    }

    @Test
    fun parseOpenFoodFactsReturnsNullWhenProductNotFound() {
        val json = """{"status": 0}"""
        val parsed = OpenFoodFactsClient.parseProductJson(
            "0000000000000",
            JsonParser.parseString(json).asJsonObject
        )
        assertNull(parsed)
    }

    @Test
    fun parseOpenFoodFactsSearchFiltersInvalidAndMapsRussianCategory() {
        val searchJson = """
            {
              "products": [
                {
                  "code": "4607053473780",
                  "product_name_ru": "Кефир 2,5%",
                  "brands": "Простоквашино",
                  "categories_tags": ["en:dairies"],
                  "serving_quantity": 250,
                  "nutriments": {
                    "energy-kcal_100g": 50,
                    "proteins_100g": 2.8,
                    "fat_100g": 2.5,
                    "carbohydrates_100g": 4.0
                  }
                },
                {
                  "code": "0000000000001",
                  "product_name": "Пустой товар без КБЖУ",
                  "nutriments": {}
                }
              ]
            }
        """.trimIndent()
        val parsed = OpenFoodFactsClient.parseSearchJsonString(searchJson)
        assertEquals(1, parsed.size)
        assertEquals("Кефир 2,5% (Простоквашино)", parsed.first().name)
        assertEquals("Молочные и яйца", parsed.first().categoryName)
        assertEquals(50.0, parsed.first().caloriesPer100g, 0.1)
        assertEquals(250, parsed.first().defaultServingG)

        val searchALiciousJson = """
            {
              "hits": [
                {
                  "code": "4640106724316",
                  "product_name": "Пельмени &quot;Домашние&quot;",
                  "brands": ["xx:мираторг"],
                  "nutriments": {
                    "energy-kcal_100g": 320.0,
                    "proteins_100g": 10.0,
                    "fat_100g": 18.0,
                    "carbohydrates_100g": 29.0
                  }
                }
              ]
            }
        """.trimIndent()
        val parsedHits = OpenFoodFactsClient.parseSearchJsonString(searchALiciousJson)
        assertEquals(1, parsedHits.size)
        assertEquals("Пельмени \"Домашние\" (Мираторг)", parsedHits.first().name)
        assertEquals("Готовые блюда", parsedHits.first().categoryName)
        assertEquals("4640106724316", parsedHits.first().barcode)
    }

    @Test
    fun stepCounterHandlesNewDaySameDayAndDeviceRebootCleanly() {
        // 1. Смена даты сбрасывает базовую отметку и обнуляет шаги дня
        val newDay = StepCounterCalculator.computeNormalizedSteps(
            cumulativeSinceBoot = 15000f,
            todayIso = "2026-12-01",
            savedDateIso = "2026-11-30",
            baselineSteps = 10000f,
            savedTodaySteps = 4000
        )
        assertEquals("2026-12-01", newDay.dateIso)
        assertEquals(15000f, newDay.nextBaselineSteps, 0.1f)
        assertEquals(0, newDay.todaySteps)

        // 2. Обычный рост шагов в пределах дня
        val sameDay = StepCounterCalculator.computeNormalizedSteps(
            cumulativeSinceBoot = 17450f,
            todayIso = "2026-12-01",
            savedDateIso = "2026-12-01",
            baselineSteps = 15000f,
            savedTodaySteps = 0
        )
        assertEquals(2450, sameDay.todaySteps)

        // 3. Перезагрузка телефона: аппаратный счётчик обнулился до 120, но 2450 шагов уже сохранено
        val afterReboot = StepCounterCalculator.computeNormalizedSteps(
            cumulativeSinceBoot = 120f,
            todayIso = "2026-12-01",
            savedDateIso = "2026-12-01",
            baselineSteps = 15000f,
            savedTodaySteps = 2450
        )
        assertEquals(2570, afterReboot.todaySteps)
        assertEquals(-2450f, afterReboot.nextBaselineSteps, 0.1f)
    }
}
