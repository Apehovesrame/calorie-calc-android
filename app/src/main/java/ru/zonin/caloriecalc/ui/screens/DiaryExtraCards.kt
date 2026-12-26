package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.MealSectionUi
import kotlin.math.roundToInt

/**
 * Модальная карточка конкретного приёма пищи («Завтрак», «Обед», «Ужин», «Перекус»)
 * со сводкой БЖУ, списком «Добавлено», действиями с записями и кнопкой «Добавить еду».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealDetailModalSheet(
    section: MealSectionUi,
    dateLabel: String,
    onAddFoodClick: () -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onSaveEntryToFavorites: ((DiaryEntryEntity) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalNutritionColors.current
    var showMealMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("meal_detail_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(section.mealType.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(
                        onClick = { showMealMenu = true },
                        modifier = Modifier.testTag("meal_detail_more_btn")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Действия с приёмом пищи")
                    }
                    DropdownMenu(
                        expanded = showMealMenu,
                        onDismissRequest = { showMealMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Добавить еду") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = {
                                showMealMenu = false
                                onAddFoodClick()
                            }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val eaten = section.consumedSummary.calories.roundToInt()
                    val target = section.targetCalories.coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text("$eaten ккал", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("из $target ккал", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { (eaten.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MacroPill("Белки", "${section.consumedSummary.protein} г", colors.protein)
                        MacroPill("Жиры", "${section.consumedSummary.fat} г", colors.fat)
                        MacroPill("Углеводы", "${section.consumedSummary.carbs} г", colors.carbs)
                    }
                    val totalWeight = section.entries.sumOf { it.weightGrams }.roundToInt()
                    val fiberText = if (section.consumedSummary.fiber > 0.0) " • Клетчатка: ${section.consumedSummary.fiber} г" else ""
                    Text(
                        text = "Общий вес: $totalWeight г$fiberText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (section.entries.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Добавлено", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = section.entries.last().timeHhMm,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    section.entries.forEach { entry ->
                        var entryMenuOpen by remember { mutableStateOf(false) }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(entry.itemName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (entry.itemType == DiaryItemType.QUICK) {
                                            "${entry.calories.roundToInt()} ккал • Быстрая запись • ${entry.weightGrams.roundToInt()} г"
                                        } else {
                                            "${entry.calories.roundToInt()} ккал • ${entry.weightGrams.roundToInt()} г"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MacroPill("Б", "${entry.protein}", colors.protein)
                                        MacroPill("Ж", "${entry.fat}", colors.fat)
                                        MacroPill("У", "${entry.carbs}", colors.carbs)
                                    }
                                }
                                Box {
                                    IconButton(onClick = { entryMenuOpen = true }) {
                                        Icon(Icons.Rounded.MoreVert, contentDescription = "Действия с блюдом")
                                    }
                                    DropdownMenu(
                                        expanded = entryMenuOpen,
                                        onDismissRequest = { entryMenuOpen = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Изменить массу") },
                                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onEditEntry(entry)
                                            }
                                        )
                                        if (onSaveEntryToFavorites != null) {
                                            DropdownMenuItem(
                                                text = { Text("В избранное") },
                                                leadingIcon = { Icon(Icons.Rounded.FavoriteBorder, contentDescription = null) },
                                                onClick = {
                                                    entryMenuOpen = false
                                                    onSaveEntryToFavorites(entry)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Удалить из списка", color = MaterialTheme.colorScheme.error) },
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                entryMenuOpen = false
                                                onDeleteEntry(entry.id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onAddFoodClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_detail_add_food_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Добавить еду", modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}
