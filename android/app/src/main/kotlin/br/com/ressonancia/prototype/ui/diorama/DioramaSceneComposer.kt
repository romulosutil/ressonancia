package br.com.ressonancia.prototype.ui.diorama

import br.com.ressonancia.core.model.EnemyCombatState
import br.com.ressonancia.prototype.ui.EnemyGroundPose
import br.com.ressonancia.prototype.ui.EnemyRole
import br.com.ressonancia.prototype.ui.EnemyVisualRegistry
import br.com.ressonancia.prototype.ui.enemyGroundPose
import kotlin.math.abs

/**
 * Pure deterministic diorama layout engine for the Ruins pilot.
 * Reads only presentation coordinates and a seed derived from [combatId]; never touches gameplay RNG.
 */
internal object DioramaSceneComposer {

    private class SplitMix64(private var state: Long) {
        fun nextLong(): Long {
            state += -0x61c8864680b583ebL
            var z = state
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2d8029d5e66225L
            return z xor (z ushr 31)
        }

        fun nextFloat(): Float = ((nextLong() ushr 40).toInt() and 0xFFFFFF) / 16777216f
        fun nextBoolean(): Boolean = (nextLong() and 1L) == 0L
        fun nextInt(bound: Int): Int = ((nextLong() ushr 1).rem(bound.toLong())).toInt()
        fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()
    }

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
        if (!DioramaRuinsCatalogue.isRuinsBackdrop(backdropRes)) return null
        val role = when {
            enemies.any { EnemyVisualRegistry.of(it.kind).role == EnemyRole.CHEFE } -> EnemyRole.CHEFE
            enemies.any { EnemyVisualRegistry.of(it.kind).role == EnemyRole.ELITE } -> EnemyRole.ELITE
            else -> EnemyRole.COMUM
        }
        val poses = enemies.indices.map { enemyGroundPose(it, enemies.size) }
        val seed = seedOverride ?: seedForCombat(combatId)
        return compose(DioramaBiomeId.RUINS, role, poses, seed)
    }

    fun compose(
        biome: DioramaBiomeId,
        encounterRole: EnemyRole,
        enemyPoses: List<EnemyGroundPose>,
        seed: Long
    ): DioramaScenePlan {
        require(biome == DioramaBiomeId.RUINS) { "Only RUINS is supported in v0.1 pilot" }
        val rng = SplitMix64(seed xor 0x5255494e53L)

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

        val mood = when (encounterRole) {
            EnemyRole.ELITE -> when (rng.nextInt(10)) {
                in 0..5 -> DioramaMood.DEEP_ECLIPSE
                in 6..8 -> DioramaMood.MIST_DAWN
                else -> DioramaMood.EMBER_ASH
            }
            else -> when (rng.nextInt(10)) {
                in 0..4 -> DioramaMood.MIST_DAWN
                in 5..7 -> DioramaMood.EMBER_ASH
                else -> DioramaMood.DEEP_ECLIPSE
            }
        }

        val skyPart = if (rng.nextBoolean()) DioramaRuinsCatalogue.skyVault else DioramaRuinsCatalogue.skyBreach
        val flipSky = skyPart.allowFlipX && rng.nextBoolean()
        val flipFloor = DioramaRuinsCatalogue.floorBase.allowFlipX && rng.nextBoolean()

        val decals = buildDecals(template, rng)
        val horizonLeft = rng.nextBoolean()
        val horizonProps = buildHorizonProps(template, encounterRole, horizonLeft, rng)
        val midProps = buildMidProps(template, horizonProps, enemyPoses, rng)
        val nearFrames = listOf(
            PlacedDioramaLayer(
                partId = DioramaRuinsCatalogue.fgLeftSlab.id,
                resId = DioramaRuinsCatalogue.fgLeftSlab.resId,
                role = DioramaRole.NEAR_FRAME,
                x = 0.07f,
                depth = 1.0f,
                heightInUnits = 0f,
                anchorFootY = 1.0f,
                scale = rng.range(0.94f, 1.06f),
                alpha = 0.90f
            ),
            PlacedDioramaLayer(
                partId = DioramaRuinsCatalogue.fgRightStones.id,
                resId = DioramaRuinsCatalogue.fgRightStones.resId,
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
            floorRes = DioramaRuinsCatalogue.floorBase.resId,
            flipFloor = flipFloor,
            decals = decals,
            horizonProps = horizonProps,
            midProps = midProps,
            nearFrames = nearFrames
        )
    }

    private fun buildDecals(template: DioramaTemplate, rng: SplitMix64): List<PlacedDioramaLayer> {
        val list = mutableListOf<PlacedDioramaLayer>()
        when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> {
                list += placed(DioramaRuinsCatalogue.decalRuneRing, x = 0.50f, depth = 0.52f, scale = rng.range(0.96f, 1.10f), flipX = false, alpha = 0.88f)
                if (rng.nextBoolean()) {
                    val side = if (rng.nextBoolean()) 0.22f else 0.78f
                    list += placed(DioramaRuinsCatalogue.decalMossSlabs, x = side, depth = rng.range(0.28f, 0.72f), scale = rng.range(0.85f, 1.05f), flipX = rng.nextBoolean(), alpha = 0.82f)
                }
            }
            DioramaTemplate.BROKEN_COLONNADE -> {
                list += placed(DioramaRuinsCatalogue.decalCrack, x = rng.range(0.42f, 0.58f), depth = 0.58f, scale = rng.range(0.95f, 1.12f), flipX = rng.nextBoolean(), alpha = 0.86f)
                list += placed(DioramaRuinsCatalogue.decalMossSlabs, x = rng.range(0.20f, 0.34f), depth = 0.24f, scale = rng.range(0.80f, 0.98f), flipX = rng.nextBoolean(), alpha = 0.78f)
            }
            DioramaTemplate.OPEN_COURTYARD -> {
                val primary = if (rng.nextBoolean()) DioramaRuinsCatalogue.decalMossSlabs else DioramaRuinsCatalogue.decalCrack
                val secondary = if (primary == DioramaRuinsCatalogue.decalMossSlabs) DioramaRuinsCatalogue.decalCrack else DioramaRuinsCatalogue.decalMossSlabs
                list += placed(primary, x = rng.range(0.28f, 0.44f), depth = rng.range(0.32f, 0.64f), scale = rng.range(0.90f, 1.12f), flipX = rng.nextBoolean(), alpha = 0.82f)
                if (rng.nextInt(3) != 0) {
                    list += placed(secondary, x = rng.range(0.58f, 0.78f), depth = rng.range(0.38f, 0.74f), scale = rng.range(0.82f, 1.00f), flipX = rng.nextBoolean(), alpha = 0.78f)
                }
            }
        }
        return list
    }

    private fun buildHorizonProps(
        template: DioramaTemplate,
        role: EnemyRole,
        landmarkLeft: Boolean,
        rng: SplitMix64
    ): List<PlacedDioramaLayer> {
        val list = mutableListOf<PlacedDioramaLayer>()
        when (template) {
            DioramaTemplate.ALTAR_SANCTUM -> {
                // Frame the center sanctum cleanly without sitting right behind a single centered enemy's head
                val useStatue = role == EnemyRole.ELITE || rng.nextBoolean()
                val main = if (useStatue) DioramaRuinsCatalogue.landmarkSentinelStatue else DioramaRuinsCatalogue.landmarkArch
                val mainX = if (landmarkLeft) rng.range(0.20f, 0.30f) else rng.range(0.70f, 0.80f)
                list += placed(main, x = mainX, depth = -0.22f, scale = rng.range(0.95f, 1.05f), flipX = main.allowFlipX && !landmarkLeft, alpha = 0.94f)
                val accentX = if (landmarkLeft) rng.range(0.74f, 0.84f) else rng.range(0.16f, 0.26f)
                list += placed(DioramaRuinsCatalogue.propPillarTall, x = accentX, depth = -0.18f, scale = 0.88f, flipX = landmarkLeft, alpha = 0.88f)
            }
            DioramaTemplate.BROKEN_COLONNADE -> {
                val mainX = if (landmarkLeft) rng.range(0.22f, 0.32f) else rng.range(0.68f, 0.78f)
                list += placed(DioramaRuinsCatalogue.landmarkArch, x = mainX, depth = -0.24f, scale = rng.range(0.92f, 1.02f), flipX = !landmarkLeft, alpha = 0.92f)
            }
            DioramaTemplate.OPEN_COURTYARD -> {
                val main = if (rng.nextInt(3) == 0) DioramaRuinsCatalogue.landmarkSentinelStatue else DioramaRuinsCatalogue.landmarkArch
                val mainX = if (landmarkLeft) rng.range(0.19f, 0.31f) else rng.range(0.69f, 0.81f)
                list += placed(main, x = mainX, depth = -0.25f, scale = rng.range(0.90f, 1.02f), flipX = main.allowFlipX && rng.nextBoolean(), alpha = 0.92f)
            }
        }
        return list
    }

    private fun buildMidProps(
        template: DioramaTemplate,
        horizonProps: List<PlacedDioramaLayer>,
        enemyPoses: List<EnemyGroundPose>,
        rng: SplitMix64
    ): List<PlacedDioramaLayer> {
        val chosen = mutableListOf<PlacedDioramaLayer>()
        val mainHorizon = horizonProps.firstOrNull()
        val needRightCounterweight = mainHorizon != null && mainHorizon.x < 0.45f
        val needLeftCounterweight = mainHorizon != null && mainHorizon.x > 0.55f

        val candidateSlots = when (template) {
            DioramaTemplate.OPEN_COURTYARD -> listOf(
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.07f, 0.18f),
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.93f, 0.16f),
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.11f, 0.42f),
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.89f, 0.42f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.08f, 0.22f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.92f, 0.22f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.10f, 0.76f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.90f, 0.76f)
            )
            DioramaTemplate.BROKEN_COLONNADE -> listOf(
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.08f, 0.24f),
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.92f, 0.26f),
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.12f, 0.52f),
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.88f, 0.52f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.08f, 0.20f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.92f, 0.20f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.11f, 0.80f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.89f, 0.80f)
            )
            DioramaTemplate.ALTAR_SANCTUM -> listOf(
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.11f, 0.28f),
                Triple(DioramaRuinsCatalogue.propPillarShort, 0.89f, 0.28f),
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.07f, 0.48f),
                Triple(DioramaRuinsCatalogue.propPillarTall, 0.93f, 0.48f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.09f, 0.22f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.91f, 0.22f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.14f, 0.76f),
                Triple(DioramaRuinsCatalogue.propRubbleCluster, 0.86f, 0.76f)
            )
        }

        // Evaluate candidates with slight deterministic jitter and accept only those passing spatial guardrails
        val shuffled = candidateSlots.toMutableList()
        for (i in shuffled.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = shuffled[i]
            shuffled[i] = shuffled[j]
            shuffled[j] = tmp
        }

        // Put counterweight side first so Guardrail 4 is always satisfied
        val ordered = shuffled.sortedBy { (_, cx, _) ->
            when {
                needRightCounterweight && cx > 0.58f -> 0
                needLeftCounterweight && cx < 0.42f -> 0
                else -> 1
            }
        }

        val targetCount = if (enemyPoses.size >= 3) 2 + rng.nextInt(2) else 3 + rng.nextInt(2)
        for ((part, baseX, baseDepth) in ordered) {
            if (chosen.size >= targetCount) break
            val jitterX = (baseX + rng.range(-0.025f, 0.025f)).coerceIn(0.06f, 0.94f)
            val jitterDepth = (baseDepth + rng.range(-0.05f, 0.05f)).coerceIn(0.05f, 0.88f)
            val scale = rng.range(0.92f, 1.06f)
            val flipX = part.allowFlipX && rng.nextBoolean()
            val candidate = placed(part, jitterX, jitterDepth, scale, flipX, alpha = 1f)
            if (isValidMidPropPlacement(candidate, part, chosen, enemyPoses)) {
                chosen += candidate
            }
        }

        // Deterministic fallback counterweight across safe corner/back positions if random candidates skipped the opposite side
        if (needRightCounterweight && chosen.none { it.x > 0.58f }) {
            val candidates = listOf(0.92f to 0.14f, 0.90f to 0.84f, 0.88f to 0.65f, 0.93f to 0.30f)
            for ((fx, fd) in candidates) {
                val fallback = placed(DioramaRuinsCatalogue.propRubbleCluster, fx, fd, 0.96f, flipX = true, alpha = 1f)
                if (isValidMidPropPlacement(fallback, DioramaRuinsCatalogue.propRubbleCluster, chosen, enemyPoses)) {
                    chosen += fallback
                    break
                }
            }
        }
        if (needLeftCounterweight && chosen.none { it.x < 0.42f }) {
            val candidates = listOf(0.08f to 0.14f, 0.10f to 0.84f, 0.12f to 0.65f, 0.07f to 0.30f)
            for ((fx, fd) in candidates) {
                val fallback = placed(DioramaRuinsCatalogue.propRubbleCluster, fx, fd, 0.96f, flipX = false, alpha = 1f)
                if (isValidMidPropPlacement(fallback, DioramaRuinsCatalogue.propRubbleCluster, chosen, enemyPoses)) {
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
        // Avoid two mid-props stacking right on top of each other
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
            // Guardrail 1: NPC footprint exclusion
            val minClearX = 0.14f + spec.footprintRadiusX
            val minClearDepth = 0.34f + spec.footprintDepthY
            if (dx < minClearX && dd < minClearDepth) return false
            // Never place any prop in front of a rear enemy inside its visual lane (keeps 100% visibility)
            if (prop.depth > enemy.depth + 0.08f && dx < 0.22f) return false
            // Guardrail 2b: keep silhouette column behind enemy head clear for tall props
            if (prop.heightInUnits > 0.70f && dx < 0.17f && prop.depth <= enemy.depth) return false
            // Guardrail 3: forward attack cone to the phone owner stays clear of anything > 0.40u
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

        for (prop in plan.midProps) {
            val spec = DioramaRuinsCatalogue.byId[prop.partId]
            if (spec == null) {
                violations += "Unknown midProp partId=${prop.partId}"
                continue
            }
            // Guardrail 1 & 2b & 3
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
            // Guardrail 5: flipX must respect allowFlipX
            if (prop.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${prop.partId} is not flippable"
            }
        }

        // Guardrail 2a: quiet top HUD band (horizon landmarks stay in horizon zone, never floating in upper sky)
        for (hp in plan.horizonProps) {
            if (hp.depth > 0.10f) {
                violations += "Guardrail 2 (horizon band): ${hp.partId} depth=${hp.depth} leaked into active floor"
            }
            val spec = DioramaRuinsCatalogue.byId[hp.partId]
            if (spec != null && hp.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${hp.partId} is not flippable"
            }
        }

        // Guardrail 4: visual counterweight between horizon landmark and midground props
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
            val spec = DioramaRuinsCatalogue.byId[decal.partId]
            if (spec != null && decal.flipX && !spec.allowFlipX) {
                violations += "Guardrail 5 (flipX): ${decal.partId} is not flippable"
            }
        }
        return violations
    }
}
