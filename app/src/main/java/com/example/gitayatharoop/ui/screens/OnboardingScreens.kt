@file:OptIn(ExperimentalFoundationApi::class)
package com.example.gitayatharoop.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.core.common.*
import com.example.gitayatharoop.R
import com.example.gitayatharoop.ui.components.SacredDivider
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.core.common.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val WelcomeTextShadow = Shadow(
    color = AppPalette.Black.copy(alpha = 0.8f),
    offset = Offset(2f, 4f),
    blurRadius = 8f
)

val IntenseTextShadow = Shadow(
    color = AppPalette.Black,
    offset = Offset(0f, 0f),
    blurRadius = 20f
)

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

    if (!showThankYou) {
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> WelcomeCoverScreen(currentLanguage, onLanguageSelect)
                    1 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen02_discover_timeless,
                        title = stringResource(R.string.onboarding_title_1, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_1, currentLanguage),
                        verticalArrangement = Arrangement.Bottom
                    )
                    2 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen03_read_and_realize,
                        title = stringResource(R.string.onboarding_title_2, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_2, currentLanguage),
                        contentAlignment = Alignment.Start,
                        animateContent = true
                    )
                    3 -> FullScreenOnboardingSlide(
                        imageRes = R.drawable.welcome_screen05_become_arjun,
                        title = stringResource(R.string.onboarding_title_3, currentLanguage),
                        description = stringResource(R.string.onboarding_desc_3, currentLanguage),
                        showButton = true,
                        buttonText = stringResource(R.string.become_arjun, currentLanguage),
                        onButtonClick = { showThankYou = true },
                        verticalArrangement = Arrangement.Bottom,
                        bottomPadding = 40.dp
                    )
                }
            }

            // Pager Indicator with sliding animation
            AnimatedVisibility(
                visible = pagerState.currentPage < 3,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                PillPagerIndicator(
                    pagerState = pagerState,
                    onNextClick = {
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
fun PillPagerIndicator(
    pagerState: PagerState,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onNextClick,
        modifier = modifier
            .navigationBarsPadding()
            .height(52.dp),
        shape = RoundedCornerShape(26.dp),
        color = AppPalette.WhiteSacred.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, AppPalette.Black.copy(alpha = 0.1f))
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .width(100.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Background Dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AppPalette.Black.copy(alpha = 0.2f))
                    )
                }
            }

            // The Sliding Arrow with Circular Background
            val scrollPosition = pagerState.currentPage + pagerState.currentPageOffsetFraction
            // Align center of indicator with center of dot.
            val centerPos = 3.dp + (94.dp * (scrollPosition / 3f))
            val circleSize = 40.dp

            Box(
                modifier = Modifier
                    .offset(x = centerPos - (circleSize / 2))
                    .size(circleSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = AppPalette.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun WelcomeCoverScreen(
    currentLanguage: String,
    onLanguageSelect: (String) -> Unit
) {
    var animationStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animationStarted = true }

    val infiniteTransition = rememberInfiniteTransition(label = "infinite")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val textOffset by animateDpAsState(
        targetValue = if (animationStarted) 24.dp else (-400).dp,
        animationSpec = tween(durationMillis = 1500, delayMillis = 300, easing = FastOutSlowInEasing),
        label = "textOffset"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.welcome_screen01_bhagavad_gita),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(scale),
            contentScale = ContentScale.Crop
        )

        Box(modifier = Modifier.fillMaxSize().background(AppPalette.Black.copy(alpha = 0.3f)))

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 60.dp)
                .offset(x = textOffset)
        ) {
            Text(
                text = if(currentLanguage == "mr" || currentLanguage == "hi") stringResource(R.string.shlok_shrimad, currentLanguage) else stringResource(R.string.shlok_bhagavad_gita, currentLanguage),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 64.sp, shadow = WelcomeTextShadow),
                fontWeight = FontWeight.Black,
                color = AppPalette.White
            )
            Text(
                text = stringResource(R.string.home_subtitle, currentLanguage),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 48.sp,shadow = WelcomeTextShadow),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        // Language Choice at bottom
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = AppPalette.Black.copy(alpha = 0.5f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .padding(bottom = 100.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val languages = listOf(
                        "en" to "English",
                        "hi" to if(currentLanguage == "en") "Hindi" else "हिन्दी",
                        "mr" to if(currentLanguage == "en") "Marathi" else "मराठी"
                    )
                    languages.forEach { (code, name) ->
                        Surface(
                            onClick = { onLanguageSelect(code) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (currentLanguage == code) MaterialTheme.colorScheme.primary else AppPalette.White.copy(alpha = 0.15f),
                            border = if (currentLanguage == code) null else BorderStroke(1.dp, AppPalette.White.copy(alpha = 0.3f))
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(name, color = AppPalette.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
    verticalArrangement: Arrangement.Vertical = Arrangement.Center,
    animateContent: Boolean = false,
    bottomPadding: androidx.compose.ui.unit.Dp = 120.dp
) {
    val titleLines = if (animateContent) title.split("\n").filter { it.isNotBlank() }.map { it.trim() } else listOf(title)

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(AppPalette.Black.copy(alpha = 0.35f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .padding(bottom = if (verticalArrangement == Arrangement.Bottom) bottomPadding else 0.dp),
            horizontalAlignment = contentAlignment,
            verticalArrangement = verticalArrangement
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(shadow = WelcomeTextShadow),
                color = AppPalette.White,
                textAlign = if(contentAlignment == Alignment.Start) TextAlign.Start else TextAlign.Center,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge.copy(shadow = WelcomeTextShadow),
                color = AppPalette.White.copy(alpha = 0.9f),
                textAlign = if(contentAlignment == Alignment.Start) TextAlign.Start else TextAlign.Center,
                lineHeight = 30.sp
            )

            if (showButton) {
                Spacer(modifier = Modifier.height(48.dp))
                Button(
                    onClick = onButtonClick,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(buttonText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = AppPalette.White)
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
    var animationStarted by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(100)
        animationStarted = true
    }

    val imageScale by animateFloatAsState(
        targetValue = if (animationStarted) 1.05f else 1.25f,
        animationSpec = tween(durationMillis = 10000, easing = LinearOutSlowInEasing),
        label = "imageScale"
    )

    val pillScale by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 6f,
        animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
        label = "pillScale"
    )
    
    val pillAlpha by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 1200),
        label = "pillAlpha"
    )

    val shloka = when(currentLanguage) {
        "en" -> "vāñchā-kalpatarubhyaś ca kṛpā-sindhubhya eva ca ।\npatitānāṁ pāvanebhyo vaiṣṇavebhyo namo namaḥ ॥"
        else -> "वाञ्छा-कल्पतरुभ्यश्च कृपा-सिन्धुभ्य एव च ।\nपतितानां पावनेभ्यो वैष्णवेभ्यो नमो नमः ॥"
    }

    val shlokaMeaning = when(currentLanguage) {
        "hi" -> "अर्थात्: मैं उन वैष्णव भक्तों को बार-बार प्रणाम करता हूँ, जो कल्पवृक्ष के समान सभी शुभ इच्छाओं को पूर्ण करने वाले, कृपा के अथाह सागर और पतित (गिरे हुए) लोगों को पवित्र करने वाले हैं।"
        "mr" -> "अर्थात्: सर्व शुभ इच्छा पूर्ण करणाऱ्या कल्पवृक्षासारख्या, करुणा व कृपेचे अथांग सागर असलेल्या आणि पतित जीवांना पावन करणाऱ्या वैष्णव भक्तांना मी वारंवार नमस्कार करतो।"
        else -> "Shlok Meaning: Repeated obeisances unto the Vaiṣṇavas, who are like wish-fulfilling trees and oceans of mercy, and who purify the fallen souls."
    }

    val buttonText = stringResource(R.string.hari_bol, currentLanguage)
    val titleText = stringResource(R.string.thank_you, currentLanguage)
    val subTitleText = stringResource(R.string.srila_prabhupada, currentLanguage)

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.welcome_screen04_dhanyavaad_srila_prabhupada_ji),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(imageScale),
            contentScale = ContentScale.Crop
        )

        Box(modifier = Modifier.fillMaxSize().background(AppPalette.Black.copy(alpha = 0.45f)))

        // Content Layout
        Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            // Top Content
            Column(modifier = Modifier.align(Alignment.TopStart).padding(top = 40.dp)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineLarge.copy(shadow = WelcomeTextShadow),
                    color = AppPalette.White,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = subTitleText,
                    style = MaterialTheme.typography.headlineSmall.copy(shadow = WelcomeTextShadow),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(32.dp))
                
                Text(
                    text = shloka,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = WelcomeTextShadow,
                        lineHeight = 32.sp
                    ),
                    color = AppPalette.White,
                    textAlign = TextAlign.Start,
                    fontWeight = FontWeight.Medium
                )
            }

            // Bottom Area
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = AppPalette.Black.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = shlokaMeaning,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            shadow = IntenseTextShadow,
                            fontSize = 18.sp,
                            lineHeight = 28.sp
                        ),
                        color = AppPalette.White,
                        textAlign = TextAlign.Center
                    )
                }
                
                Spacer(modifier = Modifier.height(40.dp))

                val haptics = rememberAppHaptics()
                Surface(
                    onClick = { haptics.performClick(); onContinue() },
                    modifier = Modifier
                        .scale(pillScale)
                        .graphicsLayer(alpha = pillAlpha),
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 12.dp
                ) {
                    Text(
                        text = buttonText.uppercase(),
                        modifier = Modifier.padding(horizontal = 40.dp, vertical = 16.dp),
                        style = TextStyle(shadow = WelcomeTextShadow),
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = AppPalette.White,
                        letterSpacing = 2.sp
                    )
                }
            }
        }
    }
}
