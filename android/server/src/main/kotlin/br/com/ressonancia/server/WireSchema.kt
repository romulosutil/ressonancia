package br.com.ressonancia.server

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.*

/**
 * Deterministic description of the wire shape reachable from some root serial descriptors:
 * every class with its fields (type and whether it may be absent), every enum with its values and
 * every sealed hierarchy with its subtypes. Used to freeze what an installed client understands.
 * A byte-identical copy of [describe] produced the frozen 0.2.2 schema (see LegacyViewCompat).
 */
@OptIn(ExperimentalSerializationApi::class)
object WireSchema {
    fun describe(vararg roots: SerialDescriptor): JsonObject {
        val types = sortedMapOf<String, JsonObject>()
        fun name(d: SerialDescriptor) = d.serialName.removeSuffix("?")
        fun ref(d: SerialDescriptor): String = when (d.kind) {
            StructureKind.LIST -> "List<${ref(d.getElementDescriptor(0))}>"
            StructureKind.MAP -> "Map<${ref(d.getElementDescriptor(0))},${ref(d.getElementDescriptor(1))}>"
            else -> name(d)
        } + if (d.isNullable) "?" else ""
        fun visit(d: SerialDescriptor) {
            when (d.kind) {
                StructureKind.LIST -> { visit(d.getElementDescriptor(0)); return }
                StructureKind.MAP -> { visit(d.getElementDescriptor(0)); visit(d.getElementDescriptor(1)); return }
                else -> Unit
            }
            val n = name(d)
            if (n in types) return
            when (d.kind) {
                SerialKind.ENUM -> types[n] = buildJsonObject {
                    put("kind", "ENUM"); put("values", JsonArray((0 until d.elementsCount).map { JsonPrimitive(d.getElementName(it)) }))
                }
                StructureKind.CLASS, StructureKind.OBJECT -> {
                    types[n] = buildJsonObject {
                        put("kind", d.kind.toString())
                        put("fields", JsonObject((0 until d.elementsCount).associate { i ->
                            d.getElementName(i) to buildJsonObject {
                                put("type", ref(d.getElementDescriptor(i))); put("optional", d.isElementOptional(i))
                            }
                        }.toSortedMap()))
                    }
                    (0 until d.elementsCount).forEach { visit(d.getElementDescriptor(it)) }
                }
                PolymorphicKind.SEALED -> {
                    val subtypes = d.getElementDescriptor(1)
                    types[n] = buildJsonObject {
                        put("kind", "SEALED")
                        put("subtypes", JsonArray((0 until subtypes.elementsCount).map { JsonPrimitive(subtypes.getElementName(it)) }.sortedBy { it.content }))
                    }
                    (0 until subtypes.elementsCount).forEach { visit(subtypes.getElementDescriptor(it)) }
                }
                else -> types[n] = buildJsonObject { put("kind", d.kind.toString()) }
            }
        }
        roots.forEach(::visit)
        return buildJsonObject { put("types", JsonObject(types)) }
    }
}
