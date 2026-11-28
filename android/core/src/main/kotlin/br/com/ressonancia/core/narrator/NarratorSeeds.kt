package br.com.ressonancia.core.narrator

/**
 * The seed of a journey fight (B7.10): derived from the journey's seed and the slot of the decision, which is the act the engine recorded
 * in [NarratorDecisionRecord.actIndex]; never from the provider and never from a hash of the decision's text. The formula is the one the
 * journey has used since 0.3.0, so every fight keeps its seed (a test compares it with a copy of the old formula). A retry derives its
 * seed from this one ([br.com.ressonancia.core.adventure.AdventureEngine.retrySeedFor]); the classic arc keeps its own.
 */
object NarratorSeeds {
    private const val COMBAT_SALT = 0x4A0E1F2DL
    private const val ACT_STEP = 0x9E3779B1L

    /** The seed of the fight of the act of [record] in the journey of seed [journeySeed]. */
    fun combatSeed(journeySeed: Long, record: NarratorDecisionRecord): Long = combatSeed(journeySeed, record.actIndex)

    /** The same formula by act (0-based). */
    fun combatSeed(journeySeed: Long, actIndex: Int): Long = journeySeed xor (COMBAT_SALT + (actIndex + 1).toLong() * ACT_STEP)
}
