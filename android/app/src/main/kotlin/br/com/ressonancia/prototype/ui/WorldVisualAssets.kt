package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.SiteCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.R

/** Offline art and labels supplied by the world, independent of component geometry. */
interface WorldVisualAssets {
    val cardFrameRes: Int
    val cardFrameRimRes: Int? get() = null
    val slatePanelRes: Int
    val parchmentPanelRes: Int
    val primaryButtonRes: Int
    val homeBackgroundRes: Int
    fun heroPortraitRes(hero: HeroId): Int
    fun heroPortraitCrop(hero: HeroId, avatar: Boolean = false): ArtCrop? = null
    /**
     * Ilustração da carta. [rank] null = arte base (Coleção, montagem de baralho, cenas: nível desconhecido). Com nível (0.7.0 E1),
     * a arte própria daquele nível quando existe; senão, a base.
     */
    fun cardArtRes(abilityId: CardAbilityId, rank: CardRank? = null): Int
    /** Verdadeiro quando a carta tem ao menos uma arte de nível própria (0.7.0 E1). */
    fun hasTierArt(abilityId: CardAbilityId): Boolean = false
    fun cardArtCrop(abilityId: CardAbilityId): ArtCrop? = null
    fun isProvisionalArt(abilityId: CardAbilityId): Boolean
    fun enemyPortraitRes(kind: EnemyKind): Int
    fun enemySpriteRes(kind: EnemyKind): Int
    /** Visual sheet of an enemy (poses with their ember masks, framing, personality): the one place where the stage learns about a kind (0.4.0). */
    fun enemyVisualSpec(kind: EnemyKind): EnemyVisualSpec = EnemyVisualRegistry.of(kind)
    /** Ambient particles drawn over the enemies for a combat backdrop (embers / ash); NONE for most. */
    fun ambientParticleStyle(backgroundRes: Int): AmbientParticleStyle = AmbientParticleStyle.NONE
    fun combatBackgroundRes(enemies: List<EnemyCombatState>): Int
    fun combatScenarioLabelPt(enemies: List<EnemyCombatState>): String
    /**
     * Combat backdrop of a journey act, by the act's scene id (0.3.3): acts with their own art use it whatever the enemies; null keeps the
     * enemy-based [combatBackgroundRes]. Classic adventures never ask.
     */
    fun journeyCombatBackgroundRes(sceneId: String): Int? = null
    fun journeyCombatScenarioLabelPt(sceneId: String, enemies: List<EnemyCombatState>): String? = null
    /**
     * Where the enemies' feet line falls inside a combat backdrop, as a fraction of the image height. Higher values put the feet lower in the
     * picture, and the image then ends above the hand (a hard edge on tall phones): .79 was the old default; the 0.3.3 act art (floor at ~60%)
     * and the older combat images (.68) reach down behind the hand.
     */
    fun combatGroundFraction(backgroundRes: Int): Float = .79f
    fun sceneBackgroundRes(adventure: AdventureState): Int
    fun sceneOptionArtRes(node: AdventureNodeId, index: Int): Int
    /** Backdrop of a journey act (0.3.0), by the act's scene id; worlds without art for it keep the home backdrop. */
    fun journeySceneBackgroundRes(sceneId: String): Int = homeBackgroundRes
}

/** Scene id of the journey act in progress (the key of the act's art), or null for classic adventures. */
internal fun AdventureState.journeySceneId(): String? =
    if (journey == null) null else runCatching { br.com.ressonancia.core.adventure.JourneyDirector.currentAct(this).sceneId }.getOrNull()

/** Combat backdrop: the act's own art inside a journey act that has it, otherwise the enemy-based one (always the case for classic adventures). */
internal fun WorldVisualAssets.combatBackdropRes(enemies: List<EnemyCombatState>, journeySceneId: String?): Int =
    journeySceneId?.let(::journeyCombatBackgroundRes) ?: combatBackgroundRes(enemies)

internal fun WorldVisualAssets.combatScenarioLabel(enemies: List<EnemyCombatState>, journeySceneId: String?): String =
    journeySceneId?.let { journeyCombatScenarioLabelPt(it, enemies) } ?: combatScenarioLabelPt(enemies)

