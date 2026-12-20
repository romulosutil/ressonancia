package br.com.ressonancia.server

import br.com.ressonancia.core.remote.RemoteProtocol
import br.com.ressonancia.core.remote.RemoteRoomView
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.*

/**
 * Wire compatibility for installed clients that decode views strictly (0.2.2 and earlier:
 * `ignoreUnknownKeys = false`). Clients that understand the current view send [VIEW_HEADER] >= [CURRENT_VIEW_LEVEL].
 * Without it the view is projected onto the frozen 0.2.2 schema: keys the old classes do not know are removed
 * and enum values they do not know are mapped to an old equivalent. The projection only removes or
 * replaces values; it never adds data, so it cannot widen what a seat may see.
 */
@OptIn(ExperimentalSerializationApi::class)
object LegacyViewCompat {
    const val VIEW_HEADER = RemoteProtocol.VIEW_HEADER
    /**
     * Level 2 = shape understood by 0.2.2 (implicit, no header). Level 3 = 0.2.3/0.2.4 (full classic view). Level 4 = 0.3.0 (adds the
     * journey part, which is encoded only for journey rooms: a classic view is byte-identical at levels 3 and 4).
     */
    const val CURRENT_VIEW_LEVEL = RemoteProtocol.VIEW_LEVEL
    /** First level that receives the view as the server builds it. */
    const val FULL_CLASSIC_VIEW_LEVEL = 3
    const val FROZEN_SCHEMA_RESOURCE = "/compat/wire-schema-0.2.2.json"

