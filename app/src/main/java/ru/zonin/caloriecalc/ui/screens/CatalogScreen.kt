package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeFullDetails
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.remote.OpenFoodFactsProduct
import ru.zonin.caloriecalc.domain.model.MealType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.components.MacroPill
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.CatalogUiState
import ru.zonin.caloriecalc.ui.viewmodel.RecipeBuilderState
import kotlin.math.roundToInt

/**
 * Экран «Каталог продуктов и конструктор рецептов».
 *
 * Поддерживает фильтрацию продуктов и рецептов по категориям, просмотр полной
 * пищевой ценности, создание/редактирование собственных блюд в конструкторе
 * с авторасчётом КБЖУ и добавление выбранных позиций в дневник питания.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    user: UserEntity,
    catalogState: CatalogUiState,
    onProductQueryChange: (String) -> Unit,
    onProductCategorySelect: (Long?) -> Unit,
    onRecipeQueryChange: (String) -> Unit,
    onRecipeCategorySelect: (Long?) -> Unit,
    onToggleOnlyFavorites: () -> Unit,
    onToggleOnlyMine: () -> Unit,
    onOpenRecipeDetails: (Long) -> Unit,
    onCloseRecipeDetails: () -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onToggleFavoriteProduct: (Long) -> Unit = {},
    onDeleteProduct: ((Long) -> Unit)? = null,
    onDeleteRecipe: (Long) -> Unit,
    onOpenNewRecipeBuilder: () -> Unit,
    onOpenEditRecipeBuilder: (RecipeFullDetails) -> Unit,
    onCloseRecipeBuilder: () -> Unit,
    onUpdateBuilderMeta: (String?, String?, Long?, Int?, Int?) -> Unit,
    onAddOrUpdateBuilderIngredient: (ProductEntity, Double) -> Unit,
    onRemoveBuilderIngredient: (Long) -> Unit,
    onSaveRecipeFromBuilder: () -> Unit,
    onAddProductToMeal: (MealType, ProductEntity, Double) -> Unit,
    onAddRecipeToMeal: (MealType, RecipeEntity, Double) -> Unit,
    onLookupBarcode: (suspend (String) -> Result<ProductEntity>)? = null,
    onSearchExternalFood: (suspend (String) -> Result<List<OpenFoodFactsProduct>>)? = null,
    onImportExternalFood: (suspend (OpenFoodFactsProduct) -> Result<ProductEntity>)? = null
) {
    val colors = LocalNutritionColors.current
    val coroutineScope = rememberCoroutineScope()
    var activeSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Продукты, 1 = Рецепты
    var quickAddProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var quickAddRecipe by remember { mutableStateOf<RecipeEntity?>(null) }
    var chosenMeal by rememberSaveable { mutableStateOf(MealType.LUNCH) }
    var showBarcodeScanner by rememberSaveable { mutableStateOf(false) }

    var externalResults by remember { mutableStateOf<List<OpenFoodFactsProduct>>(emptyList()) }
    var externalSearching by remember { mutableStateOf(false) }
    var externalError by remember { mutableStateOf<String?>(null) }
    var externalImportingKey by remember { mutableStateOf<String?>(null) }

    val allLocalPool = catalogState.allProducts.ifEmpty { catalogState.products }
    LaunchedEffect(catalogState.productQuery, activeSegment, onSearchExternalFood) {
        val q = catalogState.productQuery.trim()
        if (onSearchExternalFood != null && activeSegment == 0 && q.length >= 2 && !q.all(Char::isDigit)) {
            delay(400)
            externalSearching = true
            externalError = null
            onSearchExternalFood(q)
                .onSuccess { list ->
                    externalResults = filterUnimportedExternalProducts(list, allLocalPool)
                }
                .onFailure {
                    externalResults = emptyList()
                }
            externalSearching = false
        } else {
            externalResults = emptyList()
            externalSearching = false
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenNewRecipeBuilder,
                icon = { Icon(Icons.Rounded.Restaurant, contentDescription = null) },
                text = { Text("Конструктор блюд") },
                modifier = Modifier.testTag("open_recipe_builder_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("База продуктов и рецептов", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = activeSegment == 0,
                    onClick = { activeSegment = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("catalog_tab_products")
                ) { Text("Продукты (${catalogState.products.size})") }
                SegmentedButton(
                    selected = activeSegment == 1,
                    onClick = { activeSegment = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("catalog_tab_recipes")
                ) { Text("Рецепты (${catalogState.recipes.size})") }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (activeSegment == 0) {
                OutlinedTextField(
                    value = catalogState.productQuery,
                    onValueChange = {
                        externalResults = emptyList()
                        externalError = null
                        onProductQueryChange(it)
                    },
                    placeholder = { Text("Поиск продукта или штрихкода...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (onLookupBarcode != null) {
                        {
                            IconButton(
                                onClick = { showBarcodeScanner = true },
                                modifier = Modifier.testTag("catalog_barcode_btn")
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_product_search")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = catalogState.selectedProductCategoryId == null,
                            onClick = { onProductCategorySelect(null) },
                            label = { Text("Все категории") }
                        )
                    }
                    items(catalogState.productCategories) { cat ->
                        FilterChip(
                            selected = catalogState.selectedProductCategoryId == cat.id,
                            onClick = {
                                onProductCategorySelect(
                                    if (catalogState.selectedProductCategoryId == cat.id) null else cat.id
                                )
                            },
                            label = { Text(cat.name) },
                            modifier = Modifier.testTag("product_cat_chip_${cat.id}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catalogState.products, key = { it.product.id }) { item ->
                        val p = item.product
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${item.categoryName} • ${p.caloriesPer100g.roundToInt()} ккал / 100 г • Клетчатка: ${p.fiberPer100g} г",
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val isFavProd = p.id in catalogState.favoriteProductIds
                                    val isMyProd = p.createdByUserId == user.id || user.role == UserRole.ADMIN
                                    IconButton(onClick = { onToggleFavoriteProduct(p.id) }) {
                                        Icon(
                                            imageVector = if (isFavProd) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "В избранное",
                                            tint = if (isFavProd) colors.carbs else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isMyProd && onDeleteProduct != null) {
                                        IconButton(onClick = { onDeleteProduct(p.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Удалить продукт",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { quickAddProduct = p },
                                        modifier = Modifier.testTag("catalog_quick_add_${p.id}")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Добавить в дневник", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    if (onSearchExternalFood != null && catalogState.productQuery.trim().length >= 2) {
                        if (externalSearching) {
                            item(key = "catalog_off_loading") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = "Ищем дополнительные варианты...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        items(externalResults, key = { "cat_ext_${it.barcode}_${it.name}" }) { ext ->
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
                                                    quickAddProduct = saved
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
            } else {
                OutlinedTextField(
                    value = catalogState.recipeQuery,
                    onValueChange = onRecipeQueryChange,
                    placeholder = { Text("Поиск блюда или рецепта...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_recipe_search")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = catalogState.onlyFavorites,
                            onClick = onToggleOnlyFavorites,
                            label = { Text("Избранное") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = catalogState.onlyMine,
                            onClick = onToggleOnlyMine,
                            label = { Text("Мои рецепты") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = catalogState.selectedRecipeCategoryId == null,
                            onClick = { onRecipeCategorySelect(null) },
                            label = { Text("Все категории") }
                        )
                    }
                    items(catalogState.recipeCategories) { cat ->
                        FilterChip(
                            selected = catalogState.selectedRecipeCategoryId == cat.id,
                            onClick = {
                                onRecipeCategorySelect(
                                    if (catalogState.selectedRecipeCategoryId == cat.id) null else cat.id
                                )
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catalogState.recipes, key = { it.recipe.id }) { item ->
                        val r = item.recipe
                        val per100Kcal = if (r.totalWeightG > 0) ((r.totalCalories / r.totalWeightG) * 100).roundToInt() else 0
                        Card(
                            onClick = { onOpenRecipeDetails(r.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${item.categoryName} • ${r.cookingTimeMin} мин • ${r.totalWeightG.roundToInt()} г",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onToggleFavorite(r.id, r.isFavorite) }) {
                                            Icon(
                                                imageVector = if (r.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "В избранное",
                                                tint = if (r.isFavorite) colors.carbs else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { quickAddRecipe = r }) {
                                            Icon(Icons.Rounded.Add, contentDescription = "В дневник", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "$per100Kcal ккал / 100 г • ${r.totalCalories.roundToInt()} ккал за всё блюдо",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    catalogState.selectedRecipeDetails?.let { details ->
        RecipeDetailsSheet(
            details = details,
            canEdit = details.recipe.authorUserId == user.id || user.role == UserRole.ADMIN,
            onEdit = { onOpenEditRecipeBuilder(details) },
            onDelete = { onDeleteRecipe(details.recipe.id) },
            onAddToDiary = {
                onCloseRecipeDetails()
                quickAddRecipe = details.recipe
            },
            onDismiss = onCloseRecipeDetails
        )
    }

    if (catalogState.builderState.isOpen) {
        val builderPool = catalogState.allProducts.ifEmpty { catalogState.products }
        RecipeBuilderDialog(
            state = catalogState.builderState,
            recipeCategories = catalogState.recipeCategories,
            allProducts = builderPool,
            favoriteProductIds = catalogState.favoriteProductIds,
            recentProductIds = catalogState.recentProductIds,
            onToggleFavoriteProduct = onToggleFavoriteProduct,
            onSearchExternalFood = onSearchExternalFood,
            onImportExternalFood = onImportExternalFood,
            onUpdateMeta = onUpdateBuilderMeta,
            onAddOrUpdateIngredient = onAddOrUpdateBuilderIngredient,
            onRemoveIngredient = onRemoveBuilderIngredient,
            onSave = onSaveRecipeFromBuilder,
            onDismiss = onCloseRecipeBuilder
        )
    }

    if (showBarcodeScanner && onLookupBarcode != null) {
        BarcodeScannerSheet(
            onLookupBarcode = onLookupBarcode,
            onProductFound = { found ->
                showBarcodeScanner = false
                quickAddProduct = found
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }

    quickAddProduct?.let { product ->
        val prodCatName = allLocalPool.firstOrNull { it.product.id == product.id }?.categoryName ?: "Продукт"
        FoodDetailAddSheet(
            headerLabel = "Продукт",
            title = product.name,
            subtitle = prodCatName,
            initialMeal = chosenMeal,
            defaultGrams = product.defaultServingG.toDouble(),
            caloriesPer100g = product.caloriesPer100g,
            proteinPer100g = product.proteinPer100g,
            fatPer100g = product.fatPer100g,
            carbsPer100g = product.carbsPer100g,
            fiberPer100g = product.fiberPer100g,
            servingWeightHintG = null,
            barcode = product.barcode,
            isVerified = product.isVerified,
            isFavorite = product.id in catalogState.favoriteProductIds,
            onToggleFavorite = { onToggleFavoriteProduct(product.id) },
            onConfirm = { targetMeal, grams ->
                chosenMeal = targetMeal
                onAddProductToMeal(targetMeal, product, grams)
                quickAddProduct = null
            },
            onDismiss = { quickAddProduct = null }
        )
    }

    quickAddRecipe?.let { recipe ->
        val safeWeight = recipe.totalWeightG.coerceAtLeast(1.0)
        val scale = 100.0 / safeWeight
        val oneServing = safeWeight / recipe.servingsCount.coerceAtLeast(1)
        val recCatName = catalogState.recipes.firstOrNull { it.recipe.id == recipe.id }?.categoryName ?: "Блюдо"
        FoodDetailAddSheet(
            headerLabel = "Блюдо / Рецепт",
            title = recipe.name,
            subtitle = "$recCatName • блюдо ${safeWeight.roundToInt()} г",
            initialMeal = chosenMeal,
            defaultGrams = oneServing,
            caloriesPer100g = recipe.totalCalories * scale,
            proteinPer100g = recipe.totalProtein * scale,
            fatPer100g = recipe.totalFat * scale,
            carbsPer100g = recipe.totalCarbs * scale,
            fiberPer100g = recipe.totalFiber * scale,
            servingWeightHintG = if (recipe.servingsCount > 1) oneServing else null,
            barcode = null,
            isVerified = recipe.isSystem,
            isFavorite = recipe.isFavorite,
            onToggleFavorite = { onToggleFavorite(recipe.id, !recipe.isFavorite) },
            onConfirm = { targetMeal, grams ->
                chosenMeal = targetMeal
                onAddRecipeToMeal(targetMeal, recipe, grams)
                quickAddRecipe = null
            },
            onDismiss = { quickAddRecipe = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeDetailsSheet(
    details: RecipeFullDetails,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddToDiary: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val r = details.recipe
    val safeWeight = r.totalWeightG.coerceAtLeast(1.0)
    val scale100 = 100.0 / safeWeight
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(r.name, style = MaterialTheme.typography.headlineMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(details.category.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.height(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${r.cookingTimeMin} мин • ${r.totalWeightG.roundToInt()} г", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "На 100 г блюда: ${(r.totalCalories * scale100).roundToInt()} ккал",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroPill("Б", "${((r.totalProtein * scale100) * 10).roundToInt() / 10.0} г", colors.protein)
                        MacroPill("Ж", "${((r.totalFat * scale100) * 10).roundToInt() / 10.0} г", colors.fat)
                        MacroPill("У", "${((r.totalCarbs * scale100) * 10).roundToInt() / 10.0} г", colors.carbs)
                    }
                    Text(
                        "Весь рецепт (${r.totalWeightG.roundToInt()} г): ${r.totalCalories.roundToInt()} ккал",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text("Ингредиенты", style = MaterialTheme.typography.titleMedium)
            details.ingredients.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("• ${item.product.name}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("${item.ingredient.weightGrams.roundToInt()} г", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            if (r.description.isNotBlank()) {
                Text("Способ приготовления", style = MaterialTheme.typography.titleMedium)
                Text(r.description, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddToDiary,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("В дневник") }

                if (canEdit) {
                    OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Редактировать")
                    }
                    OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

/**
 * Полнофункциональный конструктор блюд/рецептов с авторасчётом КБЖУ.
 */
