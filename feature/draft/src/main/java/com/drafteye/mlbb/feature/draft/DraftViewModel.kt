package com.drafteye.mlbb.feature.draft

import androidx.lifecycle.ViewModel
import com.drafteye.mlbb.feature.draft.engine.DraftState
import com.drafteye.mlbb.feature.draft.engine.Lane
import com.drafteye.mlbb.feature.draft.engine.Side
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class DraftViewModel @Inject constructor(
    private val sessionManager: DraftSessionManager,
) : ViewModel() {

    val state: StateFlow<DraftUiState> = sessionManager.uiState

    fun setSide(side: Side) = sessionManager.setSide(side)

    fun setRank(rank: com.drafteye.mlbb.feature.draft.engine.RankTier) = sessionManager.setRank(rank)

    fun setLane(lane: Lane) = sessionManager.setLane(lane)

    fun startDraft() = sessionManager.startDraft()

    fun pickHero(heroName: String) = sessionManager.pickHero(heroName)

    fun clearLastSlot() = sessionManager.clearLastSlot()

    fun resetDraft() = sessionManager.resetDraft()
}
