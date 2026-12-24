package io.github.opensourceit.bhagavadgita.ui.components

import io.github.opensourceit.bhagavadgita.domain.model.Verse

data class PackedVerseItem<T>(
    val item: T,
    val span: Int
)

fun Verse.logicalSpan(maxColumns: Int = 5): Int =
    if (rangeEnd != null && rangeEnd > verseNumber) {
        (rangeEnd - verseNumber + 1).coerceIn(1, maxColumns)
    } else {
        1
    }

/**
 * Packs sequential single and joint verses into rows targeting [columns] logical slots.
 * Render each row with `Modifier.weight(packed.span.toFloat())` so every row fills 100%
 * width with zero empty gaps while preserving exact relative proportions (1x..5x).
 */
fun <T> packVerseGridRows(
    items: List<T>,
    columns: Int = 5,
    spanOf: (T) -> Int
): List<List<PackedVerseItem<T>>> {
    if (items.isEmpty() || columns <= 0) return emptyList()
    val rows = mutableListOf<List<PackedVerseItem<T>>>()
    var currentRow = mutableListOf<PackedVerseItem<T>>()
    var used = 0

    for (item in items) {
        val span = spanOf(item).coerceIn(1, columns)
        if (currentRow.isNotEmpty() && used + span > columns) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            used = 0
        }
        currentRow.add(PackedVerseItem(item, span))
        used += span
        if (used == columns) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            used = 0
        }
    }
    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }
    return rows
}
