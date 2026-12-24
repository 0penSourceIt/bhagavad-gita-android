package io.github.opensourceit.bhagavadgita.data.repository

import android.util.Log
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchField
import io.github.opensourceit.bhagavadgita.core.search.normalization.SearchNormalizationEngine
import io.github.opensourceit.bhagavadgita.core.search.retrieval.*
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchResult
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkCollectionEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.BookmarkEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.HighlightEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.NoteEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.ReadingHistoryEntity
import io.github.opensourceit.bhagavadgita.data.local.entities.SearchIndexFtsEntity
import io.github.opensourceit.bhagavadgita.domain.model.Chapter
import io.github.opensourceit.bhagavadgita.domain.model.Verse
import io.github.opensourceit.bhagavadgita.domain.repository.GitaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

import java.util.concurrent.atomic.AtomicReference

class GitaRepositoryImpl @Inject constructor(
    private val gitaDao: GitaDao,
    private val searchDao: SearchDao
) : GitaRepository {

    private data class SearchCache(
        val query: String,
        val mode: SearchMode,
        val language: String,
        val candidates: List<SearchIndexFtsEntity>
    )

    private val searchCache = AtomicReference<SearchCache?>(null)

    init {
        CoroutineScope(Dispatchers.IO).launch {
            performHistoricalBackfill()
        }
    }

    private suspend fun performHistoricalBackfill() {
        try {
            val groupedRanges = gitaDao.getGroupedVerseRangesSync()
            if (groupedRanges.isEmpty()) return
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            for (range in groupedRanges) {
                val existingVerses = gitaDao.getReadingHistoryVerseNumbersSync(range.chapter_id)
                if (existingVerses.contains(range.verse_number)) {
                    for (vNum in (range.verse_number + 1)..range.range_end) {
                        if (!existingVerses.contains(vNum)) {
                            gitaDao.markVerseAsRead(
                                ReadingHistoryEntity(
                                    chapterId = range.chapter_id,
                                    verseNumber = vNum,
                                    date = date
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("GitaRepositoryImpl", "Historical reading backfill failed: ${e.message}", e)
        }
    }

    override fun searchAdvanced(
        query: String, 
        mode: SearchMode, 
        uiLanguage: String,
        allowedFields: Set<SearchField>?
    ): Flow<List<SearchMatch>> = flow {
        val querySet = SearchQueryBuilder.buildQuerySet(query) ?: run {
            emit(emptyList())
            return@flow
        }

        val cached = searchCache.get()
        val candidates = if (cached != null && cached.query == query && cached.mode == mode && cached.language == uiLanguage) {
            cached.candidates
        } else {
            val fetched = searchDao.searchIndexAdvanced(
                exactQuery = querySet.exact,
                normalizedQuery = querySet.normalized,
                romanQuery = querySet.roman,
                phoneticQuery = querySet.phonetic,
                trigramQuery = querySet.trigram
            )
            searchCache.set(SearchCache(query, mode, uiLanguage, fetched))
            fetched
        }

        val normalizedQuery = SearchNormalizationEngine.normalize(query)

        val results = candidates
            .filter { entity ->
                // 0. Strict language isolation: match active search language + shared Sanskrit (shlok/translit)
                if (entity.language != uiLanguage && entity.language != "sa") {
                    return@filter false
                }

                // 1. Apply mode filter (Legacy)
                val modeMatch = when (mode) {
                    SearchMode.SHLOK -> entity.fieldType == "SHLOK" || entity.fieldType == "TRANSLITERATION"
                    SearchMode.TRANSLATION -> entity.fieldType == "TRANSLATION" || entity.fieldType == "BHAVARTH" || entity.fieldType == "PURPORT"
                    SearchMode.ALL -> true
                }
                if (!modeMatch) return@filter false

                // 2. Apply Strict Field Eligibility
                if (allowedFields != null) {
                    val field = try { SearchField.valueOf(entity.fieldType) } catch (_: Exception) { null }
                    if (field != null && !allowedFields.contains(field)) {
                        return@filter false
                    }
                }
                true
            }
            .mapNotNull { entity -> SearchMatchMapper.classifyAndScore(entity, normalizedQuery, uiLanguage) }
            .groupBy { it.verseId }
            .map { (_, matches) ->
                // Aggregate multiple field matches for the same verse with small multi-field boost
                val bestMatch = matches.maxBy { it.score }
                val allFields = matches.map { it.primaryField }.toSet()
                val allMatchTypes = matches.flatMap { it.matchTypes }.toSet()
                val multiFieldBoost = 1f + (allFields.size - 1).coerceAtLeast(0) * 0.08f

                bestMatch.copy(
                    score = bestMatch.score * multiFieldBoost,
                    matchedFields = allFields,
                    matchTypes = allMatchTypes
                )
            }
            .sortedByDescending { it.score }

        emit(results)
    }

    override fun getChapters(language: String): Flow<List<Chapter>> {
        return gitaDao.getChapters(language).map { list ->
            list.map { 
                Chapter(
                    id = it.chapter_id, 
                    number = it.chapter_number, 
                    name = it.title, 
                    subtitle = it.subtitle,
                    sanskritName = it.sanskrit_name,
                    transliteration = it.transliteration,
                    summary = it.summary,
                    verseCount = it.verse_count,
                    tags = it.tags.split(",").filter { tag -> tag.isNotEmpty() }
                )
            }
        }
    }

    override fun getVersesForChapter(chapterId: Int, language: String): Flow<List<Verse>> {
        return gitaDao.getVersesForChapter(chapterId, language).map { list ->
            val result = mutableListOf<Verse>()
            val processedVerses = mutableSetOf<Int>()

            list.forEach { summary ->
                if (summary.verse_number in processedVerses) return@forEach

                result.add(
                    Verse(
                        id = summary.verse_id,
                        chapterId = summary.chapter_id,
                        verseNumber = summary.verse_number,
                        rangeEnd = summary.range_end,
                        sanskrit = summary.sanskrit,
                        transliteration = summary.transliteration,
                        wordMeanings = "", 
                        translation = summary.translation,
                        purport = "",
                        totalVersesInChapter = 0
                    )
                )
                
                if (summary.range_end != null) {
                    for (i in summary.verse_number..summary.range_end) processedVerses.add(i)
                } else {
                    processedVerses.add(summary.verse_number)
                }
            }
            result
        }
    }

    override fun getVerseDetail(chapterId: Int, verseNumber: Int, language: String): Flow<Verse?> {
        return flow {
            val head = gitaDao.getRangeHeadSync(chapterId, verseNumber)
            emit(head?.verseNumber ?: verseNumber)
        }.flatMapLatest { headVerseNum ->
            gitaDao.getVerseDetail(chapterId, headVerseNum, language).flatMapLatest { detail ->
                if (detail == null) return@flatMapLatest flowOf(null)

                // Effective range end from DB
                val effectiveRangeEnd = detail.range_end

                if (effectiveRangeEnd != null) {
                    gitaDao.getVersesInRange(chapterId, detail.verse_number, effectiveRangeEnd).map { entities ->
                        Verse(
                            id = detail.verse_id,
                            chapterId = detail.chapter_id,
                            verseNumber = detail.verse_number,
                            rangeEnd = effectiveRangeEnd,
                            sanskrit = detail.sanskrit ?: "",
                            transliteration = detail.transliteration ?: "",
                            wordMeanings = detail.word_meanings ?: "",
                            translation = detail.translation ?: "",
                            purport = detail.purport ?: "",
                            totalVersesInChapter = detail.verse_count,
                            combinedVerses = entities.map { 
                                io.github.opensourceit.bhagavadgita.domain.model.CombinedVerseData(it.verseNumber, it.sanskrit, it.transliteration)
                            }
                        )
                    }
                } else {
                    flowOf(
                        Verse(
                            id = detail.verse_id,
                            chapterId = detail.chapter_id,
                            verseNumber = detail.verse_number,
                            rangeEnd = null,
                            sanskrit = detail.sanskrit ?: "",
                            transliteration = detail.transliteration ?: "",
                            wordMeanings = detail.word_meanings ?: "",
                            translation = detail.translation ?: "",
                            purport = detail.purport ?: "",
                            totalVersesInChapter = detail.verse_count
                        )
                    )
                }
            }
        }
    }

    override fun getVersesByIds(verseIds: List<Int>, language: String): Flow<List<Verse>> {
        return gitaDao.getVersesByIds(verseIds, language).map { list ->
            list.map { detail ->
                Verse(
                    id = detail.verse_id,
                    chapterId = detail.chapter_id,
                    verseNumber = detail.verse_number,
                    rangeEnd = detail.range_end,
                    sanskrit = detail.sanskrit ?: "",
                    transliteration = detail.transliteration ?: "",
                    wordMeanings = detail.word_meanings ?: "",
                    translation = detail.translation ?: "",
                    purport = detail.purport ?: "",
                    totalVersesInChapter = detail.verse_count
                )
            }
        }
    }

    override fun getRandomVerse(language: String): Flow<Verse?> {
        return gitaDao.getRandomVerse(language).map { detail ->
            detail?.let {
                Verse(
                    id = it.verse_id,
                    chapterId = it.chapter_id,
                    verseNumber = it.verse_number,
                    rangeEnd = it.range_end,
                    sanskrit = it.sanskrit ?: "",
                    transliteration = it.transliteration ?: "",
                    wordMeanings = it.word_meanings ?: "",
                    translation = it.translation ?: "",
                    purport = it.purport ?: "",
                    totalVersesInChapter = it.verse_count
                )
            }
        }
    }

    override fun getVerseReadOnDate(date: String, language: String): Flow<Verse?> {
        return gitaDao.getVerseReadOnDate(date, language).map { detail ->
            detail?.let {
                Verse(
                    id = it.verse_id,
                    chapterId = it.chapter_id,
                    verseNumber = it.verse_number,
                    rangeEnd = it.range_end,
                    sanskrit = it.sanskrit ?: "",
                    transliteration = it.transliteration ?: "",
                    wordMeanings = it.word_meanings ?: "",
                    translation = it.translation ?: "",
                    purport = it.purport ?: "",
                    totalVersesInChapter = it.verse_count
                )
            }
        }
    }

    override fun searchVerses(query: String, language: String): Flow<List<SearchResult>> {
        // Map advanced results back to legacy model for compatibility if needed
        return searchAdvanced(query, SearchMode.ALL, language).map { matches ->
            matches.map { match ->
                SearchResult(
                    verse_id = match.verseId,
                    chapter_id = match.chapterNum,
                    verse_number = match.verseNum,
                    sanskrit = "", // Snippet could go here
                    translation = match.snippet ?: ""
                )
            }
        }
    }

    override suspend fun toggleBookmark(chapterId: Int, verseNumber: Int) {
        val exists = gitaDao.isBookmarked(chapterId, verseNumber).first()
        if (exists) {
            gitaDao.deleteBookmark(chapterId, verseNumber)
        } else {
            gitaDao.insertBookmark(BookmarkEntity(chapterId = chapterId, verseNumber = verseNumber))
        }
    }

    override fun isBookmarked(chapterId: Int, verseNumber: Int): Flow<Boolean> = gitaDao.isBookmarked(chapterId, verseNumber)

    override fun getAllBookmarks(): Flow<List<BookmarkEntity>> = gitaDao.getAllBookmarks()

    override fun getBookmarksForChapter(chapterId: Int): Flow<List<BookmarkEntity>> = gitaDao.getBookmarksForChapter(chapterId)

    override fun getChaptersWithBookmarks(language: String): Flow<List<Chapter>> {
        return gitaDao.getChaptersWithBookmarks(language).map { list ->
            list.map {
                Chapter(
                    id = it.chapter_id, 
                    number = it.chapter_number, 
                    name = it.title, 
                    subtitle = it.subtitle,
                    sanskritName = it.sanskrit_name,
                    transliteration = it.transliteration,
                    summary = it.summary,
                    verseCount = it.verse_count,
                    tags = it.tags.split(",").filter { tag -> tag.isNotEmpty() }
                )
            }
        }
    }

    override suspend fun updateBookmarkLabel(chapterId: Int, verseNumber: Int, label: String) {
        gitaDao.updateBookmarkLabel(chapterId, verseNumber, label.trim())
    }

    override suspend fun updateBookmarkCollection(chapterId: Int, verseNumber: Int, collectionId: Int?) {
        gitaDao.updateBookmarkCollection(chapterId, verseNumber, collectionId)
    }

    override suspend fun updateBookmarkMastery(chapterId: Int, verseNumber: Int, status: Int) {
        gitaDao.updateBookmarkMastery(chapterId, verseNumber, status)
    }

    override suspend fun incrementBookmarkRevisit(chapterId: Int, verseNumber: Int) {
        gitaDao.incrementBookmarkRevisit(chapterId, verseNumber)
    }

    override suspend fun deleteBookmarksByIds(ids: List<Int>) {
        if (ids.isNotEmpty()) gitaDao.deleteBookmarksByIds(ids)
    }

    override suspend fun moveBookmarksToCollection(ids: List<Int>, collectionId: Int?) {
        if (ids.isNotEmpty()) gitaDao.moveBookmarksToCollection(ids, collectionId)
    }

    override fun getAllBookmarkCollections(): Flow<List<BookmarkCollectionEntity>> =
        gitaDao.getAllBookmarkCollections()

    override suspend fun createBookmarkCollection(name: String, colorKey: String): Long {
        return gitaDao.insertBookmarkCollection(
            BookmarkCollectionEntity(name = name.trim(), colorKey = colorKey)
        )
    }

    override suspend fun deleteBookmarkCollection(id: Int) {
        gitaDao.clearCollectionFromBookmarks(id)
        gitaDao.deleteBookmarkCollection(id)
    }

    override suspend fun saveNote(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String,
        title: String,
        isPinned: Boolean
    ) {
        val trimmed = content.trim()
        val trimmedTitle = title.trim()
        if (trimmed.isEmpty()) {
            gitaDao.deleteNote(chapterId, verseNumber)
        } else {
            val existing = gitaDao.getNoteForVerseSync(chapterId, verseNumber)
            val now = System.currentTimeMillis()
            if (existing != null) {
                gitaDao.insertNote(
                    existing.copy(
                        content = trimmed,
                        title = trimmedTitle,
                        isPinned = isPinned,
                        isDeleted = false,
                        deletedAt = null,
                        timestamp = now,
                        updatedAt = now,
                        tags = tags
                    )
                )
            } else {
                gitaDao.insertNote(
                    NoteEntity(
                        chapterId = chapterId,
                        verseNumber = verseNumber,
                        content = trimmed,
                        title = trimmedTitle,
                        isPinned = isPinned,
                        timestamp = now,
                        updatedAt = now,
                        tags = tags
                    )
                )
            }
        }
    }

    override suspend fun restoreNote(note: NoteEntity) {
        gitaDao.insertNote(note.copy(isDeleted = false, deletedAt = null))
    }

    override suspend fun deleteNote(chapterId: Int, verseNumber: Int) {
        gitaDao.deleteNote(chapterId, verseNumber)
    }

    override suspend fun softDeleteNote(chapterId: Int, verseNumber: Int) {
        gitaDao.softDeleteNote(chapterId, verseNumber, System.currentTimeMillis())
    }

    override suspend fun restoreNoteFromTrash(id: Int) {
        gitaDao.restoreNoteFromTrash(id)
    }

    override suspend fun permanentlyDeleteNote(id: Int) {
        gitaDao.permanentlyDeleteNote(id)
    }

    override suspend fun emptyTrash() {
        gitaDao.emptyTrash()
    }

    override suspend fun purgeOldTrash(maxAgeDays: Int) {
        val cutoff = System.currentTimeMillis() - (maxAgeDays.toLong() * 24L * 60L * 60L * 1000L)
        gitaDao.purgeOldTrash(cutoff)
    }

    override suspend fun setNotePinned(chapterId: Int, verseNumber: Int, isPinned: Boolean) {
        gitaDao.setNotePinned(chapterId, verseNumber, isPinned)
    }

    override fun getNoteForVerse(chapterId: Int, verseNumber: Int): Flow<NoteEntity?> = gitaDao.getNoteForVerse(chapterId, verseNumber)

    override fun getAllNotes(): Flow<List<NoteEntity>> = gitaDao.getAllNotes()

    override fun getTrashedNotes(): Flow<List<NoteEntity>> = gitaDao.getTrashedNotes()

    override fun getNotesForChapter(chapterId: Int): Flow<List<NoteEntity>> = gitaDao.getNotesForChapter(chapterId)

    override suspend fun exportJournalBackup(): io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload {
        return io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload(
            version = 2,
            notes = gitaDao.getAllNotesSync(),
            highlights = gitaDao.getAllHighlightsSync(),
            bookmarks = gitaDao.getAllBookmarksSync(),
            collections = gitaDao.getAllBookmarkCollectionsSync(),
            readingHistory = gitaDao.getAllReadingHistorySync()
        )
    }

    override suspend fun importJournalBackup(payload: io.github.opensourceit.bhagavadgita.core.common.JournalBackupPayload) {
        payload.collections.forEach { gitaDao.insertBookmarkCollection(it) }
        payload.bookmarks.forEach { gitaDao.insertBookmark(it) }
        payload.notes.forEach { gitaDao.insertNote(it) }
        payload.highlights.forEach { gitaDao.insertHighlight(it) }
        payload.readingHistory.orEmpty().forEach { gitaDao.markVerseAsRead(it) }
    }

    override suspend fun saveNewNoteAndReturnId(
        chapterId: Int,
        verseNumber: Int,
        content: String,
        tags: String,
        title: String,
        isPinned: Boolean
    ): Long {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return 0L
        val now = System.currentTimeMillis()
        return gitaDao.insertNoteAndReturnId(
            NoteEntity(
                chapterId = chapterId,
                verseNumber = verseNumber,
                content = trimmed,
                title = title.trim(),
                isPinned = isPinned,
                timestamp = now,
                updatedAt = now,
                tags = tags
            )
        )
    }

    override suspend fun updateNoteById(
        note: NoteEntity,
        content: String,
        tags: String,
        title: String,
        isPinned: Boolean
    ) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            gitaDao.softDeleteNoteById(note.id, System.currentTimeMillis())
        } else {
            val now = System.currentTimeMillis()
            gitaDao.insertNote(
                note.copy(
                    content = trimmed,
                    title = title.trim(),
                    tags = tags,
                    isPinned = isPinned,
                    timestamp = now,
                    updatedAt = now,
                    isDeleted = false,
                    deletedAt = null
                )
            )
        }
    }

    override suspend fun softDeleteNoteById(id: Int) {
        gitaDao.softDeleteNoteById(id, System.currentTimeMillis())
    }

    override suspend fun setNotePinnedById(id: Int, isPinned: Boolean) {
        gitaDao.setNotePinnedById(id, isPinned)
    }

    override fun getNotesForVerseList(chapterId: Int, verseNumber: Int): Flow<List<NoteEntity>> =
        gitaDao.getNotesForVerseList(chapterId, verseNumber)

    override fun getNoteById(id: Int): Flow<NoteEntity?> = gitaDao.getNoteById(id)

    override suspend fun saveHighlight(
        chapterId: Int,
        verseNumber: Int,
        language: String,
        fieldType: String,
        selectedText: String,
        colorKey: String
    ) {
        saveHighlightAndReturnId(chapterId, verseNumber, language, fieldType, selectedText, colorKey)
    }

    override suspend fun saveHighlightAndReturnId(
        chapterId: Int,
        verseNumber: Int,
        language: String,
        fieldType: String,
        selectedText: String,
        colorKey: String,
        comment: String,
        linkedNoteId: Int?
    ): Long {
        val trimmed = selectedText.trim()
        if (trimmed.isEmpty()) return 0L
        return gitaDao.insertHighlightAndReturnId(
            HighlightEntity(
                chapterId = chapterId,
                verseNumber = verseNumber,
                language = language,
                fieldType = fieldType,
                selectedText = trimmed,
                colorKey = colorKey,
                timestamp = System.currentTimeMillis(),
                comment = comment.trim(),
                linkedNoteId = linkedNoteId
            )
        )
    }

    override suspend fun deleteHighlight(id: Int) {
        gitaDao.deleteHighlight(id)
    }

    override suspend fun restoreHighlight(highlight: HighlightEntity) {
        gitaDao.insertHighlight(highlight)
    }

    override suspend fun updateHighlightColor(id: Int, colorKey: String) {
        gitaDao.updateHighlightColor(id, colorKey)
    }

    override suspend fun updateHighlightComment(id: Int, comment: String) {
        gitaDao.updateHighlightComment(id, comment.trim())
    }

    override suspend fun updateHighlightLinkedNote(id: Int, linkedNoteId: Int?) {
        gitaDao.updateHighlightLinkedNote(id, linkedNoteId)
    }

    override fun getHighlightsForVerse(chapterId: Int, verseNumber: Int, language: String): Flow<List<HighlightEntity>> =
        gitaDao.getHighlightsForVerse(chapterId, verseNumber, language)

    override fun getAllHighlights(): Flow<List<HighlightEntity>> = gitaDao.getAllHighlights()

    override fun getAllHighlightsWithComments(): Flow<List<HighlightEntity>> =
        gitaDao.getAllHighlightsWithComments()

    override suspend fun markVerseAsRead(chapterId: Int, verseNumber: Int, rangeEnd: Int?) {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val end = rangeEnd ?: verseNumber
        for (vNum in verseNumber..end) {
            gitaDao.markVerseAsRead(ReadingHistoryEntity(chapterId = chapterId, verseNumber = vNum, date = date))
        }
    }

    override fun getReadingProgress(chapterId: Int): Flow<Int> {
        return getAllReadingProgress().map { it[chapterId] ?: 0 }
    }

    override fun getAllReadingProgress(): Flow<Map<Int, Int>> {
        return gitaDao.getAllChaptersReadingProgress().map { rows ->
            rows.associate { row ->
                val pct = if (row.verse_count <= 0) 0 else (row.read_count * 100) / row.verse_count
                row.chapter_id to pct.coerceIn(0, 100)
            }
        }
    }
}
