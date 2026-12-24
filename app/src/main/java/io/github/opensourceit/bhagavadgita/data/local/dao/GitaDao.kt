package io.github.opensourceit.bhagavadgita.data.local.dao

import androidx.room.*
import io.github.opensourceit.bhagavadgita.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GitaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapterTranslation(translation: ChapterTranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerse(verse: VerseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerseTranslation(translation: VerseTranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurport(purport: PurportEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFtsVerse(ftsVerse: FtsVerseTranslationEntity)

    @Query("SELECT * FROM verses WHERE verse_id = :id")
    suspend fun getVerseById(id: Int): VerseEntity?

    @Query("SELECT * FROM verse_translations WHERE verse_id = :id AND language = :lang")
    suspend fun getVerseTranslationById(id: Int, lang: String): VerseTranslationEntity?

    @Query("SELECT * FROM purports WHERE verse_id = :id AND language = :lang")
    suspend fun getPurportById(id: Int, lang: String): PurportEntity?

    @Query("DELETE FROM fts_verse_translation WHERE verse_id = :verseId AND language = :lang")
    suspend fun deleteFtsVerse(verseId: Int, lang: String)

    @Query("SELECT * FROM chapters WHERE chapter_id = :id")
    suspend fun getChapterByIdSync(id: Int): ChapterEntity?

    @Query("SELECT COUNT(*) FROM chapters")
    suspend fun getChapterCount(): Int

    @Query("""
        SELECT c.chapter_id, c.chapter_number, c.sanskrit_name, c.verse_count, 
               COALESCE(ct.title, 'Chapter ' || c.chapter_number) as title, 
               COALESCE(ct.subtitle, '') as subtitle,
               ct.transliteration,
               COALESCE(ct.summary, '') as summary,
               COALESCE(ct.tags, '') as tags
        FROM chapters c
        LEFT JOIN chapter_translations ct ON c.chapter_id = ct.chapter_id AND ct.language = :lang
    """)
    fun getChapters(lang: String): Flow<List<ChapterWithTranslation>>

    @Query("""
        SELECT v.verse_id, v.chapter_id, v.verse_number, v.range_end, v.sanskrit, v.transliteration, 
               COALESCE(vt.translation, '') as translation 
        FROM verses v
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id AND vt.language = :lang
        WHERE v.chapter_id = :chapterId
    """)
    fun getVersesForChapter(chapterId: Int, lang: String): Flow<List<VerseSummary>>

    @Query("""
        SELECT v.verse_id, v.chapter_id, v.verse_number, v.range_end, v.sanskrit, v.transliteration,
               COALESCE(vt.translation, '') as translation, 
               COALESCE(vt.word_meanings, '') as word_meanings, 
               COALESCE(p.purport, '') as purport, 
               c.verse_count
        FROM verses v
        INNER JOIN chapters c ON v.chapter_id = c.chapter_id
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id AND vt.language = :lang
        LEFT JOIN purports p ON v.verse_id = p.verse_id AND p.language = :lang
        WHERE v.chapter_id = :chapterId AND v.verse_number = :verseNum
    """)
    fun getVerseDetail(chapterId: Int, verseNum: Int, lang: String): Flow<VerseDetail?>

    @Query("SELECT * FROM verses WHERE chapter_id = :chapterId AND verse_number >= :start AND verse_number <= :end ORDER BY verse_number ASC")
    fun getVersesInRange(chapterId: Int, start: Int, end: Int): Flow<List<VerseEntity>>

    @Query("SELECT * FROM verses WHERE chapter_id = :chapterId AND verse_number <= :verseNum AND range_end >= :verseNum LIMIT 1")
    suspend fun getRangeHeadSync(chapterId: Int, verseNum: Int): VerseEntity?

    @Query("""
        SELECT v.verse_id, v.chapter_id, v.verse_number, v.range_end, v.sanskrit, v.transliteration,
               COALESCE(vt.translation, '') as translation, 
               COALESCE(vt.word_meanings, '') as word_meanings, 
               COALESCE(p.purport, '') as purport, 
               c.verse_count
        FROM verses v
        INNER JOIN chapters c ON v.chapter_id = c.chapter_id
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id AND vt.language = :lang
        LEFT JOIN purports p ON v.verse_id = p.verse_id AND p.language = :lang
        ORDER BY RANDOM() LIMIT 1
    """)
    fun getRandomVerse(lang: String): Flow<VerseDetail?>

    @Query("""
        SELECT v.verse_id, v.chapter_id, v.verse_number, v.range_end, v.sanskrit, v.transliteration,
               COALESCE(vt.translation, '') as translation, 
               COALESCE(vt.word_meanings, '') as word_meanings, 
               COALESCE(p.purport, '') as purport, 
               c.verse_count
        FROM verses v
        INNER JOIN chapters c ON v.chapter_id = c.chapter_id
        INNER JOIN reading_history rh ON v.chapter_id = rh.chapter_id AND v.verse_number = rh.verse_number
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id AND vt.language = :lang
        LEFT JOIN purports p ON v.verse_id = p.verse_id AND p.language = :lang
        WHERE rh.date = :date
        LIMIT 1
    """)
    fun getVerseReadOnDate(date: String, lang: String): Flow<VerseDetail?>

    // Bookmarks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun deleteBookmark(chapterId: Int, verseNum: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE chapter_id = :chapterId AND verse_number = :verseNum)")
    fun isBookmarked(chapterId: Int, verseNum: Int): Flow<Boolean>

    @Query("""
        SELECT v.verse_id, v.chapter_id, v.verse_number, v.range_end, v.sanskrit, v.transliteration,
               COALESCE(vt.translation, '') as translation, 
               COALESCE(vt.word_meanings, '') as word_meanings, 
               COALESCE(p.purport, '') as purport, 
               c.verse_count
        FROM verses v
        INNER JOIN chapters c ON v.chapter_id = c.chapter_id
        LEFT JOIN verse_translations vt ON v.verse_id = vt.verse_id AND vt.language = :lang
        LEFT JOIN purports p ON v.verse_id = p.verse_id AND p.language = :lang
        WHERE v.verse_id IN (:verseIds)
    """)
    fun getVersesByIds(verseIds: List<Int>, lang: String): Flow<List<VerseDetail>>

    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllBookmarksSync(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE chapter_id = :chapterId ORDER BY timestamp DESC")
    fun getBookmarksForChapter(chapterId: Int): Flow<List<BookmarkEntity>>

    @Query("UPDATE bookmarks SET label = :label WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun updateBookmarkLabel(chapterId: Int, verseNum: Int, label: String)

    @Query("UPDATE bookmarks SET collection_id = :collectionId WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun updateBookmarkCollection(chapterId: Int, verseNum: Int, collectionId: Int?)

    @Query("UPDATE bookmarks SET mastery_status = :status WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun updateBookmarkMastery(chapterId: Int, verseNum: Int, status: Int)

    @Query("UPDATE bookmarks SET revisit_count = revisit_count + 1 WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun incrementBookmarkRevisit(chapterId: Int, verseNum: Int)

    @Query("DELETE FROM bookmarks WHERE id IN (:ids)")
    suspend fun deleteBookmarksByIds(ids: List<Int>)

    @Query("UPDATE bookmarks SET collection_id = :collectionId WHERE id IN (:ids)")
    suspend fun moveBookmarksToCollection(ids: List<Int>, collectionId: Int?)

    // Bookmark Collections
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarkCollection(collection: BookmarkCollectionEntity): Long

    @Query("SELECT * FROM bookmark_collections ORDER BY created_at ASC")
    fun getAllBookmarkCollections(): Flow<List<BookmarkCollectionEntity>>

    @Query("SELECT * FROM bookmark_collections")
    suspend fun getAllBookmarkCollectionsSync(): List<BookmarkCollectionEntity>

    @Query("DELETE FROM bookmark_collections WHERE id = :id")
    suspend fun deleteBookmarkCollection(id: Int)

    @Query("UPDATE bookmarks SET collection_id = NULL WHERE collection_id = :collectionId")
    suspend fun clearCollectionFromBookmarks(collectionId: Int)

    @Query("""
        SELECT DISTINCT c.chapter_id, c.chapter_number, c.sanskrit_name, c.verse_count, 
                        ct.title, ct.subtitle, ct.transliteration, ct.summary, ct.tags 
        FROM chapters c
        INNER JOIN chapter_translations ct ON c.chapter_id = ct.chapter_id 
        INNER JOIN bookmarks b ON c.chapter_id = b.chapter_id
        WHERE ct.language = :lang
    """)
    fun getChaptersWithBookmarks(lang: String): Flow<List<ChapterWithTranslation>>

    @Update
    suspend fun updateChapter(chapter: ChapterEntity)

    // Notes
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Query("SELECT * FROM notes WHERE chapter_id = :chapterId AND verse_number = :verseNum AND is_deleted = 0 LIMIT 1")
    fun getNoteForVerse(chapterId: Int, verseNum: Int): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE chapter_id = :chapterId AND verse_number = :verseNum LIMIT 1")
    suspend fun getNoteForVerseSync(chapterId: Int, verseNum: Int): NoteEntity?

    @Query("DELETE FROM notes WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun deleteNote(chapterId: Int, verseNum: Int)

    @Query("UPDATE notes SET is_deleted = 1, deleted_at = :deletedAt WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun softDeleteNote(chapterId: Int, verseNum: Int, deletedAt: Long)

    @Query("UPDATE notes SET is_deleted = 0, deleted_at = NULL WHERE id = :id")
    suspend fun restoreNoteFromTrash(id: Int)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun permanentlyDeleteNote(id: Int)

    @Query("DELETE FROM notes WHERE is_deleted = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM notes WHERE is_deleted = 1 AND deleted_at IS NOT NULL AND deleted_at < :cutoffMs")
    suspend fun purgeOldTrash(cutoffMs: Long)

    @Query("UPDATE notes SET is_pinned = :isPinned WHERE chapter_id = :chapterId AND verse_number = :verseNum")
    suspend fun setNotePinned(chapterId: Int, verseNum: Int, isPinned: Boolean)

    @Query("SELECT * FROM notes WHERE is_deleted = 0 ORDER BY is_pinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE is_deleted = 1 ORDER BY deleted_at DESC")
    fun getTrashedNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllNotesSync(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE chapter_id = :chapterId AND is_deleted = 0 ORDER BY is_pinned DESC, timestamp DESC")
    fun getNotesForChapter(chapterId: Int): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteAndReturnId(note: NoteEntity): Long

    @Query("SELECT * FROM notes WHERE chapter_id = :chapterId AND verse_number = :verseNum AND is_deleted = 0 ORDER BY is_pinned DESC, timestamp DESC")
    fun getNotesForVerseList(chapterId: Int, verseNum: Int): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    fun getNoteById(id: Int): Flow<NoteEntity?>

    @Query("UPDATE notes SET is_deleted = 1, deleted_at = :deletedAt WHERE id = :id")
    suspend fun softDeleteNoteById(id: Int, deletedAt: Long)

    @Query("UPDATE notes SET is_pinned = :isPinned WHERE id = :id")
    suspend fun setNotePinnedById(id: Int, isPinned: Boolean)

    @Query("SELECT * FROM highlights")
    suspend fun getAllHighlightsSync(): List<HighlightEntity>

    // Highlights
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: HighlightEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlightAndReturnId(highlight: HighlightEntity): Long

    @Query("SELECT * FROM highlights WHERE chapter_id = :chapterId AND verse_number = :verseNum AND language = :lang ORDER BY timestamp DESC")
    fun getHighlightsForVerse(chapterId: Int, verseNum: Int, lang: String): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights ORDER BY timestamp DESC")
    fun getAllHighlights(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE TRIM(comment) != '' ORDER BY timestamp DESC")
    fun getAllHighlightsWithComments(): Flow<List<HighlightEntity>>

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlight(id: Int)

    @Query("UPDATE highlights SET color_key = :colorKey WHERE id = :id")
    suspend fun updateHighlightColor(id: Int, colorKey: String)

    @Query("UPDATE highlights SET comment = :comment WHERE id = :id")
    suspend fun updateHighlightComment(id: Int, comment: String)

    @Query("UPDATE highlights SET linked_note_id = :linkedNoteId WHERE id = :id")
    suspend fun updateHighlightLinkedNote(id: Int, linkedNoteId: Int?)

    // Stats
    @Query("SELECT * FROM reading_history")
    suspend fun getAllReadingHistorySync(): List<ReadingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markVerseAsRead(history: ReadingHistoryEntity)

    @Query("SELECT chapter_id, verse_number, range_end FROM verses WHERE range_end IS NOT NULL AND range_end > verse_number")
    suspend fun getGroupedVerseRangesSync(): List<GroupedRangeEntity>

    @Query("SELECT verse_count FROM chapters WHERE chapter_id = :chapterId")
    suspend fun getChapterVerseCountSync(chapterId: Int): Int

    @Query("SELECT DISTINCT verse_number FROM reading_history WHERE chapter_id = :chapterId")
    suspend fun getReadingHistoryVerseNumbersSync(chapterId: Int): List<Int>

    @Query("SELECT COUNT(DISTINCT verse_number) FROM reading_history WHERE chapter_id = :chapterId")
    fun getVersesReadInChapter(chapterId: Int): Flow<Int>

    @Query("""
        SELECT c.chapter_id, c.verse_count, COUNT(DISTINCT rh.verse_number) as read_count
        FROM chapters c
        LEFT JOIN reading_history rh ON rh.chapter_id = c.chapter_id
        GROUP BY c.chapter_id
    """)
    fun getAllChaptersReadingProgress(): Flow<List<ChapterProgressResult>>
}

data class ChapterProgressResult(
    val chapter_id: Int,
    val verse_count: Int,
    val read_count: Int
)

data class GroupedRangeEntity(
    val chapter_id: Int,
    val verse_number: Int,
    val range_end: Int
)

data class ChapterWithTranslation(
    val chapter_id: Int,
    val chapter_number: Int,
    val sanskrit_name: String,
    val verse_count: Int,
    val title: String,
    val subtitle: String,
    val transliteration: String?,
    val summary: String,
    val tags: String
)

data class VerseSummary(
    val verse_id: Int,
    val chapter_id: Int,
    val verse_number: Int,
    val range_end: Int?,
    val sanskrit: String,
    val transliteration: String,
    val translation: String
)

data class VerseDetail(
    val verse_id: Int,
    val chapter_id: Int,
    val verse_number: Int,
    val range_end: Int?,
    val sanskrit: String?,
    val transliteration: String?,
    val translation: String?,
    val word_meanings: String?,
    val purport: String?,
    val verse_count: Int
)
