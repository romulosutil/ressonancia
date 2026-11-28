package br.com.ressonancia.prototype.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** D4-FIX: a regra pura que o [WordSafeText] usa para recusar uma quebra de linha no meio da palavra ("Mont/ar deck"). */
class WordSafeTextTest {
    @Test fun breakBetweenWordsIsAccepted() {
        // "Montar " | "deck": a linha 0 termina depois do espaço.
        assertFalse(splitsAWord("Montar deck", listOf(7, 11)))
        // Quebra explícita: "Desbloquear\n" | "40 ◆".
        assertFalse(splitsAWord("Desbloquear\n40 ◆", listOf(12, 16)))
        // Uma linha só.
        assertFalse(splitsAWord("Alternativa", listOf(11)))
    }

    @Test fun breakInsideAWordIsRefused() {
        assertTrue(splitsAWord("Montar deck", listOf(4, 7, 11)))             // "Mont" | "ar " | "deck"
        assertTrue(splitsAWord("Desbloquear\n40 ◆", listOf(10, 12, 16)))      // "Desbloquea" | "r\n" | "40 ◆"
        assertTrue(splitsAWord("Investida Rubra", listOf(8, 10, 15)))        // "Investid" | "a " | "Rubra"
        assertTrue(splitsAWord("Bronze", listOf(5, 6)))                       // "Bronz" | "e"
    }
}
