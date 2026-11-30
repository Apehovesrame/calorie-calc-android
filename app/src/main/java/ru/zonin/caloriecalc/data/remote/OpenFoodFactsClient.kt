package ru.zonin.caloriecalc.data.remote

import com.google.gson.JsonObject
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Продукт, полученный из открытого REST API Open Food Facts по штрихкоду.
 */
data class OpenFoodFactsProduct(
    val barcode: String,
    val name: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val carbsPer100g: Double,
    val fiberPer100g: Double,
    val defaultServingG: Int
)

private interface OpenFoodFactsApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "code,status,product"
    ): Response<JsonObject>
}

/**
 * Клиент бесплатного открытого API Open Food Facts (`https://world.openfoodfacts.org/`).
 */
object OpenFoodFactsClient {

    private const val BASE_URL = "https://world.openfoodfacts.org/"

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

    /** Разбирает JSON-ответ Open Food Facts (`status == 1`) в структуру КБЖУ на 100 г. */
    fun parseProductJson(barcode: String, root: JsonObject): OpenFoodFactsProduct? {
        val status = root.get("status")?.takeIf { !it.isJsonNull }?.asInt ?: 0
        if (status != 1) return null
        val product = root.getAsJsonObject("product") ?: return null

        fun optStr(obj: JsonObject, key: String): String? =
            obj.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }

        fun optNum(obj: JsonObject, key: String): Double? =
            runCatching { obj.get(key)?.takeIf { !it.isJsonNull }?.asDouble }
                .getOrNull()
                ?.takeIf { it.isFinite() && it >= 0.0 }

        val rawName = optStr(product, "product_name_ru")
            ?: optStr(product, "product_name")
            ?: optStr(product, "generic_name_ru")
            ?: optStr(product, "generic_name")
            ?: optStr(product, "brands")
            ?: "Продукт $barcode"

        val brand = optStr(product, "brands")
        val fullName = if (!brand.isNullOrBlank() && !rawName.contains(brand, ignoreCase = true) && rawName.length < 70) {
            "$rawName ($brand)"
        } else {
            rawName
        }.take(118)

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

        return OpenFoodFactsProduct(
            barcode = barcode,
            name = fullName,
            caloriesPer100g = round1(rawKcal.coerceIn(0.0, 950.0)),
            proteinPer100g = round1(rawProt.coerceIn(0.0, 100.0)),
            fatPer100g = round1(rawFat.coerceIn(0.0, 100.0)),
            carbsPer100g = round1(rawCarb.coerceIn(0.0, 100.0)),
            fiberPer100g = round1(rawFiber.coerceIn(0.0, 100.0)),
            defaultServingG = servingG
        )
    }
}
