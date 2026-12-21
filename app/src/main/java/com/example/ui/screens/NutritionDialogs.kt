package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.NutritionAnalyticsEngine
import com.example.data.model.DietaryPreferenceOption
import com.example.data.model.FoodDatabaseCatalog
import com.example.data.model.FoodItem
import com.example.data.model.FoodSourceType
import com.example.data.model.MealCategory
import com.example.data.model.MealFoodEntry
import com.example.data.model.NutritionPreferences
import com.example.data.model.SavedMealTemplate
import com.example.ui.components.formatMacroValue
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
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun FoodSourceBadge(
    sourceType: FoodSourceType,
    modifier: Modifier = Modifier
) {
    val isRef = sourceType == FoodSourceType.REFERENCE_DB
    val bg = if (isRef) GymSuccessContainer else GymWarningContainer
    val fg = if (isRef) GymSuccess else GymWarning
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRef) {
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = sourceType.badgeTr,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun AddFoodEntryDialog(
    initialCategory: MealCategory,
    foods: List<FoodItem>,
    onDismiss: () -> Unit,
    onOpenCreateCustomFood: () -> Unit,
    onAddFood: (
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
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedDbCategory by remember { mutableStateOf("Tümü") }
    var selectedFood by remember { mutableStateOf<FoodItem?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var notes by remember { mutableStateOf("") }
    var manualMode by remember { mutableStateOf(false) }

    // Manual estimate fields
    var manualName by remember { mutableStateOf("") }
    var manualKcal by remember { mutableStateOf("") }
    var manualProtein by remember { mutableStateOf("") }
    var manualCarbs by remember { mutableStateOf("") }
    var manualFat by remember { mutableStateOf("") }
    var manualFiber by remember { mutableStateOf("") }

    // Idempotency key locked per dialog submit instance to prevent duplicate entries
    val requestId = remember { "req_${UUID.randomUUID().toString().replace("-", "").take(16)}" }

    val filteredFoods = remember(foods, searchQuery, selectedDbCategory) {
        val q = searchQuery.trim().lowercase()
        foods.filter { item ->
            val catMatch = selectedDbCategory == "Tümü" ||
                (selectedDbCategory == "Özel" && item.isCustom) ||
                item.category.equals(selectedDbCategory, ignoreCase = true)
            val qMatch = q.isEmpty() || item.name.lowercase().contains(q) || item.category.lowercase().contains(q)
            catMatch && qMatch
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedFood != null) selectedFood!!.name else "Besin Ekle",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Meal Category Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.shortLabelTr, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GymRed,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (selectedFood == null && !manualMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { manualMode = true },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("nutrition_manual_entry_btn")
                        ) {
                            Text("Manuel Tahmin", maxLines = 1, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenCreateCustomFood,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("nutrition_create_custom_food_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Özel Besin", maxLines = 1, fontSize = 12.sp)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Besin ara (ör: tavuk, yulaf, yumurta)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_food_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FoodDatabaseCatalog.categories.forEach { cat ->
                            FilterChip(
                                selected = selectedDbCategory == cat,
                                onClick = { selectedDbCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GymRedContainer,
                                    selectedLabelColor = GymRed
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredFoods, key = { "${it.isCustom}_${it.id}" }) { food ->
                            Surface(
                                color = GymSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedFood = food
                                        gramsText = formatMacroValue(food.servingHintGrams)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = food.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            FoodSourceBadge(food.sourceType)
                                        }
                                        Text(
                                            text = "100g: ${food.kcalPer100g.roundToInt()} kcal • P ${formatMacroValue(food.proteinPer100g)} • K ${formatMacroValue(food.carbsPer100g)} • Y ${formatMacroValue(food.fatPer100g)} • Lif ${formatMacroValue(food.fiberPer100g)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontSize = 10.sp),
                                            color = GymTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedFood != null) {
                    val food = selectedFood!!
                    val grams = gramsText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val scaled = food.scaleForGrams(grams)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FoodSourceBadge(food.sourceType)
                        TextButton(onClick = { selectedFood = null }) {
                            Text("Başka Besin Seç")
                        }
                    }
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(7) },
                        label = { Text("Porsiyon (gram)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_serving_grams_input")
                    )
                    Surface(
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Hesaplanan Değerler (${formatMacroValue(grams)} g)",
                                style = MaterialTheme.typography.labelMedium,
                                color = GymTextSecondary
                            )
                            Text(
                                text = "${scaled.kcal.roundToInt()} kcal",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                color = GymRed,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Protein ${formatMacroValue(scaled.proteinG)}g • Karb ${formatMacroValue(scaled.carbsG)}g • Yağ ${formatMacroValue(scaled.fatG)}g • Lif ${formatMacroValue(scaled.fiberG)}g",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(300) },
                        label = { Text("Not (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Manual estimate entry
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FoodSourceBadge(FoodSourceType.USER_ESTIMATE)
                            TextButton(onClick = { manualMode = false }) {
                                Text("Veri Tabanına Dön")
                            }
                        }
                        OutlinedTextField(
                            value = manualName,
                            onValueChange = { manualName = it.take(100) },
                            label = { Text("Besin / Yemek Adı") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = gramsText,
                                onValueChange = { gramsText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Gram") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualKcal,
                                onValueChange = { manualKcal = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Toplam kcal") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualProtein,
                                onValueChange = { manualProtein = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Protein (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualCarbs,
                                onValueChange = { manualCarbs = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Karb (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualFat,
                                onValueChange = { manualFat = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Yağ (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = manualFiber,
                                onValueChange = { manualFiber = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                                label = { Text("Lif (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it.take(300) },
                            label = { Text("Not (isteğe bağlı)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (selectedFood != null) {
                val food = selectedFood!!
                val grams = gramsText.replace(',', '.').toDoubleOrNull() ?: 0.0
                Button(
                    enabled = grams > 0.0,
                    onClick = {
                        val s = food.scaleForGrams(grams)
                        onAddFood(
                            selectedCategory, food.id, food.name, grams,
                            s.kcal, s.proteinG, s.carbsG, s.fatG, s.fiberG,
                            food.sourceType, notes, requestId
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                    modifier = Modifier.testTag("nutrition_confirm_add_food_btn")
                ) {
                    Text("Ekle")
                }
            } else if (manualMode) {
                val grams = gramsText.replace(',', '.').toDoubleOrNull() ?: 0.0
                val kcal = manualKcal.replace(',', '.').toDoubleOrNull() ?: 0.0
                val p = manualProtein.replace(',', '.').toDoubleOrNull() ?: 0.0
                val c = manualCarbs.replace(',', '.').toDoubleOrNull() ?: 0.0
                val f = manualFat.replace(',', '.').toDoubleOrNull() ?: 0.0
                val fi = manualFiber.replace(',', '.').toDoubleOrNull() ?: 0.0
                Button(
                    enabled = manualName.isNotBlank() && grams > 0.0,
                    onClick = {
                        onAddFood(
                            selectedCategory, "manual_${UUID.randomUUID().toString().take(8)}",
                            manualName.trim(), grams, kcal, p, c, f, fi,
                            FoodSourceType.USER_ESTIMATE, notes, requestId
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
                ) {
                    Text("Tahmini Kaydet")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@Composable
fun EditFoodEntryDialog(
    entry: MealFoodEntry,
    onDismiss: () -> Unit,
    onSave: (MealCategory, Double, Double, Double, Double, Double, Double, String) -> Unit,
    onDelete: () -> Unit
) {
    var category by remember { mutableStateOf(entry.categoryEnum) }
    var gramsText by remember { mutableStateOf(formatMacroValue(entry.servingGrams)) }
    var notes by remember { mutableStateOf(entry.notes) }

    val baseGrams = if (entry.servingGrams > 0.0) entry.servingGrams else 100.0
    val newGrams = gramsText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.5) ?: baseGrams
    val ratio = newGrams / baseGrams

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(entry.foodName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                FoodSourceBadge(entry.sourceEnum)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabelTr) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GymRed, selectedLabelColor = Color.White),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Porsiyon (gram)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${(entry.kcal * ratio).roundToInt()} kcal • P ${formatMacroValue(entry.proteinG * ratio)}g • K ${formatMacroValue(entry.carbsG * ratio)}g • Y ${formatMacroValue(entry.fatG * ratio)}g • Lif ${formatMacroValue(entry.fiberG * ratio)}g",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Not") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = GymRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kaydı Sil", color = GymRed)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        category, newGrams,
                        entry.kcal * ratio, entry.proteinG * ratio, entry.carbsG * ratio,
                        entry.fatG * ratio, entry.fiberG * ratio, notes
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Güncelle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, category: String, kcal: Double, p: Double, c: Double, f: Double, fi: Double, servingHint: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("0") }
    var servingHint by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Özel Besin Ekle", modifier = Modifier.weight(1f))
                FoodSourceBadge(FoodSourceType.USER_ESTIMATE)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "100 gram başına tahmini besin değerlerini girin. Bu kayıt \"Tahmin\" etiketiyle işaretlenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(100) },
                    label = { Text("Besin Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcal, onValueChange = { kcal = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("kcal / 100g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingHint, onValueChange = { servingHint = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Önerilen g") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein, onValueChange = { protein = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Karb (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Yağ (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber, onValueChange = { fiber = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Lif (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && kcal.isNotBlank(),
                onClick = {
                    onCreate(
                        name.trim(), "Özel",
                        kcal.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        protein.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        carbs.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        fat.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        fiber.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        servingHint.replace(',', '.').toDoubleOrNull() ?: 100.0
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
fun SaveMealTemplateDialog(
    defaultCategory: MealCategory,
    entryCount: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Öğünü Şablon Olarak Kaydet") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${defaultCategory.labelTr} içindeki $entryCount besin sık tüketilen öğün olarak kaydedilecek.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Şablon Adı (ör: Spor Sonrası Tabak)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim())
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
fun SavedMealsAndDuplicateDialog(
    targetCategory: MealCategory,
    savedMeals: List<SavedMealTemplate>,
    recentEntries: List<MealFoodEntry>,
    selectedDateKey: String,
    onApplyTemplate: (SavedMealTemplate, MealCategory) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onDuplicateMeal: (sourceDateKey: String, sourceCat: MealCategory, targetCat: MealCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val previousGroups = remember(recentEntries, selectedDateKey) {
        recentEntries
            .filter { it.dateKey < selectedDateKey }
            .groupBy { it.dateKey to it.categoryEnum }
            .entries
            .sortedByDescending { it.key.first }
            .take(12)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Şablon & Önceki Öğünü Kopyala") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "Kayıtlı Öğünler",
                        style = MaterialTheme.typography.titleSmall,
                        color = GymRed,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (savedMeals.isEmpty()) {
                    item {
                        Text(
                            text = "Henüz kayıtlı öğün şablonu yok. Bir öğüne besin ekleyip \"Kaydet\" simgesine basabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextMuted
                        )
                    }
                } else {
                    items(savedMeals, key = { it.id }) { meal ->
                        Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(meal.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${meal.items.size} besin • ${meal.totalKcal.roundToInt()} kcal • P ${formatMacroValue(meal.totalProteinG)}g",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = GymTextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteTemplate(meal.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = GymTextMuted, modifier = Modifier.size(18.dp))
                                }
                                Button(
                                    onClick = {
                                        onApplyTemplate(meal, targetCategory)
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Ekle", fontSize = 12.sp) }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = GymOutline)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Önceki Öğünlerden Kopyala",
                        style = MaterialTheme.typography.titleSmall,
                        color = GymInfo,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (previousGroups.isEmpty()) {
                    item {
                        Text(
                            text = "Kopyalanabilecek önceki gün öğünü henüz bulunmuyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = GymTextMuted
                        )
                    }
                } else {
                    items(previousGroups, key = { "${it.key.first}_${it.key.second.key}" }) { (pair, entries) ->
                        val (dateKey, cat) = pair
                        Surface(color = GymSurfaceHigh, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${NutritionAnalyticsEngine.formatDateLabelTr(dateKey)} • ${cat.labelTr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entries.size} besin • ${entries.sumOf { it.kcal }.roundToInt()} kcal",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = GymTextSecondary
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onDuplicateMeal(dateKey, cat, targetCategory)
                                        onDismiss()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Kopyala", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Kapat") } }
    )
}

@Composable
fun CustomWaterDialog(
    onDismiss: () -> Unit,
    onAddWater: (Int) -> Unit
) {
    var mlText by remember { mutableStateOf("300") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Özel Su Miktarı Ekle") },
        text = {
            OutlinedTextField(
                value = mlText,
                onValueChange = { mlText = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Miktar (ml, 50–5000)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            val amount = mlText.toIntOrNull() ?: 0
            Button(
                enabled = amount in 50..5000,
                onClick = {
                    onAddWater(amount)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymInfo, contentColor = Color.Black)
            ) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionPreferencesDialog(
    current: NutritionPreferences,
    onDismiss: () -> Unit,
    onSave: (
        targetKcal: Long,
        targetProteinG: Long,
        targetCarbsG: Long,
        targetFatG: Long,
        targetFiberG: Long,
        targetWaterMl: Long,
        dietaryPreferences: List<String>,
        foodAllergies: String,
        mealPreferences: String
    ) -> Unit
) {
    var kcal by remember { mutableStateOf(current.targetKcal.toString()) }
    var protein by remember { mutableStateOf(current.targetProteinG.toString()) }
    var carbs by remember { mutableStateOf(current.targetCarbsG.toString()) }
    var fat by remember { mutableStateOf(current.targetFatG.toString()) }
    var fiber by remember { mutableStateOf(current.targetFiberG.toString()) }
    var water by remember { mutableStateOf(current.targetWaterMl.toString()) }
    var selectedDiets by remember { mutableStateOf(current.dietaryPreferences.toSet()) }
    var allergies by remember { mutableStateOf(current.foodAllergies) }
    var mealPrefs by remember { mutableStateOf(current.mealPreferences) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Beslenme Hedefleri ve Tercihleri") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcal, onValueChange = { kcal = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Kalori (kcal)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = water, onValueChange = { water = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Su (ml)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein, onValueChange = { protein = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Karb (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Yağ (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber, onValueChange = { fiber = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Lif (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Güvenli aralık: Kalori 1200–8000 kcal, Su 1000–10000 ml.",
                    style = MaterialTheme.typography.labelSmall,
                    color = GymTextMuted
                )
                Text("Beslenme Tercihleri", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DietaryPreferenceOption.entries.forEach { opt ->
                        val selected = opt.key in selectedDiets
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedDiets = if (selected) selectedDiets - opt.key
                                else (selectedDiets + opt.key).take(8).toSet()
                            },
                            label = { Text(opt.labelTr, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GymRedContainer,
                                selectedLabelColor = GymRed
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it.take(300) },
                    label = { Text("Gıda Alerjileri / İntoleranslar") },
                    placeholder = { Text("ör: yer fıstığı, laktoz, gluten") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mealPrefs,
                    onValueChange = { mealPrefs = it.take(300) },
                    label = { Text("Öğün Tercihleri") },
                    placeholder = { Text("ör: 3 ana + 1 ara öğün, sabah hızlı kahvaltı") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (kcal.toLongOrNull() ?: current.targetKcal).coerceIn(1200L, 8000L),
                        (protein.toLongOrNull() ?: current.targetProteinG).coerceIn(30L, 500L),
                        (carbs.toLongOrNull() ?: current.targetCarbsG).coerceIn(30L, 1000L),
                        (fat.toLongOrNull() ?: current.targetFatG).coerceIn(20L, 350L),
                        (fiber.toLongOrNull() ?: current.targetFiberG).coerceIn(10L, 120L),
                        (water.toLongOrNull() ?: current.targetWaterMl).coerceIn(1000L, 10000L),
                        selectedDiets.toList(),
                        allergies,
                        mealPrefs
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier.testTag("nutrition_save_preferences_btn")
            ) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
