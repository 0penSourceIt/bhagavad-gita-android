package io.github.opensourceit.bhagavadgita.ui.navigation

import android.content.Context
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SessionPersistenceTest {

    @Test
    fun `last screen and tab persist across LanguageManager instances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val writer = LanguageManager(context)
        writer.saveLastScreen(Screen.VerseReader.createRoute(2, 47))
        writer.saveLastMainTab(2)

        val reader = LanguageManager(context)
        assertEquals("verse_reader/2/47", reader.getLastScreen())
        assertEquals(2, reader.getLastMainTab())
    }

    @Test
    fun `resolveRestorableRoute accepts valid app screens and skips onboarding`() {
        assertEquals("main_pager", resolveRestorableRoute(Screen.MainPager.route, null))
        assertEquals("bookmarks", resolveRestorableRoute(Screen.Bookmarks.route, null))
        assertEquals("notes", resolveRestorableRoute(Screen.Notes.route, null))
        assertEquals("guru_parampara", resolveRestorableRoute(Screen.GuruParampara.route, null))

        val verseArgs = Bundle().apply {
            putInt("chapterId", 18)
            putInt("verseId", 66)
        }
        assertEquals("verse_reader/18/66", resolveRestorableRoute(Screen.VerseReader.route, verseArgs))

        val chapterArgs = Bundle().apply { putInt("chapterId", 2) }
        assertEquals("chapter_detail/2", resolveRestorableRoute(Screen.ChapterDetail.route, chapterArgs))
        assertEquals("verse_list/2", resolveRestorableRoute(Screen.VerseList.route, chapterArgs))

        val invalidChapter = Bundle().apply { putInt("chapterId", 99) }
        assertNull(resolveRestorableRoute(Screen.ChapterDetail.route, invalidChapter))
        assertNull(resolveRestorableRoute(Screen.Welcome.route, null))
        assertNull(resolveRestorableRoute(Screen.OnboardingPager.route, null))
        assertNull(resolveRestorableRoute(Screen.Personalize.route, null))
    }

    @Test
    fun `extractChapterIdFromVerseReaderRoute validates bounds`() {
        assertEquals(2, extractChapterIdFromVerseReaderRoute("verse_reader/2/47"))
        assertEquals(18, extractChapterIdFromVerseReaderRoute("verse_reader/18/66"))
        assertNull(extractChapterIdFromVerseReaderRoute("verse_reader/19/1"))
        assertNull(extractChapterIdFromVerseReaderRoute("chapter_detail/2"))
    }
}
