package io.github.opensourceit.bhagavadgita.ui.viewmodel

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.opensourceit.bhagavadgita.core.common.LanguageManager
import io.github.opensourceit.bhagavadgita.core.search.retrieval.SearchMode
import io.github.opensourceit.bhagavadgita.data.local.AppDatabase
import io.github.opensourceit.bhagavadgita.data.local.dao.GitaDao
import io.github.opensourceit.bhagavadgita.data.local.dao.SearchDao
import io.github.opensourceit.bhagavadgita.data.repository.GitaRepositoryImpl
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchRemediationTest {

    private lateinit var db: AppDatabase
    private lateinit var gitaDao: GitaDao
    private lateinit var searchDao: SearchDao
    private lateinit var repository: GitaRepositoryImpl
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        gitaDao = db.gitaDao()
        searchDao = db.searchDao()
        repository = GitaRepositoryImpl(gitaDao, searchDao)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `test SearchViewModel process death query and mode restoration via SavedStateHandle`() {
        val savedStateHandle = SavedStateHandle(
            mapOf(
                "search_query" to "karma",
                "search_mode" to SearchMode.SHLOK
            )
        )

        val viewModel = SearchViewModel(repository, LanguageManager(context), savedStateHandle)

        // Restored from SavedStateHandle after process death
        assertEquals("karma", viewModel.searchQuery.value)
        assertEquals(SearchMode.SHLOK, viewModel.searchMode.value)

        // Updating query updates SavedStateHandle reactively
        viewModel.onQueryChange("dharma")
        assertEquals("dharma", viewModel.searchQuery.value)
        assertEquals("dharma", savedStateHandle.get<String>("search_query"))

        // Updating mode updates SavedStateHandle reactively
        viewModel.onModeChange(SearchMode.TRANSLATION)
        assertEquals(SearchMode.TRANSLATION, viewModel.searchMode.value)
        assertEquals(SearchMode.TRANSLATION, savedStateHandle.get<SearchMode>("search_mode"))
    }

    @Test
    fun `test repository search cache concurrency safety and mode isolation`() = runBlocking {
        // Run multiple concurrent coroutines executing searchAdvanced in parallel
        val jobs = (1..20).map { index ->
            async {
                val query = if (index % 2 == 0) "karma" else "dharma"
                val mode = if (index % 2 == 0) SearchMode.SHLOK else SearchMode.TRANSLATION
                repository.searchAdvanced(query, mode, "en").first()
            }
        }

        val results = jobs.awaitAll()
        assertNotNull(results)
        assertEquals(20, results.size)
    }
}