@Composable
fun RecipeBuilderDialog(
    state: RecipeBuilderState,
    recipeCategories: List<ru.zonin.caloriecalc.data.local.entity.CategoryEntity>,
    allProducts: List<ProductWithCategory>,
    favoriteProductIds: Set<Long> = emptySet(),
    recentProductIds: List<Long> = emptyList(),
    onToggleFavoriteProduct: (Long) -> Unit = {},
    onSearchExternalFood: (suspend (String) -> Result<List<OpenFoodFactsProduct>>)? = null,
    onImportExternalFood: (suspend (OpenFoodFactsProduct) -> Result<ProductEntity>)? = null,
    onUpdateMeta: (String?, String?, Long?, Int?, Int?) -> Unit,
    onAddOrUpdateIngredient: (ProductEntity, Double) -> Unit,
    onRemoveIngredient: (Long) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNutritionColors.current
    val builderScope = rememberCoroutineScope()
    var showIngredientPicker by remember { mutableStateOf(false) }
    var ingredientSearch by rememberSaveable { mutableStateOf("") }
    var ingPickerTab by remember { mutableIntStateOf(if (recentProductIds.isNotEmpty()) 0 else if (favoriteProductIds.isNotEmpty()) 1 else 0) }
    var ingExtResults by remember { mutableStateOf<List<OpenFoodFactsProduct>>(emptyList()) }
    var ingExtSearching by remember { mutableStateOf(false) }
    var ingExtImportingKey by remember { mutableStateOf<String?>(null) }
    var kbjuPreviewMode by rememberSaveable { mutableIntStateOf(0) }
    var pickedProductForWeight by remember { mutableStateOf<ProductEntity?>(null) }
    var ingredientWeightText by rememberSaveable { mutableStateOf("100") }
    var weightError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(ingredientSearch, showIngredientPicker, onSearchExternalFood) {
        val q = ingredientSearch.trim()
        if (showIngredientPicker && onSearchExternalFood != null && q.length >= 2 && !q.all(Char::isDigit)) {
            delay(400)
            ingExtSearching = true
            onSearchExternalFood(q)
                .onSuccess { list ->
                    ingExtResults = filterUnimportedExternalProducts(list, allProducts)
                }
                .onFailure {
                    ingExtResults = emptyList()
                }
            ingExtSearching = false
        } else {
            ingExtResults = emptyList()
            ingExtSearching = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (state.editingRecipeId == null) "Конструктор рецепта" else "Редактировать рецепт",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { onUpdateMeta(it, null, null, null, null) },
                    label = { Text("Название блюда") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("builder_name_input")
                )

                Text("Категория:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(recipeCategories) { cat ->
                        FilterChip(
                            selected = state.categoryId == cat.id,
                            onClick = { onUpdateMeta(null, null, cat.id, null, null) },
                            label = { Text(cat.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.cookingTimeMin.toString(),
                    onValueChange = {
                        onUpdateMeta(null, null, null, null, it.toIntOrNull() ?: 15)
                    },
                    label = { Text("Время приготовления (мин)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.description,
                    onValueChange = { onUpdateMeta(null, it, null, null, null) },
                    label = { Text("Описание / шаги приготовления") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ингредиенты (${state.ingredients.size})", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { showIngredientPicker = true },
                        modifier = Modifier.testTag("builder_add_ingredient_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Добавить")
                    }
                }

                state.ingredients.forEach { item ->
                    Card(
                        onClick = {
                            pickedProductForWeight = item.product
                            ingredientWeightText = item.weightGrams.roundToInt().toString()
                            weightError = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${item.weightGrams.roundToInt()} г • ${((item.product.caloriesPer100g * item.weightGrams) / 100.0).roundToInt()} ккал",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveIngredient(item.product.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Убрать", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }

                // Авторасчёт КБЖУ блюда (переключатель Всего / 100 г)
                val shownNutrition = if (kbjuPreviewMode == 0) state.nutrition.total else state.nutrition.per100g
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Вес готового блюда: ${state.nutrition.total.weightGrams.roundToInt()} г",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = kbjuPreviewMode == 0,
                                onClick = { kbjuPreviewMode = 0 },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text("Всего") }
                            SegmentedButton(
                                selected = kbjuPreviewMode == 1,
                                onClick = { kbjuPreviewMode = 1 },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text("100 г") }
                        }
                        Text(
                            "${shownNutrition.calories.roundToInt()} ккал",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MacroPill("Б", "${shownNutrition.protein}", colors.protein)
                            MacroPill("Ж", "${shownNutrition.fat}", colors.fat)
                            MacroPill("У", "${shownNutrition.carbs}", colors.carbs)
                        }
                    }
                }

                if (!state.errorMessage.isNullOrBlank()) {
                    Text(state.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                modifier = Modifier.testTag("builder_save_button")
            ) {
                Text("Сохранить рецепт")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )

    if (showIngredientPicker) {
        val recentPool = remember(allProducts, recentProductIds) {
            recentProductIds.mapNotNull { id -> allProducts.firstOrNull { it.product.id == id } }
        }
        val favPool = remember(allProducts, favoriteProductIds) {
            allProducts.filter { it.product.id in favoriteProductIds }
        }
        val matches = remember(allProducts, recentPool, favPool, ingPickerTab, ingredientSearch) {
            if (ingredientSearch.isNotBlank()) {
                val q = ingredientSearch.trim()
                allProducts.filter {
                    it.product.name.contains(q, ignoreCase = true) ||
                        (it.product.barcode?.contains(q, ignoreCase = true) == true)
                }
            } else {
                when (ingPickerTab) {
                    1 -> favPool
                    else -> recentPool
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showIngredientPicker = false },
            title = { Text("Добавить в рецепт") },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp)) {
                    OutlinedTextField(
                        value = ingredientSearch,
                        onValueChange = { ingredientSearch = it },
                        placeholder = { Text("Поиск ингредиентов...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("builder_ingredient_search")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = ingPickerTab == 0,
                                onClick = { ingPickerTab = 0 },
                                label = { Text("Недавнее") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = ingPickerTab == 1,
                                onClick = { ingPickerTab = 1 },
                                label = { Text("Избранное (${favPool.size})") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (matches.isEmpty() && ingExtResults.isEmpty() && !ingExtSearching) {
                        Text(
                            text = when {
                                ingredientSearch.isNotBlank() -> "По запросу «${ingredientSearch.trim()}» ничего не найдено."
                                ingPickerTab == 1 -> "Нет избранных продуктов. Отметьте сердечком нужные или введите название в поиск."
                                else -> "Недавних продуктов пока нет — введите название ингредиента в поиске выше."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(matches, key = { it.product.id }) { item ->
                                val isFav = item.product.id in favoriteProductIds
                                Card(
                                    onClick = {
                                        pickedProductForWeight = item.product
                                        ingredientWeightText = item.product.defaultServingG.toString()
                                        weightError = null
                                        showIngredientPicker = false
                                    },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${item.product.caloriesPer100g.roundToInt()} ккал / 100 г • Б ${item.product.proteinPer100g} Ж ${item.product.fatPer100g} У ${item.product.carbsPer100g}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onToggleFavoriteProduct(item.product.id) }) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = "В избранное",
                                                tint = if (isFav) colors.carbs else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.Rounded.Add, contentDescription = "Добавить", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if (ingExtSearching) {
                                item(key = "ing_off_loading") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Ищем дополнительные варианты...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            items(ingExtResults, key = { "ing_ext_${it.barcode}_${it.name}" }) { ext ->
                                val key = "${ext.barcode}_${ext.name}"
                                ExternalOpenFoodFactsCard(
                                    item = ext,
                                    importing = ingExtImportingKey == key,
                                    onImportClick = {
                                        if (onImportExternalFood != null) {
                                            builderScope.launch {
                                                ingExtImportingKey = key
                                                onImportExternalFood(ext).onSuccess { saved ->
                                                    ingExtResults = emptyList()
                                                    pickedProductForWeight = saved
                                                    ingredientWeightText = saved.defaultServingG.toString()
                                                    weightError = null
                                                    showIngredientPicker = false
                                                }
                                                ingExtImportingKey = null
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showIngredientPicker = false }) { Text("Закрыть") } }
        )
    }

    pickedProductForWeight?.let { product ->
        val previewGrams = ingredientWeightText.trim().replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val previewKcal = ((product.caloriesPer100g * previewGrams) / 100.0).roundToInt()
        AlertDialog(
            onDismissRequest = { pickedProductForWeight = null },
            title = { Text(product.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = ingredientWeightText,
                        onValueChange = {
                            ingredientWeightText = it
                            weightError = null
                        },
                        label = { Text("Граммовка в рецепте") },
                        suffix = { Text("г") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("builder_ingredient_grams_input")
                    )
                    Text(
                        text = "${previewGrams.roundToInt()} г ≈ $previewKcal ккал (${product.caloriesPer100g.roundToInt()} ккал / 100 г)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (weightError != null) {
                        Text(weightError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val check = InputValidators.validateGrams(ingredientWeightText)
                        if (!check.isValid) {
                            weightError = check.errorMessage
                        } else {
                            onAddOrUpdateIngredient(product, ingredientWeightText.trim().replace(',', '.').toDouble())
                            pickedProductForWeight = null
                        }
                    },
                    modifier = Modifier.testTag("builder_ingredient_confirm_btn")
                ) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { pickedProductForWeight = null }) { Text("Отмена") } }
        )
    }
}