/** Source-pixel windows keep the original geometry; no separately resized portrait. */
data class ArtCrop(val x: Int, val y: Int, val width: Int, val height: Int)

@Composable
internal fun worldArtPainter(resource: Int, crop: ArtCrop?, reuseBattleBitmap: Boolean = false): Painter {
    if (crop == null) return if (reuseBattleBitmap) battleBitmapPainter(resource) else painterResource(resource)
    val bitmap = if (reuseBattleBitmap) battleBitmapResource(resource) else ImageBitmap.imageResource(resource)
    return remember(bitmap, crop) {
        BitmapPainter(bitmap, IntOffset(crop.x, crop.y), IntSize(crop.width, crop.height))
    }
}

@Composable
internal fun WorldVisualAssets.heroPainter(hero: HeroId, avatar: Boolean = false): Painter =
    worldArtPainter(heroPortraitRes(hero), heroPortraitCrop(hero, avatar), reuseBattleBitmap = true)

object SolvarraVisualAssets : WorldVisualAssets {
    override val cardFrameRes = R.drawable.ui_solvarra_card_frame_approved
    override val cardFrameRimRes: Int = R.drawable.ui_solvarra_card_frame_rim
    override val slatePanelRes = R.drawable.ui_solvarra_slate
    override val parchmentPanelRes = R.drawable.ui_solvarra_parchment
    override val primaryButtonRes = R.drawable.ui_solvarra_button
    override val homeBackgroundRes = R.drawable.bg_tavern_heroes
    // 0.3.2: portraits (1024x1536, 2:3) made in Google Flow from the approved model sheets.
    override fun heroPortraitRes(hero: HeroId) = if (hero == HeroId.RHEN)
        R.drawable.art_rhen_retrato else R.drawable.art_ilsa_retrato
    /**
     * Source-pixel windows on the 1024x1536 portraits, measured on the images (hair top .. chin, eye line).
     * Avatar: square centred on the head (Rhen hair 290..chin 650, eyes x~540; Ilsa hair 175..chin 545, eyes x~555).
     * Non-avatar: a wide 960x611 window (1.57:1, the widest frame it fills: the hero selection card at 414 dp) with the head
     * in the upper two thirds (chin at ~65% of the window height), so the "Escolher" badge never covers the face; narrower
     * frames (360 dp selection, Supremo card faces) crop the sides, centred on the face, and keep the same top.
     */
    override fun heroPortraitCrop(hero: HeroId, avatar: Boolean): ArtCrop? = when {
        hero == HeroId.RHEN && avatar -> ArtCrop(270, 190, 540, 540)
        hero == HeroId.RHEN -> ArtCrop(60, 255, 960, 611)
        avatar -> ArtCrop(295, 95, 520, 520)
        else -> ArtCrop(64, 145, 960, 611)
    }
    override fun sceneBackgroundRes(adventure: AdventureState): Int = when (adventure.currentNode) {
        AdventureNodeId.PORTAO_DE_CINZAS -> R.drawable.bg_kael_arena_v2
        AdventureNodeId.FOGUEIRA -> if (adventure.chosenRoute == RouteChoice.VILA) R.drawable.bg_vila_combat else R.drawable.bg_rastros_combat
        AdventureNodeId.ENCERRAMENTO -> if (adventure.chosenRoute == RouteChoice.VILA) homeBackgroundRes else R.drawable.bg_rastros_combat
        else -> homeBackgroundRes
    }
    /**
     * 0.3.3: acts 2-4 have their own 1080x1920 backdrops (scene, merchant and combat of the act); acts 1 and 5 keep the earlier images.
     * 0.6.0 Etapa 4 (B4.9): the five acts of Voltéria have their backdrops drawn in Compose ([VolteriaBackdrop]), never the title screen's.
     */
    private fun actArtBackgroundRes(sceneId: String?): Int? = when (sceneId) {
        "estrada_das_brasas" -> R.drawable.bg_ato2_estrada_brasas
        "acampamento" -> R.drawable.bg_ato3_acampamento
        "ruinas_da_sentinela" -> R.drawable.bg_ato4_ruinas_sentinela
        else -> sceneId?.let { VolteriaBackdrop.ofScene(it)?.res }
    }
    override fun journeySceneBackgroundRes(sceneId: String): Int = actArtBackgroundRes(sceneId) ?: when (sceneId) {
        "portao_de_cinzas" -> R.drawable.bg_kael_arena_v2
        else -> homeBackgroundRes
    }
    override fun combatGroundFraction(backgroundRes: Int): Float = when {
        VolteriaBackdrop.ofRes(backgroundRes) != null -> .62f
        backgroundRes == R.drawable.bg_ato2_estrada_brasas ||
            backgroundRes == R.drawable.bg_ato3_acampamento ||
            backgroundRes == R.drawable.bg_ato4_ruinas_sentinela -> .60f
        backgroundRes == R.drawable.bg_kael_arena_v2 ||
            backgroundRes == R.drawable.bg_vila_combat ||
            backgroundRes == R.drawable.bg_rastros_combat -> .68f
        else -> .79f
    }
    override fun journeyCombatBackgroundRes(sceneId: String): Int? = actArtBackgroundRes(sceneId)
    override fun journeyCombatScenarioLabelPt(sceneId: String, enemies: List<EnemyCombatState>): String? = when (sceneId) {
        "estrada_das_brasas" -> "Estrada das Brasas · Matilha sobre a caravana"
        "ruinas_da_sentinela" ->
            if (enemies.any { it.kind == EnemyKind.SENTINELA_ANCESTRAL }) "Ruínas da Sentinela · Guardiã Ancestral"
            else "Ruínas da Sentinela · Ravinas"
        // Voltéria (Passo 2): the site's name in the era and the encounter's leader, so a fight there never borrows a Solvarra label.
        else -> SiteCatalogue.siteOfScene(EraCatalogue.FUTURO_VOLTERIA, sceneId)?.inEra(EraCatalogue.FUTURO_VOLTERIA)?.let { site ->
            val lead = enemies.firstOrNull { it.kind.isBossOrElite } ?: enemies.firstOrNull()
            if (lead == null) site.namePt else "${site.namePt} · ${EnemySkinCatalogue.shortNamePt(lead.kind)}"
        }
    }
    override fun sceneOptionArtRes(node: AdventureNodeId, index: Int): Int = when (node) {
        AdventureNodeId.TAVERNA_DO_ELO -> enemySpriteRes(if (index == 0) EnemyKind.ECO_LOBO else EnemyKind.SENTINELA_LASCA)
        AdventureNodeId.FOGUEIRA -> cardArtRes(if (index == 0) CardAbilityId.VEU_ESPELHADO else CardAbilityId.PONTE_FLAMEJANTE)
        else -> enemySpriteRes(EnemyKind.KAEL)
    }
    /**
     * 0.7.0 E1: a arte do nível vem da tabela central [SolvarraCardTierArt]; sem nível, ou sem arte própria naquele nível, é a base.
     * Cartas com arte provisória (a de outra carta) não têm arte de nível e mostram a base em todos os níveis.
     */
    override fun cardArtRes(abilityId: CardAbilityId, rank: CardRank?): Int =
        SolvarraCardTierArt.resolve(abilityId, rank, baseCardArtRes(abilityId))

