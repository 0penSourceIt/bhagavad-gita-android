package io.github.opensourceit.bhagavadgita.data.local

object JsonValidator {

    private val VALID_LANGUAGES = setOf("en", "hi", "mr")

    fun validateCommonVerses(common: CommonVersesJson): Result<Unit> {
        val chapterId = common.chapter_id
        val prefix = "Chapter $chapterId Common Validation: "

        if (chapterId !in 1..18) {
            return Result.failure(Exception("$prefix Invalid chapter_id"))
        }

        val verseNumbers = mutableListOf<Int>()
        common.verses.forEach { v ->
            verseNumbers.add(v.verse_number)
            v.range_end?.let { end ->
                if (end <= v.verse_number) {
                    return Result.failure(Exception("$prefix Verse ${v.verse_number} has invalid range_end $end"))
                }
                for (i in (v.verse_number + 1)..end) {
                    verseNumbers.add(i)
                }
            }
        }

        if (verseNumbers.size != verseNumbers.toSet().size) {
            return Result.failure(Exception("$prefix Duplicate verse numbers found (check ranges)"))
        }

        common.verses.forEach { verse ->
            if (verse.sanskrit.isBlank()) {
                return Result.failure(Exception("$prefix Verse ${verse.verse_number} has empty Sanskrit text"))
            }
        }

        return Result.success(Unit)
    }

    fun validateLanguageContent(content: LanguageContentJson, lang: String): Result<Unit> {
        val chapterId = content.chapter_id
        val prefix = "Chapter $chapterId Language ($lang) Validation: "

        if (lang !in VALID_LANGUAGES) {
            return Result.failure(Exception("$prefix Invalid language code: $lang"))
        }

        if (chapterId !in 1..18) {
            return Result.failure(Exception("$prefix Invalid chapter_id"))
        }

        return Result.success(Unit)
    }
}
