package com.example

import com.example.audio.TurkishSpeechMatcher
import com.example.data.CurriculumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MinikCurriculumAndSpeechTest {

    @Test
    fun turkishNumbers_cover1To100Correctly() {
        assertEquals("bir", CurriculumCatalog.numberInTurkish(1))
        assertEquals("on", CurriculumCatalog.numberInTurkish(10))
        assertEquals("on beş", CurriculumCatalog.numberInTurkish(15))
        assertEquals("yirmi üç", CurriculumCatalog.numberInTurkish(23))
        assertEquals("elli", CurriculumCatalog.numberInTurkish(50))
        assertEquals("doksan dokuz", CurriculumCatalog.numberInTurkish(99))
        assertEquals("yüz", CurriculumCatalog.numberInTurkish(100))
    }

    @Test
    fun speechMatcher_extractsSpokenNumbers() {
        assertEquals(3, TurkishSpeechMatcher.extractNumber("üç elma var"))
        assertEquals(15, TurkishSpeechMatcher.extractNumber("on beş"))
        assertEquals(7, TurkishSpeechMatcher.extractNumber("7"))
        assertEquals(42, TurkishSpeechMatcher.extractNumber("kırk iki"))
    }

    @Test
    fun speechMatcher_matchesWordsAndSimpleSentences() {
        assertTrue(TurkishSpeechMatcher.matchesWord("kedi", "Kedi"))
        assertTrue(TurkishSpeechMatcher.matchesWord("ben su istiyorum", "su"))
        assertTrue(TurkishSpeechMatcher.matchesWord("kırmızı top", "Top"))
        assertTrue(TurkishSpeechMatcher.matchesWord("yemek", "yemk"))
    }
}
