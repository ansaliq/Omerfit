package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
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
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.model.UserProfile
import com.example.integrations.huaweihealth.HuaweiHealthDataScope
import com.example.integrations.huaweihealth.HuaweiHealthIntegrationSection
import com.example.integrations.huaweihealth.HuaweiHealthState
import com.example.integrations.huaweihealth.HuaweiSdkDiagnostics
import com.example.ui.components.GymCard
import com.example.ui.components.MuscleTagChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSuccessContainer

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    userEmail: String,
    huaweiState: UiState<HuaweiHealthState>,
    huaweiDiagnostics: HuaweiSdkDiagnostics?,
    huaweiSyncMessage: String?,
    isSaving: Boolean,
    onUpdatePreferences: (String, Int, String, Int) -> Unit,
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
