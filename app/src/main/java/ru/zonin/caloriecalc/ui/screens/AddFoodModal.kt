package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeWithCategory
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.model.DiaryItemType
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import kotlin.math.roundToInt

/**
 * Модальная панель выбора продукта, рецепта, избранного или истории для добавления в приём пищи.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFoodToMealSheet(
    targetMeal: MealType,
    products: List<ProductWithCategory>,
    productCategories: List<CategoryEntity>,
    recipes: List<RecipeWithCategory>,
    recipeCategories: List<CategoryEntity>,
    recentHistory: List<DiaryEntryEntity> = emptyList(),
    onAddProduct: (MealType, ProductEntity, Double) -> Unit,
    onAddRecipe: (MealType, RecipeEntity, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProductCatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedRecipeCatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedMeal by rememberSaveable { mutableStateOf(targetMeal) }

    var pendingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingRecipe by remember { mutableStateOf<RecipeEntity?>(null) }
    var pendingDefaultGrams by remember { mutableStateOf<Double?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedProductCatId) {
        products.filter { item ->
            (selectedProductCatId == null || item.product.categoryId == selectedProductCatId) &&
                (searchQuery.isBlank() || item.product.name.contains(searchQuery, ignoreCase = true))
        }
    }

    val filteredRecipes = remember(recipes, searchQuery, selectedRecipeCatId) {
        recipes.filter { item ->
            (selectedRecipeCatId == null || item.recipe.categoryId == selectedRecipeCatId) &&
                (searchQuery.isBlank() || item.recipe.name.contains(searchQuery, ignoreCase = true))
        }
    }

    val favoriteRecipes = remember(recipes, searchQuery) {
        recipes.filter { item ->
            item.recipe.isFavorite &&
                (searchQuery.isBlank() || item.recipe.name.contains(searchQuery, ignoreCase = true))
        }
    }

    val filteredHistory = remember(recentHistory, searchQuery) {
        recentHistory.filter { entry ->
            searchQuery.isBlank() || entry.itemName.contains(searchQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Добавить в «${selectedMeal.displayName}»",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MealType.entries) { meal ->
                    FilterChip(
                        selected = meal == selectedMeal,
                        onClick = { selectedMeal = meal },
                        label = { Text(meal.displayName) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Продукты") },
                        modifier = Modifier.testTag("add_food_tab_products")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Рецепты") },
                        modifier = Modifier.testTag("add_food_tab_recipes")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        leadingIcon = {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Избранное (${favoriteRecipes.size})") },
                        modifier = Modifier.testTag("add_food_tab_favorites")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        leadingIcon = {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("История (${filteredHistory.size})") },
                        modifier = Modifier.testTag("add_food_tab_history")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по названию...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_food_search_input"),
                shape = RoundedCornerShape(14.dp)
            )

            if (selectedTab == 0 || selectedTab == 1) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    if (selectedTab == 0) {
                        item {
                            FilterChip(
                                selected = selectedProductCatId == null,
                                onClick = { selectedProductCatId = null },
                                label = { Text("Все") }
                            )
                        }
                        items(productCategories) { cat ->
                            FilterChip(
                                selected = selectedProductCatId == cat.id,
                                onClick = { selectedProductCatId = if (selectedProductCatId == cat.id) null else cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    } else {
                        item {
                            FilterChip(
                                selected = selectedRecipeCatId == null,
                                onClick = { selectedRecipeCatId = null },
                                label = { Text("Все") }
                            )
                        }
                        items(recipeCategories) { cat ->
                            FilterChip(
                                selected = selectedRecipeCatId == cat.id,
                                onClick = { selectedRecipeCatId = if (selectedRecipeCatId == cat.id) null else cat.id },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            val colors = LocalNutritionColors.current

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        items(filteredProducts, key = { "p_${it.product.id}" }) { item ->
                            val p = item.product
                            Card(
                                onClick = {
                                    pendingDefaultGrams = null
                                    pendingProduct = p
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${item.categoryName} • ${p.caloriesPer100g.roundToInt()} ккал / 100 г",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            MacroPill("Б", "${p.proteinPer100g}", colors.protein)
                                            MacroPill("Ж", "${p.fatPer100g}", colors.fat)
                                            MacroPill("У", "${p.carbsPer100g}", colors.carbs)
                                        }
                                    }
                                    Icon(Icons.Rounded.Add, contentDescription = "Выбрать", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    1, 2 -> {
                        val listToShow = if (selectedTab == 1) filteredRecipes else favoriteRecipes
                        if (listToShow.isEmpty()) {
                            item {
                                PickerEmptyMessage(
                                    if (selectedTab == 2) {
                                        "Нет избранных блюд. Отметьте понравившиеся рецепты сердечком в разделе «Рецепты»."
                                    } else {
                                        "Рецепты не найдены"
                                    }
                                )
                            }
                        } else {
                            items(listToShow, key = { "r_${it.recipe.id}" }) { item ->
                                PickerRecipeCard(
                                    item = item,
                                    onSelect = {
                                        pendingDefaultGrams = null
                                        pendingRecipe = item.recipe
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        if (filteredHistory.isEmpty()) {
                            item {
                                PickerEmptyMessage("История за последние 14 дней пока пуста.")
                            }
                        } else {
                            items(filteredHistory, key = { "h_${it.id}" }) { entry ->
                                val resolvedProduct = if (entry.itemType == DiaryItemType.PRODUCT) {
                                    products.firstOrNull {
                                        (entry.productId != null && it.product.id == entry.productId) ||
                                            it.product.name.equals(entry.itemName, ignoreCase = true)
                                    }?.product
                                } else null
                                val resolvedRecipe = if (entry.itemType == DiaryItemType.RECIPE) {
                                    recipes.firstOrNull {
                                        (entry.recipeId != null && it.recipe.id == entry.recipeId) ||
                                            it.recipe.name.equals(entry.itemName, ignoreCase = true)
                                    }?.recipe
                                } else null
                                val canRepeat = resolvedProduct != null || resolvedRecipe != null

                                Card(
                                    onClick = {
                                        pendingDefaultGrams = entry.weightGrams
                                        if (resolvedProduct != null) {
                                            pendingProduct = resolvedProduct
                                        } else if (resolvedRecipe != null) {
                                            pendingRecipe = resolvedRecipe
                                        }
                                    },
                                    enabled = canRepeat,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.itemName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${entry.weightGrams.roundToInt()} г • ${entry.calories.roundToInt()} ккал",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                MacroPill("Б", "${entry.protein.roundToInt()}г", colors.protein)
                                                MacroPill("Ж", "${entry.fat.roundToInt()}г", colors.fat)
                                                MacroPill("У", "${entry.carbs.roundToInt()}г", colors.carbs)
                                            }
                                        }
                                        if (canRepeat) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Повторить", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingProduct?.let { product ->
        EnterPortionDialog(
            title = product.name,
            defaultGrams = pendingDefaultGrams ?: product.defaultServingG.toDouble(),
            caloriesPer100g = product.caloriesPer100g,
            proteinPer100g = product.proteinPer100g,
            fatPer100g = product.fatPer100g,
            carbsPer100g = product.carbsPer100g,
            servingWeightHintG = null,
            onConfirm = { grams ->
                onAddProduct(selectedMeal, product, grams)
                pendingProduct = null
                pendingDefaultGrams = null
                onDismiss()
            },
            onDismiss = {
                pendingProduct = null
                pendingDefaultGrams = null
            }
        )
    }

    pendingRecipe?.let { recipe ->
        val safeWeight = recipe.totalWeightG.coerceAtLeast(1.0)
        val scale100 = 100.0 / safeWeight
        val oneServingG = safeWeight / recipe.servingsCount.coerceAtLeast(1)
        EnterPortionDialog(
            title = recipe.name,
            defaultGrams = pendingDefaultGrams ?: oneServingG,
            caloriesPer100g = recipe.totalCalories * scale100,
            proteinPer100g = recipe.totalProtein * scale100,
            fatPer100g = recipe.totalFat * scale100,
            carbsPer100g = recipe.totalCarbs * scale100,
            servingWeightHintG = if (recipe.servingsCount > 1) oneServingG else null,
            onConfirm = { grams ->
                onAddRecipe(selectedMeal, recipe, grams)
                pendingRecipe = null
                pendingDefaultGrams = null
                onDismiss()
            },
            onDismiss = {
                pendingRecipe = null
                pendingDefaultGrams = null
            }
        )
    }
}

@Composable
private fun PickerRecipeCard(
    item: RecipeWithCategory,
    onSelect: () -> Unit
) {
    val r = item.recipe
    val kcalPer100g = (r.totalCalories * 100.0 / r.totalWeightG.coerceAtLeast(1.0)).roundToInt()
    Card(
        onClick = onSelect,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(r.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${item.categoryName} • $kcalPer100g ккал / 100 г (${r.totalWeightG.roundToInt()} г всего)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Rounded.Add, contentDescription = "Выбрать", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PickerEmptyMessage(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 16.dp, horizontal = 4.dp)
    )
}

/**
 * Диалог указания массы порции (в граммах) с мгновенным предпросмотром КБЖУ.
 */
