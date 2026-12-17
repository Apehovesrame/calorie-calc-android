package ru.zonin.caloriecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.RecipeFullDetails
import ru.zonin.caloriecalc.data.local.entity.RecipeWithCategory
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.calculator.NutritionCalculator
import ru.zonin.caloriecalc.domain.calculator.NutritionSummary
import ru.zonin.caloriecalc.domain.calculator.RecipeNutritionResult
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.validation.InputValidators

/**
 * Элемент ингредиента внутри конструктора рецептов.
 */
data class RecipeBuilderIngredient(
    val product: ProductEntity,
    val weightGrams: Double
)

/**
 * Состояние конструктора собственных блюд и рецептов.
 */
data class RecipeBuilderState(
    val isOpen: Boolean = false,
    val editingRecipeId: Long? = null,
    val name: String = "",
    val description: String = "",
    val categoryId: Long? = null,
    val servingsCount: Int = 1,
    val cookingTimeMin: Int = 15,
    val ingredients: List<RecipeBuilderIngredient> = emptyList(),
    val nutrition: RecipeNutritionResult = NutritionCalculator.calculateRecipeNutrition(emptyList(), 1),
    val errorMessage: String? = null
)

/**
 * Состояние каталога продуктов и рецептов.
 */
data class CatalogUiState(
    val productQuery: String = "",
    val selectedProductCategoryId: Long? = null,
    val productCategories: List<CategoryEntity> = emptyList(),
    val products: List<ProductWithCategory> = emptyList(),
    val allProducts: List<ProductWithCategory> = emptyList(),
    val favoriteProductIds: Set<Long> = emptySet(),
    val recentProductIds: List<Long> = emptyList(),
    val recipeQuery: String = "",
    val selectedRecipeCategoryId: Long? = null,
    val onlyFavorites: Boolean = false,
    val onlyMine: Boolean = false,
    val recipeCategories: List<CategoryEntity> = emptyList(),
    val recipes: List<RecipeWithCategory> = emptyList(),
    val selectedRecipeDetails: RecipeFullDetails? = null,
    val builderState: RecipeBuilderState = RecipeBuilderState(),
    val statusMessage: String? = null
)

