package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.DiaryEntryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeWithCategory
import ru.zonin.caloriecalc.data.remote.OpenFoodFactsProduct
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
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddFoodToMealSheet(
    targetMeal: MealType,
    products: List<ProductWithCategory>,
    productCategories: List<CategoryEntity>,
    recipes: List<RecipeWithCategory>,
    recipeCategories: List<CategoryEntity>,
    recentHistory: List<DiaryEntryEntity> = emptyList(),
    favoriteProductIds: Set<Long> = emptySet(),
    onToggleFavoriteProduct: ((Long) -> Unit)? = null,
    onToggleFavoriteRecipe: ((Long, Boolean) -> Unit)? = null,
    onSaveQuickEntryToFavorites: ((DiaryEntryEntity) -> Unit)? = null,
    onAddProduct: (MealType, ProductEntity, Double) -> Unit,
    onAddRecipe: (MealType, RecipeEntity, Double) -> Unit,
    onAddQuickCalories: (MealType, String, Double, Double, Double, Double, Double, Double, Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onLookupBarcode: (suspend (String) -> Result<ProductEntity>)? = null,
    onSearchExternalFood: (suspend (String) -> Result<List<OpenFoodFactsProduct>>)? = null,
    onImportExternalFood: (suspend (OpenFoodFactsProduct) -> Result<ProductEntity>)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProductCatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedRecipeCatId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedMeal by rememberSaveable { mutableStateOf(targetMeal) }
    var mealMenuExpanded by remember { mutableStateOf(false) }
    var showBarcodeScanner by rememberSaveable { mutableStateOf(false) }

    var externalResults by remember { mutableStateOf<List<OpenFoodFactsProduct>>(emptyList()) }
    var externalSearching by remember { mutableStateOf(false) }
    var externalError by remember { mutableStateOf<String?>(null) }
    var externalImportingKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(searchQuery, selectedTab, onSearchExternalFood) {
        val q = searchQuery.trim()
        if (onSearchExternalFood != null && selectedTab == 0 && q.length >= 3 && !q.all(Char::isDigit)) {
            delay(450)
            externalSearching = true
            externalError = null
            onSearchExternalFood(q)
                .onSuccess { list ->
                    externalResults = filterUnimportedExternalProducts(list, products)
                }
                .onFailure { err ->
                    externalError = err.localizedMessage ?: "Ошибка поиска Open Food Facts"
                }
            externalSearching = false
        }
    }

    var pendingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingRecipe by remember { mutableStateOf<RecipeEntity?>(null) }
    var pendingQuickEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var pendingDefaultGrams by remember { mutableStateOf<Double?>(null) }

    val filteredProducts = remember(products, searchQuery, selectedProductCatId) {
        products.filter { item ->
            (selectedProductCatId == null || item.product.categoryId == selectedProductCatId) &&
                (searchQuery.isBlank() ||
                    item.product.name.contains(searchQuery, ignoreCase = true) ||
                    (item.product.barcode?.contains(searchQuery.trim(), ignoreCase = true) == true))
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

    val favoriteProducts = remember(products, favoriteProductIds, searchQuery) {
        products.filter { item ->
            item.product.id in favoriteProductIds &&
                (searchQuery.isBlank() || item.product.name.contains(searchQuery, ignoreCase = true))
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
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Добавить еду",
                    style = MaterialTheme.typography.titleLarge
                )
                Box {
                    OutlinedButton(
                        onClick = { mealMenuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(selectedMeal.displayName)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = mealMenuExpanded,
                        onDismissRequest = { mealMenuExpanded = false }
                    ) {
                        MealType.entries.forEach { meal ->
                            DropdownMenuItem(
                                text = { Text(meal.displayName) },
                                onClick = {
                                    selectedMeal = meal
                                    mealMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Продукты") },
                    modifier = Modifier.testTag("add_food_tab_products")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Рецепты") },
                    modifier = Modifier.testTag("add_food_tab_recipes")
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    leadingIcon = {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Избранное (${favoriteProducts.size + favoriteRecipes.size})") },
                    modifier = Modifier.testTag("add_food_tab_favorites")
                )
                FilterChip(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    leadingIcon = {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("История (${filteredHistory.size})") },
                    modifier = Modifier.testTag("add_food_tab_history")
                )
                FilterChip(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    leadingIcon = {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Быстрые ккал") },
                    modifier = Modifier.testTag("add_food_tab_quick")
                )
            }

            if (selectedTab != 4) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        externalResults = emptyList()
                        externalError = null
                    },
                    placeholder = { Text("Поиск по названию или штрихкоду...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (onLookupBarcode != null) {
                        {
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("add_food_barcode_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Сканировать штрихкод",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_food_search_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            val colors = LocalNutritionColors.current

            if (selectedTab == 4) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    QuickCaloriesInputBlock(
                        selectedMeal = selectedMeal,
                        onAddQuick = { title, weight, cal, p, f, c, fib, saveAsFav ->
                            onAddQuickCalories(selectedMeal, title, cal, p, f, c, fib, weight, saveAsFav)
                            onDismiss()
                        }
                    )
                }
            } else LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 380.dp)
                    .testTag("add_food_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (searchQuery.isBlank() || selectedProductCatId != null) {
                            item(key = "product_cats") {
                                PickerCategoryChipRow(
                                    categories = productCategories,
                                    selectedId = selectedProductCatId,
                                    onSelect = { selectedProductCatId = it }
                                )
                            }
                        }
                        items(filteredProducts, key = { "p_${it.product.id}" }) { item ->
                            val p = item.product
                            Card(
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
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

                        if (onSearchExternalFood != null && searchQuery.trim().length >= 2) {
                            item(key = "off_search_trigger") {
                                OpenFoodFactsSearchTrigger(
                                    query = searchQuery.trim(),
                                    isSearching = externalSearching,
                                    errorText = externalError,
                                    onSearchClick = {
                                        coroutineScope.launch {
                                            externalSearching = true
                                            externalError = null
                                            onSearchExternalFood(searchQuery.trim())
                                                .onSuccess { list ->
                                                    val filteredExt = filterUnimportedExternalProducts(list, products)
                                                    externalResults = filteredExt
                                                    if (filteredExt.isEmpty()) {
                                                        externalError = "В Open Food Facts новых вариантов по «${searchQuery.trim()}» не найдено"
                                                    }
                                                }
                                                .onFailure { err ->
                                                    externalError = err.localizedMessage ?: "Ошибка поиска Open Food Facts"
                                                }
                                            externalSearching = false
                                        }
                                    }
                                )
                            }
                            items(externalResults, key = { "ext_${it.barcode}_${it.name}" }) { ext ->
                                val itemKey = "${ext.barcode}_${ext.name}"
                                ExternalOpenFoodFactsCard(
                                    item = ext,
                                    importing = externalImportingKey == itemKey,
                                    onImportClick = {
                                        if (onImportExternalFood != null) {
                                            coroutineScope.launch {
                                                externalImportingKey = itemKey
                                                onImportExternalFood(ext)
                                                    .onSuccess { saved ->
                                                        externalResults = emptyList()
                                                        pendingDefaultGrams = null
                                                        pendingProduct = saved
                                                    }
                                                    .onFailure { err ->
                                                        externalError = err.localizedMessage ?: "Не удалось сохранить продукт"
                                                    }
                                                externalImportingKey = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (searchQuery.isBlank() || selectedRecipeCatId != null) {
                            item(key = "recipe_cats") {
                                PickerCategoryChipRow(
                                    categories = recipeCategories,
                                    selectedId = selectedRecipeCatId,
                                    onSelect = { selectedRecipeCatId = it }
                                )
                            }
                        }
                        if (filteredRecipes.isEmpty()) {
                            item { PickerEmptyMessage("Рецепты не найдены") }
                        } else {
                            items(filteredRecipes, key = { "r_${it.recipe.id}" }) { item ->
                                PickerRecipeCard(
                                    item = item,
                                    onSelect = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        pendingDefaultGrams = null
                                        pendingRecipe = item.recipe
                                    }
                                )
                            }
                        }
                    }

                    2 -> {
                        if (favoriteProducts.isEmpty() && favoriteRecipes.isEmpty()) {
                            item {
                                PickerEmptyMessage(
                                    "Нет избранных продуктов и блюд. Нажмите на сердечко в карточке продукта или рецепта, чтобы добавить в избранное."
                                )
                            }
                        } else {
                            items(favoriteProducts, key = { "fav_p_${it.product.id}" }) { item ->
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
                                        }
                                        Icon(Icons.Rounded.Add, contentDescription = "Выбрать", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            items(favoriteRecipes, key = { "fav_r_${it.recipe.id}" }) { item ->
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
                                val resolvedProduct = if (entry.itemType == DiaryItemType.PRODUCT || entry.itemType == DiaryItemType.QUICK) {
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
                                val isFavHistory = when {
                                    resolvedProduct != null -> resolvedProduct.id in favoriteProductIds
                                    resolvedRecipe != null -> resolvedRecipe.isFavorite
                                    else -> false
                                }

                                Card(
                                    onClick = {
                                        pendingDefaultGrams = entry.weightGrams
                                        when {
                                            resolvedProduct != null -> pendingProduct = resolvedProduct
                                            resolvedRecipe != null -> pendingRecipe = resolvedRecipe
                                            else -> pendingQuickEntry = entry
                                        }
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    when {
                                                        resolvedProduct != null -> onToggleFavoriteProduct?.invoke(resolvedProduct.id)
                                                        resolvedRecipe != null -> onToggleFavoriteRecipe?.invoke(resolvedRecipe.id, !resolvedRecipe.isFavorite)
                                                        else -> onSaveQuickEntryToFavorites?.invoke(entry)
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (isFavHistory) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = "В избранное",
                                                    tint = if (isFavHistory) colors.carbs else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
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

    if (showBarcodeScanner && onLookupBarcode != null) {
        BarcodeScannerSheet(
            onLookupBarcode = onLookupBarcode,
            onProductFound = { foundProduct ->
                showBarcodeScanner = false
                pendingDefaultGrams = null
                pendingProduct = foundProduct
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }

    pendingProduct?.let { product ->
        val prodCategoryName = products.firstOrNull { it.product.id == product.id }?.categoryName ?: "Продукт"
        FoodDetailAddSheet(
            headerLabel = "Продукт",
            title = product.name,
            subtitle = prodCategoryName,
            initialMeal = selectedMeal,
            defaultGrams = pendingDefaultGrams ?: product.defaultServingG.toDouble(),
            caloriesPer100g = product.caloriesPer100g,
            proteinPer100g = product.proteinPer100g,
            fatPer100g = product.fatPer100g,
            carbsPer100g = product.carbsPer100g,
            fiberPer100g = product.fiberPer100g,
            servingWeightHintG = null,
            barcode = product.barcode,
            isVerified = product.isVerified,
            isFavorite = product.id in favoriteProductIds,
            onToggleFavorite = onToggleFavoriteProduct?.let { cb -> { cb(product.id) } },
            onConfirm = { targetMealChoice, grams ->
                onAddProduct(targetMealChoice, product, grams)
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
        val recCategoryName = recipes.firstOrNull { it.recipe.id == recipe.id }?.categoryName ?: "Блюдо"
        FoodDetailAddSheet(
            headerLabel = "Блюдо / Рецепт",
            title = recipe.name,
            subtitle = "$recCategoryName • блюдо ${safeWeight.roundToInt()} г",
            initialMeal = selectedMeal,
            defaultGrams = pendingDefaultGrams ?: oneServingG,
            caloriesPer100g = recipe.totalCalories * scale100,
            proteinPer100g = recipe.totalProtein * scale100,
            fatPer100g = recipe.totalFat * scale100,
            carbsPer100g = recipe.totalCarbs * scale100,
            fiberPer100g = recipe.totalFiber * scale100,
            servingWeightHintG = if (recipe.servingsCount > 1) oneServingG else null,
            barcode = null,
            isVerified = recipe.isSystem,
            isFavorite = recipe.isFavorite,
            onToggleFavorite = onToggleFavoriteRecipe?.let { cb -> { cb(recipe.id, !recipe.isFavorite) } },
            onConfirm = { targetMealChoice, grams ->
                onAddRecipe(targetMealChoice, recipe, grams)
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

    pendingQuickEntry?.let { qEntry ->
        val safeWeight = qEntry.weightGrams.coerceAtLeast(1.0)
        val scale100 = 100.0 / safeWeight
        val matchedProd = products.firstOrNull { it.product.name.equals(qEntry.itemName, ignoreCase = true) }?.product
        FoodDetailAddSheet(
            headerLabel = if (matchedProd != null) "Продукт" else "Быстрая запись",
            title = qEntry.itemName,
            subtitle = "Из недавней истории",
            initialMeal = selectedMeal,
            defaultGrams = pendingDefaultGrams ?: safeWeight,
            caloriesPer100g = qEntry.calories * scale100,
            proteinPer100g = qEntry.protein * scale100,
            fatPer100g = qEntry.fat * scale100,
            carbsPer100g = qEntry.carbs * scale100,
            fiberPer100g = qEntry.fiber * scale100,
            servingWeightHintG = safeWeight,
            barcode = matchedProd?.barcode,
            isVerified = matchedProd?.isVerified == true,
            isFavorite = matchedProd != null && matchedProd.id in favoriteProductIds,
            onToggleFavorite = {
                if (matchedProd != null) {
                    onToggleFavoriteProduct?.invoke(matchedProd.id)
                } else {
                    onSaveQuickEntryToFavorites?.invoke(qEntry)
                }
            },
            onConfirm = { targetMealChoice, grams ->
                if (matchedProd != null) {
                    onAddProduct(targetMealChoice, matchedProd, grams)
                } else {
                    val factor = grams / safeWeight
                    onAddQuickCalories(
                        targetMealChoice,
                        qEntry.itemName,
                        qEntry.calories * factor,
                        qEntry.protein * factor,
                        qEntry.fat * factor,
                        qEntry.carbs * factor,
                        qEntry.fiber * factor,
                        grams,
                        false
                    )
                }
                pendingQuickEntry = null
                pendingDefaultGrams = null
                onDismiss()
            },
            onDismiss = {
                pendingQuickEntry = null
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
private fun PickerCategoryChipRow(
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelect(null) },
                label = { Text("Все") }
            )
        }
        items(categories) { cat ->
            FilterChip(
                selected = selectedId == cat.id,
                onClick = { onSelect(if (selectedId == cat.id) null else cat.id) },
                label = { Text(cat.name) }
            )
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

/** Фильтрует внешние товары, исключая уже добавленные в локальный каталог по штрихкоду или названию. */
fun filterUnimportedExternalProducts(
    external: List<OpenFoodFactsProduct>,
    localProducts: List<ProductWithCategory>
): List<OpenFoodFactsProduct> {
    val localBarcodes = localProducts.mapNotNull { it.product.barcode?.trim()?.takeIf(String::isNotBlank) }.toSet()
    val localNames = localProducts.map { it.product.name.trim().lowercase() }.toSet()
    return external.filter { ext ->
        val code = ext.barcode.trim()
        val name = ext.name.trim().lowercase()
        (code.isEmpty() || code !in localBarcodes) && name !in localNames
    }
}

/** Кнопка запуска живого поиска продуктов в базе Open Food Facts по текущему текстовому запросу. */
@Composable
fun OpenFoodFactsSearchTrigger(
    query: String,
    isSearching: Boolean,
    errorText: String?,
    onSearchClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onSearchClick,
            enabled = !isSearching && query.trim().length >= 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("off_search_trigger_btn"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isSearching) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ищем в Open Food Facts...")
            } else {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Найти «${query.take(24)}» в Open Food Facts")
            }
        }
        if (!errorText.isNullOrBlank()) {
            Text(errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Карточка результата из внешней базы Open Food Facts с КБЖУ и кнопкой импорта. */
@Composable
fun ExternalOpenFoodFactsCard(
    item: OpenFoodFactsProduct,
    importing: Boolean,
    onImportClick: () -> Unit
) {
    val colors = LocalNutritionColors.current
    Card(
        onClick = { if (!importing) onImportClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Open Food Facts • ${item.categoryName} • ${item.caloriesPer100g.roundToInt()} ккал / 100 г",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MacroPill("Б", "${item.proteinPer100g}", colors.protein)
                    MacroPill("Ж", "${item.fatPer100g}", colors.fat)
                    MacroPill("У", "${item.carbsPer100g}", colors.carbs)
                }
            }
            if (importing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Add, contentDescription = "Импортировать", tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * Подробная карточка продукта/блюда с живым пересчётом КБЖУ от выбранной граммовки,
 * выбором приёма пищи, избранным и детализацией нутриентов.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoodDetailAddSheet(
    headerLabel: String = "Продукт",
    title: String,
    subtitle: String = "",
    initialMeal: MealType,
    defaultGrams: Double,
    caloriesPer100g: Double,
    proteinPer100g: Double,
    fatPer100g: Double,
    carbsPer100g: Double,
    fiberPer100g: Double = 0.0,
    servingWeightHintG: Double? = null,
    barcode: String? = null,
    isVerified: Boolean = true,
    isFavorite: Boolean? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onConfirm: (MealType, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chosenMeal by rememberSaveable { mutableStateOf(initialMeal) }
    var mealMenuExpanded by remember { mutableStateOf(false) }
    var gramsText by rememberSaveable { mutableStateOf(defaultGrams.roundToInt().coerceAtLeast(1).toString()) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    val parsedGrams = (gramsText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val preview = NutritionCalculator.calculateFoodPortion(
        caloriesPer100g, proteinPer100g, fatPer100g, carbsPer100g, fiberPer100g, parsedGrams
    )
    val colors = LocalNutritionColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("food_detail_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                }
                Text(headerLabel, style = MaterialTheme.typography.titleLarge)
                if (onToggleFavorite != null && isFavorite != null) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("food_detail_fav_btn")) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "В избранное",
                            tint = if (isFavorite) colors.carbs else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Калорийность",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${preview.calories.roundToInt()} Ккал",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Белки", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${preview.protein} г", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Жиры", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${preview.fat} г", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Углеводы", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${preview.carbs} г", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Добавить в", style = MaterialTheme.typography.titleMedium)
                        Box {
                            OutlinedButton(
                                onClick = { mealMenuExpanded = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(chosenMeal.displayName)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(
                                expanded = mealMenuExpanded,
                                onDismissRequest = { mealMenuExpanded = false }
                            ) {
                                MealType.entries.forEach { meal ->
                                    DropdownMenuItem(
                                        text = { Text(meal.displayName) },
                                        onClick = {
                                            chosenMeal = meal
                                            mealMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Размер порции",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = gramsText,
                                onValueChange = {
                                    gramsText = it
                                    errorText = null
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("portion_grams_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.height(54.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                ) {
                                    Text("г", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (servingWeightHintG != null) {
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
                        } else {
                            listOf(50, 100, defaultGrams.roundToInt().coerceIn(10, 1000), 200)
                                .distinct()
                                .sorted()
                                .forEach { g ->
                                    FilterChip(
                                        selected = gramsText == g.toString(),
                                        onClick = { gramsText = g.toString() },
                                        label = { Text("$g г") }
                                    )
                                }
                        }
                    }

                    if (errorText != null) {
                        Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }

                    Button(
                        onClick = {
                            val check = InputValidators.validateGrams(gramsText)
                            if (!check.isValid) {
                                errorText = check.errorMessage
                            } else {
                                onConfirm(chosenMeal, gramsText.trim().replace(',', '.').toDouble())
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("portion_confirm_button"),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Добавить", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Text("Детально", style = MaterialTheme.typography.titleLarge)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isVerified) "Мы проверили этот продукт" else "Open Food Facts",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (!barcode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Штрихкод: $barcode",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FoodDetailNutrientRow("Калорийность", "${preview.calories.roundToInt()} ккал", "${caloriesPer100g.roundToInt()} ккал / 100 г")
                    HorizontalDivider()
                    FoodDetailNutrientRow("Белки", "${preview.protein} г", "${proteinPer100g} г / 100 г")
                    HorizontalDivider()
                    FoodDetailNutrientRow("Жиры", "${preview.fat} г", "${fatPer100g} г / 100 г")
                    HorizontalDivider()
                    FoodDetailNutrientRow("Углеводы", "${preview.carbs} г", "${carbsPer100g} г / 100 г")
                    HorizontalDivider()
                    FoodDetailNutrientRow("Клетчатка", "${preview.fiber} г", "${fiberPer100g} г / 100 г")
                }
            }
        }
    }
}

@Composable
private fun FoodDetailNutrientRow(
    label: String,
    currentValue: String,
    per100Value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(per100Value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(currentValue, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickCaloriesInputBlock(
    selectedMeal: MealType,
    onAddQuick: (
        title: String,
        weightGrams: Double,
        cal: Double,
        prot: Double,
        fat: Double,
        carbs: Double,
        fiber: Double,
        saveAsFavorite: Boolean
    ) -> Unit
) {
    var nameText by rememberSaveable { mutableStateOf("") }
    var calText by rememberSaveable { mutableStateOf("") }
    var weightText by rememberSaveable { mutableStateOf("100") }
    var protText by rememberSaveable { mutableStateOf("") }
    var fatText by rememberSaveable { mutableStateOf("") }
    var carbText by rememberSaveable { mutableStateOf("") }
    var fiberText by rememberSaveable { mutableStateOf("") }
    var saveAsFavorite by rememberSaveable { mutableStateOf(false) }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = "Добавьте блюдо одной цифрой калорий с указанием граммовки (БЖУ и клетчатка — по желанию).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = nameText,
            onValueChange = { nameText = it },
            label = { Text("Название (напр. Кофе или Обед в кафе)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = calText,
                onValueChange = { calText = it; errorText = null },
                label = { Text("Калории *") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                ),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_cal_input")
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it; errorText = null },
                label = { Text("Граммовка (г)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = fiberText,
                onValueChange = { fiberText = it },
                label = { Text("Клетчатка") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = protText,
                onValueChange = { protText = it },
                label = { Text("Белки") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = fatText,
                onValueChange = { fatText = it },
                label = { Text("Жиры") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = carbText,
                onValueChange = { carbText = it },
                label = { Text("Углеводы") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { saveAsFavorite = !saveAsFavorite }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = saveAsFavorite,
                onCheckedChange = { saveAsFavorite = it }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Сохранить как мой продукт и добавить в «Избранное»",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (errorText != null) {
            Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = {
                val cal = calText.trim().replace(',', '.').toDoubleOrNull()
                val rawWeight = weightText.trim()
                val weight = if (rawWeight.isEmpty()) 100.0 else rawWeight.replace(',', '.').toDoubleOrNull()
                if (cal == null || cal < 1.0 || cal > 5000.0) {
                    errorText = "Укажите калории от 1 до 5000 ккал"
                } else if (weight == null || weight < 1.0 || weight > 5000.0) {
                    errorText = "Укажите граммовку от 1 до 5000 г"
                } else {
                    val p = protText.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val f = fatText.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val c = carbText.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val fib = fiberText.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onAddQuick(nameText.trim().ifEmpty { "Быстрые калории" }, weight, cal, p, f, c, fib, saveAsFavorite)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_food_quick_submit"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Добавить в «${selectedMeal.displayName}»")
        }
    }
}
