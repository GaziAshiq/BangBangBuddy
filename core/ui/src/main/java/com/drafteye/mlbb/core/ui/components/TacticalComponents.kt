package com.drafteye.mlbb.core.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
import com.drafteye.mlbb.core.ui.theme.CyberCrimsonDark
import com.drafteye.mlbb.core.ui.theme.CyberCyan
import com.drafteye.mlbb.core.ui.theme.CyberCyanContainer
import com.drafteye.mlbb.core.ui.theme.CyberCyanDark
import com.drafteye.mlbb.core.ui.theme.CyberEmerald
import com.drafteye.mlbb.core.ui.theme.CyberGold
import com.drafteye.mlbb.core.ui.theme.CyberNeonTrace
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceHigh
import com.drafteye.mlbb.core.ui.theme.CyberSurfaceLow
import com.drafteye.mlbb.core.ui.theme.CyberTextMuted
import com.drafteye.mlbb.core.ui.theme.CyberTextPrimary

/**
 * Top Telemetry Banner matching Stitch Screen 1 & Screen 3.
 */
@Composable
fun TacticalTelemetryBanner(
    title: String = "AUTO-DETECTION PIPELINE: ACTIVE",
    subtitle: String = "com.mobile.legends • 120ms cycle",
    rightTag: String = "Zero Input (Anti-Cheat Safe)",
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "telemetry_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CyberSurfaceLow),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CyberNeonTrace),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberSurfaceHigh)
                        .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CyberCyan)
                            .alpha(pulseAlpha),
                    )
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = CyberCyan,
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(CyberCyan),
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = rightTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberEmerald,
                )
                Text(
                    text = "Sync: 99.8%",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextMuted,
                )
            }
        }
    }
}

/**
 * Dual-segmented lane delta meter (e.g., 68% favor Ally vs 32% enemy).
 */
@Composable
fun DualAdvantageMeter(
    allyRatio: Float,
    allyLabel: String,
    enemyLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PROJECTED LANE DELTA",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
                color = CyberTextPrimary,
            )
            Text(
                text = "${(allyRatio * 100).toInt()}% Favor Ally",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = CyberCyan,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(CyberSurfaceHigh),
        ) {
            Row(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(allyRatio.coerceIn(0.05f, 0.95f))
                        .background(CyberCyan),
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight((1f - allyRatio).coerceIn(0.05f, 0.95f))
                        .background(CyberCrimson),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = allyLabel,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextMuted,
            )
            Text(
                text = enemyLabel,
                style = MaterialTheme.typography.bodySmall,
                color = CyberTextMuted,
            )
        }
    }
}

/**
 * Cyberpunk styled card container with glowing borders.
 */
@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberNeonTrace,
    backgroundColor: Color = CyberSurfaceLow,
    cornerRadius: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

/**
 * Tactical badge chip with military esports styling.
 */
@Composable
fun TacticalBadge(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = CyberCyan,
    bgColor: Color = CyberCyanDark.copy(alpha = 0.4f),
    borderColor: Color = textColor.copy(alpha = 0.5f),
) {
    Surface(
        modifier = modifier,
        color = bgColor,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = text.uppercase(),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
            ),
            color = textColor,
        )
    }
}
