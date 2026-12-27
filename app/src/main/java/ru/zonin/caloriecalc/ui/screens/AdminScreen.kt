package ru.zonin.caloriecalc.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.zonin.caloriecalc.data.local.entity.CategoryEntity
import ru.zonin.caloriecalc.data.local.entity.ProductEntity
import ru.zonin.caloriecalc.data.local.entity.UserEntity
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.domain.validation.InputValidators
import ru.zonin.caloriecalc.ui.theme.LocalNutritionColors
import ru.zonin.caloriecalc.ui.viewmodel.AdminUiState
import kotlin.math.roundToInt

/**
 * Экран «Кабинет администратора».
 *
 * Доступен только при роли [UserRole.ADMIN]. Позволяет управлять справочником
 * продуктов и категорий через SQLite (Room), администрировать пользователей и роли,
 * а также выполнять SQL `SELECT`-запросы для контроля данных.
 */
@Composable
fun AdminScreen(
    currentAdmin: UserEntity,
    state: AdminUiState,
    onSaveProduct: (
        existingId: Long?,
        name: String,
        categoryId: Long,
        calories: Double,
        protein: Double,
        fat: Double,
        carbs: Double,
        fiber: Double,
        defaultServingG: Int
    ) -> Unit,
    onDeleteProduct: (Long) -> Unit,
    onAddCategory: (String) -> Unit,
    onUpdateUserRoleAndStatus: (userId: Long, role: UserRole, isActive: Boolean) -> Unit,
    onDeleteUser: (Long) -> Unit,
    onSqlQueryChange: (String) -> Unit,
    onRunSqlQuery: (String) -> Unit
) {
    val colors = LocalNutritionColors.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Продукты, 1 = Пользователи, 2 = SQL
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showNewProductDialog by rememberSaveable { mutableStateOf(false) }
    var showNewCategoryDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("Кабинет администратора", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("admin_tab_products")
            ) { Text("Справочник") }
            SegmentedButton(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("admin_tab_users")
            ) { Text("Пользователи") }
            SegmentedButton(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("admin_tab_sql")
            ) { Text("SQL БД") }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showNewProductDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_add_product_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Продукт")
                    }
                    OutlinedButton(
                        onClick = { showNewCategoryDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Категория")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.products, key = { it.product.id }) { item ->
                        val p = item.product
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${item.categoryName} • ${p.caloriesPer100g.roundToInt()} ккал | Б ${p.proteinPer100g} Ж ${p.fatPer100g} У ${p.carbsPer100g}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingProduct = p }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Редактировать")
                                    }
                                    IconButton(onClick = { onDeleteProduct(p.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.users, key = { it.id }) { user ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val isSelf = user.id == currentAdmin.id
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isSelf) "${user.fullName} (Вы)" else user.fullName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!isSelf) {
                                        IconButton(onClick = { onDeleteUser(user.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = user.role == role,
                                            enabled = !isSelf,
                                            onClick = { onUpdateUserRoleAndStatus(user.id, role, user.isActive) },
                                            label = { Text(role.displayName, maxLines = 1, softWrap = false) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Активен",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Switch(
                                            checked = user.isActive,
                                            enabled = !isSelf,
                                            onCheckedChange = { active ->
                                                onUpdateUserRoleAndStatus(user.id, user.role, active)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val presetQueries = listOf(
                    "Топ калорийных продуктов" to "SELECT name, calories_per_100g, protein_per_100g FROM products ORDER BY calories_per_100g DESC LIMIT 8",
                    "Сводка по ролям" to "SELECT role, COUNT(*) AS users_cnt FROM users GROUP BY role",
                    "Калории по приёмам" to "SELECT meal_type, ROUND(SUM(calories), 1) AS total_kcal, COUNT(*) AS items FROM diary_entries GROUP BY meal_type",
                    "Рецепты" to "SELECT name, servings_count, total_weight_g, total_calories FROM recipes ORDER BY total_calories DESC"
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.stats?.let { s ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Статистика таблиц SQLite (Room)", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "users: ${s.usersCount} • categories: ${s.categoriesCount} • products: ${s.productsCount} • recipes: ${s.recipesCount} • diary_entries: ${s.diaryEntriesCount}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Text("Быстрые SQL-шаблоны:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presetQueries) { (label, sql) ->
                            FilterChip(
                                selected = state.sqlQuery == sql,
                                onClick = { onRunSqlQuery(sql) },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.sqlQuery,
                        onValueChange = onSqlQueryChange,
                        label = { Text("SQL SELECT-запрос к базе данных") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sql_input")
                    )

                    Button(
                        onClick = { onRunSqlQuery(state.sqlQuery) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_run_sql_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Выполнить SQL-запрос")
                    }

                    state.sqlResult?.let { result ->
                        if (result.error != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    result.error,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .horizontalScroll(rememberScrollState())
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        result.columns.forEach { col ->
                                            Text(
                                                text = col,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                    result.rows.forEach { row ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            modifier = Modifier.padding(vertical = 3.dp)
                                        ) {
                                            row.forEach { cell ->
                                                Text(
                                                    text = cell,
                                                    fontFamily = FontFamily.Monospace,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                    if (result.rows.isEmpty()) {
                                        Text("Пустая выборка (0 строк)", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showNewProductDialog || editingProduct != null) {
        AdminProductEditorDialog(
            existing = editingProduct,
            categories = state.productCategories,
            onSave = { name, catId, cal, prot, fat, carbs, fiber, serving ->
                onSaveProduct(editingProduct?.id, name, catId, cal, prot, fat, carbs, fiber, serving)
                showNewProductDialog = false
                editingProduct = null
            },
            onDismiss = {
                showNewProductDialog = false
                editingProduct = null
            }
        )
    }

    if (showNewCategoryDialog) {
        var catName by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Новая категория продуктов") },
            text = {
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it },
                    label = { Text("Название категории") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAddCategory(catName)
                    showNewCategoryDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showNewCategoryDialog = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun AdminProductEditorDialog(
    existing: ProductEntity?,
    categories: List<CategoryEntity>,
    onSave: (String, Long, Double, Double, Double, Double, Double, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var categoryId by rememberSaveable { mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var calText by rememberSaveable { mutableStateOf(existing?.caloriesPer100g?.toString() ?: "") }
    var protText by rememberSaveable { mutableStateOf(existing?.proteinPer100g?.toString() ?: "") }
    var fatText by rememberSaveable { mutableStateOf(existing?.fatPer100g?.toString() ?: "") }
    var carbsText by rememberSaveable { mutableStateOf(existing?.carbsPer100g?.toString() ?: "") }
    var fiberText by rememberSaveable { mutableStateOf(existing?.fiberPer100g?.toString() ?: "0") }
    var servingText by rememberSaveable { mutableStateOf(existing?.defaultServingG?.toString() ?: "100") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новый продукт (SQL)" else "Редактировать продукт") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorText = null },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.testTag("admin_product_name_input")
                )
                Text("Категория:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calText, onValueChange = { calText = it; errorText = null },
                        label = { Text("Ккал / 100г") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("admin_product_cal_input")
                    )
                    OutlinedTextField(
                        value = servingText, onValueChange = { servingText = it },
                        label = { Text("Порция (г)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = protText, onValueChange = { protText = it; errorText = null },
                        label = { Text("Б / 100г") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("admin_product_prot_input")
                    )
                    OutlinedTextField(
                        value = fatText, onValueChange = { fatText = it; errorText = null },
                        label = { Text("Ж / 100г") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("admin_product_fat_input")
                    )
                    OutlinedTextField(
                        value = carbsText, onValueChange = { carbsText = it; errorText = null },
                        label = { Text("У / 100г") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f).testTag("admin_product_carbs_input")
                    )
                }
                OutlinedTextField(
                    value = fiberText, onValueChange = { fiberText = it },
                    label = { Text("Клетчатка / 100г") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = listOf(
                        InputValidators.validateTitle(name, "Название"),
                        InputValidators.validateCaloriesPer100g(calText),
                        InputValidators.validateMacroPer100g(protText, "Белки"),
                        InputValidators.validateMacroPer100g(fatText, "Жиры"),
                        InputValidators.validateMacroPer100g(carbsText, "Углеводы")
                    ).firstOrNull { !it.isValid }?.errorMessage
                    if (err != null) {
                        errorText = err
                    } else {
                        onSave(
                            name,
                            categoryId,
                            calText.trim().replace(',', '.').toDouble(),
                            protText.trim().replace(',', '.').toDouble(),
                            fatText.trim().replace(',', '.').toDouble(),
                            carbsText.trim().replace(',', '.').toDouble(),
                            fiberText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0,
                            servingText.trim().toIntOrNull() ?: 100
                        )
                    }
                },
                modifier = Modifier.testTag("admin_product_save_btn")
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