@Composable
fun EnterPortionDialog(
    title: String,
    defaultGrams: Double,
    caloriesPer100g: Double,
    proteinPer100g: Double,
    fatPer100g: Double,
    carbsPer100g: Double,
    servingWeightHintG: Double?,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var gramsText by rememberSaveable { mutableStateOf(defaultGrams.roundToInt().toString()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    val parsedGrams = gramsText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val preview = NutritionCalculator.calculateFoodPortion(
        caloriesPer100g, proteinPer100g, fatPer100g, carbsPer100g, 0.0, parsedGrams
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = {
                        gramsText = it
                        errorText = null
                    },
                    label = { Text("Масса (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portion_grams_input")
                )
                if (servingWeightHintG != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = { gramsText = servingWeightHintG.roundToInt().toString() },
                            label = { Text("1 порция (${servingWeightHintG.roundToInt()} г)") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { gramsText = (servingWeightHintG * 2).roundToInt().toString() },
                            label = { Text("2 порции") }
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 100, 150, 250).forEach { g ->
                            FilterChip(
                                selected = gramsText == g.toString(),
                                onClick = { gramsText = g.toString() },
                                label = { Text("$g г") }
                            )
                        }
                    }
                }

                Text(
                    text = "Итого: ${preview.calories.roundToInt()} ккал • Б ${preview.protein} г • Ж ${preview.fat} г • У ${preview.carbs} г",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val check = InputValidators.validateGrams(gramsText)
                    if (!check.isValid) {
                        errorText = check.errorMessage
                    } else {
                        onConfirm(gramsText.trim().replace(',', '.').toDouble())
                    }
                },
                modifier = Modifier.testTag("portion_confirm_button")
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