    override fun hasTierArt(abilityId: CardAbilityId): Boolean = SolvarraCardTierArt.hasTierArt(abilityId)

    /**
     * Arte base da carta (`art_<id>.jpg`): a ilustração de sempre, sem nível.
     * 0.3.2: all 13 cards use final 840x1080 (7:9) Google Flow illustrations shown whole (no ArtCrop).
     */
    private fun baseCardArtRes(abilityId: CardAbilityId): Int = when (abilityId) {
        CardAbilityId.IMPACTO_ALVORECER -> R.drawable.art_impacto_alvorecer
        CardAbilityId.CORTE_SOLAR -> R.drawable.art_corte_solar
        CardAbilityId.ELO_INSPIRACAO -> R.drawable.art_elo_inspiracao
        CardAbilityId.PONTE_FLAMEJANTE -> R.drawable.art_ponte_flamejante
        CardAbilityId.VEU_ESPELHADO -> R.drawable.art_veu_espelhado
        CardAbilityId.POSTURA_LEAO -> R.drawable.art_postura_leao
        CardAbilityId.INVESTIDA_RUBRA -> R.drawable.art_investida_rubra
        CardAbilityId.PRISAO_CRISTAL -> R.drawable.art_prisao_cristal
        CardAbilityId.LAMINA_ASCENDENTE -> R.drawable.art_lamina_ascendente
        CardAbilityId.BRADO_RUBRO -> R.drawable.art_brado_rubro
        CardAbilityId.LANCA_DE_CRISTAL -> R.drawable.art_lanca_cristal
        CardAbilityId.NEVASCA_FINA -> R.drawable.art_nevasca_fina
        CardAbilityId.GEADA_PROTETORA -> R.drawable.art_geada_protetora
        CardAbilityId.BIGORNA_FIRME -> R.drawable.art_postura_leao
        CardAbilityId.RUNA_DA_FISSURA -> R.drawable.art_elo_inspiracao
        CardAbilityId.PONTE_DE_GEADA -> R.drawable.art_ponte_flamejante
        // 0.6.0 Etapa 5 (B5.18): provisional art of the técnicas de Voltéria = the art of their alternativeTo, until the Flow art (P10).
        CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO -> R.drawable.art_impacto_alvorecer
        CardAbilityId.QUEDA_DA_BIGORNA, CardAbilityId.MARTELO_DO_COLOSSO -> R.drawable.art_investida_rubra
        CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO -> R.drawable.art_postura_leao
        CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.SENTENCA_EM_CONTAGEM -> R.drawable.art_prisao_cristal
        CardAbilityId.FIO_CONDUTOR, CardAbilityId.IGNICAO_COMPARTILHADA -> R.drawable.art_elo_inspiracao
        CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO -> R.drawable.art_veu_espelhado
        CardAbilityId.ALVORADA_DUPLA -> R.drawable.art_ponte_flamejante
        // A ilustração de Golpe de Forja está em revisão. Até lá, usa a arte do Impacto do Alvorecer.
        CardAbilityId.GOLPE_DE_FORJA -> R.drawable.art_impacto_alvorecer
        CardAbilityId.MURALHA_RUBRA -> R.drawable.art_muralha_rubra
        CardAbilityId.CLAMOR_DA_FORJA -> R.drawable.art_clamor_da_forja
        CardAbilityId.AGULHA_DE_CRISTAL -> R.drawable.art_agulha_de_cristal
        CardAbilityId.ELO_DE_RESSONANCIA -> R.drawable.art_elo_de_ressonancia
        // 0.7.0 Etapa 1 (Passo 5a) + D3: as 18 técnicas de Rhen e Ilsa com arte final própria (840x1080).
        CardAbilityId.GATILHO_CONTINUO -> R.drawable.art_gatilho_continuo
        CardAbilityId.ONDA_DO_SOL_NASCENTE -> R.drawable.art_onda_do_sol_nascente
        CardAbilityId.CORTE_DO_OGRO -> R.drawable.art_corte_do_ogro
        CardAbilityId.FORTALEZA_DA_TERRA -> R.drawable.art_fortaleza_da_terra
        CardAbilityId.GUARDA_LARGA -> R.drawable.art_guarda_larga
        CardAbilityId.LAMINA_DE_FERRO_NEGRO -> R.drawable.art_lamina_de_ferro_negro
        CardAbilityId.DESPERTAR_RUBRO -> R.drawable.art_despertar_rubro
        CardAbilityId.CRUZ_DO_AMANHECER -> R.drawable.art_cruz_do_amanhecer
        CardAbilityId.VONTADE_DO_REI -> R.drawable.art_vontade_do_rei
        CardAbilityId.NEVASCA_DE_DIAMANTES -> R.drawable.art_nevasca_de_diamantes
        CardAbilityId.DRAGAO_DO_CREPUSCULO -> R.drawable.art_dragao_do_crepusculo
        CardAbilityId.TRANSMUTACAO_DE_BATALHA -> R.drawable.art_transmutacao_de_batalha
        CardAbilityId.RELICARIO_DE_CRISTAL -> R.drawable.art_relicario_de_cristal
        CardAbilityId.GUARDIAO_RUBI -> R.drawable.art_guardiao_rubi
        CardAbilityId.MURALHA_ALQUIMICA -> R.drawable.art_muralha_alquimica
        CardAbilityId.SENTENCA_DA_AURORA -> R.drawable.art_sentenca_da_aurora
        CardAbilityId.PACTO_ANTIGO -> R.drawable.art_pacto_antigo
        CardAbilityId.TROCA_EQUIVALENTE -> R.drawable.art_troca_equivalente
    }

