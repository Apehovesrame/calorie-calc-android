package ru.zonin.caloriecalc.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.zonin.caloriecalc.data.repository.CalorieRepository
import ru.zonin.caloriecalc.domain.model.UserRole
import ru.zonin.caloriecalc.notifications.ReminderScheduler
import ru.zonin.caloriecalc.ui.screens.AdminScreen
import ru.zonin.caloriecalc.ui.screens.AuthScreen
import ru.zonin.caloriecalc.ui.screens.CatalogScreen
import ru.zonin.caloriecalc.ui.screens.DiaryScreen
import ru.zonin.caloriecalc.ui.screens.HistoryAnalyticsScreen
import ru.zonin.caloriecalc.ui.screens.NutritionGuideSheet
import ru.zonin.caloriecalc.ui.screens.OnboardingSurveyScreen
import ru.zonin.caloriecalc.ui.screens.ProfileScreen
import ru.zonin.caloriecalc.ui.theme.CalorieCalcTheme
import ru.zonin.caloriecalc.ui.viewmodel.AdminViewModel
import ru.zonin.caloriecalc.ui.viewmodel.AnalyticsAndTrackingViewModel
import ru.zonin.caloriecalc.ui.viewmodel.AppViewModel
import ru.zonin.caloriecalc.ui.viewmodel.CalorieViewModelFactory
import ru.zonin.caloriecalc.ui.viewmodel.CatalogAndRecipeViewModel
import ru.zonin.caloriecalc.ui.viewmodel.DiaryViewModel

/**
 * Основные разделы навигации после авторизации.
 */
enum class MainDestination(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    DIARY("Дневник", Icons.AutoMirrored.Rounded.MenuBook, "nav_diary"),
    HISTORY("История", Icons.Rounded.BarChart, "nav_history"),
    CATALOG("Каталог", Icons.Rounded.RestaurantMenu, "nav_catalog"),
    PROFILE("Профиль", Icons.Rounded.Person, "nav_profile"),
    ADMIN("Админ", Icons.Rounded.AdminPanelSettings, "nav_admin")
}

/**
 * Корневой Composable приложения CalorieCalc.
 *
 * Управляет маршрутизацией между экраном входа, пошаговым опросом,
 * адаптивным главным интерфейсом (`NavigationBar` на телефонах и `NavigationRail` на планшетах)
 * и ролевой моделью отображения кабинета администратора.
 */
