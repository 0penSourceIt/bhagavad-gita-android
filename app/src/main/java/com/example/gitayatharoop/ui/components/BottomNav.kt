package com.example.gitayatharoop.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.R

import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.core.common.rememberAppHaptics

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
    val containerColor = colors.bottomNavContainer
    val contentColor = colors.bottomNavContent
    val unselectedColor = colors.bottomNavUnselected

    val labels = listOf(
        stringResource(R.string.nav_home, currentLanguage),
        stringResource(R.string.chapters, currentLanguage),
        stringResource(R.string.search, currentLanguage),
        stringResource(R.string.profile, currentLanguage)
    )

    val haptics = rememberAppHaptics()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding() // Use system nav bar padding
            .padding(start = 24.dp, end = 24.dp, bottom = 8.dp) // Slightly above system nav bar
    ) {
        Surface(
            shape = RoundedCornerShape(50.dp), // Perfect Pill
            color = containerColor,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp, // High elevation for premium feel
            modifier = Modifier.fillMaxWidth()
        ) {
            NavigationBar(
                containerColor = AppPalette.Transparent,
                tonalElevation = 0.dp,
                modifier = Modifier.height(72.dp).padding(horizontal = 8.dp)
            ) {
                NavigationBarItem(
                    icon = { 
                        Icon(
                            if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home, 
                            contentDescription = labels[0],
                            modifier = Modifier.size(22.dp)
                        ) 
                    },
                    label = { Text(labels[0]) },
                    selected = selectedTab == 0,
                    onClick = { haptics.performClick(); onHomeClick() },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = contentColor,
                        unselectedIconColor = unselectedColor,
                        selectedTextColor = contentColor,
                        unselectedTextColor = unselectedColor,
                        indicatorColor = contentColor.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            if (selectedTab == 1) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook, 
                            contentDescription = labels[1],
                            modifier = Modifier.size(22.dp)
                        ) 
                    },
                    label = { Text(labels[1]) },
                    selected = selectedTab == 1,
                    onClick = { haptics.performClick(); onChaptersClick() },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = contentColor,
                        unselectedIconColor = unselectedColor,
                        selectedTextColor = contentColor,
                        unselectedTextColor = unselectedColor,
                        indicatorColor = contentColor.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            if (selectedTab == 2) Icons.Filled.Search else Icons.Outlined.Search, 
                            contentDescription = labels[2],
                            modifier = Modifier.size(22.dp)
                        ) 
                    },
                    label = { Text(labels[2]) },
                    selected = selectedTab == 2,
                    onClick = { haptics.performClick(); onSearchClick() },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = contentColor,
                        unselectedIconColor = unselectedColor,
                        selectedTextColor = contentColor,
                        unselectedTextColor = unselectedColor,
                        indicatorColor = contentColor.copy(alpha = 0.1f)
                    )
                )
                NavigationBarItem(
                    icon = { 
                        Icon(
                            if (selectedTab == 4) Icons.Filled.Person else Icons.Outlined.Person, 
                            contentDescription = labels[3],
                            modifier = Modifier.size(22.dp)
                        ) 
                    },
                    label = { Text(labels[3]) },
                    selected = selectedTab == 4,
                    onClick = { haptics.performClick(); onProfileClick() },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = contentColor,
                        unselectedIconColor = unselectedColor,
                        selectedTextColor = contentColor,
                        unselectedTextColor = unselectedColor,
                        indicatorColor = contentColor.copy(alpha = 0.1f)
                    )
                )
            }
        }
    }
}
