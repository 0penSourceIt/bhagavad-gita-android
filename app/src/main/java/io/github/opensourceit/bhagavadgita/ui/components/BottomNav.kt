package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape

/**
 * Single Source of Truth for primary bottom navigation tabs (replaces magic indices 0, 1, 2, 4).
 */
enum class MainTab(
    val pageIndex: Int,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(0, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    CHAPTERS(1, R.string.chapters, Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    SEARCH(2, R.string.search, Icons.Rounded.Search, Icons.Outlined.Search),
    PROFILE(3, R.string.profile, Icons.Rounded.Person, Icons.Outlined.Person);

    companion object {
        fun fromLegacyIndex(index: Int): MainTab = when (index) {
            1 -> CHAPTERS
            2 -> SEARCH
            3, 4 -> PROFILE
            else -> HOME
        }

        fun fromPageIndex(page: Int): MainTab =
            entries.firstOrNull { it.pageIndex == page } ?: HOME
    }
}

@Composable
fun AppBottomNavigationBar(
    currentLanguage: String,
    selectedTab: Int = 0,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val colors = AppColors.current
    val activeTab = MainTab.fromLegacyIndex(selectedTab)
    val haptics = rememberAppHaptics()

    // Adaptive frosted glass styling derived dynamically from outer navbar pill luminance (zero hardcoding!)
    val isDarkPill = colors.bottomNavContainer.luminance() < 0.5f
    val outerRim = remember(isDarkPill) {
        BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                if (isDarkPill) {
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
                } else {
                    listOf(Color.White.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.14f))
                }
            )
        )
    }
    val glassFill = remember(isDarkPill, colors.bottomNavContent) {
        Brush.verticalGradient(
            if (isDarkPill) {
                listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))
            } else {
                listOf(
                    colors.bottomNavContent.copy(alpha = 0.18f),
                    colors.bottomNavContent.copy(alpha = 0.09f)
                )
            }
        )
    }
    val glassRim = remember(isDarkPill) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                if (isDarkPill) {
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
                } else {
                    listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.16f))
                }
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
    ) {
        Surface(
            shape = PillShape,
            color = colors.bottomNavContainer,
            border = outerRim,
            tonalElevation = 0.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == activeTab
                    val label = stringResource(tab.labelRes, currentLanguage)
                    val onClick = when (tab) {
                        MainTab.HOME -> onHomeClick
                        MainTab.CHAPTERS -> onChaptersClick
                        MainTab.SEARCH -> onSearchClick
                        MainTab.PROFILE -> onProfileClick
                    }
                    val tintColor = if (isSelected) {
                        colors.bottomNavContent
                    } else {
                        colors.bottomNavUnselected
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(PillShape)
                            .then(
                                if (isSelected) {
                                    Modifier
                                        .background(brush = glassFill, shape = PillShape)
                                        .border(glassRim, shape = PillShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    haptics.performClick()
                                    onClick()
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    // Subtle optical lens magnification under glass (GPU-only, 0 layout shift)
                                    val s = if (isSelected) 1.07f else 1f
                                    scaleX = s
                                    scaleY = s
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                tint = tintColor,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = label,
                                color = tintColor,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
