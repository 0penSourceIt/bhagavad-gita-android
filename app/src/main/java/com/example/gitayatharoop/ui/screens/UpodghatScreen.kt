package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.PurportBlock
import com.example.gitayatharoop.core.common.PurportFormatter
import com.example.gitayatharoop.core.common.UpodghatRepository
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.ui.components.GitaAppScaffold
import com.example.gitayatharoop.ui.theme.AppColors
import com.example.gitayatharoop.ui.theme.PillShape
import com.example.gitayatharoop.ui.theme.getContentFontFamily
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.launch

/**
 * Dedicated calm book-style reader for Upodghāt / Introduction / Preface / Setting the Scene.
 * Reads directly from standalone SSOT asset `assets/gita_data/content/upodghat.json` and reuses
 * PurportFormatter for quoted Sanskrit verse blocks, italic scripture titles, Ācārya highlights,
 * and tappable valid (Bg. X.Y) jumps.
 */
@Composable
fun UpodghatScreen(
    viewModel: GitaViewModel,
    onOpenBgVerse: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isDark by viewModel.isDarkTheme.collectAsState()
    val baseFontSize by viewModel.baseFontSize.collectAsState()
    val colors = AppColors.current

    val sections = remember(currentLanguage) {
        UpodghatRepository.getSections(context, currentLanguage)
    }
    var selectedIdx by remember(currentLanguage) { mutableIntStateOf(0) }
    val activeSection = sections.getOrNull(selectedIdx.coerceIn(0, (sections.size - 1).coerceAtLeast(0)))

    val blocks = remember(activeSection?.id, activeSection?.content) {
        activeSection?.content?.let { PurportFormatter.parseBlocks(it) }.orEmpty()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val scrollProgress by remember(blocks.size) {
        derivedStateOf {
            if (blocks.isEmpty()) 0f
            else ((listState.firstVisibleItemIndex + 1f) / blocks.size.toFloat()).coerceIn(0f, 1f)
        }
    }

    val fontSize = (baseFontSize * 1.22f).coerceAtLeast(14f)
    val citationColor = MaterialTheme.colorScheme.primary
    val headingColor = colors.synonymHeading

    GitaAppScaffold(
        viewModel = viewModel,
        title = stringResource(R.string.upodghat_title, currentLanguage),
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
            LinearProgressIndicator(
                progress = { scrollProgress },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            )

            // Section selector pills (e.g. उपोद्घात | मनोगत | पार्श्वभूमी) + Share icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEachIndexed { idx, sec ->
                        val active = idx == selectedIdx
                        Surface(
                            onClick = {
                                haptics.performLightClick()
                                selectedIdx = idx
                                scope.launch { listState.scrollToItem(0) }
                            },
                            shape = PillShape,
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Text(
                                text = sec.title,
                                fontFamily = getContentFontFamily(currentLanguage),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                if (activeSection != null) {
                    IconButton(
                        onClick = {
                            haptics.performClick()
                            sharePlainText(context, "${activeSection.title}\n\n${activeSection.content}")
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.share_verse, currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(blocks) { _, block ->
                    when (block) {
                        is PurportBlock.QuotedVerse -> {
                            val accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.52f),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .drawBehind {
                                            drawRect(
                                                color = accent,
                                                size = Size(width = 3.dp.toPx(), height = size.height)
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    block.lines.forEach { verseLine ->
                                        val isDev = verseLine.any { it in '\u0900'..'\u097F' }
                                        Text(
                                            text = verseLine,
                                            fontFamily = getContentFontFamily(currentLanguage, isDevanagari = isDev),
                                            fontSize = (fontSize * 0.96f).sp,
                                            color = colors.shlokText,
                                            lineHeight = (fontSize * 1.55f).sp,
                                            textAlign = TextAlign.Center,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        is PurportBlock.Prose -> {
                            val styled = remember(block.text, headingColor, citationColor) {
                                PurportFormatter.styleProse(block.text, headingColor, citationColor)
                            }
                            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                            Text(
                                text = styled,
                                fontFamily = getContentFontFamily(currentLanguage),
                                fontSize = fontSize.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                lineHeight = (fontSize * 1.65f).sp,
                                textAlign = TextAlign.Start,
                                style = LocalTextStyle.current.copy(
                                    lineBreak = LineBreak.Paragraph,
                                    hyphens = Hyphens.None
                                ),
                                onTextLayout = { layout = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(styled) {
                                        detectTapGestures { pos ->
                                            val offset = layout?.getOffsetForPosition(pos) ?: return@detectTapGestures
                                            val bgHit = styled
                                                .getStringAnnotations(tag = PurportFormatter.BG_REF_TAG, start = offset, end = offset)
                                                .firstOrNull()
                                            val parts = bgHit?.item?.split(":")
                                            if (parts != null && parts.size == 2) {
                                                val ch = parts[0].toIntOrNull()
                                                val v = parts[1].toIntOrNull()
                                                if (ch != null && v != null) onOpenBgVerse(ch, v)
                                            }
                                        }
                                    }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(36.dp)) }
            }
        }
    }
}
