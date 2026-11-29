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
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeEntity
import ru.zonin.caloriecalc.data.local.entity.RecipeFullDetails
import ru.zonin.caloriecalc.data.local.entity.UserEntity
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
    onDeleteRecipe: (Long) -> Unit,
    onOpenNewRecipeBuilder: () -> Unit,
    onOpenEditRecipeBuilder: (RecipeFullDetails) -> Unit,
    onCloseRecipeBuilder: () -> Unit,
    onUpdateBuilderMeta: (String?, String?, Long?, Int?, Int?) -> Unit,
    onAddOrUpdateBuilderIngredient: (ProductEntity, Double) -> Unit,
    onRemoveBuilderIngredient: (Long) -> Unit,
    onSaveRecipeFromBuilder: () -> Unit,
    onAddProductToMeal: (MealType, ProductEntity, Double) -> Unit,
    onAddRecipeToMeal: (MealType, RecipeEntity, Double) -> Unit
) {
    val colors = LocalNutritionColors.current
    var activeSegment by rememberSaveable { mutableIntStateOf(0) } // 0 = Продукты, 1 = Рецепты
    var quickAddProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var quickAddRecipe by remember { mutableStateOf<RecipeEntity?>(null) }
    var chosenMeal by rememberSaveable { mutableStateOf(MealType.LUNCH) }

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
                    onValueChange = onProductQueryChange,
                    placeholder = { Text("Поиск продукта или ингредиента...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
                                IconButton(onClick = { quickAddProduct = p }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Добавить в дневник", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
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
                        val perServingKcal = (r.totalCalories / r.servingsCount.coerceAtLeast(1)).roundToInt()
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
                                            "${item.categoryName} • ${r.cookingTimeMin} мин • ${r.servingsCount} порц.",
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
                                    text = "$perServingKcal ккал/порция • $per100Kcal ккал/100 г • Вес блюда: ${r.totalWeightG.roundToInt()} г",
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
        RecipeBuilderDialog(
            state = catalogState.builderState,
            recipeCategories = catalogState.recipeCategories,
            allProducts = catalogState.products,
            onUpdateMeta = onUpdateBuilderMeta,
            onAddOrUpdateIngredient = onAddOrUpdateBuilderIngredient,
            onRemoveIngredient = onRemoveBuilderIngredient,
            onSave = onSaveRecipeFromBuilder,
            onDismiss = onCloseRecipeBuilder
        )
    }

    quickAddProduct?.let { product ->
        MealChoicePortionWrapper(
            title = product.name,
            selectedMeal = chosenMeal,
            onMealSelect = { chosenMeal = it },
            defaultGrams = product.defaultServingG.toDouble(),
            caloriesPer100g = product.caloriesPer100g,
            proteinPer100g = product.proteinPer100g,
            fatPer100g = product.fatPer100g,
            carbsPer100g = product.carbsPer100g,
            servingWeightHintG = null,
            onConfirm = { grams ->
                onAddProductToMeal(chosenMeal, product, grams)
                quickAddProduct = null
            },
            onDismiss = { quickAddProduct = null }
        )
    }

    quickAddRecipe?.let { recipe ->
        val safeWeight = recipe.totalWeightG.coerceAtLeast(1.0)
        val scale = 100.0 / safeWeight
        val oneServing = safeWeight / recipe.servingsCount.coerceAtLeast(1)
        MealChoicePortionWrapper(
            title = recipe.name,
            selectedMeal = chosenMeal,
            onMealSelect = { chosenMeal = it },
            defaultGrams = oneServing,
            caloriesPer100g = recipe.totalCalories * scale,
            proteinPer100g = recipe.totalProtein * scale,
            fatPer100g = recipe.totalFat * scale,
            carbsPer100g = recipe.totalCarbs * scale,
            servingWeightHintG = oneServing,
            onConfirm = { grams ->
                onAddRecipeToMeal(chosenMeal, recipe, grams)
                quickAddRecipe = null
            },
            onDismiss = { quickAddRecipe = null }
        )
    }
}

@Composable
private fun MealChoicePortionWrapper(
    title: String,
    selectedMeal: MealType,
    onMealSelect: (MealType) -> Unit,
    defaultGrams: Double,
    caloriesPer100g: Double,
    proteinPer100g: Double,
    fatPer100g: Double,
    carbsPer100g: Double,
    servingWeightHintG: Double?,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var stepMealChosen by rememberSaveable { mutableStateOf(false) }
    if (!stepMealChosen) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Выберите приём пищи") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    MealType.entries.forEach { meal ->
                        FilterChip(
                            selected = meal == selectedMeal,
                            onClick = { onMealSelect(meal) },
                            label = { Text(meal.displayName) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { stepMealChosen = true }) { Text("Далее") }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
        )
    } else {
        EnterPortionDialog(
            title = "$title (${selectedMeal.displayName})",
            defaultGrams = defaultGrams,
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            fatPer100g = fatPer100g,
            carbsPer100g = carbsPer100g,
            servingWeightHintG = servingWeightHintG,
            onConfirm = onConfirm,
            onDismiss = onDismiss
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
    val servings = r.servingsCount.coerceAtLeast(1)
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
                    Text("${r.cookingTimeMin} мин • $servings порц.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "На 1 порцию (${(r.totalWeightG / servings).roundToInt()} г): ${(r.totalCalories / servings).roundToInt()} ккал",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroPill("Б", "${((r.totalProtein / servings) * 10).roundToInt() / 10.0} г", colors.protein)
                        MacroPill("Ж", "${((r.totalFat / servings) * 10).roundToInt() / 10.0} г", colors.fat)
                        MacroPill("У", "${((r.totalCarbs / servings) * 10).roundToInt() / 10.0} г", colors.carbs)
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
    onUpdateMeta: (String?, String?, Long?, Int?, Int?) -> Unit,
    onAddOrUpdateIngredient: (ProductEntity, Double) -> Unit,
    onRemoveIngredient: (Long) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNutritionColors.current
    var showIngredientPicker by remember { mutableStateOf(false) }
    var ingredientSearch by rememberSaveable { mutableStateOf("") }
    var pickedProductForWeight by remember { mutableStateOf<ProductEntity?>(null) }
    var ingredientWeightText by rememberSaveable { mutableStateOf("100") }
    var weightError by rememberSaveable { mutableStateOf<String?>(null) }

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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.servingsCount.toString(),
                        onValueChange = {
                            onUpdateMeta(null, null, null, it.toIntOrNull() ?: 1, null)
                        },
                        label = { Text("Порций") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.cookingTimeMin.toString(),
                        onValueChange = {
                            onUpdateMeta(null, null, null, null, it.toIntOrNull() ?: 15)
                        },
                        label = { Text("Время (мин)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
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

                // Авторасчёт КБЖУ блюда
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Авторасчёт КБЖУ:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Всего (${state.nutrition.total.weightGrams.roundToInt()} г): ${state.nutrition.total.calories.roundToInt()} ккал",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "На 1 порцию: ${state.nutrition.perServing.calories.roundToInt()} ккал | На 100 г: ${state.nutrition.per100g.calories.roundToInt()} ккал",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MacroPill("Б", "${state.nutrition.total.protein}", colors.protein)
                            MacroPill("Ж", "${state.nutrition.total.fat}", colors.fat)
                            MacroPill("У", "${state.nutrition.total.carbs}", colors.carbs)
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
        val matches = remember(allProducts, ingredientSearch) {
            allProducts.filter {
                ingredientSearch.isBlank() || it.product.name.contains(ingredientSearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showIngredientPicker = false },
            title = { Text("Выберите ингредиент") },
            text = {
                Column(modifier = Modifier.heightIn(max = 360.dp)) {
                    OutlinedTextField(
                        value = ingredientSearch,
                        onValueChange = { ingredientSearch = it },
                        placeholder = { Text("Поиск продукта...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("builder_ingredient_search")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matches, key = { it.product.id }) { item ->
                            Card(
                                onClick = {
                                    pickedProductForWeight = item.product
                                    ingredientWeightText = item.product.defaultServingG.toString()
                                    showIngredientPicker = false
                                },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.product.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                    Text("${item.product.caloriesPer100g.roundToInt()} ккал", style = MaterialTheme.typography.labelMedium)
                                }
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
        AlertDialog(
            onDismissRequest = { pickedProductForWeight = null },
            title = { Text(product.name) },
            text = {
                Column {
                    OutlinedTextField(
                        value = ingredientWeightText,
                        onValueChange = {
                            ingredientWeightText = it
                            weightError = null
                        },
                        label = { Text("Масса в рецепте (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("builder_ingredient_grams_input")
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
