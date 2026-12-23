package com.example.gitayatharoop.data.local

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.example.gitayatharoop.core.search.index.SearchIndexGenerator
import com.example.gitayatharoop.data.local.dao.GitaDao
import com.example.gitayatharoop.data.local.dao.SearchDao
import com.example.gitayatharoop.data.local.entities.*
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class MetadataChapterJson(
    val chapter_id: Int,
    val chapter_number: Int,
    val sanskrit_name: String,
    val translations: Map<String, MetadataTranslationJson>
)

data class MetadataTranslationJson(
    val title: String,
    val subtitle: String? = null,
    val transliteration: String? = null,
    val summary: String,
    val tags: List<String>? = null
)

data class CommonVersesJson(
    val chapter_id: Int,
    val verses: List<CommonVerseRecord>
)

data class CommonVerseRecord(
    val verse_number: Int,
    val range_end: Int? = null,
    val sanskrit: String,
    val transliteration: String
)

data class LanguageContentJson(
    val chapter_id: Int,
    val verses: List<LanguageVerseRecord>
)

data class LanguageVerseRecord(
    val verse_number: Int,
    val synonyms: String,
    val translation: String,
    val purport: String
)

@Singleton
class JsonDataLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gitaDao: GitaDao,
    private val searchDao: SearchDao,
    private val database: AppDatabase
) {
    private val gson = Gson()

    companion object {
        private const val SEARCH_INDEX_VERSION = "1"
        private const val CONTENT_VERSION = "2"
        private const val METADATA_KEY_VERSION = "search_index_version"
        private const val METADATA_KEY_CONTENT_VERSION = "content_version"
    }

    private fun getMetadataPath() = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.METADATA_DIR}/${GitaDataConstants.Assets.CHAPTERS_METADATA_FILE}"

    private fun getVerseFilePath(chapterNum: Int) = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.VERSES_DIR}/chapter_${String.format(Locale.US, "%02d", chapterNum)}.json"

    private fun getContentFilePath(lang: String, chapterNum: Int) = "${GitaDataConstants.Assets.BASE_PATH}/${GitaDataConstants.Assets.CONTENT_DIR}/$lang/chapter_${String.format(Locale.US, "%02d", chapterNum)}.json"

    suspend fun loadInitialData() {
        withContext(Dispatchers.IO) {
            try {
                val currentContentVersion = searchDao.getMetadata(METADATA_KEY_CONTENT_VERSION)
                val chapterCount = gitaDao.getChapterCount()
                
                if (currentContentVersion == CONTENT_VERSION && chapterCount == GitaDataConstants.TOTAL_CHAPTERS) {
                    Log.d("JsonDataLoader", "Gita content is up-to-date (v$CONTENT_VERSION). Skipping ingestion.")
                } else {
                    // 1. Seed metadata (chapters, books) from chapters.json
                    seedChapterMetadata()

                    // 2. Load common verse data and language content
                    loadVerseData()
                    
                    searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_CONTENT_VERSION, CONTENT_VERSION))
                }

                // 3. Initialize Advanced Search Index
                initializeSearchIndex()

            } catch (e: Exception) {
                Log.e("JsonDataLoader", "Critical error during data seeding: ${e.message}", e)
            }
        }
    }

    private suspend fun loadVerseData() {
        Log.d("JsonDataLoader", "Starting Gita data import from SSOT structure...")

        (1..GitaDataConstants.TOTAL_CHAPTERS).forEach { chapterNum ->
            try {
                database.withTransaction {
                    // Load Common Verses
                    val verseFile = getVerseFilePath(chapterNum)
                    val verseJsonString = readAsset(verseFile) ?: return@withTransaction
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

                            // FTS update logic
                            gitaDao.deleteFtsVerse(verseId, lang)
                            gitaDao.insertFtsVerse(
                                FtsVerseTranslationEntity(
                                    verseId = verseId,
                                    language = lang,
                                    sanskrit = commonV.sanskrit,
                                    translation = langV.translation,
                                    wordMeanings = langV.synonyms,
                                    purport = langV.purport
                                )
                            )
                        }
                    }
                    Log.d("JsonDataLoader", "Successfully loaded Chapter $chapterNum")
                }
            } catch (e: Exception) {
                Log.e("JsonDataLoader", "Failed to process chapter $chapterNum: ${e.message}")
            }
        }
    }

    internal suspend fun initializeSearchIndex() {
        val currentVersion = searchDao.getMetadata(METADATA_KEY_VERSION)
        val indexCount = searchDao.getSearchIndexCount()

        if (currentVersion == SEARCH_INDEX_VERSION && indexCount > 0) {
            Log.d("JsonDataLoader", "Search index is up-to-date. Skipping.")
            return
        }

        Log.d("JsonDataLoader", "Initializing advanced search index...")
        
        try {
            val rawData = searchDao.getAllIndexingData()
            val groupedData = rawData.groupBy { it.verse_id }

            database.withTransaction {
                searchDao.clearSearchIndex()
                
                groupedData.forEach { (verseId, rows) ->
                    val head = rows.first()
                    
                    val translations = rows.filter { it.language != null }.associate { row ->
                        row.language!! to SearchIndexGenerator.VerseTranslationData(
                            wordMeanings = row.word_meanings,
                            translation = row.translation,
                            purport = row.purport
                        )
                    }

                    val records = SearchIndexGenerator.generateAllForVerse(
                        chapterNum = head.chapter_num,
                        verseNum = head.verse_num,
                        sanskrit = head.sanskrit,
                        transliteration = head.transliteration,
                        translations = translations
                    )
                    
                    records.forEach { searchDao.insertSearchIndex(it) }
                }

                searchDao.insertMetadata(SearchIndexMetadataEntity(METADATA_KEY_VERSION, SEARCH_INDEX_VERSION))
            }
            Log.d("JsonDataLoader", "Search index initialization complete.")
        } catch (e: Exception) {
            Log.e("JsonDataLoader", "Failed to initialize search index: ${e.message}", e)
        }
    }

    private suspend fun seedChapterMetadata() {
        Log.d("JsonDataLoader", "Seeding chapter metadata from chapters.json...")
        val metadataPath = getMetadataPath()
        val jsonString = readAsset(metadataPath) ?: return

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
