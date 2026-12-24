package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
    ) {
        Surface(
            shape = PillShape,
            color = colors.bottomNavContainer,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            NavigationBar(
                containerColor = AppPalette.Transparent,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .height(68.dp)
                    .padding(horizontal = 6.dp)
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

                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1
                            )
                        },
                        selected = isSelected,
                        onClick = {
                            haptics.performClick()
                            onClick()
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.bottomNavContent,
                            unselectedIconColor = colors.bottomNavUnselected,
                            selectedTextColor = colors.bottomNavContent,
                            unselectedTextColor = colors.bottomNavUnselected,
                            indicatorColor = colors.bottomNavContent.copy(alpha = 0.16f)
                        )
                    )
                }
            }
        }
    }
}
