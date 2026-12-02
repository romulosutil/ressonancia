package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.prototype.ui.EnemyGroundPose
import br.com.ressonancia.prototype.ui.EnemyRole
import br.com.ressonancia.prototype.ui.EnemyVisualRegistry
import br.com.ressonancia.prototype.ui.enemyGroundPose
import kotlin.math.abs

/**
 * Pure deterministic diorama layout engine across all registered biomes.
 * Reads only presentation coordinates and a seed derived from [combatId]; never touches gameplay RNG.
 */
internal object DioramaSceneComposer {

    fun seedForCombat(combatId: String): Long {
        var h = -0x340d631b7bdddcdbL
        for (ch in combatId) {
            h = (h xor ch.code.toLong()) * 0x100000001b3L
        }
        return h xor (h ushr 32)
    }

    fun planFor(
        backdropRes: Int,
        enemies: List<EnemyCombatState>,
        combatId: String,
        seedOverride: Long? = null
    ): DioramaScenePlan? {
        val catalogue = DioramaRegistry.catalogueForBackdrop(backdropRes) ?: return null
        val role = when {
            enemies.any { EnemyVisualRegistry.of(it.kind).role == EnemyRole.CHEFE } -> EnemyRole.CHEFE
            enemies.any { EnemyVisualRegistry.of(it.kind).role == EnemyRole.ELITE } -> EnemyRole.ELITE
            else -> EnemyRole.COMUM
        }
        val poses = enemies.indices.map { enemyGroundPose(it, enemies.size) }
        val seed = seedOverride ?: seedForCombat(combatId)
        return compose(catalogue.biome, role, poses, seed, backdropRes)
    }

    fun compose(
        biome: DioramaBiomeId,
        encounterRole: EnemyRole,
        enemyPoses: List<EnemyGroundPose>,
        seed: Long,
        backdropRes: Int? = null
    ): DioramaScenePlan {
        val catalogue = DioramaRegistry.catalogueFor(biome)
        val rng = DioramaRng(seed xor catalogue.salt)

        val template = when (encounterRole) {
            EnemyRole.ELITE -> when (rng.nextInt(10)) {
                in 0..6 -> DioramaTemplate.ALTAR_SANCTUM
                in 7..8 -> DioramaTemplate.BROKEN_COLONNADE
                else -> DioramaTemplate.OPEN_COURTYARD
            }
            EnemyRole.CHEFE -> DioramaTemplate.ALTAR_SANCTUM
            EnemyRole.COMUM -> when {
                enemyPoses.size >= 3 -> if (rng.nextInt(4) == 0) DioramaTemplate.BROKEN_COLONNADE else DioramaTemplate.OPEN_COURTYARD
                else -> DioramaTemplate.entries[rng.nextInt(DioramaTemplate.entries.size)]
            }
        }

        val mood = catalogue.selectMood(backdropRes, encounterRole, rng)
        val skyPart = catalogue.skies[rng.nextInt(catalogue.skies.size)]
        val flipSky = skyPart.allowFlipX && rng.nextBoolean()
        val flipFloor = catalogue.floorBase.allowFlipX && rng.nextBoolean()

        val decals = buildDecals(catalogue, template, rng)
        val horizonLeft = rng.nextBoolean()
        val horizonProps = buildHorizonProps(catalogue, backdropRes, template, encounterRole, horizonLeft, rng)
        val midProps = buildMidProps(catalogue, template, horizonProps, enemyPoses, rng)
        val nearFrames = listOf(
            PlacedDioramaLayer(
                partId = catalogue.fgLeft.id,
                resId = catalogue.fgLeft.resId,
                role = DioramaRole.NEAR_FRAME,
                x = 0.07f,
                depth = 1.0f,
                heightInUnits = 0f,
                anchorFootY = 1.0f,
                scale = rng.range(0.94f, 1.06f),
                alpha = 0.90f
            ),
            PlacedDioramaLayer(
                partId = catalogue.fgRight.id,
                resId = catalogue.fgRight.resId,
                role = DioramaRole.NEAR_FRAME,
                x = 0.93f,
                depth = 1.0f,
                heightInUnits = 0f,
                anchorFootY = 1.0f,
                scale = rng.range(0.94f, 1.06f),
                alpha = 0.90f
            )
        )

        return DioramaScenePlan(
            biome = biome,
            template = template,
            mood = mood,
            seed = seed,
            skyRes = skyPart.resId,
            flipSky = flipSky,
            floorRes = catalogue.floorBase.resId,
            flipFloor = flipFloor,
            decals = decals,
            horizonProps = horizonProps,
            midProps = midProps,
            nearFrames = nearFrames
        )
    }

