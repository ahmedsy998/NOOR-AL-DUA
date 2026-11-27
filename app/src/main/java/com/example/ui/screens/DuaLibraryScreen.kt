package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaItem
import com.example.domain.model.DuaSourceType
import com.example.domain.model.OnlineAudioRecording
import com.example.media.FrameRenderer
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors

private enum class LibraryFilterTab(val label: String) {
    CATEGORIES("التصنيفات"),
    FAVORITES("المفضلة"),
    RECENT("المستخدمة مؤخراً"),
    CUSTOM("أدعيتي"),
}

@Composable
fun DuaLibraryScreen(
    allDuas: List<DuaItem>,
    recentDuas: List<DuaItem>,
    allRecordings: List<OnlineAudioRecording>,
    initialCategoryId: String?,
    isRefreshingCatalog: Boolean,
    catalogError: String?,
    onRefreshCatalog: () -> Unit,
    onDownloadCategory: (String) -> Unit,
    onSelectDua: (DuaItem) -> Unit,
    onToggleFavorite: (DuaItem) -> Unit,
    onSaveCustomDua: (existingId: String?, title: String, text: String, categoryId: String, source: String, sourceType: DuaSourceType) -> Unit,
    onDeleteCustomDua: (String) -> Unit,
    onImportTxt: (Uri, String) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf(initialCategoryId) }
    var activeFilter by rememberSaveable { mutableStateOf(LibraryFilterTab.CATEGORIES) }
    var editingDua by remember { mutableStateOf<DuaItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (selectedCategoryId != null) {
        BackHandler { selectedCategoryId = null }
    }

    val txtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportTxt(uri, selectedCategoryId ?: DuaCategory.MISCELLANEOUS.id)
        }
    }

    val filteredDuas = remember(allDuas, recentDuas, searchQuery, selectedCategoryId, activeFilter) {
        val base = when {
            searchQuery.isNotBlank() -> allDuas
            selectedCategoryId != null -> allDuas.filter { it.categoryId == selectedCategoryId }
            activeFilter == LibraryFilterTab.FAVORITES -> allDuas.filter { it.isFavorite }
            activeFilter == LibraryFilterTab.RECENT -> recentDuas
            activeFilter == LibraryFilterTab.CUSTOM -> allDuas.filter { it.isCustom }
            else -> allDuas
        }
        if (searchQuery.isBlank()) base
        else base.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.text.contains(searchQuery, ignoreCase = true) ||
                it.source.contains(searchQuery, ignoreCase = true)
        }
    }

    val recCountsByDua = remember(allRecordings) {
        allRecordings.groupingBy { it.duaId }.eachCount()
    }
    val recCountsByCategory = remember(allRecordings) {
        allRecordings.groupingBy { it.duaCategoryId }.eachCount()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        NoorTopBar(
            title = selectedCategoryId?.let { DuaCategory.fromId(it).arabicTitle } ?: "مكتبة الأدعية",
            onBack = if (selectedCategoryId != null) {
                { selectedCategoryId = null }
            } else {
                onBack
            },
            actions = {
                if (isRefreshingCatalog) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .size(20.dp),
                    )
                } else {
                    IconButton(
                        onClick = onRefreshCatalog,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_catalog_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "تحديث المكتبة السحابية",
                            tint = palette.accent,
                        )
                    }
                }
                IconButton(
                    onClick = { txtLauncher.launch(arrayOf("text/plain")) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("import_txt_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = "استيراد ملف TXT",
                        tint = palette.accent,
                    )
                }
                IconButton(
                    onClick = {
                        editingDua = null
                        showCreateDialog = true
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_custom_dua_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "إضافة دعاء مخصص",
                        tint = palette.accent,
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
        ) {
            // Search Bar matching reference
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "ابحث عن دعاء ...",
                        color = palette.textSecondary.copy(alpha = 0.7f),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = palette.accent,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.surface,
                    unfocusedContainerColor = palette.surface,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dua_search_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedCategoryId == null && searchQuery.isBlank()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(LibraryFilterTab.entries) { tab ->
                        val selected = activeFilter == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = tab },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = Color(0xFF1A1204),
                                containerColor = palette.surface,
                                labelColor = palette.textSecondary,
                            ),
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (catalogError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NoorColors.CrimsonDanger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NoorColors.CrimsonDanger.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = catalogError,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onRefreshCatalog) {
                            Text("إعادة المحاولة", color = palette.accentLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (selectedCategoryId != null) {
                val catRecCount = recCountsByCategory[selectedCategoryId] ?: 0
                if (catRecCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$catRecCount تلاوة سحابية متاحة في هذا التصنيف",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { selectedCategoryId?.let(onDownloadCategory) },
                                modifier = Modifier.testTag("download_category_audio_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("تنزيل الكل", color = palette.accentLight, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (selectedCategoryId == null && searchQuery.isBlank() && activeFilter == LibraryFilterTab.CATEGORIES) {
                // 21 Category Cards
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(DuaCategory.entries, key = { it.id }) { cat ->
                        val count = allDuas.count { it.categoryId == cat.id }
                        val recCount = recCountsByCategory[cat.id] ?: 0
                        CategoryBannerCard(
                            category = cat,
                            count = count,
                            recordingCount = recCount,
                            onClick = { selectedCategoryId = cat.id },
                        )
                    }
                }
            } else {
                // Filtered Dua list
                if (filteredDuas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "لا توجد أدعية مطابقة حالياً",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textSecondary,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GoldPrimaryButton(
                                text = "إضافة دعاء مخصص",
                                icon = Icons.Filled.Add,
                                onClick = {
                                    editingDua = null
                                    showCreateDialog = true
                                },
                                modifier = Modifier.width(220.dp),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredDuas, key = { it.id }) { dua ->
                            DuaListItemCard(
                                dua = dua,
                                availableRecordingCount = recCountsByDua[dua.id] ?: 0,
                                onClick = { onSelectDua(dua) },
                                onToggleFavorite = { onToggleFavorite(dua) },
                                onEdit = if (dua.isCustom) {
                                    {
                                        editingDua = dua
                                        showCreateDialog = true
                                    }
                                } else null,
                                onDelete = if (dua.isCustom) {
                                    { onDeleteCustomDua(dua.id) }
                                } else null,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CustomDuaDialog(
            initial = editingDua,
            defaultCategoryId = selectedCategoryId ?: DuaCategory.MISCELLANEOUS.id,
            onDismiss = { showCreateDialog = false },
            onSave = { title, text, catId, source, sourceType ->
                onSaveCustomDua(editingDua?.id, title, text, catId, source, sourceType)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CategoryBannerCard(
    category: DuaCategory,
    count: Int,
    recordingCount: Int,
    onClick: () -> Unit,
) {
    val palette = LocalNoorPalette.current
    val drawableId = FrameRenderer.drawableResForKey(category.previewDrawableKey)
        ?: R.drawable.img_bg_sunrise_nature

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_card_${category.id}"),
    ) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .fillMaxSize(),
            ) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = category.arabicTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, palette.surface)
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = category.arabicTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (recordingCount > 0) "($count دعاء • $recordingCount تلاوة)" else "($count دعاء)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.accentLight,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.padding(end = 14.dp),
            )
        }
    }
}

@Composable
private fun DuaListItemCard(
    dua: DuaItem,
    availableRecordingCount: Int,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val palette = LocalNoorPalette.current
    NoorCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dua_card_${dua.id}"),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dua.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.accentLight,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Text(
                            text = dua.sourceType.arabicLabel,
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (availableRecordingCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = palette.accentLight,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$availableRecordingCount تلاوة",
                                    fontSize = 11.sp,
                                    color = palette.accentLight,
                                )
                            }
                        }
                    }
                    if (dua.isCustom) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.accent.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = "مخصص",
                                fontSize = 11.sp,
                                color = palette.accentLight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Edit, contentDescription = "تعديل", tint = palette.textSecondary)
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = NoorColors.CrimsonDanger)
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (dua.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "مفضلة",
                        tint = if (dua.isFavorite) palette.accent else palette.textSecondary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = dua.text,
            fontFamily = AmiriFontFamily,
            fontSize = 18.sp,
            lineHeight = 30.sp,
            color = palette.textPrimary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "المصدر: ${dua.source}",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
        )
    }
}

