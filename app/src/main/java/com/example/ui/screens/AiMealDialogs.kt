package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AiConfidenceLevel
import com.example.data.model.AiMealFoodItem
import com.example.data.model.MealCategory
import com.example.ui.components.formatMacroValue
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextSecondary
import com.example.ui.theme.GymWarning

@Composable
fun EditAiMealItemDialog(
    item: AiMealFoodItem,
    onDismiss: () -> Unit,
    onSave: (AiMealFoodItem) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(item.name) }
    var grams by remember { mutableStateOf(formatMacroValue(item.estimatedGrams)) }
    var kcal by remember { mutableStateOf(formatMacroValue(item.kcal)) }
    var protein by remember { mutableStateOf(formatMacroValue(item.proteinG)) }
    var carbs by remember { mutableStateOf(formatMacroValue(item.carbsG)) }
    var fat by remember { mutableStateOf(formatMacroValue(item.fatG)) }
    var fiber by remember { mutableStateOf(formatMacroValue(item.fiberG)) }
    var notes by remember { mutableStateOf(item.notes) }
    var autoScale by remember { mutableStateOf(true) }

    val baseGrams = item.estimatedGrams.takeIf { it > 0.0 } ?: 100.0

    fun onGramsChanged(raw: String) {
        val clean = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(7)
        grams = clean
        val gVal = clean.replace(',', '.').toDoubleOrNull()
        if (autoScale && gVal != null && gVal > 0.0 && item.estimatedGrams > 0.0) {
            val factor = gVal / baseGrams
            kcal = formatMacroValue(item.kcal * factor)
            protein = formatMacroValue(item.proteinG * factor)
            carbs = formatMacroValue(item.carbsG * factor)
            fat = formatMacroValue(item.fatG * factor)
            fiber = formatMacroValue(item.fiberG * factor)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Besini Düzenle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.needsPortionConfirm || !item.isReliable) {
                    Surface(
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (!item.isReliable) "Bu kalemin değerleri güvenilir tahmin edilemedi; lütfen değerleri kendiniz girin."
                            else "Porsiyon miktarını doğrulamanız önerilir.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GymWarning,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(120) },
                    label = { Text("Besin Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Gram değişince makroları orantıla",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymTextSecondary
                    )
                    Switch(checked = autoScale, onCheckedChange = { autoScale = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grams, onValueChange = ::onGramsChanged,
                        label = { Text("Porsiyon (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal, onValueChange = { kcal = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Kalori (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein, onValueChange = { protein = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Karb (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Yağ (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber, onValueChange = { fiber = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Lif (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240) },
                    label = { Text("Not (yağ, sos vb.)") },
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
                    Text("Bu Besini Sil", color = GymRed)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && (grams.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onSave(
                        item.copy(
                            name = name.trim(),
                            estimatedGrams = (grams.replace(',', '.').toDoubleOrNull() ?: 100.0).coerceIn(0.5, 5000.0),
                            kcal = (kcal.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 10000.0),
                            proteinG = (protein.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1000.0),
                            carbsG = (carbs.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1500.0),
                            fatG = (fat.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1000.0),
                            fiberG = (fiber.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 500.0),
                            needsPortionConfirm = false,
                            isReliable = true,
                            confidence = AiConfidenceLevel.HIGH,
                            notes = notes.trim()
                        )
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
fun AddMissingIngredientDialog(
    onDismiss: () -> Unit,
    onAdd: (AiMealFoodItem) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("100") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("0") }
    var carbs by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }
    var fiber by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Eksik Malzeme Ekle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Görünmeyen zeytinyağı, sos veya unutulan malzemeleri ekleyin (kullanıcı tahmini).",
                    style = MaterialTheme.typography.bodySmall,
                    color = GymTextSecondary
                )
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(120) },
                    label = { Text("Malzeme Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grams, onValueChange = { grams = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("Gram") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal, onValueChange = { kcal = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                        label = { Text("kcal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                enabled = name.isNotBlank() && (grams.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    onAdd(
                        AiMealFoodItem(
                            name = name.trim(),
                            estimatedGrams = (grams.replace(',', '.').toDoubleOrNull() ?: 100.0).coerceIn(0.5, 5000.0),
                            kcal = (kcal.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 10000.0),
                            proteinG = (protein.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1000.0),
                            carbsG = (carbs.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1500.0),
                            fatG = (fat.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 1000.0),
                            fiberG = (fiber.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 500.0),
                            confidence = AiConfidenceLevel.HIGH,
                            needsPortionConfirm = false,
                            notes = "Kullanıcı tarafından eklendi",
                            isReliable = true
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
fun ReuseMealCategoryDialog(
    mealTitle: String,
    defaultCategory: MealCategory,
    onDismiss: () -> Unit,
    onConfirm: (MealCategory) -> Unit
) {
    var selected by remember { mutableStateOf(defaultCategory) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Öğünü Tekrar Kullan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\"$mealTitle\" hangi öğün kategorisine eklensin?", style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                MealCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selected == cat,
                        onClick = { selected = cat },
                        label = { Text(cat.labelTr, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GymRed, selectedLabelColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(selected)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
