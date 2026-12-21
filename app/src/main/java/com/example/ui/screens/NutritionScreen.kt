package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UiState
import com.example.data.analysis.MealCategorySummary
import com.example.data.analysis.NutritionAnalyticsEngine
import com.example.data.analysis.NutritionAnalyticsSnapshot
import com.example.data.model.CustomFoodDoc
import com.example.data.model.DailyNutritionSummary
import com.example.data.model.FoodItem
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionCoachMessage
import com.example.data.model.NutritionPreferences
import com.example.data.model.SavedMealTemplate
import com.example.ui.components.CalorieProgressRing
import com.example.ui.components.GymCard
import com.example.ui.components.MacroDistributionBar
import com.example.ui.components.MacroProgressRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyNutritionBarChart
import com.example.ui.components.formatMacroValue
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymInfo
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextMuted
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning
import com.example.ui.theme.GymWarningContainer
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(
    selectedDateKey: String,
    entriesState: UiState<List<MealFoodEntry>>,
    recentEntries: List<MealFoodEntry>,
    dailySummaries: List<DailyNutritionSummary>,
    foods: List<FoodItem>,
    customFoods: List<CustomFoodDoc>,
    savedMeals: List<SavedMealTemplate>,
    preferences: NutritionPreferences,
    snapshot: NutritionAnalyticsSnapshot,
    coachMessages: List<NutritionCoachMessage>,
    isCoachLoading: Boolean,
    onShiftDate: (Int) -> Unit,
    onAddFoodEntry: (
        category: MealCategory,
        foodId: String,
        foodName: String,
        servingGrams: Double,
        kcal: Double,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        sourceType: FoodSourceType,
        notes: String,
        clientRequestId: String
    ) -> Unit,
    onUpdateFoodEntry: (MealFoodEntry, MealCategory, Double, Double, Double, Double, Double, Double, String) -> Unit,
    onDeleteFoodEntry: (MealFoodEntry) -> Unit,
    onDuplicateMeal: (sourceDateKey: String, sourceCat: MealCategory, targetCat: MealCategory) -> Unit,
    onAddWater: (Int) -> Unit,
    onRemoveWaterLog: (String) -> Unit,
    onAddCustomFood: (name: String, category: String, kcal: Double, p: Double, c: Double, f: Double, fi: Double, servingHint: Double) -> Unit,
    onDeleteCustomFood: (String) -> Unit,
    onSaveMealTemplate: (String, MealCategory, List<MealFoodEntry>) -> Unit,
    onApplySavedMeal: (SavedMealTemplate, MealCategory) -> Unit,
    onDeleteSavedMeal: (String) -> Unit,
    onSavePreferences: (Long, Long, Long, Long, Long, Long, List<String>, String, String) -> Unit,
    onAskCoach: (String) -> Unit,
    onClearCoach: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenAiMealAnalysis: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val todayKey = remember { NutritionAnalyticsEngine.todayKey() }
    val selectedSummary = remember(dailySummaries, selectedDateKey) {
        dailySummaries.firstOrNull { it.dateKey == selectedDateKey }
    }

    var addFoodCategory by remember { mutableStateOf<MealCategory?>(null) }
    var editingEntry by remember { mutableStateOf<MealFoodEntry?>(null) }
    var showCreateCustomFood by remember { mutableStateOf(false) }
    var saveTemplateCategory by remember { mutableStateOf<MealCategorySummary?>(null) }
    var copyModalCategory by remember { mutableStateOf<MealCategory?>(null) }
    var showCustomWater by remember { mutableStateOf(false) }
    var showPreferences by remember { mutableStateOf(false) }
    var showCoachSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BESLENME & MAKRO",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Kalori, makro, lif, su ve antrenman uyumu",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showPreferences = true },
                        modifier = Modifier.testTag("nutrition_preferences_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Beslenme hedefleri ve tercihleri",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Date Switcher + AI Assistant Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = GymSurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { onShiftDate(-1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = NutritionAnalyticsEngine.formatDateLabelTr(selectedDateKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedDateKey,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                                    color = GymTextMuted
                                )
                            }
                            IconButton(
                                enabled = selectedDateKey < todayKey,
                                onClick = { onShiftDate(1) }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Sonraki gün",
                                    tint = if (selectedDateKey < todayKey) MaterialTheme.colorScheme.onSurface else GymTextMuted.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { showCoachSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("nutrition_open_ai_coach_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Koç", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }

            // AI Meal Photo Analysis CTA ("Yemeğimi Fotoğraflandır")
            item {
                Button(
                    onClick = onOpenAiMealAnalysis,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GymRedContainer,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("nutrition_photo_meal_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = GymRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Yemeğimi Fotoğraflandır",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Daily Nutrition Dashboard Card
            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CalorieProgressRing(
                            currentKcal = snapshot.totalKcal,
                            targetKcal = snapshot.targetKcal
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MacroProgressRow("Protein", snapshot.totalProteinG, snapshot.targetProteinG, GymRed)
                            MacroProgressRow("Karbonhidrat", snapshot.totalCarbsG, snapshot.targetCarbsG, GymInfo)
                            MacroProgressRow("Yağ", snapshot.totalFatG, snapshot.targetFatG, GymWarning)
                            MacroProgressRow("Lif", snapshot.totalFiberG, snapshot.targetFiberG, GymSuccess)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GymOutline)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = GymSuccessContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "Veri Tabanı: ${snapshot.verifiedEntryCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = GymSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(color = GymWarningContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "Tahmin: ${snapshot.estimatedEntryCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = GymWarning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { addFoodCategory = MealCategory.BREAKFAST },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = GymRed)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hızlı Ekle", color = GymRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Missing info notice if any
            if (snapshot.missingInfoNotes.isNotEmpty() && entriesState is UiState.Success) {
                item {
                    Surface(
                        color = GymSurfaceLow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = GymInfo, modifier = Modifier.size(18.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                snapshot.missingInfoNotes.forEach { note ->
                                    Text(text = note, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Water Tracking Card
            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = GymInfo, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Su Takibi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${snapshot.waterMl} / ${snapshot.targetWaterMl} ml (%${(snapshot.waterProgress * 100).roundToInt()})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = GymInfo
                                )
                            }
                        }
                        if (selectedSummary != null && selectedSummary.waterLogs.isNotEmpty()) {
                            TextButton(
                                onClick = { onRemoveWaterLog(selectedSummary.waterLogs.last().id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Sonu Geri Al", color = GymTextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(GymSurfaceHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(snapshot.waterProgress.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(GymInfo)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(200, 250, 500).forEach { ml ->
                            OutlinedButton(
                                onClick = { onAddWater(ml) },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("water_add_${ml}_btn")
                            ) {
                                Text("+$ml", fontSize = 12.sp, color = GymInfo, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { showCustomWater = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GymSurfaceHigh, contentColor = MaterialTheme.colorScheme.onSurface),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("water_custom_btn")
                        ) {
                            Text("Özel", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Meal Categories Section
            item {
                SectionHeader(title = "ÖĞÜNLER")
            }

            snapshot.mealSummaries.forEach { mealSummary ->
                item(key = "meal_${mealSummary.category.key}") {
                    MealCategoryCard(
                        summary = mealSummary,
                        onAddFood = { addFoodCategory = mealSummary.category },
                        onOpenCopyTemplates = { copyModalCategory = mealSummary.category },
                        onSaveAsTemplate = { saveTemplateCategory = mealSummary },
                        onEditEntry = { editingEntry = it },
                        onDeleteEntry = onDeleteFoodEntry
                    )
                }
            }

            // Nutrition Analysis Charts
            item {
                SectionHeader(title = "BESLENME ANALİZİ (7 GÜN)")
            }

            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Makro Dağılımı (Bugün)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    MacroDistributionBar(distribution = snapshot.macroDistribution)
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = GymOutline)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("Ort. Kalori", if (snapshot.loggedDays7d > 0) "${snapshot.avgDailyKcal7d.roundToInt()} kcal" else "-")
                        MiniMetric("Ort. Protein", if (snapshot.loggedDays7d > 0) "${formatMacroValue(snapshot.avgDailyProtein7d)} g" else "-")
                        MiniMetric("Ort. Lif", if (snapshot.loggedDays7d > 0) "${formatMacroValue(snapshot.avgDailyFiber7d)} g" else "-")
                    }
                }
            }

            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Haftalık Kalori Trendi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyNutritionBarChart(
                        points = snapshot.weeklyTrend7d,
                        valueSelector = { it.kcal },
                        targetValue = snapshot.targetKcal.toDouble(),
                        barColor = GymRed,
                        unitSuffix = "kcal",
                        selectedDateKey = selectedDateKey
                    )
                }
            }

            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Haftalık Lif Trendi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyNutritionBarChart(
                        points = snapshot.weeklyTrend7d,
                        valueSelector = { it.fiberG },
                        targetValue = snapshot.targetFiberG.toDouble(),
                        barColor = GymSuccess,
                        unitSuffix = "g",
                        selectedDateKey = selectedDateKey
                    )
                }
            }

            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Haftalık Su Geçmişi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyNutritionBarChart(
                        points = snapshot.weeklyTrend7d,
                        valueSelector = { it.waterMl.toDouble() },
                        targetValue = snapshot.targetWaterMl.toDouble(),
                        barColor = GymInfo,
                        unitSuffix = "ml",
                        selectedDateKey = selectedDateKey
                    )
                }
            }

            // Workout & Recovery Integration Card
            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = GymRed, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Antrenman & Toparlanma Uyumu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenRecovery, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Toparlanma", color = GymRed, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMetric("7g Antrenman", "${snapshot.workoutLink.workoutsLast7Days} seans")
                        MiniMetric("Ort. Süre", if (snapshot.workoutLink.avgWorkoutDurationMinutes7d > 0) "${snapshot.workoutLink.avgWorkoutDurationMinutes7d} dk" else "-")
                        MiniMetric("Toparlanma", snapshot.workoutLink.readinessScore?.let { "$it / 100" } ?: "-")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = snapshot.workoutLink.insightTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = GymTextSecondary
                    )
                }
            }

            // Custom Foods Section
            item {
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Özel Besinlerim (${customFoods.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Kullanıcı tahmini olarak kaydedilir.",
                                style = MaterialTheme.typography.labelSmall,
                                color = GymTextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = { showCreateCustomFood = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ekle")
                        }
                    }
                    if (customFoods.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        customFoods.take(10).forEach { cf ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(cf.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        FoodSourceBadge(FoodSourceType.USER_ESTIMATE)
                                    }
                                    Text(
                                        text = "100g: ${cf.kcalPer100g.roundToInt()} kcal • P ${formatMacroValue(cf.proteinPer100g)} • K ${formatMacroValue(cf.carbsPer100g)} • Y ${formatMacroValue(cf.fatPer100g)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                                        color = GymTextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomFood(cf.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Özel besini sil", tint = GymTextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Dialogs & Sheets ---
    addFoodCategory?.let { cat ->
        AddFoodEntryDialog(
            initialCategory = cat,
            foods = foods,
            onDismiss = { addFoodCategory = null },
            onOpenCreateCustomFood = {
                addFoodCategory = null
                showCreateCustomFood = true
            },
            onAddFood = onAddFoodEntry
        )
    }

    editingEntry?.let { entry ->
        EditFoodEntryDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onSave = { cat, grams, kcal, p, c, f, fi, notes ->
                onUpdateFoodEntry(entry, cat, grams, kcal, p, c, f, fi, notes)
            },
            onDelete = { onDeleteFoodEntry(entry) }
        )
    }

    if (showCreateCustomFood) {
        CreateCustomFoodDialog(
            onDismiss = { showCreateCustomFood = false },
            onCreate = onAddCustomFood
        )
    }

    saveTemplateCategory?.let { ms ->
        SaveMealTemplateDialog(
            defaultCategory = ms.category,
            entryCount = ms.entries.size,
            onDismiss = { saveTemplateCategory = null },
            onSave = { name -> onSaveMealTemplate(name, ms.category, ms.entries) }
        )
    }

    copyModalCategory?.let { cat ->
        SavedMealsAndDuplicateDialog(
            targetCategory = cat,
            savedMeals = savedMeals,
            recentEntries = recentEntries,
            selectedDateKey = selectedDateKey,
            onApplyTemplate = onApplySavedMeal,
            onDeleteTemplate = onDeleteSavedMeal,
            onDuplicateMeal = onDuplicateMeal,
            onDismiss = { copyModalCategory = null }
        )
    }

    if (showCustomWater) {
        CustomWaterDialog(
            onDismiss = { showCustomWater = false },
            onAddWater = onAddWater
        )
    }

    if (showPreferences) {
        NutritionPreferencesDialog(
            current = preferences,
            onDismiss = { showPreferences = false },
            onSave = onSavePreferences
        )
    }

    if (showCoachSheet) {
        NutritionCoachBottomSheet(
            messages = coachMessages,
            isLoading = isCoachLoading,
            onAsk = onAskCoach,
            onClear = onClearCoach,
            onDismiss = { showCoachSheet = false }
        )
    }
}

@Composable
private fun MealCategoryCard(
    summary: MealCategorySummary,
    onAddFood: () -> Unit,
    onOpenCopyTemplates: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onEditEntry: (MealFoodEntry) -> Unit,
    onDeleteEntry: (MealFoodEntry) -> Unit
) {
    GymCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.category.labelTr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (summary.entries.isEmpty()) "Henüz besin eklenmedi"
                    else "${summary.totalKcal.roundToInt()} kcal • P ${formatMacroValue(summary.totalProteinG)}g • K ${formatMacroValue(summary.totalCarbsG)}g • Y ${formatMacroValue(summary.totalFatG)}g",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = if (summary.entries.isEmpty()) GymTextMuted else GymTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (summary.entries.isNotEmpty()) {
                IconButton(onClick = onSaveAsTemplate) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = "Öğünü şablon kaydet", tint = GymTextSecondary, modifier = Modifier.size(20.dp))
                }
            }
            IconButton(onClick = onOpenCopyTemplates) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Şablon veya önceki öğün kopyala", tint = GymInfo, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onAddFood,
                modifier = Modifier
                    .background(GymRedContainer, RoundedCornerShape(10.dp))
                    .testTag("nutrition_add_${summary.category.key.lowercase()}_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "${summary.category.labelTr} besin ekle", tint = GymRed)
            }
        }
        if (summary.entries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = GymOutline)
            Spacer(modifier = Modifier.height(4.dp))
            summary.entries.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEditEntry(entry) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = entry.foodName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            FoodSourceBadge(entry.sourceEnum)
                        }
                        Text(
                            text = "${formatMacroValue(entry.servingGrams)}g • P ${formatMacroValue(entry.proteinG)} • K ${formatMacroValue(entry.carbsG)} • Y ${formatMacroValue(entry.fatG)} • Lif ${formatMacroValue(entry.fiberG)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                            color = GymTextMuted
                        )
                    }
                    Text(
                        text = "${entry.kcal.roundToInt()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = GymRed,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { onDeleteEntry(entry) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Besini sil", tint = GymTextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
