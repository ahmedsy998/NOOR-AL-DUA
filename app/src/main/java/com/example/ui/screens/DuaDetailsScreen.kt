package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.DuaItem
import com.example.domain.model.OnlineAudioRecording
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.NoorTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNoorPalette
import com.example.ui.theme.NoorColors

@Composable
fun DuaDetailsScreen(
    dua: DuaItem,
    availableRecordings: List<OnlineAudioRecording>,
    featuredRecording: OnlineAudioRecording?,
    isPreviewPlaying: Boolean,
    onToggleFavorite: () -> Unit,
    onPreviewRecording: (OnlineAudioRecording) -> Unit,
    onUseThisDua: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalNoorPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        NoorTopBar(
            title = "تفاصيل الدعاء",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Main Islamic Arch Dua Card matching reference image
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(24.dp)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header arch artwork
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bg_islamic_arch),
                            contentDescription = dua.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            palette.surface.copy(alpha = 0.8f),
                                            palette.surface,
                                        )
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NoorColors.ObsidianBlack.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = dua.category.arabicTitle,
                                    color = palette.accentLight,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NoorColors.ObsidianBlack.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, palette.border),
                            ) {
                                Text(
                                    text = dua.sourceType.arabicLabel,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    // Title + Long Dua Text + Source
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = dua.title,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                            ),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = dua.text,
                            fontFamily = AmiriFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 44.sp,
                            color = NoorColors.IvoryWhite,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "المصدر: ${dua.source}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // Audio Availability + Favorite Row matching reference
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(52.dp)
                            .testTag("dua_details_favorite"),
                    ) {
                        Icon(
                            imageVector = if (dua.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "إضافة إلى المفضلة",
                            tint = if (dua.isFavorite) palette.accent else palette.textSecondary,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (featuredRecording != null) palette.accent else palette.textSecondary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (featuredRecording != null) {
                                        "تلاوة متاحة: ${featuredRecording.reciterName}"
                                    } else {
                                        "نص دعاء جاهز للتصميم"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = if (availableRecordings.isNotEmpty()) {
                                        "${availableRecordings.size} مقرئ متاح في المكتبة السحابية"
                                    } else {
                                        "يمكنك اختيار القارئ في الخطوة التالية"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            }
                        }

                        if (featuredRecording != null) {
                            IconButton(
                                onClick = { onPreviewRecording(featuredRecording) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "معاينة التلاوة",
                                    tint = palette.accent,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Primary CTA matching reference
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            GoldPrimaryButton(
                text = "استخدام هذا الدعاء",
                icon = Icons.Filled.Check,
                onClick = onUseThisDua,
                testTag = "use_this_dua_button",
            )
        }
    }
}
