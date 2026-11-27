package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.IslamicGeometricBackground
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NoorColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splash_fade",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "glow_anim")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )
    val arcSweep by infiniteTransition.animateFloat(
        initialValue = 40f,
        targetValue = 290f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "arc_sweep",
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1800L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NoorColors.ObsidianBlack),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_lantern),
            contentDescription = "خلفية نور الدعاء",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.75f),
        )

        IslamicGeometricBackground(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NoorColors.ObsidianBlack.copy(alpha = 0.35f),
                            NoorColors.ObsidianBlack.copy(alpha = 0.55f),
                            NoorColors.ObsidianBlack.copy(alpha = 0.88f),
                        )
                    )
                )
        )

        // Subtle golden glow aura behind emblem
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(260.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NoorColors.GoldPrimary.copy(alpha = glowPulse * 0.35f),
                            Color.Transparent,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 48.dp)
                .alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.img_noor_emblem),
                    contentDescription = "شعار نور الدعاء",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape),
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "نُور الدُّعَاء",
                    fontFamily = AmiriFontFamily,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = NoorColors.GoldLight,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Noor Al-Dua",
                    fontFamily = CairoFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = NoorColors.GoldPrimary,
                    letterSpacing = 1.5.sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "استوديو إنشاء الفيديوهات الدعائية",
                    style = MaterialTheme.typography.bodyLarge,
                    color = NoorColors.IvoryWhite.copy(alpha = 0.9f),
                )
            }

            // Golden loading ring at bottom matching reference
            Canvas(modifier = Modifier.size(44.dp)) {
                drawArc(
                    color = NoorColors.GoldPrimary.copy(alpha = 0.2f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.5.dp.toPx()),
                )
                drawArc(
                    brush = NoorColors.GoldGradientBrush,
                    startAngle = -90f,
                    sweepAngle = arcSweep,
                    useCenter = false,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}
