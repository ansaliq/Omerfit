package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.MealPhotoHelper
import com.example.data.model.AiConfidenceLevel
import com.example.data.model.AiMealAnalysisDraft
import com.example.data.model.AiMealFoodItem
import com.example.data.model.AiMealHistoryRecord
import com.example.data.model.AiMealUiState
import com.example.data.model.MealCategory
import com.example.ui.components.GymCard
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
fun AiMealAnalysisScreen(
    uiState: AiMealUiState,
    previewBitmap: Bitmap?,
    isSaving: Boolean,
    keepPhotoLocally: Boolean,
    history: List<AiMealHistoryRecord>,
    selectedDateKey: String,
    onBack: () -> Unit,
    onSetKeepPhotoLocally: (Boolean) -> Unit,
    onPhotoSelected: (Uri) -> Unit,
    onAnalyzePhoto: () -> Unit,
    onUpdateDraftTitle: (String) -> Unit,
    onUpdateDraftItem: (AiMealFoodItem) -> Unit,
    onAddManualItem: (AiMealFoodItem) -> Unit,
    onRemoveDraftItem: (String) -> Unit,
    onResetAnalysis: () -> Unit,
    onSaveConfirmedMeal: (MealCategory) -> Unit,
    onReuseHistoryMeal: (AiMealHistoryRecord, MealCategory) -> Unit,
    onDeleteHistoryRecord: (AiMealHistoryRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            onPhotoSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            val uri = MealPhotoHelper.createCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            permissionNotice = "Kamera izni verilmedi. Galeriden fotoğraf seçebilir veya izin ayarlarından kamerayı açabilirsiniz."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            permissionNotice = null
            onPhotoSelected(uri)
        }
    }

    fun launchCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            permissionNotice = null
            val uri = MealPhotoHelper.createCaptureUri(context)
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGallery() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    var editingItem by remember { mutableStateOf<AiMealFoodItem?>(null) }
    var showAddMissing by remember { mutableStateOf(false) }
    var selectedSaveCategory by remember { mutableStateOf(MealCategory.LUNCH) }
    var reuseTargetRecord by remember { mutableStateOf<AiMealHistoryRecord?>(null) }

    // History filter & comparison states
    var dateSearchQuery by remember { mutableStateOf("") }
    var compareAId by remember { mutableStateOf<String?>(null) }
    var compareBId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GymBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_meal_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI YEMEK ANALİZİ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Fotoğraftan tahmini besin değeri • Hedef gün: $selectedDateKey",
                        style = MaterialTheme.typography.labelSmall,
                        color = GymTextSecondary
                    )
                }
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = GymSurfaceLow,
                contentColor = GymRed,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                        color = GymRed
                    )
                }
            ) {
                listOf("Analiz Et", "Geçmiş (${history.size})", "Karşılaştır").forEachIndexed { idx, title ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Normal,
                                color = if (activeTab == idx) GymRed else GymTextSecondary,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            when (activeTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Always-visible transparency banner
                    item {
                        Surface(
                            color = GymWarningContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = GymWarning, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "AI analiz sonuçları yalnızca tahmindir; kesin kalori ölçümü değildir. Pişirme yağları, soslar ve gizli malzemeler sonucu etkileyebilir. Kaydetmeden önce porsiyonları kontrol edin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    permissionNotice?.let { msg ->
                        item {
                            Surface(color = GymRedContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = Color.White, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }

                    // Camera / Gallery Capture Hero
                    item {
                        GymCard(contentPadding = PaddingValues(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GymSurfaceHigh)
                                    .border(
                                        width = 1.dp,
                                        color = if (previewBitmap != null) GymRed else GymOutline,
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewBitmap != null) {
                                    Image(
                                        bitmap = previewBitmap.asImageBitmap(),
                                        contentDescription = "Seçilen yemek fotoğrafı",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = null,
                                            tint = GymRed,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "Yemeğinizi iyi ışıkta, üstten veya 45° açıyla çekin",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GymTextSecondary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { launchCamera() },
                                    colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_meal_camera_btn")
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kamera", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { launchGallery() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_meal_gallery_btn")
                                ) {
                                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Galeri")
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Fotoğrafı cihazda sakla (isteğe bağlı)", style = MaterialTheme.typography.bodySmall)
                                    Text("Buluta yüklenmez; yalnızca telefonunuzda tutulur.", style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
                                }
                                Switch(checked = keepPhotoLocally, onCheckedChange = onSetKeepPhotoLocally)
                            }
                            if (previewBitmap != null && uiState !is AiMealUiState.Analyzing) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onAnalyzePhoto,
                                    colors = ButtonDefaults.buttonColors(containerColor = GymSuccess, contentColor = Color.Black),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("ai_meal_analyze_btn")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (uiState is AiMealUiState.Review) "Yeniden Analiz Et" else "Gemini Vision ile Analiz Et",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Analysis State Rendering
                    when (uiState) {
                        AiMealUiState.Idle -> {
                            if (previewBitmap == null) {
                                item {
                                    Text(
                                        text = "İpucu: Birden fazla yiyecek içeren tabaklarda her öğeyi ayrı ayrı tespit etmeye çalışırız. Analiz sonrası isim, gramaj ve makroları düzenleyebilirsiniz.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GymTextMuted
                                    )
                                }
                            }
                        }
                        AiMealUiState.Analyzing -> {
                            item {
                                GymCard(contentPadding = PaddingValues(24.dp)) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = GymRed)
                                        Text("Yemek fotoğrafı analiz ediliyor...", fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "Besin kalemleri ve tahmini porsiyonlar çıkarılıyor.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GymTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                        is AiMealUiState.Error -> {
                            item {
                                GymCard(contentPadding = PaddingValues(16.dp)) {
                                    Text("Analiz Başarısız", style = MaterialTheme.typography.titleMedium, color = GymRed, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(uiState.message, style = MaterialTheme.typography.bodySmall, color = GymTextSecondary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = onAnalyzePhoto,
                                        enabled = previewBitmap != null,
                                        colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        }
                        is AiMealUiState.Review -> {
                            val draft = uiState.draft
                            item {
                                ReviewSummaryCard(
                                    draft = draft,
                                    onTitleChange = onUpdateDraftTitle,
                                    onAddMissing = { showAddMissing = true }
                                )
                            }
                            if (draft.isPhotoUnreliable && draft.items.isEmpty()) {
                                item {
                                    Surface(color = GymRedContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = draft.unreliableReason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            } else {
                                items(draft.items, key = { it.id }) { item ->
                                    AiDetectedFoodCard(
                                        item = item,
                                        onEdit = { editingItem = item },
                                        onDelete = { onRemoveDraftItem(item.id) }
                                    )
                                }
                                item {
                                    GymCard(contentPadding = PaddingValues(16.dp)) {
                                        Text("Beslenme Takibine Kaydet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MealCategory.entries.forEach { cat ->
                                                FilterChip(
                                                    selected = selectedSaveCategory == cat,
                                                    onClick = { selectedSaveCategory = cat },
                                                    label = { Text(cat.shortLabelTr) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = GymRed,
                                                        selectedLabelColor = Color.White
                                                    ),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            enabled = !isSaving && draft.items.isNotEmpty(),
                                            onClick = { onSaveConfirmedMeal(selectedSaveCategory) },
                                            colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("ai_meal_confirm_save_btn")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isSaving) "Kaydediliyor..." else "Onayla ve ${selectedSaveCategory.labelTr} Olarak Kaydet",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = onResetAnalysis,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) { Text("Temizle ve Yeni Fotoğraf Seç") }
                                    }
                                }
                            }
                        }
                    }
                }

                // History Tab
                1 -> {
                    val filtered = remember(history, dateSearchQuery) {
                        val q = dateSearchQuery.trim().lowercase()
                        if (q.isEmpty()) history
                        else history.filter { it.dateKey.contains(q) || it.mealTitle.lowercase().contains(q) }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OutlinedTextField(
                                value = dateSearchQuery,
                                onValueChange = { dateSearchQuery = it },
                                placeholder = { Text("Tarihe veya ada göre ara (ör: 2026-12-20)") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ai_meal_history_search")
                            )
                        }
                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    text = "Henüz kaydedilmiş AI yemek analizi bulunmuyor.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GymTextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { record ->
                                AiMealHistoryCard(
                                    record = record,
                                    onReuse = { reuseTargetRecord = record },
                                    onDelete = { onDeleteHistoryRecord(record) }
                                )
                            }
                        }
                    }
                }

                // Compare Tab
                2 -> {
                    val mealA = history.firstOrNull { it.id == compareAId } ?: history.getOrNull(0)
                    val mealB = history.firstOrNull { it.id == compareBId } ?: history.getOrNull(1)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (history.size < 2) {
                            item {
                                GymCard(contentPadding = PaddingValues(18.dp)) {
                                    Text("Karşılaştırma için en az 2 kayıtlı AI yemek analizi gerekir.", style = MaterialTheme.typography.bodyMedium, color = GymTextSecondary)
                                }
                            }
                        } else {
                            item {
                                Text("1. Öğünü Seç", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    history.forEach { rec ->
                                        FilterChip(
                                            selected = mealA?.id == rec.id,
                                            onClick = { compareAId = rec.id },
                                            label = { Text("${rec.mealTitle} (${rec.dateKey})", maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GymRed, selectedLabelColor = Color.White),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            item {
                                Text("2. Öğünü Seç", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    history.forEach { rec ->
                                        FilterChip(
                                            selected = mealB?.id == rec.id,
                                            onClick = { compareBId = rec.id },
                                            label = { Text("${rec.mealTitle} (${rec.dateKey})", maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GymInfo, selectedLabelColor = Color.Black),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            if (mealA != null && mealB != null) {
                                item {
                                    GymCard(contentPadding = PaddingValues(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = GymRed)
                                            Text("Öğün Besin Karşılaştırması (Tahmini)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        CompareRow("Kalori", "${mealA.totalKcal.roundToInt()} kcal", "${mealB.totalKcal.roundToInt()} kcal")
                                        CompareRow("Protein", "${formatMacroValue(mealA.totalProteinG)} g", "${formatMacroValue(mealB.totalProteinG)} g")
                                        CompareRow("Karbonhidrat", "${formatMacroValue(mealA.totalCarbsG)} g", "${formatMacroValue(mealB.totalCarbsG)} g")
                                        CompareRow("Yağ", "${formatMacroValue(mealA.totalFatG)} g", "${formatMacroValue(mealB.totalFatG)} g")
                                        CompareRow("Lif", "${formatMacroValue(mealA.totalFiberG)} g", "${formatMacroValue(mealB.totalFiberG)} g")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        EditAiMealItemDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = onUpdateDraftItem,
            onDelete = { onRemoveDraftItem(item.id) }
        )
    }

    if (showAddMissing) {
        AddMissingIngredientDialog(
            onDismiss = { showAddMissing = false },
            onAdd = onAddManualItem
        )
    }

    reuseTargetRecord?.let { rec ->
        ReuseMealCategoryDialog(
            mealTitle = rec.mealTitle,
            defaultCategory = rec.categoryEnum,
            onDismiss = { reuseTargetRecord = null },
            onConfirm = { cat -> onReuseHistoryMeal(rec, cat) }
        )
    }
}

@Composable
private fun ReviewSummaryCard(
    draft: AiMealAnalysisDraft,
    onTitleChange: (String) -> Unit,
    onAddMissing: () -> Unit
) {
    GymCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConfidenceBadge(draft.overallConfidence)
            Text(
                text = "TAHMİNİ TOPLAM",
                style = MaterialTheme.typography.labelSmall,
                color = GymTextMuted,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = draft.mealTitle,
            onValueChange = onTitleChange,
            label = { Text("Öğün Başlığı") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TotalChip("Kalori", "${draft.totalKcal.roundToInt()}", GymRed)
            TotalChip("Protein", "${formatMacroValue(draft.totalProteinG)}g", GymSuccess)
            TotalChip("Karb", "${formatMacroValue(draft.totalCarbsG)}g", GymInfo)
            TotalChip("Yağ", "${formatMacroValue(draft.totalFatG)}g", GymWarning)
            TotalChip("Lif", "${formatMacroValue(draft.totalFiberG)}g", Color.White)
        }
        if (draft.transparencyNote.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(draft.transparencyNote, style = MaterialTheme.typography.labelSmall, color = GymTextSecondary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onAddMissing,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_meal_add_missing_btn")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Eksik Malzeme / Sos Ekle")
        }
    }
}

@Composable
private fun AiDetectedFoodCard(
    item: AiMealFoodItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GymCard(
        contentPadding = PaddingValues(14.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ConfidenceBadge(item.confidence)
                }
                Text(
                    text = "~${formatMacroValue(item.estimatedGrams)}g • ~${item.kcal.roundToInt()} kcal • P ${formatMacroValue(item.proteinG)} • K ${formatMacroValue(item.carbsG)} • Y ${formatMacroValue(item.fatG)} • Lif ${formatMacroValue(item.fiberG)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymTextSecondary
                )
                if (item.needsPortionConfirm) {
                    Text("Porsiyonu doğrulamak için dokunun", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymWarning)
                }
                if (item.notes.isNotBlank()) {
                    Text(item.notes, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Düzenle", tint = GymInfo, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = GymTextMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AiMealHistoryCard(
    record: AiMealHistoryRecord,
    onReuse: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val thumbBitmap = remember(record.localPhotoKey, record.hasLocalPhoto) {
        if (!record.hasLocalPhoto || record.localPhotoKey.isBlank()) null
        else MealPhotoHelper.getSavedLocalPhotoFile(context, record.localPhotoKey)?.let { file ->
            runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
        }
    }

    GymCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = record.mealTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(record.mealTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${record.dateKey} • ${record.categoryEnum.labelTr}", style = MaterialTheme.typography.labelSmall, color = GymTextMuted)
                Text(
                    text = "~${record.totalKcal.roundToInt()} kcal • P ${formatMacroValue(record.totalProteinG)}g • K ${formatMacroValue(record.totalCarbsG)}g • Y ${formatMacroValue(record.totalFatG)}g",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = GymTextSecondary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Geçmişten sil", tint = GymTextMuted, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = GymOutline)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConfidenceBadge(record.confidenceEnum)
            OutlinedButton(onClick = onReuse, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Beslenme'ye Ekle", fontSize = 12.sp, color = GymRed)
            }
        }
    }
}

@Composable
private fun ConfidenceBadge(level: AiConfidenceLevel) {
    val (bg, fg) = when (level) {
        AiConfidenceLevel.HIGH -> GymSuccessContainer to GymSuccess
        AiConfidenceLevel.MEDIUM -> GymWarningContainer to GymWarning
        AiConfidenceLevel.LOW -> GymRedContainer to GymRed
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = level.labelTr,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun TotalChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = GymTextMuted)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily), color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompareRow(label: String, a: String, b: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(a, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily), color = GymRed, modifier = Modifier.weight(1f))
        Text(label, style = MaterialTheme.typography.labelMedium, color = GymTextSecondary)
        Text(b, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily), color = GymInfo, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}