    private fun buildDecals(
        catalogue: DioramaBiomeCatalogue,
        template: DioramaTemplate,
        rng: DioramaRng
    ): List<PlacedDioramaLayer> {
        val list = mutableListOf<PlacedDioramaLayer>()
        when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> {
                list += placed(catalogue.decalFocal, x = 0.50f, depth = 0.52f, scale = rng.range(0.96f, 1.10f), flipX = false, alpha = 0.88f)
                if (rng.nextBoolean()) {
                    val side = if (rng.nextBoolean()) 0.22f else 0.78f
                    list += placed(catalogue.decalPrimary, x = side, depth = rng.range(0.28f, 0.72f), scale = rng.range(0.85f, 1.05f), flipX = rng.nextBoolean(), alpha = 0.82f)
                }
            }
            DioramaTemplate.BROKEN_COLONNADE -> {
                list += placed(catalogue.decalSecondary, x = rng.range(0.42f, 0.58f), depth = 0.58f, scale = rng.range(0.95f, 1.12f), flipX = rng.nextBoolean(), alpha = 0.86f)
                list += placed(catalogue.decalPrimary, x = rng.range(0.20f, 0.34f), depth = 0.24f, scale = rng.range(0.80f, 0.98f), flipX = rng.nextBoolean(), alpha = 0.78f)
            }
            DioramaTemplate.OPEN_COURTYARD -> {
                val primary = if (rng.nextBoolean()) catalogue.decalPrimary else catalogue.decalSecondary
                val secondary = if (primary == catalogue.decalPrimary) catalogue.decalSecondary else catalogue.decalPrimary
                list += placed(primary, x = rng.range(0.28f, 0.44f), depth = rng.range(0.32f, 0.64f), scale = rng.range(0.90f, 1.12f), flipX = rng.nextBoolean(), alpha = 0.82f)
                if (rng.nextInt(3) != 0) {
                    list += placed(secondary, x = rng.range(0.58f, 0.78f), depth = rng.range(0.38f, 0.74f), scale = rng.range(0.82f, 1.00f), flipX = rng.nextBoolean(), alpha = 0.78f)
                }
            }
        }
        return list
    }

    private fun buildHorizonProps(
        catalogue: DioramaBiomeCatalogue,
        backdropRes: Int?,
        template: DioramaTemplate,
        role: EnemyRole,
        landmarkLeft: Boolean,
        rng: DioramaRng
    ): List<PlacedDioramaLayer> {
        val list = mutableListOf<PlacedDioramaLayer>()
        val main = catalogue.selectLandmark(backdropRes, template, role, rng)
        val mainX = when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> if (landmarkLeft) rng.range(0.20f, 0.30f) else rng.range(0.70f, 0.80f)
            DioramaTemplate.BROKEN_COLONNADE -> if (landmarkLeft) rng.range(0.22f, 0.32f) else rng.range(0.68f, 0.78f)
            DioramaTemplate.OPEN_COURTYARD -> if (landmarkLeft) rng.range(0.19f, 0.31f) else rng.range(0.69f, 0.81f)
        }
        val depth = when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> -0.22f
            DioramaTemplate.BROKEN_COLONNADE -> -0.24f
            DioramaTemplate.OPEN_COURTYARD -> -0.25f
        }
        val scale = when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> rng.range(0.95f, 1.05f)
            DioramaTemplate.BROKEN_COLONNADE -> rng.range(0.92f, 1.02f)
            DioramaTemplate.OPEN_COURTYARD -> rng.range(0.90f, 1.02f)
        }
        val flip = main.allowFlipX && when (template) {
            DioramaTemplate.ALTAR_SANCTUM, DioramaTemplate.BROKEN_COLONNADE -> !landmarkLeft
            DioramaTemplate.OPEN_COURTYARD -> rng.nextBoolean()
        }
        val alpha = if (template == DioramaTemplate.ALTAR_SANCTUM) 0.94f else 0.92f
        list += placed(main, x = mainX, depth = depth, scale = scale, flipX = flip, alpha = alpha)

        catalogue.horizonAccent(template, role, landmarkLeft, rng)?.let { list += it }
        return list
    }

    private fun buildMidProps(
        catalogue: DioramaBiomeCatalogue,
        template: DioramaTemplate,
        horizonProps: List<PlacedDioramaLayer>,
        enemyPoses: List<EnemyGroundPose>,
        rng: DioramaRng
    ): List<PlacedDioramaLayer> {
        val chosen = mutableListOf<PlacedDioramaLayer>()
        val mainHorizon = horizonProps.firstOrNull()
        val needRightCounterweight = mainHorizon != null && mainHorizon.x < 0.45f
        val needLeftCounterweight = mainHorizon != null && mainHorizon.x > 0.55f

        val targetCount = if (enemyPoses.size >= 3) 2 + rng.nextInt(2) else 3 + rng.nextInt(2)

        // Place guaranteed symmetrical anchor props first when safe (e.g. cold braziers in ALTAR_SANCTUM)
        for (slot in catalogue.altarSymmetryProps(template)) {
            if (chosen.size >= targetCount) break
            val flipX = slot.fixedFlipX ?: (slot.spec.allowFlipX && rng.nextBoolean())
            val candidate = placed(slot.spec, slot.x, slot.depth, rng.range(0.95f, 1.04f), flipX, alpha = 1f)
            if (isValidMidPropPlacement(candidate, slot.spec, chosen, enemyPoses)) {
                chosen += candidate
            }
        }

        val shuffled = catalogue.midPropCandidates(template).toMutableList()
        for (i in shuffled.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = shuffled[i]
            shuffled[i] = shuffled[j]
            shuffled[j] = tmp
        }

        val ordered = shuffled.sortedBy { slot ->
            when {
                needRightCounterweight && slot.x > 0.58f -> 0
                needLeftCounterweight && slot.x < 0.42f -> 0
                else -> 1
            }
        }

        for (slot in ordered) {
            if (chosen.size >= targetCount) break
            val jitterX = (slot.x + rng.range(-0.025f, 0.025f)).coerceIn(0.06f, 0.94f)
            val jitterDepth = (slot.depth + rng.range(-0.05f, 0.05f)).coerceIn(0.05f, 0.88f)
            val scale = rng.range(0.92f, 1.06f)
            val flipX = slot.fixedFlipX ?: (slot.spec.allowFlipX && rng.nextBoolean())
            val candidate = placed(slot.spec, jitterX, jitterDepth, scale, flipX, alpha = 1f)
            if (isValidMidPropPlacement(candidate, slot.spec, chosen, enemyPoses)) {
                chosen += candidate
            }
        }

        val lowFallback = catalogue.fallbackLowProp
        if (needRightCounterweight && chosen.none { it.x > 0.58f }) {
            val candidates = listOf(0.92f to 0.14f, 0.90f to 0.84f, 0.88f to 0.65f, 0.93f to 0.30f)
            for ((fx, fd) in candidates) {
                val fallback = placed(lowFallback, fx, fd, 0.96f, flipX = lowFallback.allowFlipX, alpha = 1f)
                if (isValidMidPropPlacement(fallback, lowFallback, chosen, enemyPoses)) {
                    chosen += fallback
                    break
                }
            }
        }
        if (needLeftCounterweight && chosen.none { it.x < 0.42f }) {
            val candidates = listOf(0.08f to 0.14f, 0.10f to 0.84f, 0.12f to 0.65f, 0.07f to 0.30f)
            for ((fx, fd) in candidates) {
                val fallback = placed(lowFallback, fx, fd, 0.96f, flipX = false, alpha = 1f)
                if (isValidMidPropPlacement(fallback, lowFallback, chosen, enemyPoses)) {
                    chosen += fallback
                    break
                }
            }
        }
        return chosen
    }

    private fun placed(
        spec: DioramaPartSpec,
        x: Float,
        depth: Float,
        scale: Float,
        flipX: Boolean,
        alpha: Float
    ): PlacedDioramaLayer = PlacedDioramaLayer(
        partId = spec.id,
        resId = spec.resId,
        role = spec.role,
        x = x,
        depth = depth,
        heightInUnits = spec.heightInUnits * scale,
        anchorFootY = spec.anchorFootY,
        scale = scale,
        flipX = flipX && spec.allowFlipX,
        alpha = alpha
    )

    private fun isValidMidPropPlacement(
        candidate: PlacedDioramaLayer,
        spec: DioramaPartSpec,
        existing: List<PlacedDioramaLayer>,
        enemyPoses: List<EnemyGroundPose>
    ): Boolean {
        if (!passesNpcExclusionAndAttackCorridor(candidate, spec, enemyPoses)) return false
        for (other in existing) {
            if (abs(candidate.x - other.x) < 0.16f && abs(candidate.depth - other.depth) < 0.28f) {
                return false
            }
        }
        return true
    }

    private fun enemyVisualX(enemy: EnemyGroundPose): Float =
        0.5f + (enemy.x - 0.5f) * (0.76f + 0.24f * enemy.depth)

    private fun passesNpcExclusionAndAttackCorridor(
        prop: PlacedDioramaLayer,
        spec: DioramaPartSpec,
        enemyPoses: List<EnemyGroundPose>
    ): Boolean {
        for (enemy in enemyPoses) {
            val dx = abs(prop.x - enemyVisualX(enemy))
            val dd = abs(prop.depth - enemy.depth)
            val minClearX = 0.14f + spec.footprintRadiusX
            val minClearDepth = 0.34f + spec.footprintDepthY
            if (dx < minClearX && dd < minClearDepth) return false
            if (prop.depth > enemy.depth + 0.08f && dx < 0.22f) return false
            if (prop.heightInUnits > 0.70f && dx < 0.17f && prop.depth <= enemy.depth) return false
            if (prop.heightInUnits > 0.40f && prop.depth >= enemy.depth - 0.10f && dx < 0.22f) return false
        }
        return true
    }

    /**
     * Verifies all 5 spatial guardrails of the Diorama 2.5D Design System.
     * Returns an empty list when the scene is valid.
     */
    fun validate(plan: DioramaScenePlan, enemyPoses: List<EnemyGroundPose>): List<String> {
        val violations = mutableListOf<String>()
        val catalogue = DioramaRegistry.catalogueFor(plan.biome)

        for (prop in plan.midProps) {
            val spec = catalogue.byId[prop.partId]
            if (spec == null) {
                violations += "Unknown midProp partId=${prop.partId} for biome=${plan.biome}"
                continue
            }
            for (enemy in enemyPoses) {
                val dx = abs(prop.x - enemyVisualX(enemy))
                val dd = abs(prop.depth - enemy.depth)
                if (dx < 0.14f + spec.footprintRadiusX && dd < 0.34f + spec.footprintDepthY) {
                    violations += "Guardrail 1 (NPC exclusion): ${prop.partId} overlaps enemy at x=${enemy.x}"
                }
                if (prop.depth > enemy.depth + 0.08f && dx < 0.22f) {
                    violations += "Guardrail 1b (visibility): ${prop.partId} stands in front of rear enemy at x=${enemy.x}"
                }
                if (prop.heightInUnits > 0.70f && dx < 0.17f && prop.depth <= enemy.depth) {
                    violations += "Guardrail 2 (silhouette clarity): ${prop.partId} behind enemy at x=${enemy.x}"
                }
                if (prop.heightInUnits > 0.40f && prop.depth >= enemy.depth - 0.10f && dx < 0.22f) {
                    violations += "Guardrail 3 (attack corridor): ${prop.partId} blocks attack cone of enemy at x=${enemy.x}"
                }
            }
            if (prop.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${prop.partId} is not flippable"
            }
        }

        for (hp in plan.horizonProps) {
            if (hp.depth > 0.10f) {
                violations += "Guardrail 2 (horizon band): ${hp.partId} depth=${hp.depth} leaked into active floor"
            }
            val spec = catalogue.byId[hp.partId]
            if (spec != null && hp.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${hp.partId} is not flippable"
            }
        }

        val mainHorizon = plan.horizonProps.firstOrNull()
        if (mainHorizon != null && plan.midProps.isNotEmpty()) {
            if (mainHorizon.x < 0.45f && plan.midProps.none { it.x > 0.58f }) {
                violations += "Guardrail 4 (counterweight): landmark on left without right midProp counterweight"
            }
            if (mainHorizon.x > 0.55f && plan.midProps.none { it.x < 0.42f }) {
                violations += "Guardrail 4 (counterweight): landmark on right without left midProp counterweight"
            }
        }

        for (decal in plan.decals) {
            val spec = catalogue.byId[decal.partId]
            if (spec != null && decal.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${decal.partId} is not flippable"
            }
        }
        return violations
    }
}
