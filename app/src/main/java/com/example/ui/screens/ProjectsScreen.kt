package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ExportHistoryItem
import com.example.domain.model.ProjectConfig
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorTopBar
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    projects: List<ProjectConfig>,
    exports: List<ExportHistoryItem>,
    onCreateNew: () -> Unit,
    onOpenProject: (ProjectConfig) -> Unit,
    onRenameProject: (id: String, newName: String) -> Unit,
    onDuplicateProject: (id: String) -> Unit,
    onDeleteProject: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current
    val context = LocalContext.current
    var renamingProject by remember { mutableStateOf<ProjectConfig?>(null) }
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        NoorTopBar(
            title = "مشاريعي",
            actions = {
                IconButton(
                    onClick = onCreateNew,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "مشروع جديد", tint = palette.accent)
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
            if (projects.isEmpty() && exports.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "لا توجد مشاريع محفوظة بعد",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "اختر دعاءً وابدأ تصميم أول فيديو روحاني لك",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(18.dp))
                        GoldPrimaryButton(
                            text = "إنشاء مشروع جديد",
                            icon = Icons.Filled.Add,
                            onClick = onCreateNew,
                            modifier = Modifier.width(230.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(projects, key = { it.id }) { proj ->
                        val projExports = exports.count { it.projectId == proj.id }
                        NoorCard(
                            onClick = { onOpenProject(proj) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("project_card_${proj.id}"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accentLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${proj.duaTitle} • ${proj.aspectRatio.label} • ${formatDurationMs(proj.audio.trimEndMs - proj.audio.trimStartMs)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "آخر تعديل: ${dateFmt.format(Date(proj.updatedAt))} • تصديرات: $projExports",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row {
                                    IconButton(
                                        onClick = { renamingProject = proj },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "إعادة تسمية", tint = palette.textSecondary)
                                    }
                                    IconButton(
                                        onClick = { onDuplicateProject(proj.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "تكرار", tint = palette.textSecondary)
                                    }
                                    IconButton(
                                        onClick = { onDeleteProject(proj.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = NoorColors.CrimsonDanger)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.accent,
                                ) {
                                    Text(
                                        text = "فتح في الاستوديو",
                                        color = androidx.compose.ui.graphics.Color(0xFF1A1204),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (exports.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "سجل التصديرات (${exports.size})",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary,
                            )
                        }
                        items(exports, key = { it.id }) { exp ->
                            NoorCard(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(exp.outputUri), "video/mp4")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Filled.Movie, contentDescription = null, tint = palette.accent)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = exp.projectName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                            )
                                            val sizeMb = exp.fileSizeBytes / (1024f * 1024f)
                                            Text(
                                                text = "${exp.qualityLabel} • ${exp.aspectRatioLabel} • ${exp.fps}fps • ${"%.1f".format(sizeMb)} MB",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textSecondary,
                                            )
                                        }
                                    }
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "تشغيل", tint = palette.accentLight)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingProject?.let { proj ->
        var newName by remember { mutableStateOf(proj.name) }
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            containerColor = palette.surface,
            title = { Text("إعادة تسمية المشروع", color = palette.accentLight, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم المشروع") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onRenameProject(proj.id, newName)
                        renamingProject = null
                    },
                ) {
                    Text("حفظ", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingProject = null }) {
                    Text("إلغاء", color = palette.textSecondary)
                }
            },
        )
    }
}
