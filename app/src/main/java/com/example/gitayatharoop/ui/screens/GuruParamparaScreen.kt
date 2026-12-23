package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.core.common.AppLanguage
import com.example.gitayatharoop.core.common.format
import com.example.gitayatharoop.core.common.rememberAppHaptics
import com.example.gitayatharoop.core.common.stringResource
import com.example.gitayatharoop.ui.components.LanguageCycleButton
import com.example.gitayatharoop.ui.theme.PillShape
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import kotlinx.coroutines.launch
import java.util.SortedMap

data class Guru(
    val id: String,
    val order: Int,
    val nameEn: String,
    val nameHi: String,
    val titleEn: String,
    val titleHi: String,
    val imageRes: Int,
    val parentIds: List<String> = emptyList()
) {
    fun localizedName(lang: String): String =
        if (lang == AppLanguage.ENGLISH.code) nameEn else nameHi

    fun localizedTitle(lang: String): String =
        if (lang == AppLanguage.ENGLISH.code) titleEn else titleHi
}

private fun Guru.isPlaceholderPortrait(): Boolean =
    imageRes == 0 || imageRes == R.drawable.acharya_33_empty_profile

private fun eraTitleResForOrder(order: Int): Int = when {
    order == 1 -> R.string.parampara_mool_tatva
    order in 2..10 -> R.string.parampara_section_rishis
    order in 11..20 -> R.string.parampara_section_madhva
    else -> R.string.parampara_section_gaudiya
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuruParamparaScreen(viewModel: GitaViewModel, onBack: () -> Unit) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val parampara = remember { getParamparaList() }
    val guruById = remember(parampara) { parampara.associateBy { it.id } }
    val disciplesByParent = remember(parampara) {
        val map = mutableMapOf<String, MutableList<Guru>>()
        parampara.forEach { guru ->
            guru.parentIds.forEach { pid ->
                map.getOrPut(pid) { mutableListOf() }.add(guru)
            }
        }
        map
    }
    val groupedParampara: SortedMap<Int, List<Guru>> = remember(parampara) {
        parampara.groupBy { it.order }.toSortedMap()
    }
    val orders: List<Int> = remember(groupedParampara) { groupedParampara.keys.toList() }

    val haptics = rememberAppHaptics()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val bioSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedGuru by remember { mutableStateOf<Guru?>(null) }

    // Map each order to its LazyColumn item index so lineage chips can scroll straight to an Acharya
    val orderToItemIndex = remember(orders) {
        val map = mutableMapOf<Int, Int>()
        var idx = 1 // 0 = tap hint banner
        orders.forEach { order ->
            if (order == 1 || order == 2 || order == 11 || order == 21) idx += 1 // era header
            map[order] = idx
            idx += 1
        }
        map
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.guru_parampara_title, currentLanguage),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { haptics.performClick(); onBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back, currentLanguage)
                        )
                    }
                },
                actions = {
                    LanguageCycleButton(
                        currentLanguage = currentLanguage,
                        onLanguageChange = { viewModel.setLanguage(it) },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(top = 4.dp, bottom = 36.dp)
        ) {
            item(key = "hint") {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.parampara_tap_hint, currentLanguage),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            orders.forEach { order ->
                if (order == 1 || order == 2 || order == 11 || order == 21) {
                    item(key = "header_$order") {
                        ParamparaSectionHeader(
                            title = stringResource(eraTitleResForOrder(order), currentLanguage),
                            isFirst = order == 1
                        )
                    }
                }

                item(key = "row_$order") {
                    val gurus = groupedParampara[order] ?: emptyList()
                    TimelineRow(
                        order = order,
                        gurus = gurus,
                        currentLanguage = currentLanguage,
                        isLast = order == 32,
                        onGuruClick = { guru ->
                            haptics.performClick()
                            selectedGuru = guru
                        }
                    )
                }
            }
        }
    }

    selectedGuru?.let { guru ->
        ModalBottomSheet(
            onDismissRequest = { selectedGuru = null },
            sheetState = bioSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            val parents = guru.parentIds.mapNotNull { guruById[it] }
            val disciples = disciplesByParent[guru.id].orEmpty()
            GuruLineageSheetContent(
                guru = guru,
                parents = parents,
                disciples = disciples,
                currentLanguage = currentLanguage,
                onSelectRelative = { relative ->
                    haptics.performClick()
                    selectedGuru = relative
                    orderToItemIndex[relative.order]?.let { targetIdx ->
                        coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
                    }
                }
            )
        }
    }
}

