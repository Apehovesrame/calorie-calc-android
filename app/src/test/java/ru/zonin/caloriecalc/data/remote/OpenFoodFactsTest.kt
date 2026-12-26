package ru.zonin.caloriecalc.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class OpenFoodFactsTest {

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
        assertEquals(320.0, parsedHits.first().caloriesPer100g, 0.1)
    }
}
