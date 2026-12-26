package io.github.opensourceit.bhagavadgita.data.local

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import io.github.opensourceit.bhagavadgita.core.search.index.SearchIndexGenerator
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.local.entities.*
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed interface DataLoadState {
    data object Idle : DataLoadState
    data object Loading : DataLoadState
    data object Ready : DataLoadState
    data class Error(val message: String, val cause: Throwable? = null) : DataLoadState
}

data class AppDataUsageBreakdown(
    val totalBytes: Long = 0L,
    val scriptureBytes: Long = 0L,
    val coreSearchIndexBytes: Long = 0L,
    val purportSearchIndexBytes: Long = 0L,
    val userStudyDataBytes: Long = 0L,
    val dbOverheadBytes: Long = 0L,
    val customFontsBytes: Long = 0L,
    val cacheBytes: Long = 0L
)

data class MetadataChapterJson(
    @SerializedName("chapter_id") val chapter_id: Int,
    @SerializedName("chapter_number") val chapter_number: Int,
    @SerializedName("sanskrit_name") val sanskrit_name: String,
    @SerializedName("translations") val translations: Map<String, MetadataTranslationJson>
)

data class MetadataTranslationJson(
    @SerializedName("title") val title: String,
    @SerializedName("subtitle") val subtitle: String? = null,
    @SerializedName("transliteration") val transliteration: String? = null,
    @SerializedName("summary") val summary: String,
    @SerializedName("tags") val tags: List<String>? = null
)

data class CommonVersesJson(
    @SerializedName("chapter_id") val chapter_id: Int,
    @SerializedName("verses") val verses: List<CommonVerseRecord>
)

data class CommonVerseRecord(
    @SerializedName("verse_number") val verse_number: Int,
    @SerializedName("range_end") val range_end: Int? = null,
    @SerializedName("sanskrit") val sanskrit: String,
    @SerializedName("transliteration") val transliteration: String
)

data class LanguageContentJson(
    @SerializedName("chapter_id") val chapter_id: Int,
    @SerializedName("verses") val verses: List<LanguageVerseRecord>
)

data class LanguageVerseRecord(
    @SerializedName("verse_number") val verse_number: Int,
    @SerializedName("synonyms") val synonyms: String,
    @SerializedName("translation") val translation: String,
    @SerializedName("purport") val purport: String
)