    override fun isProvisionalArt(abilityId: CardAbilityId): Boolean = when (abilityId) {
        CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.BIGORNA_FIRME, CardAbilityId.RUNA_DA_FISSURA, CardAbilityId.PONTE_DE_GEADA -> true
        CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.NUCLEO_GIRATORIO, CardAbilityId.QUEDA_DA_BIGORNA, CardAbilityId.MARTELO_DO_COLOSSO,
        CardAbilityId.FORNALHA_AZUL, CardAbilityId.ULTIMO_COMPASSO, CardAbilityId.GAIOLA_DE_PRISMAS, CardAbilityId.FIO_CONDUTOR,
        CardAbilityId.IGNICAO_COMPARTILHADA, CardAbilityId.COLMEIA_DE_LUZ, CardAbilityId.ESPELHO_REVERSO, CardAbilityId.ALVORADA_DUPLA,
        CardAbilityId.SENTENCA_EM_CONTAGEM -> true
        else -> false
    }

    /** A skin of Voltéria shows its profile's portrait, drawn in its era's tint by the screens ([EnemyVisualSpec.tint], B4.9). */
    override fun enemyPortraitRes(kind: EnemyKind): Int = when (EnemySkinCatalogue.profileOf(kind)) {
        EnemyKind.ECO_LOBO -> R.drawable.enemy_eco_lobo
        EnemyKind.SENTINELA_LASCA -> R.drawable.enemy_sentinela_lasca
        EnemyKind.SENTINELA_ANCESTRAL -> R.drawable.enemy_sentinela_ancestral_portrait // 0.3.3: head and chest of the final sprite on a dimmed act-4 backdrop
        else -> R.drawable.enemy_kael_portrait
    }

