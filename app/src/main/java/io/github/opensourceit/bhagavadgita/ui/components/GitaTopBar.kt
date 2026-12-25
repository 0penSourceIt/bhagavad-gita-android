package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.core.common.format
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.R

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GitaTopBar(
    title: String,
    currentLanguage: String,
    isGridView: Boolean,
    isDarkTheme: Boolean = false,
    isBookmarked: Boolean = false,
    onLanguageChange: (String) -> Unit,
    onToggleView: () -> Unit,
    onSetGridColumns: (Int) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onSearchClick: () -> Unit,
    onBookmarkClick: () -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    showSearch: Boolean = true,
    showViewToggle: Boolean = true,
    showLanguage: Boolean = true,
    showThemeToggle: Boolean = true,
    showBookmark: Boolean = false,
    subtitle: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.background,
    enableTopBarSpotlight: Boolean = false
) {
    var showGridOptions by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()

    Surface(
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 80.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = { haptics.performClick(); onBackClick() },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back, currentLanguage),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = 28.sp
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            // Actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showBookmark) {
                    IconButton(
                        onClick = { haptics.performClick(); onBookmarkClick() }, 
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = stringResource(R.string.bookmark, currentLanguage),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (showThemeToggle) {
                    IconButton(
                        onClick = { haptics.performClick(); onToggleTheme() }, 
                        modifier = Modifier
                            .size(44.dp)
                            .spotlightTarget(SpotlightKey.TOPBAR_THEME, enabled = enableTopBarSpotlight)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.Nightlight,
                            contentDescription = stringResource(R.string.toggle_theme, currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (showLanguage) {
                    LanguageCycleButton(
                        currentLanguage = currentLanguage,
                        onLanguageChange = onLanguageChange,
                        modifier = Modifier.spotlightTarget(
                            SpotlightKey.TOPBAR_LANGUAGE,
                            enabled = enableTopBarSpotlight
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (showViewToggle) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .spotlightTarget(
                                    SpotlightKey.TOPBAR_LIST_GRID,
                                    enabled = enableTopBarSpotlight
                                )
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = { haptics.performClick(); onToggleView() },
                                    onLongClick = { haptics.performHeavyClick(); showGridOptions = true }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isGridView) Icons.AutoMirrored.Filled.List else Icons.Default.GridView,
                                contentDescription = stringResource(R.string.toggle_view, currentLanguage),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showGridOptions,
                            onDismissRequest = { showGridOptions = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.columns_count, currentLanguage, 2.format(currentLanguage))) },
                                onClick = { 
                                    haptics.performClick()
                                    onSetGridColumns(2)
                                    showGridOptions = false 
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.columns_count, currentLanguage, 3.format(currentLanguage))) },
                                onClick = { 
                                    haptics.performClick()
                                    onSetGridColumns(3)
                                    showGridOptions = false 
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.columns_count, currentLanguage, 4.format(currentLanguage))) },
                                onClick = { 
                                    haptics.performClick()
                                    onSetGridColumns(4)
                                    showGridOptions = false 
                                }
                            )
                        }
                    }
                }

                if (showSearch) {
                    IconButton(
                        onClick = { haptics.performClick(); onSearchClick() }, 
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.search, currentLanguage),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageCycleButton(
    currentLanguage: String,
    onLanguageChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val current = AppLanguage.fromCode(currentLanguage)
    Surface(
        onClick = {
            haptics.performClick()
            onLanguageChange(current.next().code)
        },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
        modifier = modifier.size(52.dp, 40.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = current.shortBadge,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