/**
 * ViewModel справочника продуктов, рецептов, фильтрации по категориям и конструктора рецептов.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogAndRecipeViewModel(private val repository: CalorieRepository) : ViewModel() {

    private val currentUserState = MutableStateFlow<UserEntity?>(null)
    private val productQuery = MutableStateFlow("")
    private val selectedProductCatId = MutableStateFlow<Long?>(null)

    private val recipeQuery = MutableStateFlow("")
    private val selectedRecipeCatId = MutableStateFlow<Long?>(null)
    private val onlyFavorites = MutableStateFlow(false)
    private val onlyMine = MutableStateFlow(false)

    private val inspectedRecipeId = MutableStateFlow<Long?>(null)
    private val builderState = MutableStateFlow(RecipeBuilderState())
    private val statusMessage = MutableStateFlow<String?>(null)

    private val productsFlow = combine(productQuery, selectedProductCatId) { q, cat -> q to cat }
        .flatMapLatest { (q, cat) -> repository.observeProducts(q, cat) }

    private val recipesFlow = combine(
        currentUserState,
        recipeQuery,
        selectedRecipeCatId,
        onlyFavorites,
        onlyMine
    ) { user, q, cat, fav, mine ->
        arrayOf(user, q, cat, fav, mine)
    }.flatMapLatest { arr ->
        val user = arr[0] as UserEntity?
        val q = arr[1] as String
        val cat = arr[2] as Long?
        val fav = arr[3] as Boolean
        val mine = arr[4] as Boolean
        repository.observeRecipes(
            query = q,
            categoryId = cat,
            userId = user?.id ?: 0L,
            onlyFavorites = fav,
            onlyMine = mine,
            includeAllForAdmin = user?.role == UserRole.ADMIN
        )
    }

    private val inspectedRecipeFlow = inspectedRecipeId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeRecipeDetails(id)
    }

    private val productCategoriesFlow = repository.observeCategories(CategoryType.PRODUCT)
    private val recipeCategoriesFlow = repository.observeCategories(CategoryType.RECIPE)
    private val allProductsFlow = repository.observeProducts("", null)

    val uiState: StateFlow<CatalogUiState> = combine(
        productQuery,
        selectedProductCatId,
        productCategoriesFlow,
        productsFlow,
        recipeQuery,
        selectedRecipeCatId,
        onlyFavorites,
        onlyMine,
        recipeCategoriesFlow,
        recipesFlow,
        inspectedRecipeFlow,
        builderState,
        statusMessage,
        allProductsFlow,
        repository.settingsFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val appSettings = values[14] as ru.zonin.caloriecalc.data.preferences.AppSettings
        @Suppress("UNCHECKED_CAST")
        CatalogUiState(
            productQuery = values[0] as String,
            selectedProductCategoryId = values[1] as Long?,
            productCategories = values[2] as List<CategoryEntity>,
            products = values[3] as List<ProductWithCategory>,
            allProducts = values[13] as List<ProductWithCategory>,
            favoriteProductIds = appSettings.favoriteProductIds,
            recentProductIds = appSettings.recentIngredientIds,
            recipeQuery = values[4] as String,
            selectedRecipeCategoryId = values[5] as Long?,
            onlyFavorites = values[6] as Boolean,
            onlyMine = values[7] as Boolean,
            recipeCategories = values[8] as List<CategoryEntity>,
            recipes = values[9] as List<RecipeWithCategory>,
            selectedRecipeDetails = values[10] as RecipeFullDetails?,
            builderState = values[11] as RecipeBuilderState,
            statusMessage = values[12] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CatalogUiState()
    )

    fun bindUser(user: UserEntity?) {
        currentUserState.value = user
    }

    fun setProductQuery(q: String) { productQuery.value = q }
    fun selectProductCategory(categoryId: Long?) { selectedProductCatId.value = categoryId }

    fun setRecipeQuery(q: String) { recipeQuery.value = q }
    fun selectRecipeCategory(categoryId: Long?) { selectedRecipeCatId.value = categoryId }
    fun toggleOnlyFavorites() { onlyFavorites.value = !onlyFavorites.value }
    fun toggleOnlyMine() { onlyMine.value = !onlyMine.value }

    fun openRecipeDetails(recipeId: Long) { inspectedRecipeId.value = recipeId }
    fun closeRecipeDetails() { inspectedRecipeId.value = null }

    fun clearStatusMessage() { statusMessage.value = null }

    fun toggleFavorite(recipeId: Long, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleRecipeFavorite(recipeId, currentFavorite)
        }
    }

    fun toggleFavoriteProduct(productId: Long) {
        viewModelScope.launch {
            repository.toggleFavoriteProduct(productId)
        }
    }

    fun deleteUserProduct(productId: Long) {
        val user = currentUserState.value ?: return
        viewModelScope.launch {
            val result = repository.deleteUserProduct(
                userId = user.id,
                isAdmin = user.role == UserRole.ADMIN,
                productId = productId
            )
            statusMessage.value = result.getOrElse { it.message ?: "Не удалось удалить продукт" }
        }
    }

    fun deleteRecipe(recipeId: Long) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            if (inspectedRecipeId.value == recipeId) {
                inspectedRecipeId.value = null
            }
            statusMessage.value = "Рецепт удалён"
        }
    }

    // --- Конструктор рецептов ---

    fun openNewRecipeBuilder() {
        val defaultCatId = uiState.value.recipeCategories.firstOrNull()?.id
        builderState.value = RecipeBuilderState(
            isOpen = true,
            categoryId = defaultCatId,
            servingsCount = 1,
            cookingTimeMin = 15
        )
    }

    fun openEditRecipeBuilder(details: RecipeFullDetails) {
        val ingredients = details.ingredients.map {
            RecipeBuilderIngredient(it.product, it.ingredient.weightGrams)
        }
        builderState.value = RecipeBuilderState(
            isOpen = true,
            editingRecipeId = details.recipe.id,
            name = details.recipe.name,
            description = details.recipe.description,
            categoryId = details.recipe.categoryId,
            servingsCount = details.recipe.servingsCount,
            cookingTimeMin = details.recipe.cookingTimeMin,
            ingredients = ingredients,
            nutrition = computeBuilderNutrition(ingredients, details.recipe.servingsCount)
        )
        inspectedRecipeId.value = null
    }

    fun closeRecipeBuilder() {
        builderState.value = builderState.value.copy(isOpen = false, errorMessage = null)
    }

    fun updateBuilderMeta(
        name: String? = null,
        description: String? = null,
        categoryId: Long? = null,
        servingsCount: Int? = null,
        cookingTimeMin: Int? = null
    ) {
        val current = builderState.value
        val newServings = (servingsCount ?: current.servingsCount).coerceIn(1, 30)
        builderState.value = current.copy(
            name = name ?: current.name,
            description = description ?: current.description,
            categoryId = categoryId ?: current.categoryId,
            servingsCount = newServings,
            cookingTimeMin = (cookingTimeMin ?: current.cookingTimeMin).coerceIn(1, 300),
            nutrition = computeBuilderNutrition(current.ingredients, newServings),
            errorMessage = null
        )
    }

    fun addOrUpdateBuilderIngredient(product: ProductEntity, grams: Double) {
        val current = builderState.value
        val updated = current.ingredients.toMutableList()
        val existingIdx = updated.indexOfFirst { it.product.id == product.id }
        if (existingIdx >= 0) {
            updated[existingIdx] = RecipeBuilderIngredient(product, grams)
        } else {
            updated += RecipeBuilderIngredient(product, grams)
        }
        builderState.value = current.copy(
            ingredients = updated,
            nutrition = computeBuilderNutrition(updated, current.servingsCount),
            errorMessage = null
        )
        viewModelScope.launch {
            repository.recordRecentProduct(product.id)
        }
    }

    fun removeBuilderIngredient(productId: Long) {
        val current = builderState.value
        val updated = current.ingredients.filterNot { it.product.id == productId }
        builderState.value = current.copy(
            ingredients = updated,
            nutrition = computeBuilderNutrition(updated, current.servingsCount)
        )
    }

    fun saveRecipeFromBuilder() {
        val user = currentUserState.value ?: return
        val current = builderState.value
        val nameValidation = InputValidators.validateTitle(current.name, "Название блюда")
        if (!nameValidation.isValid) {
            builderState.value = current.copy(errorMessage = nameValidation.errorMessage)
            return
        }
        if (current.ingredients.isEmpty()) {
            builderState.value = current.copy(errorMessage = "Добавьте хотя бы один ингредиент")
            return
        }
        val catId = current.categoryId ?: uiState.value.recipeCategories.firstOrNull()?.id
        if (catId == null) {
            builderState.value = current.copy(errorMessage = "Выберите категорию рецепта")
            return
        }

        viewModelScope.launch {
            repository.saveRecipeFromBuilder(
                existingRecipeId = current.editingRecipeId,
                name = current.name,
                description = current.description.ifBlank { "Авторский рецепт, созданный в конструкторе." },
                categoryId = catId,
                authorUserId = user.id,
                servingsCount = current.servingsCount,
                cookingTimeMin = current.cookingTimeMin,
                isSystem = user.role == UserRole.ADMIN,
                ingredients = current.ingredients.map { it.product to it.weightGrams }
            )
            builderState.value = RecipeBuilderState(isOpen = false)
            statusMessage.value = "Рецепт сохранён в вашу коллекцию"
        }
    }

    private fun computeBuilderNutrition(
        ingredients: List<RecipeBuilderIngredient>,
        servings: Int
    ): RecipeNutritionResult {
        val pairs = ingredients.map { (product, grams) ->
            NutritionSummary(
                calories = product.caloriesPer100g,
                protein = product.proteinPer100g,
                fat = product.fatPer100g,
                carbs = product.carbsPer100g,
                fiber = product.fiberPer100g
            ) to grams
        }
        return NutritionCalculator.calculateRecipeNutrition(pairs, servings)
    }
}