@Composable
private fun CustomDuaDialog(
    initial: DuaItem?,
    defaultCategoryId: String,
    onDismiss: () -> Unit,
    onSave: (title: String, text: String, categoryId: String, source: String, sourceType: DuaSourceType) -> Unit,
) {
    val palette = LocalNoorPalette.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var text by remember { mutableStateOf(initial?.text ?: "") }
    var source by remember { mutableStateOf(initial?.source ?: "دعاء شخصي مخصص") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: defaultCategoryId) }
    var sourceType by remember {
        mutableStateOf(initial?.sourceType ?: DuaSourceType.GENERAL)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = if (initial == null) "إضافة دعاء جديد" else "تعديل الدعاء",
                color = palette.accentLight,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الدعاء") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("نص الدعاء") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it },
                    label = { Text("المصدر أو المرجع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("نوع المصدر:", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DuaSourceType.entries) { type ->
                        FilterChip(
                            selected = sourceType == type,
                            onClick = { sourceType = type },
                            label = { Text(type.arabicLabel, fontSize = 12.sp) },
                        )
                    }
                }
                Text("التصنيف:", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DuaCategory.entries) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.arabicTitle, fontSize = 12.sp) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && text.isNotBlank(),
                onClick = { onSave(title, text, categoryId, source, sourceType) },
            ) {
                Text("حفظ", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = palette.textSecondary)
            }
        },
    )
}
