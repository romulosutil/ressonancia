package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.CombatPhase
import org.junit.Assert.*
import org.junit.Test

class BattlePlaybackAutoAdvanceTest {
    @Test fun autoAdvancesOnlyNormalTurnsWhenEnabled() {
        assertTrue(shouldAutoAdvancePlayback(CombatPhase.PLANNING, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.PLANNING, autoAdvanceNormalTurns = false))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.VICTORY, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.DEFEAT, autoAdvanceNormalTurns = true))
        assertFalse(shouldAutoAdvancePlayback(CombatPhase.AWAITING_EXCESS_DISCARD, autoAdvanceNormalTurns = true))
    }
}