    /** New enum values (reachable from the view) mapped to the closest value a 0.2.2 client knows. */
    val ENUM_FALLBACKS: Map<String, Map<String, String>> = mapOf(
        "br.com.ressonancia.core.model.ActionFailureReason" to mapOf(
            // The old client shows the closest older explanation; the event's own text is untouched.
            "PARTNER_FALLEN_BRIDGE" to "TARGET_HERO_FALLEN",
            "ORIGIN_ALREADY_SCHEDULED" to "ORIGIN_NOT_IN_HAND",
            // 0.6.0: limit hit by an Inspiration other than the Elo (local J.2 only; remote rooms play J.1 at most).
            "INSPIRATION_LIMIT_EXCEEDED" to "ELO_LIMIT_EXCEEDED"
        ),
        // 0.3.0 journey (ruleset 5.0-J.1 only; remote pairs still play T.1/T.2, so these never appear in a view today). The closest 0.2.2 value.
        "br.com.ressonancia.core.model.AdventureNodeId" to mapOf(
            "JOURNEY_SCENE" to "FOGUEIRA",
            "JOURNEY_COMBAT" to "ENCONTRO_ROTA",
            "JOURNEY_END" to "ENCERRAMENTO"
        ),
        "br.com.ressonancia.core.model.EnemyKind" to mapOf(
            "SENTINELA_ANCESTRAL" to "SENTINELA_LASCA",
            // 0.6.0 Etapa 4 (B4.12): the skins of Voltéria, mapped to their profile (the Executor's profile, the Ancestral, is not in the
            // 0.2.2 schema, so it falls back like the Ancestral). Voltéria is offline only: no remote room emits these kinds.
            "DRONE_VARREDURA" to "ECO_LOBO",
            "SEGURANCA_CROMADO" to "SENTINELA_LASCA",
            "EXECUTOR_CROMO" to "SENTINELA_LASCA",
            "AURORA_PERPETUA" to "KAEL",
            // 5.0-J.5 (local candidate only; the server refuses the ruleset, so no room spawns it).
            "LOBO_ALFA" to "ECO_LOBO"
        ),
        // 5.0-J.5 (local candidate only): the server refuses the signal in every ruleset it plays.
        "br.com.ressonancia.core.model.PingType" to mapOf("BREAK" to "ATTACK"),
        // 0.3.0 journey cards (ruleset 5.0-J.1 only; remote pairs play T.1/T.2). The closest 0.2.2 card of the same hero.
        "br.com.ressonancia.core.model.CardAbilityId" to mapOf(
            "LAMINA_ASCENDENTE" to "IMPACTO_ALVORECER",
            "BRADO_RUBRO" to "INVESTIDA_RUBRA",
            "LANCA_DE_CRISTAL" to "PRISAO_CRISTAL",
            "NEVASCA_FINA" to "PRISAO_CRISTAL",
            "GEADA_PROTETORA" to "VEU_ESPELHADO",
            // 0.6.0 Presente cards (ruleset 5.0-J.2, local only: remote rooms refuse J.2). Same hero and type as their base card.
            "BIGORNA_FIRME" to "POSTURA_LEAO",
            "RUNA_DA_FISSURA" to "ELO_INSPIRACAO",
            "PONTE_DE_GEADA" to "PONTE_FLAMEJANTE",
            // 0.6.0 Etapa 5 (B5.17): técnicas de Voltéria (J.2, local only; the remote stays J.1). Mapped to their alternativeTo.
            "CANHAO_DE_FORJA" to "IMPACTO_ALVORECER",
            "NUCLEO_GIRATORIO" to "IMPACTO_ALVORECER",
            "QUEDA_DA_BIGORNA" to "INVESTIDA_RUBRA",
            "MARTELO_DO_COLOSSO" to "INVESTIDA_RUBRA",
            "FORNALHA_AZUL" to "POSTURA_LEAO",
            "ULTIMO_COMPASSO" to "POSTURA_LEAO",
            "GAIOLA_DE_PRISMAS" to "PRISAO_CRISTAL",
            "SENTENCA_EM_CONTAGEM" to "PRISAO_CRISTAL",
            "FIO_CONDUTOR" to "ELO_INSPIRACAO",
            "IGNICAO_COMPARTILHADA" to "ELO_INSPIRACAO",
            "COLMEIA_DE_LUZ" to "VEU_ESPELHADO",
            "ESPELHO_REVERSO" to "VEU_ESPELHADO",
            "ALVORADA_DUPLA" to "PONTE_FLAMEJANTE",
            // 0.7.0 Etapa 1 (ruleset 5.0-J.4, B14): novo kit base mapeado ao equivalente de 0.2.2.
            "GOLPE_DE_FORJA" to "IMPACTO_ALVORECER",
            "MURALHA_RUBRA" to "POSTURA_LEAO",
            "CLAMOR_DA_FORJA" to "INVESTIDA_RUBRA",
            "AGULHA_DE_CRISTAL" to "PRISAO_CRISTAL",
            "ELO_DE_RESSONANCIA" to "ELO_INSPIRACAO",
            "GATILHO_CONTINUO" to "IMPACTO_ALVORECER",
            "ONDA_DO_SOL_NASCENTE" to "IMPACTO_ALVORECER",
            "DESPERTAR_RUBRO" to "INVESTIDA_RUBRA",
            "FORTALEZA_DA_TERRA" to "POSTURA_LEAO",
            "CRUZ_DO_AMANHECER" to "INVESTIDA_RUBRA",
            "GUARDA_LARGA" to "POSTURA_LEAO",
            "CORTE_DO_OGRO" to "IMPACTO_ALVORECER",
            "LAMINA_DE_FERRO_NEGRO" to "POSTURA_LEAO",
            "VONTADE_DO_REI" to "INVESTIDA_RUBRA",
            "NEVASCA_DE_DIAMANTES" to "PRISAO_CRISTAL",
            "SENTENCA_DA_AURORA" to "ELO_INSPIRACAO",
            "RELICARIO_DE_CRISTAL" to "VEU_ESPELHADO",
            "DRAGAO_DO_CREPUSCULO" to "PRISAO_CRISTAL",
            "GUARDIAO_RUBI" to "VEU_ESPELHADO",
            "PACTO_ANTIGO" to "ELO_INSPIRACAO",
            "TRANSMUTACAO_DE_BATALHA" to "PRISAO_CRISTAL",
            "MURALHA_ALQUIMICA" to "VEU_ESPELHADO",
            "TROCA_EQUIVALENTE" to "ELO_INSPIRACAO"
        )
    )