@Composable
private fun ParamparaSectionHeader(title: String, isFirst: Boolean = false) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(56.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spineX = 20.dp.toPx()
                val midY = size.height / 2f
                val startY = if (isFirst) midY else 0f
                drawLine(
                    color = lineColor,
                    start = Offset(spineX, startY),
                    end = Offset(spineX, size.height),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Smooth horizontal curve into era banner
                val path = Path().apply {
                    moveTo(spineX, midY)
                    cubicTo(
                        spineX + 12.dp.toPx(), midY,
                        spineX + 20.dp.toPx(), midY,
                        size.width, midY
                    )
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Full-width responsive Era pill banner (zero hardcoded width)
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = PillShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = title.uppercase(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TimelineRow(
    order: Int,
    gurus: List<Guru>,
    currentLanguage: String,
    isLast: Boolean,
    onGuruClick: (Guru) -> Unit
) {
    val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
    val isParallel = gurus.size > 1
    val badgeSize = 30.dp
    val firstAvatarSize = if (order == 32) 80.dp else 56.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp)
    ) {
        // Vertical sacred spine + Bezier branch connectors + order node
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(56.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spineX = 20.dp.toPx()
                val firstCenterY = (firstAvatarSize / 2 + 6.dp).toPx()
                val endY = if (isLast) firstCenterY else size.height

                // Main continuous vertical spine
                drawLine(
                    color = lineColor,
                    start = Offset(spineX, 0f),
                    end = Offset(spineX, endY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Curved Bezier connector(s) branching to single or parallel Acharya cards
                val branchCount = gurus.size
                val slotStep = if (branchCount > 1) (size.height - 12.dp.toPx()) / branchCount else 0f
                for (i in 0 until branchCount) {
                    val targetY = if (branchCount == 1) {
                        firstCenterY
                    } else {
                        (slotStep * i) + (slotStep / 2f) + 2.dp.toPx()
                    }
                    val startY = if (branchCount == 1) targetY else firstCenterY
                    val branchPath = Path().apply {
                        moveTo(spineX, startY)
                        cubicTo(
                            spineX + 14.dp.toPx(), startY,
                            spineX + 18.dp.toPx(), targetY,
                            size.width, targetY
                        )
                    }
                    drawPath(
                        path = branchPath,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Order number node aligned on the spine
            Surface(
                shape = CircleShape,
                color = if (order == 1 || order == 32) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (order == 1 || order == 32) 0.dp else 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                ),
                shadowElevation = if (order == 1 || order == 32) 4.dp else 1.dp,
                modifier = Modifier
                    .padding(top = (firstAvatarSize / 2) + 6.dp - (badgeSize / 2), start = 5.dp)
                    .size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = order.format(currentLanguage),
                        color = if (order == 1 || order == 32) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Card(s) for single or parallel Acharyas
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            gurus.forEach { guru ->
                val isHighlight = guru.order == 1 || guru.order == 32
                Surface(
                    onClick = { onGuruClick(guru) },
                    shape = RoundedCornerShape(if (isParallel) 16.dp else 18.dp),
                    color = if (isHighlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (isHighlight) 1.2.dp else 1.dp,
                        color = if (isHighlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GuruAvatar(
                            guru = guru,
                            lang = currentLanguage,
                            size = if (guru.order == 32) 68.dp else 52.dp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = guru.localizedName(currentLanguage),
                                style = if (guru.order == 32) MaterialTheme.typography.titleMedium
                                else MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 20.sp
                            )
                            val title = guru.localizedTitle(currentLanguage)
                            val subtitle = if (title.isNotEmpty()) title
                            else if (guru.order == 32) stringResource(R.string.parampara_present_acharya, currentLanguage)
                            else ""
                            if (subtitle.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuruAvatar(guru: Guru, lang: String, size: Dp) {
    val primary = MaterialTheme.colorScheme.primary
    val haloBrush = Brush.linearGradient(
        colors = listOf(primary, primary.copy(alpha = 0.35f), primary.copy(alpha = 0.85f))
    )
    Box(
        modifier = Modifier
            .size(size)
            .border(width = 2.dp, brush = haloBrush, shape = CircleShape)
            .padding(3.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (guru.isPlaceholderPortrait()) {
            // Elegant saffron monogram fallback instead of blank silhouette
            val initials = remember(guru.id, lang) {
                if (lang == AppLanguage.ENGLISH.code) {
                    guru.nameEn.split(" ")
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                } else {
                    guru.nameHi.removePrefix("श्री ").trim().take(2)
                }
            }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            Image(
                painter = painterResource(id = guru.imageRes),
                contentDescription = guru.localizedName(lang),
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun VerticalTreeConnector(color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .width(18.dp)
            .height(22.dp)
    ) {
        val midX = size.width / 2f
        val dotR = 3.dp.toPx()
        drawLine(
            color = color,
            start = Offset(midX, dotR),
            end = Offset(midX, size.height - dotR),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = dotR, center = Offset(midX, dotR))
        drawCircle(color = color, radius = dotR, center = Offset(midX, size.height - dotR))
    }
}

@Composable
private fun GuruLineageSheetContent(
    guru: Guru,
    parents: List<Guru>,
    disciples: List<Guru>,
    currentLanguage: String,
    onSelectRelative: (Guru) -> Unit
) {
    val connectorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Era tag pill pinned at the top (e.g., #6 • प्राचीन ऋषि)
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = "#${guru.order.format(currentLanguage)} • ${stringResource(eraTitleResForOrder(guru.order), currentLanguage)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Guru (smaller name above current Acharya)
        if (parents.isEmpty()) {
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Text(
                    text = stringResource(R.string.parampara_root_label, currentLanguage),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        } else {
            LineageRelationBlock(
                heading = stringResource(R.string.parampara_disciple_of, currentLanguage),
                relatives = parents,
                currentLanguage = currentLanguage,
                onSelectRelative = onSelectRelative
            )
        }

        // Connected vertical line: Guru -> Current Acharya
        VerticalTreeConnector(
            color = connectorColor,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // 3. Current Acharya (prominent centerpiece with halo portrait)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GuruAvatar(guru = guru, lang = currentLanguage, size = 88.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = guru.localizedName(currentLanguage),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                val title = guru.localizedTitle(currentLanguage)
                if (title.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Connected vertical line: Current Acharya -> Shishya
        if (disciples.isNotEmpty() || guru.order == 32) {
            VerticalTreeConnector(
                color = connectorColor,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // 4. Shishya / Disciples (smaller name below current Acharya)
        if (disciples.isNotEmpty()) {
            LineageRelationBlock(
                heading = stringResource(R.string.parampara_guru_of, currentLanguage),
                relatives = disciples,
                currentLanguage = currentLanguage,
                onSelectRelative = onSelectRelative
            )
        } else if (guru.order == 32) {
            Surface(
                shape = PillShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Text(
                    text = stringResource(R.string.parampara_present_acharya, currentLanguage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LineageRelationBlock(
    heading: String,
    relatives: List<Guru>,
    currentLanguage: String,
    onSelectRelative: (Guru) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = heading.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            relatives.forEach { rel ->
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.clickable { onSelectRelative(rel) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GuruAvatar(guru = rel, lang = currentLanguage, size = 26.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = rel.localizedName(currentLanguage),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

fun getParamparaList(): List<Guru> = listOf(
    Guru("1", 1, "Sri Krishna", "स्वयं भगवान श्री कृष्ण", "Mool Purush", "मूल पुरुष", R.drawable.acharya_1_krishna),
    Guru("2", 2, "Brahmaji", "जगत-सृष्टा ब्रह्माजी", "Jagat-Srishta", "जगत-सृष्टा", R.drawable.acharya_2_brahma, parentIds = listOf("1")),
    Guru("3", 3, "Narada Muni", "देवर्षी नारद मुनी", "Devarishi", "देवर्षी", R.drawable.acharya_3_narada_muni, parentIds = listOf("2")),
    Guru("4", 4, "Vedavyasa Ji", "महर्षी वेदव्यास जी", "Maharishi", "महर्षी", R.drawable.acharya_4_ved_vyas, parentIds = listOf("3")),
    Guru("5", 5, "Madhvacharya", "श्रीपाद मध्वाचार्य", "Purna Prajna", "पूर्ण प्रज्ञ", R.drawable.acharya_5_sripada_madhvacharya, parentIds = listOf("4")),
    Guru("6", 6, "Padmanabha Teertha", "श्री पद्मनाभ तीर्थ", "", "", R.drawable.acharya_6_padmanabha_tirtha, parentIds = listOf("5")),
    Guru("7", 7, "Narahari Teertha", "श्री नरहरी तीर्थ", "", "", R.drawable.acharya_7_nrihari_tirtha, parentIds = listOf("6")),
    Guru("8", 8, "Madhava Teertha", "श्री माधव तीर्थ", "", "", R.drawable.acharya_8_madhav_tirtha, parentIds = listOf("7")),
    Guru("9", 9, "Akshobhya Teertha", "श्री अक्षोभ्य तीर्थ", "", "", R.drawable.acharya_9_akshibha_tirtha, parentIds = listOf("8")),
    Guru("10", 10, "Jaya Teertha", "श्री जय तीर्थ", "Sri Tikacharya", "श्री टीकाचार्य", R.drawable.acharya_10_jayteertha, parentIds = listOf("9")),

    Guru("11", 11, "Jnanasindhu Teertha", "श्री ज्ञानसिंधू तीर्थ", "", "", R.drawable.acharya_33_empty_profile, parentIds = listOf("10")),
    Guru("12", 12, "Dayanidhi Teertha", "श्री दयानिधी तीर्थ", "", "", R.drawable.acharya_33_empty_profile, parentIds = listOf("11")),
    Guru("13", 13, "Vidyanidhi Teertha", "श्री विद्यानिधी तीर्थ", "", "", R.drawable.acharya_13_vidyanidhi_tirtha, parentIds = listOf("12")),
    Guru("14", 14, "Rajendra Teertha", "श्री राजेंद्र तीर्थ", "", "", R.drawable.acharya_14_rajendra_tirtha, parentIds = listOf("13")),
    Guru("15", 15, "Jayadharma Teertha", "श्री जयधर्म तीर्थ", "Vijayadhwaja", "विजयध्वज", R.drawable.acharya_15_jaya_dhara_tirtha, parentIds = listOf("14")),
    Guru("16", 16, "Purushottama Teertha", "श्री पुरुषोत्तम तीर्थ", "", "", R.drawable.acharya_16_purushottama_tirtha, parentIds = listOf("15")),
    Guru("17", 17, "Brahmanya Teertha", "श्री ब्रह्मण्य तीर्थ", "", "", R.drawable.acharya_17_bramhanya_tirtha, parentIds = listOf("16")),
    Guru("18", 18, "Vyasa Teertha", "श्री व्यास तीर्थ", "Sri Vyasaraja", "श्री व्यासराज", R.drawable.acharya_18_yasatirtha, parentIds = listOf("17")),
    Guru("19", 19, "Lakshmipati Teertha", "श्री लक्ष्मीपत्ती तीर्थ", "", "", R.drawable.acharya_19_lakshmipati_tirtha, parentIds = listOf("18")),
    Guru("20", 20, "Madhavendra Puri", "श्री माधवेंद्र पुरी गोस्वामी", "Gaudiya Beej", "गौड़ीय बीज", R.drawable.acharya_20_madhavendra_puri, parentIds = listOf("19")),

    Guru("21a", 21, "Ishvara Puri", "श्री ईश्वर पुरी", "", "", R.drawable.acharya_21_isvara_puri, parentIds = listOf("20")),
    Guru("21b", 21, "Nityananda Prabhu", "श्री नित्यानंद प्रभू", "", "", R.drawable.acharya_21_nityananda_prabhu, parentIds = listOf("20")),
    Guru("21c", 21, "Advaita Acharya", "श्री अद्वैत आचार्य", "", "", R.drawable.acharya_21_advaita_prabhu, parentIds = listOf("20")),

    Guru("22", 22, "Chaitanya Mahaprabhu", "श्री चैतन्य महाप्रभू", "Yuga-Avatara", "युग-अवतार", R.drawable.acharya_22_chaitanya_mahaprabhu, parentIds = listOf("21a")),

    Guru("23a", 23, "Rupa Goswami", "श्री रूप गोस्वामी प्रभूपाद", "Prabhupada", "प्रभूपाद", R.drawable.acharya_23_rupa_goswami, parentIds = listOf("22")),
    Guru("23b", 23, "Svarupa Damodara Goswami", "श्री स्वरूप दामोदर गोस्वामी", "", "", R.drawable.acharya_33_empty_profile, parentIds = listOf("22")),
    Guru("23c", 23, "Sanatana Goswami", "श्री सनातन गोस्वामी", "", "", R.drawable.acharya_23_sanatana_goswami, parentIds = listOf("22")),

    Guru("24a", 24, "Raghunatha Dasa", "श्री रघुनाथ दास गोस्वामी", "", "", R.drawable.acharya_24_raghunatha_dasa_goswami, parentIds = listOf("23a", "23b", "23c")),
    Guru("24b", 24, "Jiva Goswami", "श्री जीव गोस्वामी", "", "", R.drawable.acharya_24_jiva_goswami, parentIds = listOf("23a", "23c")),

    Guru("25", 25, "Krishnadasa Kaviraja", "श्री कृष्णदास कविराज गोस्वामी", "Lekhak", "लेखक", R.drawable.acharya_25_krishnadasa_kaviraja_goswami, parentIds = listOf("24a", "24b")),
    Guru("26", 26, "Narottama Dasa Thakura", "श्री नरोत्तम दास ठाकूर", "", "", R.drawable.acharya_26_narottama_dasa_thakura, parentIds = listOf("25")),
    Guru("27", 27, "Vishvanatha Chakravarti", "श्री विश्वनाथ चक्रवर्ती ठाकूर", "", "", R.drawable.acharya_27_vishvanath_chakravarti_thakura, parentIds = listOf("26")),

    Guru("28a", 28, "Baladeva Vidyabhushana", "श्री बलदेव विद्याभूषण", "", "", R.drawable.acharya_28_baladeva_vidyabhusana, parentIds = listOf("27")),
    Guru("28b", 28, "Jagannatha Dasa Babaji", "श्री जगन्नाथ दास बाबाजी", "", "", R.drawable.acharya_28_jagannath_das_babaji, parentIds = listOf("28a")),

    Guru("29", 29, "Bhaktivinoda Thakura", "श्री सच्चिदानंद भक्तिविनोद ठाकूर", "Sachidananda", "सच्चिदानंद", R.drawable.acharya_29_srila_bhakti_vinod_thakur, parentIds = listOf("28b")),
    Guru("30", 30, "Gaurakishora Dasa", "श्री गौरकिशोर दास बाबाजी महाराज", "Maharaja", "महाराज", R.drawable.acharya_30_gaura_kishora_dasa_babaji_maharaja, parentIds = listOf("29")),
    Guru("31", 31, "Bhaktisiddhanta Sarasvati", "श्री श्रीमद् भक्तिसिद्धांत सरस्वती ठाकूर", "Prabhupada", "प्रभूपाद", R.drawable.acharya_31_bhaktisidhant_saraswati_thakur, parentIds = listOf("30")),
    Guru("32", 32, "A.C. Bhaktivedanta Swami", "ए.सी. भक्तिवेदांत स्वामी प्रभूपाद", "Srila Prabhupada", "श्रील प्रभूपाद", R.drawable.acharya_32_prabhupada, parentIds = listOf("31"))
)
