@file:OptIn(ExperimentalFoundationApi::class)
package io.github.opensourceit.bhagavadgita.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensourceit.bhagavadgita.R
import io.github.opensourceit.bhagavadgita.core.common.AppLanguage
import io.github.opensourceit.bhagavadgita.core.common.rememberAppHaptics
import io.github.opensourceit.bhagavadgita.core.common.stringResource
import io.github.opensourceit.bhagavadgita.ui.theme.AppPalette
import io.github.opensourceit.bhagavadgita.ui.theme.PillShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeFlow(
    currentLanguage: String,
    onLanguageSelect: (String) -> Unit,
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    var showThankYou by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    if (!showThankYou) {
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                when (page) {
                    0 -> WelcomeCoverScreen(
                        currentLanguage = currentLanguage,
                        pageOffset = pageOffset,
                        onLanguageSelect = onLanguageSelect
                    )
                    1 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen02_discover_timeless,
                        title = stringResource(R.string.onboarding_title_1, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_1, currentLanguage),
                        pageOffset = pageOffset
                    )
                    2 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen03_read_and_realize,
                        title = stringResource(R.string.onboarding_title_2, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_2, currentLanguage),
                        contentAlignment = Alignment.Start,
                        pageOffset = pageOffset
                    )
                    3 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen05_become_arjun,
                        title = stringResource(R.string.onboarding_title_3, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_3, currentLanguage),
                        showButton = true,
                        buttonText = stringResource(R.string.become_arjun, currentLanguage),
                        onButtonClick = {
                            haptics.performClick()
                            showThankYou = true
                        },
                        pageOffset = pageOffset
                    )
                }
            }

            // Sleek top-right Skip pill on slides 0..2
            AnimatedVisibility(
                visible = pagerState.currentPage < 3,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 20.dp)
            ) {
                Surface(
                    onClick = {
                        haptics.performClick()
                        scope.launch { pagerState.animateScrollToPage(3) }
                    },
                    shape = PillShape,
                    color = AppPalette.Black.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_skip, currentLanguage),
                        color = AppPalette.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Modern bottom morphing dots + Next pill bar on slides 0..2
            AnimatedVisibility(
                visible = pagerState.currentPage < 3,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                OnboardingBottomControls(
                    pagerState = pagerState,
                    onNextClick = {
                        haptics.performClick()
                        if (pagerState.currentPage < 3) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
            }
        }
    } else {
        ThankYouPrabhupadaScreen(currentLanguage, onFinish)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingBottomControls(
    pagerState: PagerState,
    onNextClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Morphing capsule pager dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pagerState.pageCount) { index ->
                val isSelected = pagerState.currentPage == index
                val width by animateDpAsState(
                    targetValue = if (isSelected) 26.dp else 8.dp,
                    animationSpec = tween(250, easing = FastOutSlowInEasing),
                    label = "dotWidth"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(width)
                        .clip(PillShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else AppPalette.White.copy(alpha = 0.42f)
                        )
                )
            }
        }

        // Clean circular saffron Next button
        Surface(
            onClick = onNextClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun EditorialScrim(
    topAlpha: Float = 0.35f,
    middleAlpha: Float = 0.08f,
    bottomAlpha: Float = 0.86f
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to AppPalette.Black.copy(alpha = topAlpha),
                        0.38f to AppPalette.Black.copy(alpha = middleAlpha),
                        0.68f to AppPalette.Black.copy(alpha = 0.45f),
                        1.0f to AppPalette.Black.copy(alpha = bottomAlpha)
                    )
                )
            )
    )
}

