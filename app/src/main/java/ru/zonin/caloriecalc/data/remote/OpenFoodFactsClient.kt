package ru.zonin.caloriecalc.data.remote

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Продукт, полученный из открытого REST API Open Food Facts по штрихкоду или поиску по названию.
 */
data class OpenFoodFactsProduct(
    val barcode: String,
    val name: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int,
    val categoryName: String = "Готовые блюда"
)

private interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "code,status,product"
    ): Response<JsonObject>

    @GET
    suspend fun searchProducts(
        @Url fullUrl: String,
        @Query("search_terms") query: String,
        @Query("search_simple") searchSimple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("fields") fields: String = "code,product_name,product_name_ru,generic_name_ru,brands,categories_tags,nutriments,serving_quantity"
    ): Response<JsonObject>
}

/**
 * Клиент бесплатного открытого API Open Food Facts (`world.openfoodfacts.org` и `ru.openfoodfacts.org`).
 */
object OpenFoodFactsClient {

    private const val BASE_URL = "https://world.openfoodfacts.org/"
    private const val RU_SEARCH_URL = "https://ru.openfoodfacts.org/cgi/search.pl"

    private val api: OpenFoodFactsApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "CalorieCalcAndroid/1.0 (https://github.com/Apehovesrame/calorie-calc-android)")
                    .build()
                chain.proceed(req)
            }
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFoodFactsApi::class.java)
    }

    /** Ищет продукт в Open Food Facts по штрихкоду и возвращает нормализованные КБЖУ на 100 г. */
    suspend fun fetchByBarcode(barcode: String): OpenFoodFactsProduct? {
        val clean = barcode.trim().filter { it.isLetterOrDigit() }
        if (clean.length < 4) return null
        return runCatching {
            val res = api.getProduct(clean)
            if (!res.isSuccessful) return null
            val body = res.body() ?: return null
            parseProductJson(clean, body)
        }.getOrNull()
    }

    /** Ищет продукты в российской базе Open Food Facts по названию. */
    suspend fun searchByName(query: String, limit: Int = 20): List<OpenFoodFactsProduct> {
        val clean = query.trim()
        if (clean.length < 2) return emptyList()
        return runCatching {
            val res = api.searchProducts(fullUrl = RU_SEARCH_URL, query = clean, pageSize = limit.coerceIn(5, 30))
            if (!res.isSuccessful) return emptyList()
            val body = res.body() ?: return emptyList()
            parseSearchJson(body)
        }.getOrElse { emptyList() }
    }

    /** Разбирает строковый JSON ответа поиска Open Food Facts. */
    fun parseSearchJsonString(rawJson: String): List<OpenFoodFactsProduct> =
        runCatching {
            parseSearchJson(JsonParser.parseString(rawJson).asJsonObject)
        }.getOrElse { emptyList() }

    /** Разбирает JSON-объект поиска Open Food Facts (`products` array) в список с валидным КБЖУ. */
    fun parseSearchJson(root: JsonObject): List<OpenFoodFactsProduct> {
        val products = root.getAsJsonArray("products") ?: return emptyList()
        val seen = linkedSetOf<String>()
        val result = mutableListOf<OpenFoodFactsProduct>()
        for (el in products) {
            if (!el.isJsonObject) continue
            val item = parseProductObject(fallbackBarcode = null, product = el.asJsonObject) ?: continue
            if (item.caloriesPer100g == 0.0 && item.proteinPer100g == 0.0 && item.fatPer100g == 0.0 && item.carbsPer100g == 0.0) {
                continue
            }
            val key = if (item.barcode.isNotBlank()) "B:${item.barcode}" else "N:${item.name.lowercase()}"
            if (seen.add(key)) {
                result += item
            }
        }
        return result
    }

    /** Разбирает JSON-ответ Open Food Facts (`status == 1`) в структуру КБЖУ на 100 г. */
    fun parseProductJson(barcode: String, root: JsonObject): OpenFoodFactsProduct? {
        val status = root.get("status")?.takeIf { !it.isJsonNull }?.asInt ?: 0
        if (status != 1) return null
        val product = root.getAsJsonObject("product") ?: return null
        return parseProductObject(barcode, product)
    }

    private fun parseProductObject(fallbackBarcode: String?, product: JsonObject): OpenFoodFactsProduct? {
        fun optStr(obj: JsonObject, key: String): String? =
            obj.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }

        fun optNum(obj: JsonObject, key: String): Double? =
            runCatching { obj.get(key)?.takeIf { !it.isJsonNull }?.asDouble }
                .getOrNull()
                ?.takeIf { it.isFinite() && it >= 0.0 }

        val code = optStr(product, "code") ?: fallbackBarcode.orEmpty()
        val rawName = optStr(product, "product_name_ru")
            ?: optStr(product, "product_name")
            ?: optStr(product, "generic_name_ru")
            ?: optStr(product, "generic_name")
            ?: optStr(product, "brands")
            ?: if (code.isNotBlank()) "Продукт $code" else return null

        val brand = optStr(product, "brands")?.split(",")?.firstOrNull()?.trim()
        val cleanName = rawName.replace(Regex("\\s+"), " ").trim()
        val fullName = if (!brand.isNullOrBlank() && !cleanName.contains(brand, ignoreCase = true) && cleanName.length < 65) {
            "$cleanName ($brand)"
        } else {
            cleanName
        }.take(118)
        if (fullName.length < 2) return null

        val nutriments = product.getAsJsonObject("nutriments") ?: JsonObject()
        val rawKcal = optNum(nutriments, "energy-kcal_100g")
            ?: optNum(nutriments, "energy-kcal_value")
            ?: optNum(nutriments, "energy-kj_100g")?.let { it / 4.184 }
            ?: optNum(nutriments, "energy_100g")?.let { it / 4.184 }
            ?: 0.0

        val rawProt = optNum(nutriments, "proteins_100g") ?: 0.0
        val rawFat = optNum(nutriments, "fat_100g") ?: 0.0
        val rawCarb = optNum(nutriments, "carbohydrates_100g") ?: 0.0
        val rawFiber = optNum(nutriments, "fiber_100g") ?: 0.0

        val round1 = { v: Double -> ((v * 10.0).roundToInt() / 10.0) }
        val servingG = optNum(product, "serving_quantity")?.roundToInt()?.coerceIn(10, 1000) ?: 100
        val categoryName = resolveRussianCategoryName(product.getAsJsonArray("categories_tags"), fullName)

        return OpenFoodFactsProduct(
            barcode = code,
            name = fullName,
            caloriesPer100g = round1(rawKcal.coerceIn(0.0, 950.0)),
            proteinPer100g = round1(rawProt.coerceIn(0.0, 100.0)),
            fatPer100g = round1(rawFat.coerceIn(0.0, 100.0)),
            carbsPer100g = round1(rawCarb.coerceIn(0.0, 100.0)),
            fiberPer100g = round1(rawFiber.coerceIn(0.0, 100.0)),
            defaultServingG = servingG,
            categoryName = categoryName
        )
    }

    private fun resolveRussianCategoryName(tags: JsonArray?, productName: String): String {
        val text = buildString {
            append(productName.lowercase())
            tags?.forEach { tag ->
                if (tag.isJsonPrimitive) {
                    append(' ')
                    append(tag.asString.lowercase())
                }
            }
        }
        return when {
            listOf("dairies", "milk", "cheese", "yogurt", "kefir", "eggs", "кефир", "молоко", "творог", "сыр", "сметан", "ряженк", "йогурт", "яйц").any { it in text } -> "Молочные и яйца"
            listOf("meats", "poultry", "chicken", "turkey", "beef", "pork", "курин", "индейк", "говяд", "свинин", "ветчин", "колбас", "фарш").any { it in text } -> "Мясо и птица"
            listOf("fish", "seafood", "salmon", "tuna", "shrimp", "лосос", "тунец", "треск", "форел", "кревет", "сельд", "кальмар", "рыб").any { it in text } -> "Рыба и морепродукты"
            listOf("beverages", "drinks", "juice", "coffee", "tea", "water", "сок", "кофе", "чай", "напит", "квас", "вода").any { it in text } -> "Напитки"
            listOf("bread", "bakery", "biscuit", "хлеб", "хлебц", "батон", "лаваш", "булоч").any { it in text } -> "Хлеб и выпечка"
            listOf("cereal", "pasta", "rice", "oats", "grain", "круп", "овсян", "греч", "рис", "макарон", "мюсли", "гранол").any { it in text } -> "Крупы и злаки"
            listOf("chocolate", "sweet", "candy", "snack", "bar", "шоколад", "батончик", "зефир", "мармелад", "пастил", "печень", "мёд", "мед", "сырок").any { it in text } -> "Сладости и перекусы"
            listOf("nuts", "oils", "sauces", "seed", "орех", "миндал", "масл", "соус", "кетчуп", "майонез", "семеч", "паста арахис").any { it in text } -> "Орехи, масла, соусы"
            listOf("legumes", "beans", "lentil", "mushroom", "фасол", "нут", "чечевиц", "горош", "гриб", "шампиньон", "хумус", "тофу").any { it in text } -> "Бобовые и грибы"
            listOf("fruit", "berry", "apple", "banana", "яблок", "банан", "груш", "апельсин", "ягод", "клубник", "виноград").any { it in text } -> "Фрукты и ягоды"
            listOf("vegetable", "tomato", "potato", "cucumber", "овощ", "помидор", "огур", "броккол", "капуст", "картоф", "морков").any { it in text } -> "Овощи и зелень"
            else -> "Готовые блюда"
        }
    }
}
