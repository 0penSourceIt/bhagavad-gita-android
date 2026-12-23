package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.data.local.entities.BookmarkEntity
import com.example.gitayatharoop.ui.components.DeleteConfirmationDialog
import com.example.gitayatharoop.ui.components.EmptyState
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.components.MultiChapterFilterRow
import com.example.gitayatharoop.ui.components.SavedVerseCardHeader
import com.example.gitayatharoop.ui.theme.getContentFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel

@Composable
fun BookmarksScreen(
    viewModel: GitaViewModel,
    onBookmarkClick: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val selectedChapters by viewModel.selectedBookmarkChapters.collectAsState()
    val bookmarksList by viewModel.filteredBookmarks.collectAsState()
    val allBookmarksSet by viewModel.bookmarks.collectAsState()

    var bookmarkToDelete by remember { mutableStateOf<BookmarkEntity?>(null) }

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.bookmarks, currentLanguage),
        onBackClick = onBack,
        showBottomBar = false,
        showViewToggle = false,
        showSearch = false
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MultiChapterFilterRow(
                selectedChapters = selectedChapters,
                currentLanguage = currentLanguage,
                onChapterToggle = { viewModel.toggleBookmarkChapterFilter(it) }
            )

            if (allBookmarksSet.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.BookmarkBorder,
                    title = stringResource(R.string.no_bookmarks_title, currentLanguage),
                    description = stringResource(R.string.no_bookmarks_desc, currentLanguage)
                )
            } else if (bookmarksList.isEmpty()) {
                val formattedSelected = selectedChapters.sorted().joinToString(", ") { it.format(currentLanguage) }
                EmptyState(
                    icon = Icons.Default.BookmarkBorder,
                    title = stringResource(R.string.no_results, currentLanguage),
                    description = stringResource(R.string.no_bookmarks_in_chapters, currentLanguage, formattedSelected)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bookmarksList, key = { "${it.chapterId}_${it.verseNumber}" }) { bookmark ->
                        BookmarkCard(
                            bookmark = bookmark,
                            currentLanguage = currentLanguage,
                            viewModel = viewModel,
                            onClick = { onBookmarkClick(bookmark.chapterId, bookmark.verseNumber) },
                            onDelete = { bookmarkToDelete = bookmark }
                        )
                    }
                }
            }
        }
    }

    bookmarkToDelete?.let { bookmark ->
        DeleteConfirmationDialog(
            title = stringResource(R.string.delete_bookmark, currentLanguage),
            message = stringResource(
                R.string.delete_bookmark_confirm_msg,
                currentLanguage,
                bookmark.chapterId.format(currentLanguage),
                bookmark.verseNumber.format(currentLanguage)
            ),
            confirmLabel = stringResource(R.string.delete, currentLanguage),
            cancelLabel = stringResource(R.string.cancel, currentLanguage),
            onConfirm = {
                viewModel.toggleBookmark(bookmark.chapterId, bookmark.verseNumber)
                bookmarkToDelete = null
            },
            onDismiss = { bookmarkToDelete = null }
        )
    }
}

@Composable
fun BookmarkCard(
    bookmark: BookmarkEntity,
    currentLanguage: String,
    viewModel: GitaViewModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val verseFlow = remember(bookmark.chapterId, bookmark.verseNumber) {
        viewModel.getVerse(bookmark.chapterId, bookmark.verseNumber)
    }
    val verseState = verseFlow.collectAsState(initial = null)
    val verse = verseState.value
    val haptics = rememberAppHaptics()

    ElevatedCard(
        onClick = { haptics.performClick(); onClick() },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SavedVerseCardHeader(
                chapterId = bookmark.chapterId,
                verseNumber = bookmark.verseNumber,
                currentLanguage = currentLanguage,
                deleteContentDescription = stringResource(R.string.delete_bookmark, currentLanguage),
                onDelete = onDelete
            )
            Spacer(modifier = Modifier.height(8.dp))
            val shlokText = verse?.sanskrit?.ifBlank { verse.transliteration } ?: "..."
            Text(
                text = shlokText,
                fontFamily = getContentFontFamily(currentLanguage, isDevanagari = true),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (verse != null && verse.translation.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verse.translation,
                    fontFamily = getContentFontFamily(currentLanguage),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
