package io.github.opensourceit.bhagavadgita.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeChild
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.DeviceCapability
import io.github.opensourceit.bhagavadgita.core.common.NavbarStyle
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppColors
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.LocalNavbarStyle
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import kotlin.math.abs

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

/**
 * Shared frosted glass style for Haze backdrop blur (API 31+, >= 6GB RAM).
 */
@Composable
fun rememberBottomNavHazeStyle(): HazeStyle {
    val colors = AppColors.current
    return remember(colors.bottomNavContainer) {
        HazeStyle(
            tint = colors.bottomNavContainer.copy(alpha = 0.56f),
            blurRadius = 24.dp,
            noiseFactor = 0.08f
        )
    }
}

@Composable
fun AppBottomNavigationBar(
    currentLanguage: String,
    selectedTab: Int = 0,
    onHomeClick: () -> Unit = {},
    onChaptersClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    hazeState: HazeState? = null,
    /** Deferred pager position reader so MainPagerScreen NEVER recomposes on swipe frames. */
    liveSwipePositionProvider: (() -> Float)? = null,
    isUserSwipingProvider: (() -> Boolean)? = null
) {
    val colors = AppColors.current
    val navbarStyle = LocalNavbarStyle.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val activeTab = MainTab.fromLegacyIndex(selectedTab)
    val targetIndex = activeTab.pageIndex.toFloat()
    val haptics = rememberAppHaptics()

    val isClassic = navbarStyle == NavbarStyle.CLASSIC
    val isInvertedClassic = navbarStyle == NavbarStyle.INVERTED_CLASSIC
    val isOpaqueClassic = isClassic || isInvertedClassic
    val isTinted = navbarStyle == NavbarStyle.TINTED_GLASS
    val isLightAppTheme = colors.bottomNavContainer.luminance() >= 0.5f

    // Classic: solid theme-matched elevated bar (distinct in White, Sepia, Dark & AMOLED, zero blur).
    // Inverted Classic: original high-contrast Black-on-Light / White-on-Dark bar with saffron accents.
    // Tinted & Frosted: elevated translucent frosted glass bar (untouched).
    val barContainerColor = when (navbarStyle) {
        NavbarStyle.CLASSIC -> colors.bottomNavClassicContainer
        NavbarStyle.INVERTED_CLASSIC -> if (isLightAppTheme) Color.Black else Color.White
        NavbarStyle.TINTED_GLASS, NavbarStyle.FROSTED_GLASS -> colors.bottomNavContainer
    }
    val barSelectedContentColor = when (navbarStyle) {
        NavbarStyle.CLASSIC -> colors.bottomNavClassicSelected
        NavbarStyle.INVERTED_CLASSIC -> if (isLightAppTheme) AppPalette.SaffronWarm else AppPalette.Saffron
        NavbarStyle.TINTED_GLASS, NavbarStyle.FROSTED_GLASS -> colors.bottomNavContent
    }
    val barUnselectedContentColor = when (navbarStyle) {
        NavbarStyle.CLASSIC -> colors.bottomNavUnselected
        NavbarStyle.INVERTED_CLASSIC -> if (isLightAppTheme) Color.White.copy(alpha = 0.66f) else Color.Black.copy(alpha = 0.58f)
        NavbarStyle.TINTED_GLASS, NavbarStyle.FROSTED_GLASS -> colors.bottomNavUnselected
    }

    val canUseTrueBlur = remember(context) { DeviceCapability.canUseTrueBlur(context) }
    val useHazeBlur = navbarStyle.usesGlassBlur && canUseTrueBlur && hazeState != null
    val hazeStyle = if (useHazeBlur) rememberBottomNavHazeStyle() else null

    // Continuous indicator position (0f..3f)
    val indicatorPos = remember { Animatable(targetIndex) }
    val currentTargetIndex by rememberUpdatedState(targetIndex)
    val currentSwipeProvider by rememberUpdatedState(liveSwipePositionProvider)
    val currentSwipingProvider by rememberUpdatedState(isUserSwipingProvider)

    if (isOpaqueClassic) {
        // Fast Classic / Inverted Classic path: zero snapshotFlow / swipe tracking overhead!
        LaunchedEffect(targetIndex) {
            if (abs(indicatorPos.value - targetIndex) > 0.001f) {
                indicatorPos.snapTo(targetIndex)
            }
        }
    } else {
        // Glass path: single persistent snapshotFlow collector (never cancels/restarts mid-swipe!)
        LaunchedEffect(Unit) {
            snapshotFlow {
                val swipeProv = currentSwipeProvider
                val swipingProv = currentSwipingProvider
                if (swipeProv != null && swipingProv != null) {
                    Triple(swipingProv(), swipeProv(), currentTargetIndex)
                } else {
                    Triple(false, currentTargetIndex, currentTargetIndex)
                }
            }.collect { (swiping, swipePos, target) ->
                if (swiping) {
                    indicatorPos.snapTo(swipePos.coerceIn(0f, MainTab.entries.lastIndex.toFloat()))
                } else if (abs(indicatorPos.value - target) > 0.001f) {
                    indicatorPos.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = 340f
                        )
                    )
                }
            }
        }
    }

    val isDarkPill = barContainerColor.luminance() < 0.5f

    // Outer navbar rim per selected style (Tinted / Frosted / Classic / Inverted Classic)
    val outerRim = remember(navbarStyle, isDarkPill, barSelectedContentColor, colors.bottomNavClassicBorder) {
        when (navbarStyle) {
            NavbarStyle.TINTED_GLASS -> BorderStroke(
                width = 1.dp,
                color = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.28f else 0.24f)
            )
            NavbarStyle.CLASSIC -> BorderStroke(
                width = 1.dp,
                color = colors.bottomNavClassicBorder
            )
            NavbarStyle.INVERTED_CLASSIC -> BorderStroke(
                width = 0.75.dp,
                color = if (isDarkPill) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
            )
            NavbarStyle.FROSTED_GLASS -> {
                val edgeBase = if (isDarkPill) Color.White else Color.Black
                val topAlpha = if (isDarkPill) 0.28f else 0.18f
                val bottomAlpha = 0.10f
                BorderStroke(
                    width = 0.9.dp,
                    brush = Brush.verticalGradient(
                        listOf(edgeBase.copy(alpha = topAlpha), edgeBase.copy(alpha = bottomAlpha))
                    )
                )
            }
        }
    }

    // Inner sliding lens fill per selected style
    val lensFill = remember(navbarStyle, isDarkPill, barSelectedContentColor) {
        when (navbarStyle) {
            NavbarStyle.TINTED_GLASS -> {
                val tint = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.16f else 0.12f)
                Brush.verticalGradient(listOf(tint, tint))
            }
            NavbarStyle.CLASSIC -> {
                val pillFill = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.18f else 0.14f)
                Brush.verticalGradient(listOf(pillFill, pillFill))
            }
            NavbarStyle.INVERTED_CLASSIC -> {
                val pillFill = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.16f else 0.11f)
                Brush.verticalGradient(listOf(pillFill, pillFill))
            }
            NavbarStyle.FROSTED_GLASS -> {
                if (isDarkPill) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.09f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.05f),
                            Color.Black.copy(alpha = 0.03f)
                        )
                    )
                }
            }
        }
    }

    // Inner sliding lens border rim per selected style
    val lensRim = remember(navbarStyle, isDarkPill, barSelectedContentColor) {
        when (navbarStyle) {
            NavbarStyle.TINTED_GLASS -> BorderStroke(
                width = 1.dp,
                color = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.34f else 0.26f)
            )
            NavbarStyle.CLASSIC -> BorderStroke(
                width = 0.9.dp,
                color = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.34f else 0.30f)
            )
            NavbarStyle.INVERTED_CLASSIC -> BorderStroke(
                width = 0.75.dp,
                color = barSelectedContentColor.copy(alpha = if (isDarkPill) 0.28f else 0.22f)
            )
            NavbarStyle.FROSTED_GLASS -> {
                if (isDarkPill) {
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.46f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.22f)
                            )
                        )
                    )
                } else {
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.06f),
                                Color.Black.copy(alpha = 0.10f)
                            )
                        )
                    )
                }
            }
        }
    }

    val outerFallbackBg = when {
        isOpaqueClassic -> barContainerColor
        isTinted -> barContainerColor.copy(alpha = if (isDarkPill) 0.88f else 0.92f)
        else -> barContainerColor.copy(alpha = if (isDarkPill) 0.84f else 0.88f)
    }
    val tabCount = MainTab.entries.size
    val gapDp = 4.dp
    val padHDp = 6.dp
    val padVDp = 5.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
    ) {
        Surface(
            shape = PillShape,
            color = if (useHazeBlur) Color.Transparent else outerFallbackBg,
            border = outerRim,
            tonalElevation = 0.dp,
            // Zero shadowElevation behind translucent hazeChild so Android's downward key-light
            // drop shadow cannot bleed through the light/white frosted glass pill!
            shadowElevation = if (useHazeBlur) 0.dp else if (isClassic) {
                if (isDarkPill) 10.dp else 6.dp
            } else if (isInvertedClassic) 6.dp else if (isDarkPill) 10.dp else 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (useHazeBlur && hazeState != null && hazeStyle != null) {
                        Modifier
                            .clip(PillShape)
                            .hazeChild(
                                state = hazeState,
                                shape = PillShape,
                                style = hazeStyle
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = padHDp, vertical = padVDp)
                ) {
                    val gapPx = with(density) { gapDp.toPx() }
                    val slotWidthDp = (maxWidth - gapDp * (tabCount - 1)) / tabCount
                    val slotWidthPx = with(density) { slotWidthDp.toPx() }
                    val liftPx = with(density) { (-1.8).dp.toPx() }

                    // 1. Single active capsule behind all 4 tabs
                    // Classic / Inverted Classic: pure zero-recomposition GPU translation!
                    // Glass modes: liquid horizontal stretch during glide!
                    Box(
                        modifier = Modifier
                            .width(slotWidthDp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val currentPos = indicatorPos.value
                                translationX = currentPos * (slotWidthPx + gapPx)
                                if (!isOpaqueClassic) {
                                    val travelDelta = abs(currentPos - targetIndex).coerceIn(0f, 1.5f)
                                    scaleX = 1f + (travelDelta * 0.10f).coerceAtMost(0.14f)
                                    scaleY = if (travelDelta > 0.05f) 0.96f else 1f
                                }
                            }
                            .clip(PillShape)
                            .background(brush = lensFill, shape = PillShape)
                            .border(lensRim, shape = PillShape)
                    )

                    // 2. Interactive tabs
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(gapDp)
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

                            // Classic / Inverted Classic skip all per-frame lens lerp & 3D rotationY math!
                            val tintColor = if (isOpaqueClassic) {
                                if (isSelected) barSelectedContentColor else barUnselectedContentColor
                            } else {
                                val signedOffset = (tab.pageIndex.toFloat() - indicatorPos.value).coerceIn(-1f, 1f)
                                val dist = abs(signedOffset)
                                val lensFactor = (1f - dist) * (1f - dist)
                                lerp(
                                    start = barUnselectedContentColor,
                                    stop = barSelectedContentColor,
                                    fraction = lensFactor
                                )
                            }
                            val useSelectedStyle = if (isOpaqueClassic) {
                                isSelected
                            } else {
                                val dist = abs((tab.pageIndex.toFloat() - indicatorPos.value).coerceIn(-1f, 1f))
                                val lensFactor = (1f - dist) * (1f - dist)
                                val travelDelta = abs(indicatorPos.value - targetIndex)
                                lensFactor > 0.5f || (isSelected && travelDelta < 0.01f)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(PillShape)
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
                                        .then(
                                            if (isOpaqueClassic) {
                                                Modifier
                                            } else {
                                                Modifier.graphicsLayer {
                                                    val currentPos = indicatorPos.value
                                                    val signedOffset = (tab.pageIndex.toFloat() - currentPos).coerceIn(-1f, 1f)
                                                    val dist = abs(signedOffset)
                                                    val lensFactor = (1f - dist) * (1f - dist)
                                                    val zoom = 1f + 0.13f * lensFactor
                                                    scaleX = zoom
                                                    scaleY = zoom
                                                    translationY = liftPx * lensFactor
                                                    rotationY = signedOffset * 14f * lensFactor
                                                    cameraDistance = 12f * this.density
                                                }
                                            }
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (useSelectedStyle) tab.selectedIcon else tab.unselectedIcon,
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
                                        fontWeight = if (useSelectedStyle) FontWeight.Bold else FontWeight.Medium,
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
    }
}
