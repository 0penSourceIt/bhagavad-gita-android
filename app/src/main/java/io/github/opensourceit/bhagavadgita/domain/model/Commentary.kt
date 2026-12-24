package io.github.opensourceit.bhagavadgita.domain.model

data class Commentary(
    val id: Int,
    val verseId: Int,
    val author: String,
    val language: String,
    val commentary: String
)
