package com.drafteye.mlbb.feature.draft

import com.drafteye.mlbb.core.model.Hero
import com.drafteye.mlbb.feature.draft.engine.DraftState
import com.drafteye.mlbb.feature.draft.engine.Suggestion

sealed interface DraftUiState {
    data object Loading : DraftUiState
    data class Ready(
        val state: DraftState,
        val suggestions: List<Suggestion>,
        val poolReady: Boolean,
        val heroByName: Map<String, Hero>,
        val isScanning: Boolean = false,
    ) : DraftUiState
}
