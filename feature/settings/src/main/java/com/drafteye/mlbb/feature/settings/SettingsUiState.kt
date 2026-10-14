package com.drafteye.mlbb.feature.settings

import com.drafteye.mlbb.core.model.RankLevel

data class SettingsUiState(
    val dataPeriodDays: Int = 7,
    val rankLevel: RankLevel = RankLevel.ALL,
    val resyncState: ResyncState = ResyncState.Idle,
    val cacheState: CacheState = CacheState.Idle,
    val exportState: ExportState = ExportState.Idle,
    val buildIndexState: BuildIndexState = BuildIndexState.Idle,
    val hashIndexSize: Int = 0,
    val hashIndexBuiltAt: Long = 0L,
    val overlayPermissionGranted: Boolean = false,
    val appVersion: String = "",
)

sealed interface ResyncState {
    data object Idle : ResyncState
    data object InProgress : ResyncState
    data object Done : ResyncState
    data class Failed(val message: String) : ResyncState
}

sealed interface CacheState {
    data object Idle : CacheState
    data object Clearing : CacheState
    data object Done : CacheState
    data class Failed(val message: String) : CacheState
}

sealed interface ExportState {
    data object Idle : ExportState
    data object Running : ExportState
    data class Done(val path: String) : ExportState
    data class Failed(val message: String) : ExportState
}

sealed interface BuildIndexState {
    data object Idle : BuildIndexState
    data class InProgress(val current: Int, val total: Int) : BuildIndexState
    data class Done(val heroCount: Int, val durationMs: Long) : BuildIndexState
    data class Failed(val message: String) : BuildIndexState
}
