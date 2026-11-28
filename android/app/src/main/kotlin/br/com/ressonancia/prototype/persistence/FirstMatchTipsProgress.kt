package br.com.ressonancia.prototype.persistence

import kotlinx.serialization.Serializable

/** Presentation progress only; never participates in combat rules or RNG. */
@Serializable
data class FirstMatchTipsProgress(
    val adventureId: String? = null,
    val acknowledged: Set<String> = emptySet(),
    val dismissed: Boolean = false
) {
    fun bindFirstAdventure(id: String) = if (adventureId == null) copy(adventureId = id) else this
    fun isActiveFor(id: String) = !dismissed && adventureId == id
}
