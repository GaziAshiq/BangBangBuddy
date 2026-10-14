package com.drafteye.mlbb.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.drafteye.mlbb.core.model.RankLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog state
    var pendingPeriodChange by remember { mutableStateOf<Int?>(null) }
    var pendingRankChange by remember { mutableStateOf<RankLevel?>(null) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    // Refresh overlay permission when returning from system settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.checkOverlayPermission()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Snackbar effects
    LaunchedEffect(state.resyncState) {
        when (val rs = state.resyncState) {
            ResyncState.Done -> {
                snackbarHostState.showSnackbar("Hero data refreshed")
                viewModel.dismissResyncResult()
            }
            is ResyncState.Failed -> {
                snackbarHostState.showSnackbar("Resync failed: ${rs.message}")
                viewModel.dismissResyncResult()
            }
            else -> {}
        }
    }
    LaunchedEffect(state.cacheState) {
        when (val cs = state.cacheState) {
            CacheState.Done -> {
                snackbarHostState.showSnackbar("Caches cleared and data refreshed")
                viewModel.dismissCacheResult()
            }
            is CacheState.Failed -> {
                snackbarHostState.showSnackbar("Clear caches failed: ${cs.message}")
                viewModel.dismissCacheResult()
            }
            else -> {}
        }
    }
    LaunchedEffect(state.exportState) {
        when (val es = state.exportState) {
            is ExportState.Done -> {
                snackbarHostState.showSnackbar("Exported to ${es.path}")
                viewModel.dismissExportResult()
            }
            is ExportState.Failed -> {
                snackbarHostState.showSnackbar("Export failed: ${es.message}")
                viewModel.dismissExportResult()
            }
            else -> {}
        }
    }
    LaunchedEffect(state.buildIndexState) {
        when (val bs = state.buildIndexState) {
            is BuildIndexState.Done -> {
                val secs = "%.1f".format(bs.durationMs / 1000.0)
                snackbarHostState.showSnackbar("Index built (${bs.heroCount} heroes, ${secs}s)")
                viewModel.dismissBuildIndexResult()
            }
            is BuildIndexState.Failed -> {
                snackbarHostState.showSnackbar("Index build failed: ${bs.message}")
                viewModel.dismissBuildIndexResult()
            }
            else -> {}
        }
    }

    // Confirmation dialogs
    pendingPeriodChange?.let { days ->
        ConfirmationDialog(
            title = "Change data period",
            message = "This clears the hero cache and re-downloads. Continue?",
            onConfirm = {
                viewModel.setDataPeriodDays(days)
                pendingPeriodChange = null
            },
            onDismiss = { pendingPeriodChange = null },
        )
    }
    pendingRankChange?.let { rank ->
        ConfirmationDialog(
            title = "Change rank level",
            message = "This clears the hero cache and re-downloads. Continue?",
            onConfirm = {
                viewModel.setRankLevel(rank)
                pendingRankChange = null
            },
            onDismiss = { pendingRankChange = null },
        )
    }
    if (showClearCacheConfirm) {
        ConfirmationDialog(
            title = "Clear all caches",
            message = "This removes all cached hero data, images, and counters, then re-downloads everything. Continue?",
            onConfirm = {
                viewModel.clearCaches()
                showClearCacheConfirm = false
            },
            onDismiss = { showClearCacheConfirm = false },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── Meta Data ───────────────────────────────────────────────
            SectionHeader("Meta Data")

            PeriodDropdown(
                current = state.dataPeriodDays,
                enabled = state.resyncState !is ResyncState.InProgress,
                onSelect = { pendingPeriodChange = it },
            )

            RankDropdown(
                current = state.rankLevel,
                enabled = state.resyncState !is ResyncState.InProgress,
                onSelect = { pendingRankChange = it },
            )

            if (state.resyncState is ResyncState.InProgress) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Syncing hero data…", style = MaterialTheme.typography.bodySmall)
                }
            }

            // ── Cache ───────────────────────────────────────────────────
            SectionHeader("Cache")

            OutlinedButton(
                onClick = { showClearCacheConfirm = true },
                enabled = state.cacheState !is CacheState.Clearing,
            ) {
                if (state.cacheState is CacheState.Clearing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Clear all caches")
                }
            }

            if (BuildConfig.DEBUG) {
                OutlinedButton(
                    onClick = { viewModel.exportMissingRoles() },
                    enabled = state.exportState !is ExportState.Running,
                ) { Text("Export missing roles") }

                Spacer(Modifier.height(8.dp))

                val indexSubtitle = buildString {
                    append("Index size: ${state.hashIndexSize}")
                    if (state.hashIndexBuiltAt > 0L) {
                        val fmt = java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.US)
                        append("  •  Last built: ${fmt.format(java.util.Date(state.hashIndexBuiltAt))}")
                    }
                }
                Text(indexSubtitle, style = MaterialTheme.typography.bodySmall)

                OutlinedButton(
                    onClick = { viewModel.rebuildHashIndex() },
                    enabled = state.buildIndexState !is BuildIndexState.InProgress,
                ) { Text("Rebuild portrait hash index") }

                val bs = state.buildIndexState
                if (bs is BuildIndexState.InProgress && bs.total > 0) {
                    LinearProgressIndicator(
                        progress = { bs.current.toFloat() / bs.total },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Building… ${bs.current}/${bs.total}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.exportHashIndex() },
                    enabled = state.exportState !is ExportState.Running && state.hashIndexSize > 0,
                ) { Text("Export hash index") }
            }

            // ── Overlay ─────────────────────────────────────────────────
            SectionHeader("Overlay")

            Text(
                "Overlay: idle",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val context = LocalContext.current
            OutlinedButton(onClick = { handleOverlayClick(context, state.overlayPermissionGranted) }) {
                Text("Open floating overlay")
            }

            OutlinedButton(onClick = {}, enabled = false) {
                Text("Calibrate layout")
            }
            Text(
                "Available after Phase 9",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // ── About ───────────────────────────────────────────────────
            SectionHeader("About")

            Text(
                "Version ${state.appVersion}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "DraftEye MLBB — built for Mobile Legends drafts.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Not affiliated with Moonton. Hero stats © their owners.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

// ── Private helper composables ──────────────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
    )
}

@Composable
private fun ConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Continue") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDropdown(
    current: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val options = listOf(1, 3, 7, 15, 30)
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(
            value = periodLabel(current),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text("Data period") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { days ->
                DropdownMenuItem(
                    text = { Text(periodLabel(days)) },
                    onClick = {
                        expanded = false
                        if (days != current) onSelect(days)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankDropdown(
    current: RankLevel,
    enabled: Boolean,
    onSelect: (RankLevel) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(
            value = current.label,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text("Rank level") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RankLevel.entries.forEach { rank ->
                DropdownMenuItem(
                    text = { Text(rank.label) },
                    onClick = {
                        expanded = false
                        if (rank != current) onSelect(rank)
                    },
                )
            }
        }
    }
}

private fun periodLabel(days: Int): String = if (days == 1) "1 day" else "$days days"

private fun handleOverlayClick(context: Context, permissionGranted: Boolean) {
    if (!permissionGranted) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
    } else {
        Toast.makeText(context, "Overlay coming in Phase 8", Toast.LENGTH_SHORT).show()
    }
}