@Composable
fun CalorieCalcApp(
    repository: CalorieRepository,
    reminderScheduler: ReminderScheduler? = null
) {
    val factory = remember(repository, reminderScheduler) {
        CalorieViewModelFactory(repository, reminderScheduler)
    }
    val appViewModel: AppViewModel = viewModel(factory = factory)
    val diaryViewModel: DiaryViewModel = viewModel(factory = factory)
    val catalogViewModel: CatalogAndRecipeViewModel = viewModel(factory = factory)
    val analyticsViewModel: AnalyticsAndTrackingViewModel = viewModel(factory = factory)
    val adminViewModel: AdminViewModel = viewModel(factory = factory)

    val session by appViewModel.sessionState.collectAsStateWithLifecycle()
    val diaryState by diaryViewModel.uiState.collectAsStateWithLifecycle()
    val catalogState by catalogViewModel.uiState.collectAsStateWithLifecycle()
    val analyticsState by analyticsViewModel.uiState.collectAsStateWithLifecycle()
    val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(session.currentUser) {
        val user = session.currentUser
        diaryViewModel.bindUser(user)
        catalogViewModel.bindUser(user)
        analyticsViewModel.bindUser(user)
    }

    LaunchedEffect(session.statusMessage) {
        session.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            appViewModel.clearMessages()
        }
    }
    LaunchedEffect(diaryState.feedbackMessage) {
        diaryState.feedbackMessage?.let {
            snackbarHostState.showSnackbar(it)
            diaryViewModel.clearFeedback()
        }
    }
    LaunchedEffect(catalogState.statusMessage) {
        catalogState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            catalogViewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(analyticsState.statusMessage) {
        analyticsState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            analyticsViewModel.clearStatusMessage()
        }
    }
    LaunchedEffect(adminState.statusMessage) {
        adminState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearStatus()
        }
    }

    CalorieCalcTheme(themeMode = session.settings.themeMode) {
        if (session.isInitializing) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@CalorieCalcTheme
        }

        val currentUser = session.currentUser
        if (currentUser == null) {
            AuthScreen(
                errorMessage = session.authError,
                onLogin = { email, pass -> appViewModel.login(email, pass) },
                onRegister = { name, email, pass -> appViewModel.register(name, email, pass) },
                onQuickDemoLogin = { role -> appViewModel.quickDemoLogin(role) },
                dataSourceMode = session.settings.dataSourceMode,
                springBaseUrl = session.settings.springBaseUrl,
                onSelectDataSource = { mode, url -> appViewModel.setDataSourceConfig(mode, url) }
            )
            return@CalorieCalcTheme
        }

        if (!currentUser.onboardingCompleted || session.forceSurveyMode) {
            OnboardingSurveyScreen(
                user = currentUser,
                canCancel = currentUser.onboardingCompleted,
                onCancel = { appViewModel.cancelSurveyReplay() },
                onFinish = { gender, birthIso, h, w, tw, goal, activity ->
                    appViewModel.completeOnboardingSurvey(
                        userId = currentUser.id,
                        gender = gender,
                        birthDateIso = birthIso,
                        heightCm = h,
                        weightKg = w,
                        targetWeightKg = tw,
                        goal = goal,
                        activityLevel = activity
                    )
                }
            )
            return@CalorieCalcTheme
        }

        val destinations = remember(currentUser.role) {
            if (currentUser.role == UserRole.ADMIN) {
                MainDestination.entries
            } else {
                MainDestination.entries.filterNot { it == MainDestination.ADMIN }
            }
        }
        var currentDestination by rememberSaveable { mutableStateOf(MainDestination.DIARY) }
        var requestedHistorySubTab by rememberSaveable { mutableStateOf<Int?>(null) }
        var showGuideSheet by rememberSaveable { mutableStateOf(false) }
        if (currentDestination !in destinations) {
            currentDestination = MainDestination.DIARY
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLayout = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWideLayout) {
                        NavigationBar {
                            destinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideLayout) {
                        NavigationRail {
                            destinations.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentDestination == dest,
                                    onClick = { currentDestination = dest },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentDestination) {
                            MainDestination.DIARY -> {
                                DiaryScreen(
                                    user = currentUser,
                                    diaryState = diaryState,
                                    products = catalogState.products,
                                    productCategories = catalogState.productCategories,
                                    recipes = catalogState.recipes,
                                    recipeCategories = catalogState.recipeCategories,
                                    favoriteProductIds = catalogState.favoriteProductIds,
                                    isWideLayout = isWideLayout,
                                    themeMode = session.settings.themeMode,
                                    diarySettings = session.settings.diarySettings,
                                    fastingState = session.settings.fastingState,
                                    stepCounter = session.settings.stepCounter,
                                    currentMealDistribution = repository.parseMealDistribution(currentUser.mealDistributionSpec),
                                    onSetThemeMode = { appViewModel.setThemeMode(it) },
                                    onUpdateDiarySettings = { appViewModel.updateDiarySettings(it) },
                                    onUpdateMealDistribution = { dist ->
                                        appViewModel.updateMealDistribution(currentUser.id, dist)
                                    },
                                    onUpdateFastingState = { appViewModel.updateFastingState(it) },
                                    onAddManualSteps = { appViewModel.addManualSteps(it) },
                                    onSetDailyStepGoal = { appViewModel.setDailyStepGoal(it) },
                                    onLookupBarcode = { barcode -> repository.lookupProductByBarcode(barcode) },
                                    onSearchExternalFood = { q -> repository.searchOpenFoodFacts(q) },
                                    onImportExternalFood = { ext -> repository.importExternalProduct(ext) },
                                    onToggleFavoriteProduct = { prodId -> catalogViewModel.toggleFavoriteProduct(prodId) },
                                    onToggleFavoriteRecipe = { id, fav -> catalogViewModel.toggleFavorite(id, fav) },
                                    onSaveEntryToFavorites = { entry -> diaryViewModel.saveEntryToFavorites(entry) },
                                    onUpdateGoal = { goal ->
                                        appViewModel.updateProfileParameters(
                                            userId = currentUser.id,
                                            goal = goal,
                                            recalculateTargets = true
                                        )
                                    },
                                    onNavigateToProfile = { currentDestination = MainDestination.PROFILE },
                                    onSelectDate = { diaryViewModel.selectDate(it) },
                                    onShiftDate = { diaryViewModel.shiftDate(it) },
                                    onAddProductToMeal = { meal, prod, grams ->
                                        diaryViewModel.addProductToMeal(meal, prod, grams)
                                    },
                                    onAddRecipeToMeal = { meal, rec, grams ->
                                        diaryViewModel.addRecipeToMeal(meal, rec, grams)
                                    },
                                    onAddQuickCalories = { meal, name, cal, p, f, c, fib, weight, saveAsFav ->
                                        diaryViewModel.addQuickCaloriesToMeal(meal, name, cal, p, f, c, fib, weight, saveAsFav)
                                    },
                                    onCopyMealOrEntryToTargets = { sourceMeal, targetMeal, dates, entry, deleteSrc ->
                                        diaryViewModel.copyMealOrEntryToTargets(sourceMeal, targetMeal, dates, entry, deleteSrc)
                                    },
                                    onAddActivity = { type, title, min, intensity, manualKcal ->
                                        diaryViewModel.addActivity(type, title, min, manualKcal, intensity)
                                    },
                                    onDeleteActivity = { diaryViewModel.deleteActivity(it) },
                                    onSaveDailyNote = { sleep, energy, mood, text ->
                                        diaryViewModel.saveDailyNote(sleep, energy, mood, text)
                                    },
                                    onDeleteDailyNote = { diaryViewModel.deleteDailyNote() },
                                    onSaveSleep = { hours -> diaryViewModel.saveSleep(hours) },
                                    onUpdateEntryWeight = { entry, grams ->
                                        diaryViewModel.updateEntryWeight(entry, grams)
                                    },
                                    onDeleteEntry = { diaryViewModel.deleteEntry(it) },
                                    onAddWater = { diaryViewModel.addWater(it) },
                                    onSetWaterTotal = { diaryViewModel.setWaterTotal(it) },
                                    onUndoWater = { diaryViewModel.adjustWater(-250) },
                                    onOpenQuickWeightDialog = { weight ->
                                        analyticsViewModel.addMeasurement(weight, null, null, null, null, null, null, null)
                                    },
                                    onOpenMeasurements = {
                                        requestedHistorySubTab = 1
                                        currentDestination = MainDestination.HISTORY
                                    },
                                    onOpenGuide = { showGuideSheet = true }
                                )
                            }

                            MainDestination.HISTORY -> {
                                HistoryAnalyticsScreen(
                                    user = currentUser,
                                    state = analyticsState,
                                    onSelectRangeDays = { analyticsViewModel.setRangeDays(it) },
                                    onSelectMealFilter = { analyticsViewModel.setMealFilter(it) },
                                    onAddMeasurement = { w, sh, ch, ar, wa, ab, hi, th ->
                                        analyticsViewModel.addMeasurement(w, sh, ch, ar, wa, ab, hi, th)
                                    },
                                    onDeleteMeasurement = { analyticsViewModel.deleteMeasurement(it) },
                                    onGenerateReport = { isPdf -> analyticsViewModel.generateReport(isPdf) },
                                    onDownloadServerExcel = { analyticsViewModel.downloadServerReport("xlsx") },
                                    onDownloadServerPdf = { analyticsViewModel.downloadServerReport("pdf") },
                                    onSendServerEmailDigest = { analyticsViewModel.sendServerEmailDigest() },
                                    requestedSubTab = requestedHistorySubTab,
                                    onConsumeRequestedSubTab = { requestedHistorySubTab = null }
                                )
                            }

                            MainDestination.CATALOG -> {
                                CatalogScreen(
                                    user = currentUser,
                                    catalogState = catalogState,
                                    onProductQueryChange = { catalogViewModel.setProductQuery(it) },
                                    onProductCategorySelect = { catalogViewModel.selectProductCategory(it) },
                                    onRecipeQueryChange = { catalogViewModel.setRecipeQuery(it) },
                                    onRecipeCategorySelect = { catalogViewModel.selectRecipeCategory(it) },
                                    onToggleOnlyFavorites = { catalogViewModel.toggleOnlyFavorites() },
                                    onToggleOnlyMine = { catalogViewModel.toggleOnlyMine() },
                                    onOpenRecipeDetails = { catalogViewModel.openRecipeDetails(it) },
                                    onCloseRecipeDetails = { catalogViewModel.closeRecipeDetails() },
                                    onToggleFavorite = { id, fav -> catalogViewModel.toggleFavorite(id, fav) },
                                    onToggleFavoriteProduct = { prodId -> catalogViewModel.toggleFavoriteProduct(prodId) },
                                    onDeleteProduct = { prodId -> catalogViewModel.deleteUserProduct(prodId) },
                                    onDeleteRecipe = { catalogViewModel.deleteRecipe(it) },
                                    onOpenNewRecipeBuilder = { catalogViewModel.openNewRecipeBuilder() },
                                    onOpenEditRecipeBuilder = { catalogViewModel.openEditRecipeBuilder(it) },
                                    onCloseRecipeBuilder = { catalogViewModel.closeRecipeBuilder() },
                                    onUpdateBuilderMeta = { name, desc, catId, serv, time ->
                                        catalogViewModel.updateBuilderMeta(name, desc, catId, serv, time)
                                    },
                                    onAddOrUpdateBuilderIngredient = { prod, grams ->
                                        catalogViewModel.addOrUpdateBuilderIngredient(prod, grams)
                                    },
                                    onRemoveBuilderIngredient = { catalogViewModel.removeBuilderIngredient(it) },
                                    onSaveRecipeFromBuilder = { catalogViewModel.saveRecipeFromBuilder() },
                                    onAddProductToMeal = { meal, prod, grams ->
                                        diaryViewModel.addProductToMeal(meal, prod, grams)
                                    },
                                    onAddRecipeToMeal = { meal, rec, grams ->
                                        diaryViewModel.addRecipeToMeal(meal, rec, grams)
                                    },
                                    onLookupBarcode = { barcode -> repository.lookupProductByBarcode(barcode) },
                                    onSearchExternalFood = { q -> repository.searchOpenFoodFacts(q) },
                                    onImportExternalFood = { ext -> repository.importExternalProduct(ext) }
                                )
                            }

                            MainDestination.PROFILE -> {
                                ProfileScreen(
                                    user = currentUser,
                                    settings = session.settings,
                                    currentMealDistribution = repository.parseMealDistribution(currentUser.mealDistributionSpec),
                                    onRetakeSurvey = { appViewModel.openOnboardingSurveyAgain() },
                                    onUpdateProfileParameters = { fullName, gender, birthDateIso, heightCm, weightKg, targetWeightKg, goal, activityLevel, recalculateTargets ->
                                        appViewModel.updateProfileParameters(
                                            userId = currentUser.id,
                                            fullName = fullName,
                                            gender = gender,
                                            birthDateIso = birthDateIso,
                                            heightCm = heightCm,
                                            weightKg = weightKg,
                                            targetWeightKg = targetWeightKg,
                                            goal = goal,
                                            activityLevel = activityLevel,
                                            recalculateTargets = recalculateTargets
                                        )
                                    },
                                    onUpdateMacroTargets = { cal, p, f, c, w ->
                                        appViewModel.updateManualMacroTargets(currentUser.id, cal, p, f, c, w)
                                    },
                                    onRecalculateAutoTargets = { appViewModel.recalculateTargetsFromProfile(currentUser) },
                                    onUpdateMealDistribution = { dist ->
                                        appViewModel.updateMealDistribution(currentUser.id, dist)
                                    },
                                    onUpdateVisibleMeals = { meals ->
                                        appViewModel.updateDiarySettings(
                                            session.settings.diarySettings.copy(visibleMeals = meals)
                                        )
                                    },
                                    onSetThemeMode = { appViewModel.setThemeMode(it) },
                                    onUpdateNotifications = { appViewModel.updateNotifications(it) },
                                    onSendTestNotification = { appViewModel.sendTestReminderNotification() },
                                    onOpenGuide = { showGuideSheet = true },
                                    onSetDataSourceConfig = { mode, url ->
                                        appViewModel.setDataSourceConfig(mode, url)
                                    },
                                    onTestSpringConnection = { url -> appViewModel.testSpringConnection(url) },
                                    onSyncSpringData = { appViewModel.syncSpringData() },
                                    onLogout = { appViewModel.logout() },
                                    onDeleteAccount = { appViewModel.deleteAccount(currentUser.id) }
                                )
                            }

                            MainDestination.ADMIN -> {
                                AdminScreen(
                                    currentAdmin = currentUser,
                                    state = adminState,
                                    onSaveProduct = { id, name, catId, cal, prot, fat, carbs, fiber, serving ->
                                        adminViewModel.saveProduct(
                                            existingId = id,
                                            name = name,
                                            categoryId = catId,
                                            calories = cal,
                                            protein = prot,
                                            fat = fat,
                                            carbs = carbs,
                                            fiber = fiber,
                                            defaultServingG = serving,
                                            authorUserId = currentUser.id
                                        )
                                    },
                                    onDeleteProduct = { adminViewModel.deleteProduct(it) },
                                    onAddCategory = { adminViewModel.addProductCategory(it) },
                                    onUpdateUserRoleAndStatus = { uid, role, active ->
                                        adminViewModel.updateUserRoleAndStatus(uid, role, active)
                                    },
                                    onDeleteUser = { uid -> adminViewModel.deleteUser(uid, currentUser.id) },
                                    onSqlQueryChange = { adminViewModel.setSqlQueryText(it) },
                                    onRunSqlQuery = { adminViewModel.runSqlQuery(it) }
                                )
                            }
                        }
                    }
                }
            }

            if (showGuideSheet) {
                NutritionGuideSheet(
                    user = currentUser,
                    onDismiss = { showGuideSheet = false }
                )
            }
        }
    }
}
