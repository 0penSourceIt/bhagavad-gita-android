package io.github.opensourceit.bhagavadgita.core.common

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.ReadingHistoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpodghatAndBackupV2Test {

    @Test
    fun upodghatAssetLoadsAuthenticSectionsForAllThreeLanguages() {
        val assetFile = listOf(
            java.io.File("src/main/assets/gita_data/content/upodghat.json"),
            java.io.File("app/src/main/assets/gita_data/content/upodghat.json")
        ).first { it.exists() }
        val json = assetFile.readText(Charsets.UTF_8)
        for (lang in listOf("mr", "hi", "en")) {
            val sections = UpodghatRepository.parseSections(json, lang)
            assertEquals("Expected 3 sections for $lang", 3, sections.size)
            assertTrue("Expected substantial intro text for $lang", sections.first().content.length > 50_000)
            assertTrue("Expected non-empty title for $lang", sections.first().title.isNotBlank())
        }
    }

    @Test
    fun fullBackupV2RoundTripsReadingHistoryAndPreferences() {
        val original = JournalBackupPayload(
            version = 2,
            notes = listOf(NoteEntity(id = 1, chapterId = 2, verseNumber = 47, content = "Duty", title = "Karma")),
            highlights = listOf(HighlightEntity(id = 1, chapterId = 12, verseNumber = 17, language = "mr", fieldType = "TRANSLATION", selectedText = "भक्त", colorKey = "#E57373", comment = "Nice")),
            bookmarks = listOf(BookmarkEntity(id = 1, chapterId = 18, verseNumber = 66, label = "Memorize", masteryStatus = 2)),
            collections = listOf(BookmarkCollectionEntity(id = 1, name = "Core", colorKey = "GOLD")),
            readingHistory = listOf(ReadingHistoryEntity(chapterId = 2, verseNumber = 47, date = "2026-12-24")),
            preferences = UserPreferencesBackup(
                language = "mr",
                themeMode = "DARK",
                baseFontSize = 18f,
                showSynonyms = true,
                boldShlok = true,
                lastReadChapter = 12,
                lastReadVerse = 17,
                lastScreen = "verse_reader/12/17"
            )
        )
        val json = JournalBackupHelper.encode(original)
        val decoded = JournalBackupHelper.decode(json)
        assertNotNull(decoded)
        assertEquals(2, decoded!!.version)
        assertEquals(1, decoded.readingHistory.size)
        assertEquals(2, decoded.readingHistory[0].chapterId)
        assertEquals("mr", decoded.preferences?.language)
        assertEquals("DARK", decoded.preferences?.themeMode)
        assertEquals(12, decoded.preferences?.lastReadChapter)
        assertEquals("#E57373", decoded.highlights[0].colorKey)
    }
}