    val frozenTypes: JsonObject by lazy {
        val text = LegacyViewCompat::class.java.getResourceAsStream(FROZEN_SCHEMA_RESOURCE)!!.use { it.readBytes().toString(Charsets.UTF_8) }
        Json.parseToJsonElement(text).jsonObject.getValue("types").jsonObject
    }

    fun viewLevel(header: String?): Int = header?.trim()?.toIntOrNull() ?: 2

    fun encode(view: RemoteRoomView, viewLevel: Int): String =
        if (viewLevel >= FULL_CLASSIC_VIEW_LEVEL) RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), view)
        else downgrade(RemoteProtocol.json.encodeToJsonElement(RemoteRoomView.serializer(), view), RemoteRoomView.serializer().descriptor).toString()

    fun downgrade(element: JsonElement, descriptor: SerialDescriptor): JsonElement = project(element, descriptor)
        ?: error("Visão sem representação legada: ${descriptor.serialName}")

    private fun name(d: SerialDescriptor) = d.serialName.removeSuffix("?")

    /** Returns null only for a sealed value whose subtype the old client cannot know (dropped from its list). */
    private fun project(element: JsonElement, d: SerialDescriptor): JsonElement? {
        if (element is JsonNull) return element
        return when (d.kind) {
            StructureKind.LIST -> JsonArray(element.jsonArray.mapNotNull { project(it, d.getElementDescriptor(0)) })
            StructureKind.MAP -> {
                val keyD = d.getElementDescriptor(0); val valueD = d.getElementDescriptor(1)
                JsonObject(element.jsonObject.entries.mapNotNull { (k, v) ->
                    val key = if (keyD.kind == SerialKind.ENUM) enumValue(keyD, k) else k
                    project(v, valueD)?.let { key to it }
                }.toMap())
            }
            SerialKind.ENUM -> JsonPrimitive(enumValue(d, element.jsonPrimitive.content))
            StructureKind.CLASS, StructureKind.OBJECT -> projectClass(element.jsonObject, d, keep = emptySet())
            PolymorphicKind.SEALED -> {
                val obj = element.jsonObject
                val discriminator = RemoteProtocol.json.configuration.classDiscriminator
                val type = obj.getValue(discriminator).jsonPrimitive.content
                val known = frozen(d).getValue("subtypes").jsonArray.map { it.jsonPrimitive.content }
                if (type !in known) return null
                val subtypes = d.getElementDescriptor(1)
                projectClass(obj, subtypes.getElementDescriptor(subtypes.getElementIndex(type)), keep = setOf(discriminator))
            }
            else -> element
        }
    }

    private fun projectClass(obj: JsonObject, d: SerialDescriptor, keep: Set<String>): JsonObject {
        val fields = frozen(d).getValue("fields").jsonObject
        val out = LinkedHashMap<String, JsonElement>()
        for ((key, value) in obj) {
            when {
                key in keep -> out[key] = value
                key in fields -> {
                    val projected = project(value, d.getElementDescriptor(d.getElementIndex(key)))
                        ?: error("Campo ${name(d)}.$key sem representação legada.")
                    out[key] = projected
                }
                // else: field unknown to 0.2.2, removed.
            }
        }
        return JsonObject(out)
    }

    private fun enumValue(d: SerialDescriptor, value: String): String {
        val values = frozen(d).getValue("values").jsonArray.map { it.jsonPrimitive.content }
        if (value in values) return value
        return ENUM_FALLBACKS[name(d)]?.get(value) ?: error("Valor ${name(d)}.$value sem equivalente legado.")
    }

    private fun frozen(d: SerialDescriptor): JsonObject =
        frozenTypes[name(d)]?.jsonObject ?: error("Tipo ${name(d)} ausente do esquema 0.2.2.")
}