@Composable
fun WelcomeCoverScreen(
    currentLanguage: String,
    pageOffset: Float = 0f,
    onLanguageSelect: (String) -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    LaunchedEffect(Unit) { appeared = true }

    val contentAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "coverAlpha"
    )
    val contentShift by animateDpAsState(
        targetValue = if (appeared) 0.dp else 18.dp,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "coverShift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Scroll-linked parallax (zero infinite GPU loop!)
        Image(
            painter = painterResource(id = R.drawable.welcome_screen01_bhagavad_gita),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = -pageOffset * 64f
                    scaleX = 1.08f
                    scaleY = 1.08f
                },
            contentScale = ContentScale.Crop
        )

        EditorialScrim(topAlpha = 0.45f, middleAlpha = 0.05f, bottomAlpha = 0.88f)

        // Hero title
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 68.dp, start = 28.dp, end = 28.dp)
                .graphicsLayer {
                    alpha = contentAlpha
                    translationY = contentShift.toPx()
                }
        ) {
            Text(
                text = if (currentLanguage == AppLanguage.ENGLISH.code) {
                    stringResource(R.string.shlok_bhagavad_gita, currentLanguage)
                } else {
                    stringResource(R.string.shlok_shrimad, currentLanguage)
                },
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 46.sp,
                    lineHeight = 52.sp
                ),
                fontWeight = FontWeight.Bold,
                color = AppPalette.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_subtitle, currentLanguage),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 30.sp,
                    lineHeight = 36.sp
                ),
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF3BA72)
            )
        }

        // Sleek segmented glass language selector seated above the bottom controls
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 104.dp),
            color = AppPalette.Black.copy(alpha = 0.46f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.16f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.language, currentLanguage).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppPalette.White.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { language ->
                        val isSelected = currentLanguage == language.code
                        Surface(
                            onClick = {
                                haptics.performClick()
                                onLanguageSelect(language.code)
                            },
                            modifier = Modifier.weight(1f),
                            shape = PillShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else AppPalette.White.copy(alpha = 0.12f),
                            border = if (isSelected) null
                            else BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = language.label,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else AppPalette.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FullScreenOnboardingSlide(
    imageRes: Int,
    title: String,
    description: String,
    showButton: Boolean = false,
    buttonText: String = "",
    onButtonClick: () -> Unit = {},
    contentAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    pageOffset: Float = 0f
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = -pageOffset * 64f
                    scaleX = 1.08f
                    scaleY = 1.08f
                },
            contentScale = ContentScale.Crop
        )

        EditorialScrim(topAlpha = 0.28f, middleAlpha = 0.08f, bottomAlpha = 0.90f)

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .padding(bottom = if (showButton) 36.dp else 112.dp)
                .graphicsLayer {
                    translationX = pageOffset * 28f
                },
            horizontalAlignment = contentAlignment
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 38.sp),
                color = AppPalette.White,
                textAlign = if (contentAlignment == Alignment.Start) TextAlign.Start else TextAlign.Center,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                color = AppPalette.White.copy(alpha = 0.86f),
                textAlign = if (contentAlignment == Alignment.Start) TextAlign.Start else TextAlign.Center
            )

            if (showButton) {
                Spacer(modifier = Modifier.height(28.dp))
                Button(
                    onClick = onButtonClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = buttonText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ThankYouPrabhupadaScreen(
    currentLanguage: String,
    onContinue: () -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()

    LaunchedEffect(Unit) {
        delay(80)
        appeared = true
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "thankYouAlpha"
    )
    val contentShift by animateDpAsState(
        targetValue = if (appeared) 0.dp else 18.dp,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "thankYouShift"
    )

    val shloka = stringResource(R.string.vaishnava_pranam_shlok, currentLanguage)
    val shlokaMeaning = stringResource(R.string.vaishnava_pranam_meaning, currentLanguage)
    val buttonText = stringResource(R.string.hari_bol, currentLanguage)
    val titleText = stringResource(R.string.thank_you, currentLanguage)
    val subTitleText = stringResource(R.string.srila_prabhupada, currentLanguage)

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.welcome_screen04_dhanyavaad_srila_prabhupada_ji),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        EditorialScrim(topAlpha = 0.56f, middleAlpha = 0.16f, bottomAlpha = 0.90f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .graphicsLayer {
                    alpha = contentAlpha
                    translationY = contentShift.toPx()
                },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top reverent heading + pranam shloka
            Column(modifier = Modifier.padding(top = 16.dp)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = AppPalette.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subTitleText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFF3BA72),
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    color = AppPalette.Black.copy(alpha = 0.34f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = shloka,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                        color = AppPalette.White,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }

            // Bottom meaning + calm pill CTA
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = AppPalette.Black.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = shlokaMeaning,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                        color = AppPalette.White.copy(alpha = 0.94f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = { haptics.performClick(); onContinue() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = buttonText.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    }
}
