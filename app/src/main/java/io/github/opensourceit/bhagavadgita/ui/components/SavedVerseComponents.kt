package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.data.local.GitaDataConstants

private const val ALL_CHAPTERS_FILTER_ID = 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiChapterFilterRow(
    selectedChapters: Set<Int>,
    currentLanguage: String,
    onChapterToggle: (Int) -> Unit,
    totalChapters: Int = GitaDataConstants.TOTAL_CHAPTERS,
    chapterCounts: Map<Int, Int> = emptyMap()
) {
    val allLabel = stringResource(R.string.all_chapters, currentLanguage)
    val chapterPrefix = stringResource(R.string.chapter, currentLanguage)
    val haptics = rememberAppHaptics()
    val totalCount = chapterCounts.values.sum()
    val orderedChapters = if (chapterCounts.isNotEmpty()) {
        val withItems = (1..totalChapters).filter { (chapterCounts[it] ?: 0) > 0 }
        val empty = (1..totalChapters).filter { (chapterCounts[it] ?: 0) == 0 }
        withItems + empty
    } else {
        (1..totalChapters).toList()
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "ch_all") {
            val isAllSelected = selectedChapters.isEmpty()
            ChapterFilterChip(
                label = if (chapterCounts.isNotEmpty()) "$allLabel: ${totalCount.format(currentLanguage)}" else allLabel,
                selected = isAllSelected,
                onClick = {
                    haptics.performLightClick()
                    onChapterToggle(ALL_CHAPTERS_FILTER_ID)
                }
            )
        }
        items(items = orderedChapters, key = { "ch_$it" }) { chNum ->
            val count = chapterCounts[chNum]
            val chipLabel = if (chapterCounts.isNotEmpty()) {
                "$chapterPrefix ${chNum.format(currentLanguage)}: ${(count ?: 0).format(currentLanguage)}"
            } else {
                "$chapterPrefix ${chNum.format(currentLanguage)}"
            }
            ChapterFilterChip(
                label = chipLabel,
                selected = selectedChapters.contains(chNum),
                onClick = {
                    haptics.performLightClick()
                    onChapterToggle(chNum)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
fun SavedVerseCardHeader(
    chapterId: Int,
    verseNumber: Int,
    currentLanguage: String,
    deleteContentDescription: String,
    onDelete: () -> Unit
) {
    val haptics = rememberAppHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${stringResource(R.string.chapter, currentLanguage)} ${chapterId.format(currentLanguage)}, ${stringResource(R.string.verse, currentLanguage)} ${verseNumber.format(currentLanguage)}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        IconButton(
            onClick = {
                haptics.performHeavyClick()
                onDelete()
            },
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = deleteContentDescription,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel)
            }
        }
    )
}
