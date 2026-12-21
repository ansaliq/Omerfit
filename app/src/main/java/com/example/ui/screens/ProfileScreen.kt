package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.analysis.BadgeEvaluationResult
import com.example.data.model.BadgeCatalog
import com.example.data.model.BadgeDisplayItem
import com.example.data.model.GymEquipment
import com.example.data.model.NutritionPreferences
import com.example.data.model.TrainingExperience
import com.example.data.model.TrainingGoal
import com.example.data.model.UserProfile
import com.example.integrations.huaweihealth.HuaweiHealthDataScope
import com.example.integrations.huaweihealth.HuaweiHealthIntegrationSection
import com.example.integrations.huaweihealth.HuaweiHealthState
import com.example.integrations.huaweihealth.HuaweiSdkDiagnostics
import com.example.ui.components.BadgeMedallion
import com.example.ui.components.GymCard
import com.example.ui.components.MuscleTagChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoiceAssistantSettingsCard
import com.example.voice.VoiceAssistantSettings
import com.example.voice.VoiceRuntimeStatus
import androidx.compose.material3.LinearProgressIndicator
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymOutline
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymRedContainer
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymTextPrimary
import com.example.ui.theme.GymTextSecondary

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    userEmail: String,
    huaweiState: UiState<HuaweiHealthState>,
    huaweiDiagnostics: HuaweiSdkDiagnostics?,
    huaweiSyncMessage: String?,
    isSaving: Boolean,
    onUpdatePreferences: (String, Int, String, Int) -> Unit,
    onUpdateTrainingProfile: (Int?, Double?, Double?, String, Int, Int, List<String>, List<String>, String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onOpenSmartProgram: () -> Unit = {},
    nutritionPreferences: NutritionPreferences = NutritionPreferences(),
    onSaveNutritionPreferences: (Long, Long, Long, Long, Long, Long, List<String>, String, String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onOpenNutrition: () -> Unit = {},
    badgeEvaluation: BadgeEvaluationResult? = null,
    onOpenAchievements: () -> Unit = {},
    voiceSettings: VoiceAssistantSettings = VoiceAssistantSettings(),
    voiceStatus: VoiceRuntimeStatus = VoiceRuntimeStatus(),
    onVoiceUpdateSettings: ((VoiceAssistantSettings) -> VoiceAssistantSettings) -> Unit = {},
    onVoiceStart: () -> Unit = {},
    onVoicePause: () -> Unit = {},
    onVoiceResume: () -> Unit = {},
    onVoiceStop: () -> Unit = {},
    onVoicePreview: () -> Unit = {},
    onRefreshHuaweiDiagnostics: () -> Unit,
    onToggleHuaweiScope: (HuaweiHealthDataScope, Boolean) -> Unit,
    onRequestHuaweiAuth: () -> Unit,
    onAttemptHuaweiSync: () -> Unit,
    onDismissHuaweiMessage: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.ifBlank { "Sporcu" } ?: "Sporcu"
    val initials = displayName.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifBlank { "GT" }

    var showEditDialog by remember { mutableStateOf(false) }
    var showTrainingProfileDialog by remember { mutableStateOf(false) }
    var showNutritionPrefsDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        onRefreshHuaweiDiagnostics()
    }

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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "PROFİL VE AYARLAR",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Account Header Card
            item {
                GymCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(GymRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = userEmail.ifBlank { profile?.email ?: "Google Hesabı" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = GymSuccessContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = GymSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Bulut Senkronizasyonu Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GymSuccess
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferenceSummaryChip("Haftalık Hedef", "${profile?.weeklyGoalDays ?: 4} gün", Modifier.weight(1f))
                        PreferenceSummaryChip("Birim", (profile?.preferredUnit ?: "kg").uppercase(), Modifier.weight(1f))
                        PreferenceSummaryChip("Dinlenme", "${profile?.defaultRestSeconds ?: 90} sn", Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("edit_profile_preferences_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tercihleri Düzenle")
                    }
                }
            }

            // Achievements & Badges Collection Card
            item {
                val unlockedCount = badgeEvaluation?.unlockedCount ?: 0
                val totalCount = badgeEvaluation?.totalCount ?: BadgeCatalog.allBadges.size
                val ratio = if (totalCount > 0) (unlockedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
                val previewBadges = remember(badgeEvaluation) {
                    val items = badgeEvaluation?.displayItems ?: BadgeCatalog.allBadges.map {
                        BadgeDisplayItem(it, isUnlocked = false, progressCurrent = 0, progressTarget = it.targetValue)
                    }
                    items.sortedWith(
                        compareByDescending<BadgeDisplayItem> { it.isUnlocked }
                            .thenByDescending { it.progressFraction }
                    ).take(5)
                }

                SectionHeader(title = "Rozetler ve Başarımlar")
                Spacer(modifier = Modifier.height(8.dp))
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymRedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Toplam rozet sayısı",
                                tint = com.example.ui.theme.GymWarning,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$unlockedCount / $totalCount Rozet Açıldı",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = GymTextPrimary
                            )
                            Text(
                                text = "Seri: ${badgeEvaluation?.currentDayStreak ?: 0} gün • En iyi: ${badgeEvaluation?.bestDayStreak ?: 0} gün",
                                style = MaterialTheme.typography.bodySmall,
                                color = GymTextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = GymRed,
                        trackColor = GymSurfaceHigh
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        previewBadges.forEach { badge ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                BadgeMedallion(
                                    iconKey = badge.definition.iconKey,
                                    rarityColor = badge.definition.rarityColor,
                                    isUnlocked = badge.isUnlocked,
                                    contentDescription = badge.definition.nameTr,
                                    size = 48.dp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = badge.definition.nameTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (badge.isUnlocked) GymTextPrimary else GymTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onOpenAchievements,
                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_open_achievements_button")
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Koleksiyonu Gör")
                    }
                }
            }

            // Training Profile (Smart Program Builder Inputs)
            item {
                SectionHeader(title = "Antrenman Profili (AI Program)")
                Spacer(modifier = Modifier.height(8.dp))
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferenceSummaryChip("Yaş", profile?.age?.toString() ?: "—", Modifier.weight(1f))
                        PreferenceSummaryChip("Boy", profile?.heightCm?.let { "${it.toInt()} cm" } ?: "—", Modifier.weight(1f))
                        PreferenceSummaryChip("Kilo", profile?.weightKg?.let { "${it.toInt()} kg" } ?: "—", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferenceSummaryChip(
                            "Seviye",
                            profile?.experienceLevel?.takeIf { it.isNotBlank() }?.let { TrainingExperience.fromKey(it).labelTr } ?: "—",
                            Modifier.weight(1.2f)
                        )
                        PreferenceSummaryChip(
                            "Süre",
                            profile?.workoutDurationMinutes?.let { "$it dk" } ?: "—",
                            Modifier.weight(1f)
                        )
                    }
                    if (!profile?.trainingGoals.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Hedefler: ${profile?.trainingGoals.orEmpty().mapNotNull { TrainingGoal.fromKey(it)?.labelTr }.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!profile?.availableEquipment.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ekipman: ${profile?.availableEquipment.orEmpty().mapNotNull { GymEquipment.fromKey(it)?.labelTr }.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!profile?.injuriesNotes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kısıtlar: ${profile?.injuriesNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showTrainingProfileDialog = true },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("edit_training_profile_button")
                        ) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Düzenle")
                        }
                        Button(
                            onClick = onOpenSmartProgram,
                            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("profile_open_smart_program_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Program Oluştur", maxLines = 1)
                        }
                    }
                }
            }

            // Nutrition Targets & Preferences Card
            item {
                SectionHeader(title = "Beslenme Hedefleri")
                Spacer(modifier = Modifier.height(8.dp))
                GymCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferenceSummaryChip("Kalori", "${nutritionPreferences.targetKcal} kcal", Modifier.weight(1f))
                        PreferenceSummaryChip("Protein", "${nutritionPreferences.targetProteinG} g", Modifier.weight(1f))
                        PreferenceSummaryChip("Su", "${nutritionPreferences.targetWaterMl} ml", Modifier.weight(1f))
                    }
                    if (nutritionPreferences.foodAllergies.isNotBlank() || nutritionPreferences.mealPreferences.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (nutritionPreferences.foodAllergies.isNotBlank()) {
                            Text(
                                text = "Alerjiler: ${nutritionPreferences.foodAllergies}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (nutritionPreferences.mealPreferences.isNotBlank()) {
                            Text(
                                text = "Öğün Tercihi: ${nutritionPreferences.mealPreferences}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showNutritionPrefsDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_edit_nutrition_btn")
                        ) {
                            Text("Hedefleri Düzenle", maxLines = 1)
                        }
                        Button(
                            onClick = onOpenNutrition,
                            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_open_nutrition_btn")
                        ) {
                            Text("Beslenme", maxLines = 1)
                        }
                    }
                }
            }

            // Dedicated Voice Workout Assistant Settings Section
            item {
                SectionHeader(title = "Sesli Antrenman Asistanı")
                Spacer(modifier = Modifier.height(8.dp))
                VoiceAssistantSettingsCard(
                    settings = voiceSettings,
                    status = voiceStatus,
                    onUpdateSettings = onVoiceUpdateSettings,
                    onStart = onVoiceStart,
                    onPause = onVoicePause,
                    onResume = onVoiceResume,
                    onStop = onVoiceStop,
                    onPreview = onVoicePreview
                )
            }

            // Dedicated Huawei Health Integration Module
            item {
                SectionHeader(title = "Harici Entegrasyon")
                Spacer(modifier = Modifier.height(8.dp))
                val resolvedHuawei = (huaweiState as? UiState.Success)?.data ?: HuaweiHealthState()
                HuaweiHealthIntegrationSection(
                    state = resolvedHuawei,
                    diagnostics = huaweiDiagnostics,
                    statusMessage = huaweiSyncMessage,
                    onToggleScope = onToggleHuaweiScope,
                    onRequestAuth = onRequestHuaweiAuth,
                    onAttemptSync = onAttemptHuaweiSync,
                    onDismissMessage = onDismissHuaweiMessage
                )
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = { showSignOutDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = GymRed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hesaptan Çıkış Yap", color = GymRed, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showEditDialog) {
        EditPreferencesDialog(
            initialName = displayName,
            initialGoalDays = (profile?.weeklyGoalDays ?: 4L).toInt(),
            initialUnit = profile?.preferredUnit ?: "kg",
            initialRestSeconds = (profile?.defaultRestSeconds ?: 90L).toInt(),
            onSave = { name, goal, unit, rest ->
                onUpdatePreferences(name, goal, unit, rest)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showTrainingProfileDialog) {
        EditTrainingProfileDialog(
            profile = profile,
            onSave = { age, height, weight, exp, days, duration, goals, equip, injuries ->
                onUpdateTrainingProfile(age, height, weight, exp, days, duration, goals, equip, injuries)
                showTrainingProfileDialog = false
            },
            onDismiss = { showTrainingProfileDialog = false }
        )
    }

    if (showNutritionPrefsDialog) {
        NutritionPreferencesDialog(
            current = nutritionPreferences,
            onDismiss = { showNutritionPrefsDialog = false },
            onSave = { kcal, p, c, f, fi, water, diets, allergies, mealPrefs ->
                onSaveNutritionPreferences(kcal, p, c, f, fi, water, diets, allergies, mealPrefs)
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Çıkış yapılsın mı?") },
            text = { Text("Verileriniz hesabınızda güvenle saklanır. Tekrar Google ile giriş yaparak kaldığınız yerden devam edebilirsiniz.") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymRed)
                ) {
                    Text("Çıkış Yap")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Vazgeç") }
            }
        )
    }
}

@Composable
private fun PreferenceSummaryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EditPreferencesDialog(
    initialName: String,
    initialGoalDays: Int,
    initialUnit: String,
    initialRestSeconds: Int,
    onSave: (String, Int, String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var goalDays by remember { mutableIntStateOf(initialGoalDays.coerceIn(1, 7)) }
    var unit by remember { mutableStateOf(initialUnit) }
    var restSeconds by remember { mutableIntStateOf(initialRestSeconds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil Tercihleri") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Ad Soyad") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Haftalık Hedef: $goalDays gün", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        Surface(
                            onClick = { goalDays = day },
                            color = if (goalDays == day) GymRed else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$day",
                                    color = if (goalDays == day) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                Text("Ağırlık Birimi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MuscleTagChip("kg", unit == "kg", onClick = { unit = "kg" }, modifier = Modifier.weight(1f))
                    MuscleTagChip("lb", unit == "lb", onClick = { unit = "lb" }, modifier = Modifier.weight(1f))
                }
                Text("Varsayılan Dinlenme Süresi", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60, 90, 120, 180).forEach { sec ->
                        Surface(
                            onClick = { restSeconds = sec },
                            color = if (restSeconds == sec) GymRed else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${sec}s",
                                    color = if (restSeconds == sec) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.ifBlank { "Sporcu" }, goalDays, unit, restSeconds) },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed)
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditTrainingProfileDialog(
    profile: UserProfile?,
    onSave: (Int?, Double?, Double?, String, Int, Int, List<String>, List<String>, String) -> Unit,
    onDismiss: () -> Unit
) {
    var ageText by remember(profile) { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var heightText by remember(profile) { mutableStateOf(profile?.heightCm?.let { it.toInt().toString() }.orEmpty()) }
    var weightText by remember(profile) { mutableStateOf(profile?.weightKg?.let { it.toInt().toString() }.orEmpty()) }
    var experience by remember(profile) { mutableStateOf(TrainingExperience.fromKey(profile?.experienceLevel?.ifBlank { "BEGINNER" })) }
    var days by remember(profile) { mutableIntStateOf((profile?.availableDaysPerWeek ?: profile?.weeklyGoalDays ?: 4L).toInt().coerceIn(1, 7)) }
    var duration by remember(profile) { mutableIntStateOf((profile?.workoutDurationMinutes ?: 60L).toInt().coerceIn(20, 180)) }
    var goals by remember(profile) {
        val init = profile?.trainingGoals?.mapNotNull { TrainingGoal.fromKey(it) }?.toSet()
        mutableStateOf(if (!init.isNullOrEmpty()) init else setOf(TrainingGoal.HYPERTROPHY))
    }
    var equipment by remember(profile) {
        val init = profile?.availableEquipment?.mapNotNull { GymEquipment.fromKey(it) }?.toSet()
        mutableStateOf(if (!init.isNullOrEmpty()) init else setOf(GymEquipment.FULL_GYM))
    }
    var injuries by remember(profile) { mutableStateOf(profile?.injuriesNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        title = { Text("Antrenman Profili", color = GymTextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Yaş") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Boy (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                        label = { Text("Kilo (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Deneyim", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrainingExperience.entries.forEach { exp ->
                        val active = experience == exp
                        Surface(
                            onClick = { experience = exp },
                            color = if (active) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(exp.labelTr, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else GymTextSecondary, maxLines = 1)
                            }
                        }
                    }
                }

                Text("Müsait Gün: $days gün/hafta", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (2..6).forEach { d ->
                        Surface(
                            onClick = { days = d },
                            color = if (days == d) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$d", color = if (days == d) Color.White else GymTextSecondary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text("Seans Süresi: $duration dk", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60, 75, 90).forEach { min ->
                        Surface(
                            onClick = { duration = min },
                            color = if (duration == min) GymRed else GymSurfaceHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${min}d", style = MaterialTheme.typography.labelSmall, color = if (duration == min) Color.White else GymTextSecondary)
                            }
                        }
                    }
                }

                Text("Hedefler", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TrainingGoal.entries.forEach { g ->
                        val active = g in goals
                        Surface(
                            onClick = { goals = if (active && goals.size > 1) goals - g else goals + g },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(g.labelTr, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else GymTextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                Text("Ekipman", style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GymEquipment.entries.forEach { eq ->
                        val active = eq in equipment
                        Surface(
                            onClick = { equipment = if (active && equipment.size > 1) equipment - eq else equipment + eq },
                            color = if (active) GymRedContainer else GymSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) GymRed else GymOutline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(eq.labelTr, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else GymTextSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = injuries,
                    onValueChange = { injuries = it.take(500) },
                    label = { Text("Sakatlık / Kısıtlar (isteğe bağlı)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ageText.toIntOrNull()?.coerceIn(13, 100),
                        heightText.replace(',', '.').toDoubleOrNull()?.coerceIn(100.0, 250.0),
                        weightText.replace(',', '.').toDoubleOrNull()?.coerceIn(25.0, 300.0),
                        experience.key,
                        days,
                        duration,
                        goals.map { it.key },
                        equipment.map { it.key },
                        injuries.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White)
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç", color = GymTextSecondary) }
        }
    )
}