@Singleton
class JsonDataLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gitaDao: GitaDao,
    private val searchDao: SearchDao,
    private val database: AppDatabase,
    private val languageManager: io.github.opensourceit.bhagavadgita.core.common.LanguageManager
) {
    private val gson = Gson()
    private val _loadState = MutableStateFlow<DataLoadState>(DataLoadState.Idle)
    val loadState: StateFlow<DataLoadState> = _loadState.asStateFlow()

    companion object {
        private const val SEARCH_INDEX_VERSION = "4"
        private const val CONTENT_VERSION = "8"
        private const val METADATA_KEY_VERSION = "search_index_version"
        private const val METADATA_KEY_CONTENT_VERSION = "content_version"
        private const val METADATA_KEY_PURPORT_TRIGRAMS = "purport_trigrams_enabled"
        private const val METADATA_KEY_CORE_FIELDS = "core_search_enabled"
    }

    private fun getMetadataPath() = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.METADATA_DIR}/${GitaDataConstants.Assets.CHAPTERS_METADATA_FILE}"

    private fun getVerseFilePath(chapterNum: Int) = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.VERSES_DIR}/chapter_${String.format(Locale.US, "%02d", chapterNum)}.json"

    private fun getContentFilePath(lang: String, chapterNum: Int) = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.CONTENT_DIR}/$lang/chapter_${String.format(Locale.US, "%02d", chapterNum)}.json"

    suspend fun loadInitialData() {
        withContext(Dispatchers.IO) {
            _loadState.value = DataLoadState.Loading
            try {
                val currentContentVersion = searchDao.getMetadata(METADATA_KEY_CONTENT_VERSION)
                val chapterCount = gitaDao.getChapterCount()
                
                if (currentContentVersion == CONTENT_VERSION && chapterCount == GitaDataConstants.TOTAL_CHAPTERS) {
                    Log.d("JsonDataLoader", "Gita content is up-to-date (v$CONTENT_VERSION). Skipping ingestion.")
                } else {
                    // 1. Seed metadata (chapters, books) from chapters.json
                    val metadataLoaded = seedChapterMetadata()
                    if (!metadataLoaded) {
                        val message = "Failed to load chapter metadata from assets."
                        Log.e("JsonDataLoader", message)
                        _loadState.value = DataLoadState.Error(message)
                        return@withContext
                    }

                    // 2. Load common verse data and language content
                    val failedChapters = loadVerseData()
                    if (failedChapters.isNotEmpty()) {
                        val message = "Failed to load chapters: ${failedChapters.joinToString(", ")}"
                        Log.e("JsonDataLoader", message)
                        _loadState.value = DataLoadState.Error(message)
                        return@withContext
                    }
                    
                    searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_CONTENT_VERSION, CONTENT_VERSION))
                }

                // 3. Initialize Advanced Search Index
                val indexError = initializeSearchIndex()
                if (indexError != null) {
                    _loadState.value = DataLoadState.Error("Failed to initialize search index.", indexError)
                    return@withContext
                }

                _loadState.value = DataLoadState.Ready
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("JsonDataLoader", "Critical error during data seeding: ${e.message}", e)
                _loadState.value = DataLoadState.Error(e.message ?: "Critical error during data seeding.", e)
            }
        }
    }

    private suspend fun loadVerseData(): List<Int> {
        Log.d("JsonDataLoader", "Starting Gita data import from SSOT structure...")
        val failedChapters = mutableListOf<Int>()

        (1..GitaDataConstants.TOTAL_CHAPTERS).forEach { chapterNum ->
            try {
                database.withTransaction {
                    // Load Common Verses
                    val verseFile = getVerseFilePath(chapterNum)
                    val verseJsonString = readAsset(verseFile)
                        ?: throw IllegalStateException("Missing required asset: $verseFile")
                    val commonVerses: CommonVersesJson = gson.fromJson(verseJsonString, CommonVersesJson::class.java)

                    // VALIDATION
                    JsonValidator.validateCommonVerses(commonVerses).onFailure { error ->
                        Log.e("JsonDataLoader", "Validation failed for $verseFile: ${error.message}")
                    }
                    
                    // Update Chapter Verse Count dynamically based on source data
                    val chapter = gitaDao.getChapterByIdSync(commonVerses.chapter_id)
                    if (chapter != null) {
                        val totalLogicalVerses = commonVerses.verses.sumOf { record ->
                            val rangeEnd = record.range_end
                            if (rangeEnd != null && rangeEnd >= record.verse_number) {
                                1 + (rangeEnd - record.verse_number)
                            } else {
                                1
                            }
                        }
                        gitaDao.updateChapter(chapter.copy(verseCount = totalLogicalVerses))
                    }

                    // Load Language Content for each supported language
                    val languageContentMap = GitaDataConstants.SUPPORTED_LANGUAGES.associateWith { lang ->
                        val contentFile = getContentFilePath(lang, chapterNum)
                        val contentJsonString = readAsset(contentFile)
                        if (contentJsonString != null) {
                            val content: LanguageContentJson = gson.fromJson(contentJsonString, LanguageContentJson::class.java)
                            JsonValidator.validateLanguageContent(content, lang).onFailure { error ->
                                Log.e("JsonDataLoader", "Validation failed for $contentFile: ${error.message}")
                            }
                            content
                        } else null
                    }

                    // Insert Verses
                    commonVerses.verses.forEach { commonV ->
                        val verseId = (commonVerses.chapter_id * 1000) + commonV.verse_number
                        
                        val newVerse = VerseEntity(
                            id = verseId,
                            chapterId = commonVerses.chapter_id,
                            verseNumber = commonV.verse_number,
                            rangeEnd = commonV.range_end,
                            sanskrit = commonV.sanskrit,
                            transliteration = commonV.transliteration
                        )

                        val existingVerse = gitaDao.getVerseById(verseId)
                        if (existingVerse == null || existingVerse != newVerse) {
                            gitaDao.insertVerse(newVerse)
                        }

                        // Handle language content
                        languageContentMap.forEach { (lang, contentJson) ->
                            val langV = contentJson?.verses?.find { it.verse_number == commonV.verse_number } ?: return@forEach

                            val newTranslation = VerseTranslationEntity(
                                verseId = verseId,
                                language = lang,
                                translation = langV.translation,
                                wordMeanings = langV.synonyms
                            )

                            val existingTranslation = gitaDao.getVerseTranslationById(verseId, lang)
                            if (existingTranslation == null || existingTranslation != newTranslation) {
                                gitaDao.insertVerseTranslation(newTranslation)
                            }

                            if (langV.purport.isNotEmpty()) {
                                val newPurport = PurportEntity(
                                    verseId = verseId,
                                    language = lang,
                                    purport = langV.purport
                                )
                                val existingPurport = gitaDao.getPurportById(verseId, lang)
                                if (existingPurport == null || existingPurport != newPurport) {
                                    gitaDao.insertPurport(newPurport)
                                }
                            }
                        }
                    }
                    Log.d("JsonDataLoader", "Successfully loaded Chapter $chapterNum")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("JsonDataLoader", "Failed to process chapter $chapterNum: ${e.message}", e)
                failedChapters.add(chapterNum)
            }
        }
        return failedChapters
    }

    internal suspend fun initializeSearchIndex(): Throwable? {
        val includeCoreFields = languageManager.isCoreSmartSearchEnabled()
        val includePurportTrigrams = languageManager.isPurportSmartSearchEnabled()
        val currentVersion = searchDao.getMetadata(METADATA_KEY_VERSION)
        val currentCoreFlag = searchDao.getMetadata(METADATA_KEY_CORE_FIELDS)
        val currentPurportFlag = searchDao.getMetadata(METADATA_KEY_PURPORT_TRIGRAMS)
        val indexCount = searchDao.getSearchIndexCount()

        if (currentVersion == SEARCH_INDEX_VERSION &&
            currentCoreFlag == includeCoreFields.toString() &&
            currentPurportFlag == includePurportTrigrams.toString() &&
            indexCount > 0
        ) {
            Log.d("JsonDataLoader", "Search index is up-to-date. Skipping.")
            return null
        }

        return rebuildSearchIndex(includePurportTrigrams, includeCoreFields)
    }

    /**
     * Rebuilds the FTS4 search index cleanly (with opt-in Core & Purport controls)
     * and runs SQLite VACUUM afterward so freed storage is immediately returned to the OS.
     */
    suspend fun rebuildSearchIndex(
        includePurportTrigrams: Boolean,
        includeCoreFields: Boolean = languageManager.isCoreSmartSearchEnabled()
    ): Throwable? = withContext(Dispatchers.IO) {
        Log.d("JsonDataLoader", "Rebuilding search index (core=$includeCoreFields, purportTrigrams=$includePurportTrigrams)...")
        try {
            val rawData = searchDao.getAllIndexingData()
            val groupedData = rawData.groupBy { it.verse_id }

            database.withTransaction {
                searchDao.clearSearchIndex()

                groupedData.forEach { (_, rows) ->
                    val head = rows.first()

                    val translations = rows.mapNotNull { row ->
                        val lang = row.language ?: return@mapNotNull null
                        lang to SearchIndexGenerator.VerseTranslationData(
                            wordMeanings = row.word_meanings,
                            translation = row.translation,
                            purport = row.purport
                        )
                    }.toMap()

                    val records = SearchIndexGenerator.generateAllForVerse(
                        chapterNum = head.chapter_num,
                        verseNum = head.verse_num,
                        sanskrit = head.sanskrit,
                        transliteration = head.transliteration,
                        translations = translations,
                        includePurportTrigrams = includePurportTrigrams,
                        includeCoreFields = includeCoreFields
                    )

                    records.forEach { searchDao.insertSearchIndex(it) }
                }

                searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_VERSION, SEARCH_INDEX_VERSION))
                searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_CORE_FIELDS, includeCoreFields.toString()))
                searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_PURPORT_TRIGRAMS, includePurportTrigrams.toString()))
            }

            // Reclaim dead SQLite pages outside transaction
            try {
                database.openHelper.writableDatabase.execSQL("VACUUM")
            } catch (ve: Exception) {
                Log.w("JsonDataLoader", "VACUUM skipped: ${ve.message}")
            }

            Log.d("JsonDataLoader", "Search index rebuild complete (core=$includeCoreFields, purportTrigrams=$includePurportTrigrams).")
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("JsonDataLoader", "Failed to rebuild search index: ${e.message}", e)
            e
        }
    }

    /**
     * On-demand live storage breakdown (runs ONLY when user opens App Data Usage screen or taps Refresh).
     */
    suspend fun computeAppDataUsage(): AppDataUsageBreakdown = withContext(Dispatchers.IO) {
        val db = database.openHelper.readableDatabase
        fun sumQueryBytes(sql: String): Long {
            return try {
                db.query(sql).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                }
            } catch (_: Exception) {
                0L
            }
        }
        fun dirSizeBytes(dir: java.io.File?): Long {
            if (dir == null || !dir.exists()) return 0L
            if (dir.isFile) return dir.length()
            return dir.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
        }

        val scriptureBytes =
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(sanskrit AS BLOB)) + LENGTH(CAST(transliteration AS BLOB))), 0) FROM verses") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(translation AS BLOB)) + LENGTH(CAST(word_meanings AS BLOB))), 0) FROM verse_translations") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(purport AS BLOB))), 0) FROM purports") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(title AS BLOB)) + LENGTH(CAST(summary AS BLOB))), 0) FROM chapter_translations")

        val coreIndexBytes = sumQueryBytes(
            "SELECT COALESCE(SUM(LENGTH(CAST(content_exact AS BLOB)) + LENGTH(CAST(content_roman AS BLOB)) + LENGTH(CAST(content_phonetic AS BLOB)) + LENGTH(CAST(content_trigrams AS BLOB))), 0) FROM search_index_fts WHERE field_type != 'PURPORT'"
        )
        val purportIndexBytes = sumQueryBytes(
            "SELECT COALESCE(SUM(LENGTH(CAST(content_exact AS BLOB)) + LENGTH(CAST(content_roman AS BLOB)) + LENGTH(CAST(content_phonetic AS BLOB)) + LENGTH(CAST(content_trigrams AS BLOB))), 0) FROM search_index_fts WHERE field_type = 'PURPORT'"
        )
        val userDataBytes =
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(title AS BLOB)) + LENGTH(CAST(content AS BLOB)) + LENGTH(CAST(tags AS BLOB))), 0) FROM notes") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(selected_text AS BLOB)) + LENGTH(CAST(comment AS BLOB))), 0) FROM highlights") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(label AS BLOB))), 0) FROM bookmarks") +
            sumQueryBytes("SELECT COALESCE(SUM(LENGTH(CAST(name AS BLOB))), 0) FROM bookmark_collections") +
            sumQueryBytes("SELECT COUNT(*) * 32 FROM reading_history")

        val dbFile = context.getDatabasePath("gita.db")
        val dbDiskBytes = dirSizeBytes(dbFile) +
            dirSizeBytes(java.io.File(dbFile.path + "-wal")) +
            dirSizeBytes(java.io.File(dbFile.path + "-shm"))

        val measuredPayload = scriptureBytes + coreIndexBytes + purportIndexBytes + userDataBytes
        val overheadBytes = (dbDiskBytes - measuredPayload).coerceAtLeast(0L)
        val customFontsBytes = dirSizeBytes(java.io.File(context.filesDir, "custom_fonts"))
        val cacheBytes = dirSizeBytes(context.cacheDir)

        AppDataUsageBreakdown(
            totalBytes = dbDiskBytes + customFontsBytes + cacheBytes,
            scriptureBytes = scriptureBytes,
            coreSearchIndexBytes = coreIndexBytes,
            purportSearchIndexBytes = purportIndexBytes,
            userStudyDataBytes = userDataBytes,
            dbOverheadBytes = overheadBytes,
            customFontsBytes = customFontsBytes,
            cacheBytes = cacheBytes
        )
    }

    /**
     * Returns the real on-disk size of `gita.db` (+ WAL/SHM journal files) in megabytes.
     */
    fun getDatabaseSizeMb(): Float {
        return try {
            val dbFile = context.getDatabasePath("gita.db")
            val walFile = java.io.File(dbFile.path + "-wal")
            val shmFile = java.io.File(dbFile.path + "-shm")
            val totalBytes = (if (dbFile.exists()) dbFile.length() else 0L) +
                (if (walFile.exists()) walFile.length() else 0L) +
                (if (shmFile.exists()) shmFile.length() else 0L)
            totalBytes / (1024f * 1024f)
        } catch (_: Exception) {
            0f
        }
    }

    private suspend fun seedChapterMetadata(): Boolean {
        Log.d("JsonDataLoader", "Seeding chapter metadata from chapters.json...")
        val metadataPath = getMetadataPath()
        val jsonString = readAsset(metadataPath) ?: return false

        val type = object : com.google.gson.reflect.TypeToken<List<MetadataChapterJson>>() {}.type
        val chapters: List<MetadataChapterJson> = gson.fromJson(jsonString, type)

        database.withTransaction {
            gitaDao.insertBook(BookEntity(1, "Bhagavad Gita"))

            chapters.forEach { chapterJson ->
                gitaDao.insertChapter(
                    ChapterEntity(
                        id = chapterJson.chapter_id,
                        bookId = 1,
                        chapterNumber = chapterJson.chapter_number,
                        sanskritName = chapterJson.sanskrit_name,
                        verseCount = 0 // Derived from verses JSON later
                    )
                )

                chapterJson.translations.forEach { (lang, trans) ->
                    gitaDao.insertChapterTranslation(
                        ChapterTranslationEntity(
                            chapterId = chapterJson.chapter_id,
                            language = lang,
                            title = trans.title,
                            subtitle = trans.subtitle ?: "",
                            transliteration = trans.transliteration,
                            summary = trans.summary,
                            tags = trans.tags?.joinToString(",") ?: ""
                        )
                    )
                }
            }
        }
        return true
    }

    private fun readAsset(path: String): String? {
        return try {
            context.assets.open(path).bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            Log.w("JsonDataLoader", "Could not read asset: $path")
            null
        }
    }
}
