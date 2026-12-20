package br.com.ressonancia.core.content

/**
 * 5.0-J.5 (docs/quebra-em-dupla-5.0-J.5.md §7): os números que a política `bridge-9-quebra` acrescenta aos da bridge-8
 * ([BotUtilityCatalogue], que não muda). T até a medição da §9.
 */
object BreakCoordinationCatalogue {
    /**
     * Parceiro sinalizou "Atacar": peso da quebra, na escala dos pesos de [BotUtilityCatalogue.weight] (peso × milésimo). Vale inteiro quando
     * o bot cumpre a sua metade ([ownShare]) e proporcional abaixo dela. 300 = o peso de um bônus útil ao parceiro: meia aposta, porque o
     * golpe só quebra se ele também acertar.
     */
    const val BREAK_WEIGHT = 300L

    /** Acertos que o bot reserva para uma Quebra [threshold]: metade, arredondada para cima. */
    fun ownShare(threshold: Int): Int = (threshold + 1) / 2
}
