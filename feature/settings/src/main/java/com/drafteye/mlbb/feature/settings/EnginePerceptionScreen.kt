package com.drafteye.mlbb.feature.settings

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Close
import com.drafteye.mlbb.feature.overlay.DraftOverlayService
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drafteye.mlbb.core.ui.components.CyberCard
import com.drafteye.mlbb.core.ui.components.TacticalBadge
import com.drafteye.mlbb.core.ui.components.TacticalTelemetryBanner
import com.drafteye.mlbb.core.ui.theme.CyberBackground
import com.drafteye.mlbb.core.ui.theme.CyberCrimson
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
 * Screen 3: Auto-Engine Perception & Diagnostics (from Stitch 7b19118ef2164c58bbbbe9090a3cf5f9)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnginePerceptionScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var autoKillTimeout by remember { mutableStateOf(true) }
    var autoExpandHud by remember { mutableStateOf(true) }
    var vibrateOnThreat by remember { mutableStateOf(true) }
    var quickActionBar by remember { mutableStateOf(true) }
    var loadingItemization by remember { mutableStateOf(true) }

    val scanPulse = rememberInfiniteTransition(label = "scan_pulse")
    val laserAlpha by scanPulse.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "laser_alpha",
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AUTO ENGINE",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                            ),
                            color = CyberTextPrimary,
                        )
                        Text(
                            text = "PERCEPTION & ZERO-OVERHEAD LIFECYCLE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = CyberCyan,
                        )
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier.padding(end = 12.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = CyberCyanContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyberCyan))
                            Text(
                                text = "STREAMING",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                ),
                                color = CyberCyan,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberBackground),
            )
        },
        containerColor = CyberBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Screen-Space Perception Engine Card
            CyberCard(borderColor = CyberNeonTrace) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Speed, contentDescription = null, tint = CyberCyan)
                            Text(
                                text = "SCREEN-SPACE PERCEPTION ENGINE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = CyberCyan,
                            )
                        }
                        TacticalBadge("STREAMING", textColor = CyberCyan)
                    }

                    Text(
                        text = "MediaProjection On-Device Tensor Vision",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )

                    Text(
                        text = "Continuous screen-buffer parsing using hardware-accelerated local pHash & neural pipelines with dynamic throttled refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )

                    // Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricBox(
                            modifier = Modifier.weight(1f),
                            label = "SAMPLE RATE",
                            value = "2.0 Hz",
                            subtext = "Auto-throttled",
                            color = CyberCyan,
                        )
                        MetricBox(
                            modifier = Modifier.weight(1f),
                            label = "INFERENCE",
                            value = "42 ms",
                            subtext = "Zero IPC drift",
                            color = CyberEmerald,
                        )
                        MetricBox(
                            modifier = Modifier.weight(1f),
                            label = "BATTERY LOAD",
                            value = "~1.8 %/hr",
                            subtext = "Ultra-lean",
                            color = CyberGold,
                        )
                    }

                    // Anti-Cheat Safety Badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberSurfaceHigh)
                            .border(1.dp, CyberEmerald.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Security, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "ANTI-CHEAT SAFETY COMPLIANCE: 100% NON-INVASIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberEmerald,
                            )
                            Text(
                                text = "Zero memory access, no code injection, no accessibility auto-clicks. Passive pixel reading only.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = CyberTextMuted,
                            )
                        }
                    }
                }
            }

            // In-Game Tactical HUD Overlay Controller
            CyberCard(borderColor = CyberCyan) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Layers, contentDescription = null, tint = CyberCyan)
                            Text(
                                text = "IN-GAME TACTICAL HUD",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = CyberCyan,
                            )
                        }
                        TacticalBadge("ZERO-BAN COMPLIANT", textColor = CyberEmerald)
                    }

                    Text(
                        text = "Non-Invasive Floating Co-Pilot",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CyberTextPrimary,
                    )

                    Text(
                        text = "Renders real-time counter picks and lane advice directly over MLBB using native Android WindowManager overlays. Draggable edge pill collapses with 0ms lag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextMuted,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (Settings.canDrawOverlays(context)) {
                                    DraftOverlayService.start(context)
                                } else {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberCyanDark,
                            ),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("LAUNCH HUD", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { DraftOverlayService.stop(context) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.5f)),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = null, tint = CyberCrimson, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("DISMISS", color = CyberCrimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Screen Perception Reticle Preview Card
            CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = CyberCyan)
                            Text(
                                text = "SCREEN PERCEPTION RETICLE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberTextPrimary,
                            )
                        }
                        TacticalBadge("RE-SCAN", textColor = CyberCyan)
                    }

                    // Mock Reticle Display Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBackground)
                            .border(1.dp, CyberCyan.copy(alpha = laserAlpha), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TacticalBadge("10/10 SLOTS TRACKED", textColor = CyberCyan)
                                TacticalBadge("FRAME 60FPS : BUFFER 1080P", textColor = CyberTextMuted)
                            }
                            Text(
                                text = "[ TARGETING RETICLE ACTIVE ]",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                ),
                                color = CyberCyan.copy(alpha = laserAlpha),
                            )
                            Text(
                                text = "Esmeralda • Ling • Wanwan • Baxia • Mathilda",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextMuted,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = CyberGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = "LANE AUTO-INFERENCE: Detected EXP Lane",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberGold,
                            )
                        }
                        TacticalBadge("LOCKED", textColor = CyberEmerald)
                    }
                }
            }

            // Zero-Overhead Lifecycle Policy
            CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = CyberCyan)
                            Text(
                                text = "LIFECYCLE POLICY",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberTextPrimary,
                            )
                        }
                        TacticalBadge("< 0.5% CPU", textColor = CyberEmerald)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberSurfaceHigh)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Zero-Overhead Idle State",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = CyberTextPrimary,
                            )
                            Text(
                                text = "Capture loop completely terminates when match loading starts. Guarantees 0% CPU and 0 MB/s buffer consumption during combat.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberTextMuted,
                            )
                        }
                        TacticalBadge("TOTAL DORMANCY", textColor = CyberCyan)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Draft Auto-Kill Timeout", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberTextPrimary)
                            Text("Force kill pipeline if idle in draft > 90s", style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
                        }
                        Switch(
                            checked = autoKillTimeout,
                            onCheckedChange = { autoKillTimeout = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CyberBackground,
                                checkedTrackColor = CyberCyan,
                            ),
                        )
                    }
                }
            }

            // Automated Trigger Policies
            CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "AUTOMATED TRIGGER POLICIES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = CyberCyan,
                    )

                    TriggerSwitchRow(
                        title = "Auto-Expand HUD on Draft Lock",
                        subtitle = "Pops counter matrix overlay the instant phase starts",
                        checked = autoExpandHud,
                        onCheckedChange = { autoExpandHud = it },
                    )

                    TriggerSwitchRow(
                        title = "Vibrate on Hard Threat Alert",
                        subtitle = "Haptic pulse when enemy locks your designated counter",
                        checked = vibrateOnThreat,
                        onCheckedChange = { vibrateOnThreat = it },
                    )

                    TriggerSwitchRow(
                        title = "Quick Tactical Action Bar",
                        subtitle = "Persistent shade buttons: Scan / Swap Lane / Dismiss",
                        checked = quickActionBar,
                        onCheckedChange = { quickActionBar = it },
                    )

                    TriggerSwitchRow(
                        title = "Loading Screen Itemization",
                        subtitle = "Suggest counter gear prior to initial fountain spawn",
                        checked = loadingItemization,
                        onCheckedChange = { loadingItemization = it },
                    )
                }
            }

            // Edge Classifier & Diagnostics
            CyberCard(borderColor = CyberNeonTrace.copy(alpha = 0.3f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Outlined.Memory, contentDescription = null, tint = CyberCyan)
                            Text(
                                text = "EDGE CLASSIFIER & DIAGNOSTICS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CyberTextPrimary,
                            )
                        }
                        TacticalBadge("LOCAL NPU", textColor = CyberCyan)
                    }

                    DiagnosticDetailRow("Perception Model", "MobileNetV3-MLBB-v4.2 (2.4 MB)")
                    DiagnosticDetailRow("Fallback Pipeline", "64-bit pHash (On-Device Local)")
                    DiagnosticDetailRow("Indexed Portrait Hashes", "${ui.hashIndexSize} heroes cached")

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = { viewModel.rebuildHashIndex() },
                        enabled = ui.buildIndexState !is BuildIndexState.InProgress,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberCyan,
                            contentColor = CyberCyanDark,
                        ),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        if (ui.buildIndexState is BuildIndexState.InProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = CyberCyanDark,
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("CALIBRATING SENSORS...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("FORCE SENSOR RE-CALIBRATION", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.clearCaches() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyberCrimson.copy(alpha = 0.5f)),
                    ) {
                        Text("CLEAR DATA & IMAGE CACHES", color = CyberCrimson, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    subtext: String,
    color: Color,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CyberSurfaceHigh)
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = CyberTextMuted,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
            color = CyberTextMuted,
        )
    }
}

@Composable
private fun TriggerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = CyberTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBackground,
                checkedTrackColor = CyberCyan,
            ),
        )
    }
}

@Composable
private fun DiagnosticDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CyberTextMuted)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = CyberTextPrimary)
    }
}
