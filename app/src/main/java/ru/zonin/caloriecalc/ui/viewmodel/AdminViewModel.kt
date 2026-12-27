package ru.zonin.caloriecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.ProductWithCategory
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.data.repository.DatabaseStats
import ru.zonin.caloriecalc.data.repository.SqlQueryResult
import ru.zonin.caloriecalc.domain.model.CategoryType
import ru.zonin.caloriecalc.domain.model.UserRole

/**
 * Состояние экрана кабинета администратора.
 */
data class AdminUiState(
    val users: List<UserEntity> = emptyList(),
    val products: List<ProductWithCategory> = emptyList(),
    val productCategories: List<CategoryEntity> = emptyList(),
    val stats: DatabaseStats? = null,
    val sqlQuery: String = "SELECT name, calories_per_100g, protein_per_100g, fat_per_100g, carbs_per_100g FROM products ORDER BY calories_per_100g DESC LIMIT 10",
    val sqlResult: SqlQueryResult? = null,
    val statusMessage: String? = null
)

/**
 * ViewModel кабинета администратора (управление пользователями, справочником SQL и консоль SELECT).
 */
class AdminViewModel(private val repository: CalorieRepository) : ViewModel() {

    private val statsFlow = MutableStateFlow<DatabaseStats?>(null)
    private val sqlQueryFlow = MutableStateFlow(
        "SELECT name, calories_per_100g, protein_per_100g, fat_per_100g, carbs_per_100g FROM products ORDER BY calories_per_100g DESC LIMIT 10"
    )
    private val sqlResultFlow = MutableStateFlow<SqlQueryResult?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AdminUiState> = combine(
        repository.observeAllUsers(),
        repository.observeProducts("", null),
        repository.observeCategories(CategoryType.PRODUCT),
        statsFlow,
        sqlQueryFlow,
        sqlResultFlow,
        statusFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        AdminUiState(
            users = values[0] as List<UserEntity>,
            products = values[1] as List<ProductWithCategory>,
            productCategories = values[2] as List<CategoryEntity>,
            stats = values[3] as DatabaseStats?,
            sqlQuery = values[4] as String,
            sqlResult = values[5] as SqlQueryResult?,
            statusMessage = values[6] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AdminUiState()
    )

    init {
        refreshStats()
    }

    fun clearStatus() {
        statusFlow.value = null
    }

    fun refreshStats() {
        viewModelScope.launch {
            statsFlow.value = repository.getDatabaseStats()
        }
    }

    fun saveProduct(
        existingId: Long?,
        name: String,
        categoryId: Long,
        calories: Double,
        protein: Double,
        fat: Double,
        carbs: Double,
        fiber: Double,
        defaultServingG: Int,
        authorUserId: Long
    ) {
        viewModelScope.launch {
            val entity = ProductEntity(
                id = existingId ?: 0L,
                name = name.trim(),
                categoryId = categoryId,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                fatPer100g = fat,
                carbsPer100g = carbs,
                fiberPer100g = fiber,
                defaultServingG = defaultServingG.coerceIn(1, 2000),
                isVerified = true,
                createdByUserId = authorUserId
            )
            if (existingId == null || existingId == 0L) {
                repository.saveProduct(entity)
                statusFlow.value = "Продукт «${entity.name}» добавлен в SQL БД"
            } else {
                repository.updateProduct(entity)
                statusFlow.value = "Продукт «${entity.name}» обновлён"
            }
            refreshStats()
        }
    }

    fun deleteProduct(productId: Long) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
            refreshStats()
            statusFlow.value = "Продукт удалён из базы"
        }
    }

    fun addProductCategory(name: String) {
        if (name.trim().length < 2) {
            statusFlow.value = "Введите название категории"
            return
        }
        viewModelScope.launch {
            repository.addCategory(name, CategoryType.PRODUCT)
            refreshStats()
            statusFlow.value = "Категория «${name.trim()}» добавлена"
        }
    }

    fun updateUserRoleAndStatus(
        userId: Long,
        role: UserRole,
        isActive: Boolean,
        currentAdminId: Long = -1L
    ) {
        if (userId == currentAdminId && (role != UserRole.ADMIN || !isActive)) {
            statusFlow.value = "Нельзя забрать права или заблокировать свой текущий аккаунт"
            return
        }
        viewModelScope.launch {
            repository.updateUserRoleAndStatus(userId, role, isActive)
            statusFlow.value = "Права пользователя обновлены"
        }
    }

    fun deleteUser(userId: Long, currentAdminId: Long) {
        if (userId == currentAdminId) {
            statusFlow.value = "Нельзя удалить текущую учётную запись администратора"
            return
        }
        viewModelScope.launch {
            repository.deleteUserByAdmin(userId)
            refreshStats()
            statusFlow.value = "Пользователь удалён"
        }
    }

    fun setSqlQueryText(sql: String) {
        sqlQueryFlow.value = sql
    }

    fun runSqlQuery(sql: String = sqlQueryFlow.value) {
        sqlQueryFlow.value = sql
        sqlResultFlow.value = repository.executeSafeAdminSqlQuery(sql)
    }
}