    override fun ambientParticleStyle(backgroundRes: Int): AmbientParticleStyle = when (backgroundRes) {
        R.drawable.bg_ato2_estrada_brasas, R.drawable.bg_ato4_ruinas_sentinela -> AmbientParticleStyle.EMBERS
        R.drawable.bg_kael_arena_v2 -> AmbientParticleStyle.EMBERS_AND_ASH
        else -> AmbientParticleStyle.NONE
    }

    /** The resting pose of the enemy's sheet (the same painting used in combat). */
    override fun enemySpriteRes(kind: EnemyKind): Int = enemyVisualSpec(kind).art(EnemyPose.ESPERA).spriteRes

    override fun combatBackgroundRes(enemies: List<EnemyCombatState>): Int {
        val profiles = enemies.map { EnemySkinCatalogue.profileOf(it.kind) }
        return when {
            EnemyKind.KAEL in profiles -> R.drawable.bg_kael_arena_v2
            EnemyKind.SENTINELA_LASCA in profiles || EnemyKind.SENTINELA_ANCESTRAL in profiles -> R.drawable.bg_rastros_combat
            else -> R.drawable.bg_vila_combat
        }
    }

    override fun combatScenarioLabelPt(enemies: List<EnemyCombatState>): String = when {
        enemies.any { it.kind == EnemyKind.KAEL } -> "Portão de Cinzas · Confronto com Kael"
        enemies.any { it.kind == EnemyKind.SENTINELA_LASCA } -> "Rota dos Rastros · Ruínas da Lasca"
        enemies.any { it.kind == EnemyKind.SENTINELA_ANCESTRAL } -> "Ruínas da Sentinela · Guardiã Ancestral"
        else -> "Ruas de Solvarra · Defesa da Vila"
    }
}
