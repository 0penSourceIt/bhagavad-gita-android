package io.github.opensourceit.bhagavadgita.domain.model

data class Verse(
    val id: Int,
    val chapterId: Int,
    val verseNumber: Int,
    val rangeEnd: Int? = null,
    val sanskrit: String, // If grouped, this will contain all shloks with numbers
    val transliteration: String,
    val wordMeanings: String,
    val translation: String,
    val purport: String,
    val totalVersesInChapter: Int,
    val combinedVerses: List<CombinedVerseData>? = null
)

data class CombinedVerseData(
    val verseNumber: Int,
    val sanskrit: String,
    val transliteration: String
)
