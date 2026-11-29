package ru.zonin.caloriecalc.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import ru.zonin.caloriecalc.data.local.entity.DailyNutritionRow
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Экспортёр сводных отчётов по питанию в локальные файлы PDF и CSV (совместимо с Excel).
 */
class ReportExporter(private val context: Context) {

    private fun reportsDir(): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Формирует PDF-отчёт о рационе и КБЖУ за выбранный период.
     *
     * @return Созданный файл `.pdf`, готовый к открытию или отправке через `FileProvider`.
     */
    fun exportPdfReport(
        user: UserEntity,
        startDateIso: String,
        endDateIso: String,
        dailySummaries: List<DailyNutritionRow>,
        entries: List<DiaryEntryEntity>
    ): File {
        val file = File(reportsDir(), "calorie_report_${startDateIso}_$endDateIso.pdf")
        val document = PdfDocument()

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F766E")
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = 48f

        fun nextPageIfNeeded(requiredSpace: Float = 30f) {
            if (y + requiredSpace > 790f) {
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        canvas.drawText("CalorieCalc — Сводный отчёт по питанию", 40f, y, titlePaint)
        y += 24f
        canvas.drawText("Пользователь: ${user.fullName} (${user.email})", 40f, y, bodyPaint)
        y += 16f
        canvas.drawText("Период: $startDateIso — $endDateIso | Цель: ${user.goal.displayName}", 40f, y, bodyPaint)
        y += 16f
        canvas.drawText(
            "Суточная норма: ${user.dailyCaloriesTarget} ккал (Б: ${user.proteinTargetG} г, Ж: ${user.fatTargetG} г, У: ${user.carbsTargetG} г)",
            40f,
            y,
            bodyPaint
        )
        y += 16f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 22f

        canvas.drawText("Сводка по дням", 40f, y, headerPaint)
        y += 18f
        if (dailySummaries.isEmpty()) {
            canvas.drawText("Записи за выбранный период отсутствуют.", 40f, y, bodyPaint)
            y += 18f
        } else {
            dailySummaries.forEach { row ->
                nextPageIfNeeded(22f)
                canvas.drawText(
                    "${row.dateIso}  |  ${row.totalCalories.roundToInt()} ккал  |  Б: ${row.totalProtein.roundToInt()}г  Ж: ${row.totalFat.roundToInt()}г  У: ${row.totalCarbs.roundToInt()}г  (${row.entriesCount} поз.)",
                    40f,
                    y,
                    bodyPaint
                )
                y += 16f
            }
        }

        y += 12f
        nextPageIfNeeded(40f)
        canvas.drawText("Детализация приёмов пищи", 40f, y, headerPaint)
        y += 18f

        entries.forEach { entry ->
            nextPageIfNeeded(20f)
            val line = "${entry.dateIso} ${entry.timeHhMm} [${entry.mealType.displayName}] ${entry.itemName} (${entry.weightGrams.roundToInt()} г) — ${entry.calories.roundToInt()} ккал"
            canvas.drawText(line.take(88), 40f, y, bodyPaint)
            y += 15f
        }

        document.finishPage(page)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    /**
     * Формирует CSV-таблицу с разделителем `;` и UTF-8 BOM для корректного открытия в Excel.
     */
    fun exportCsvReport(
        user: UserEntity,
        startDateIso: String,
        endDateIso: String,
        entries: List<DiaryEntryEntity>
    ): File {
        val file = File(reportsDir(), "calorie_report_${startDateIso}_$endDateIso.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Пользователь;${user.fullName};Период;$startDateIso — $endDateIso")
        sb.appendLine("Дата;Время;Приём пищи;Блюдо/Продукт;Тип;Масса (г);Калории (ккал);Белки (г);Жиры (г);Углеводы (г)")
        entries.forEach { e ->
            val safeName = e.itemName.replace(";", ",")
            sb.appendLine(
                "${e.dateIso};${e.timeHhMm};${e.mealType.displayName};$safeName;${e.itemType.name};${e.weightGrams};${e.calories};${e.protein};${e.fat};${e.carbs}"
            )
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    /**
     * Сохраняет бинарный файл отчёта (`.xlsx` или `.pdf`), полученный с сервера Spring Boot.
     */
    fun saveRemoteReportBytes(
        bytes: ByteArray,
        startDateIso: String,
        endDateIso: String,
        extension: String
    ): File {
        val cleanExt = extension.trim().lowercase().trimStart('.')
        val file = File(reportsDir(), "spring_report_${startDateIso}_${endDateIso}.$cleanExt")
        file.writeBytes(bytes)
        return file
    }
}
