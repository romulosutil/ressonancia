package br.com.ressonancia.prototype.economy

import br.com.ressonancia.core.collection.CollectionEntitlements
import br.com.ressonancia.core.collection.EntitlementSource
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.shop.WorldGrant

/**
 * Who has Voltéria (B4.2): the profile that finished the Presente's journey once (its ending key
 * [AchievementCatalogue.volteriaUnlockKey] redeemed), or anyone with "Regras de teste" on. Without it, nothing of Voltéria shows, not even
 * "Isto muda Voltéria" (rule 7 of eras-e-economia §3.3: an echo pointing at an era the person does not have never appears). The engine
 * never knows the profile: the screens ask here.
 *
 * B6.4 (Etapa 6): a resposta é o [WorldGrant] de Voltéria no [CollectionEntitlements] do perfil, cuja fonte hoje é
 * [EntitlementSource.PILOT]: derivada da mesma regra acima, nunca gravada, e válida enquanto o mundo não está à venda. Nenhuma cobrança
 * nesta versão; quem tem acesso não muda.
 */
object VolteriaAccess {
    /** O direito de mundo de Voltéria. */
    val grant: WorldGrant = WorldGrant(EraCatalogue.FUTURO_VOLTERIA)

    fun isUnlocked(collection: PlayerCollection, playtestRulesEnabled: Boolean): Boolean =
        sourceOf(collection, playtestRulesEnabled) != null

    /** De onde vem o acesso deste perfil a Voltéria ([EntitlementSource.PILOT] nesta versão), ou null sem acesso. */
    fun sourceOf(collection: PlayerCollection, playtestRulesEnabled: Boolean): EntitlementSource? =
        CollectionEntitlements(collection, playtestRulesEnabled).sourceOf(grant)
}
