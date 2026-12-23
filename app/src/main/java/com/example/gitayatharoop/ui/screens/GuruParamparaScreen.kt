package com.example.gitayatharoop.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gitayatharoop.R
import com.example.gitayatharoop.ui.theme.AppPalette
import com.example.gitayatharoop.ui.viewmodel.GitaViewModel
import com.example.gitayatharoop.core.common.rememberAppHaptics
import java.util.SortedMap

data class Guru(
    val order: Int,
    val nameEn: String,
    val nameHi: String,
    val titleEn: String,
    val titleHi: String,
    val imageRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuruParamparaScreen(viewModel: GitaViewModel, onBack: () -> Unit) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val parampara: List<Guru> = getParamparaList()
    val groupedParampara: SortedMap<Int, List<Guru>> = parampara.groupBy { it.order }.toSortedMap()
    val orders: List<Int> = groupedParampara.keys.toList()
    val haptics = rememberAppHaptics()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        if (currentLanguage == "en") "Guru Parampara" else "गुरु परंपरा", 
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = { haptics.performClick(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Language Toggle Button
                    Surface(
                        onClick = {
                            haptics.performClick()
                            val nextLang = when (currentLanguage) {
                                "hi" -> "mr"
                                "mr" -> "en"
                                else -> "hi"
                            }
                            viewModel.setLanguage(nextLang)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.padding(end = 8.dp).size(52.dp, 40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = when (currentLanguage) {
                                    "hi" -> "हिं"
                                    "mr" -> "म"
                                    else -> "EN"
                                },
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                orders.forEach { order ->
                    if (order == 1) {
                        item { 
                            ParamparaSectionHeader(
                                if (currentLanguage == "en") "Mool Tatva" else "मूल तत्व", 
                                isFirst = true
                            ) 
                        }
                    }

                    item {
                        val gurus = groupedParampara[order] ?: emptyList()
                        TimelineRow(
                            order = order,
                            gurus = gurus,
                            currentLanguage = currentLanguage,
                            isLast = order == 32
                        )
                    }

                    if (order == 1) {
                        item { 
                            ParamparaSectionHeader(if (currentLanguage == "en") "2-10: Prachin Rishi" else "प्राचीन ऋषि")
                        }
                    } else if (order == 10) {
                        item { TimelineSpacer(32.dp) }
                        item { 
                            ParamparaSectionHeader(if (currentLanguage == "en") "11-20: Madhva Parampara ke Acharya" else "मध्व परंपरा के आचार्य")
                        }
                    } else if (order == 20) {
                        item { TimelineSpacer(32.dp) }
                        item { 
                            ParamparaSectionHeader(if (currentLanguage == "en") "Mahaprabhu aur Gaudiya Vaishnava Acharya" else "महाप्रभु और गौड़ीय वैष्णव आचार्य")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineSpacer(height: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .height(height)
            .width(72.dp)
    ) {
        val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midX = 24.dp.toPx()
            drawLine(
                color = lineColor,
                start = Offset(midX, 0f),
                end = Offset(midX, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
fun ParamparaSectionHeader(title: String, isFirst: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Combined Vertical Line and Horizontal Connector to avoid gaps
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(72.dp), // 48dp (timeline) + 24dp (connector)
            contentAlignment = Alignment.CenterStart
        ) {
            val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = 24.dp.toPx() // Vertical line position
                val midY = size.height / 2
                
                // Vertical Line
                val startY = if (isFirst) midY else 0f
                drawLine(
                    color = lineColor,
                    start = Offset(midX, startY),
                    end = Offset(midX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                
                // Horizontal Straight Connector (Connected to vertical line)
                drawLine(
                    color = lineColor,
                    start = Offset(midX, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        // Title Content - Fixed width and centered
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 2.dp,
            modifier = Modifier
                .padding(vertical = 16.dp)
                .width(280.dp)
        ) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AppPalette.White,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun TimelineRow(
    order: Int,
    gurus: List<Guru>,
    currentLanguage: String,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(horizontal = 16.dp),
    ) {
        val firstGuruImageSize = if (order == 32) 100.dp else 70.dp
        val circleSize = 32.dp
        val circleYOffset = (firstGuruImageSize / 2) - (circleSize / 2)

        // Combined Timeline Column (Line + Circle + Connector)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(72.dp), // 48dp (timeline) + 24dp (connector)
            contentAlignment = Alignment.TopStart
        ) {
            val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = 24.dp.toPx() // Center of the timeline column
                val midY = (firstGuruImageSize / 2).toPx()

                // Vertical STRAIGHT Line
                val endY = if (isLast) midY else size.height
                drawLine(
                    color = lineColor,
                    start = Offset(midX, 0f),
                    end = Offset(midX, endY),
                    strokeWidth = 2.dp.toPx()
                )

                // Horizontal DOTTED Connector (Starting from the vertical line/circle center)
                drawLine(
                    color = lineColor,
                    start = Offset(midX, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
            }

            // Number Circle (Centered on the vertical line)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = circleYOffset, start = 8.dp) // 24dp (mid) - 16dp (radius) = 8dp
                    .size(circleSize),
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = order.toString(),
                        color = AppPalette.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Gurus Content (Right Side)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp)
        ) {
            gurus.forEachIndexed { index, guru ->
                val name = if (currentLanguage == "en") guru.nameEn else guru.nameHi
                val title = if (currentLanguage == "en") guru.titleEn else guru.titleHi
                val currentImageSize = if (guru.order == 32) 100.dp else 70.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (index < gurus.size - 1) 12.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Guru Image
                    Box(
                        modifier = Modifier
                            .size(currentImageSize)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Image(
                            painter = painterResource(id = if (guru.imageRes != 0) guru.imageRes else R.drawable.gita_book_cover_get_started),
                            contentDescription = name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Guru Info
                    Column {
                        Text(
                            text = name,
                            fontSize = if (guru.order == 32) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 17.sp
                        )
                        if (title.isNotEmpty()) {
                            Text(
                                text = title,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 13.sp,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun getParamparaList(): List<Guru> {
    return listOf(
        Guru(1, "Sri Krishna", "स्वयं भगवान श्री कृष्ण", "Mool Purush", "मूल पुरुष", R.drawable.acharya_1_krishna),
        Guru(2, "Brahmaji", "जगत-सृष्टा ब्रह्माजी", "Jagat-Srishta", "जगत-सृष्टा", R.drawable.acharya_2_brahma),
        Guru(3, "Narada Muni", "देवर्षी नारद मुनी", "Devarishi", "देवर्षी", R.drawable.acharya_3_narada_muni),
        Guru(4, "Vedavyasa Ji", "महर्षी वेदव्यास जी", "Maharishi", "महर्षी", R.drawable.acharya_4_ved_vyas),
        Guru(5, "Madhvacharya", "श्रीपाद मध्वाचार्य", "Purna Prajna", "पूर्ण प्रज्ञ", R.drawable.acharya_5_sripada_madhvacharya),
        Guru(6, "Padmanabha Teertha", "श्री पद्मनाभ तीर्थ", "", "", R.drawable.acharya_6_padmanabha_tirtha),
        Guru(7, "Narahari Teertha", "श्री नरहरी तीर्थ", "", "", R.drawable.acharya_7_nrihari_tirtha),
        Guru(8, "Madhava Teertha", "श्री माधव तीर्थ", "", "", R.drawable.acharya_8_madhav_tirtha),
        Guru(9, "Akshobhya Teertha", "श्री अक्षोभ्य तीर्थ", "", "", R.drawable.acharya_9_akshibha_tirtha),
        Guru(10, "Jaya Teertha", "श्री जय तीर्थ", "Sri Tikacharya", "श्री टीकाचार्य", R.drawable.acharya_10_jayteertha),
        
        Guru(11, "Jnanasindhu Teertha", "श्री ज्ञानसिंधू तीर्थ", "", "", R.drawable.acharya_33_empty_profile),
        Guru(12, "Dayanidhi Teertha", "श्री दयानिधी तीर्थ", "", "", R.drawable.acharya_33_empty_profile),
        Guru(13, "Vidyanidhi Teertha", "श्री विद्यानिधी तीर्थ", "", "", R.drawable.acharya_13_vidyanidhi_tirtha),
        Guru(14, "Rajendra Teertha", "श्री राजेंद्र तीर्थ", "", "", R.drawable.acharya_14_rajendra_tirtha),
        Guru(15, "Jayadharma Teertha", "श्री जयधर्म तीर्थ", "Vijayadhwaja", "विजयध्वज", R.drawable.acharya_15_jaya_dhara_tirtha),
        Guru(16, "Purushottama Teertha", "श्री पुरुषोत्तम तीर्थ", "", "", R.drawable.acharya_16_purushottama_tirtha),
        Guru(17, "Brahmanya Teertha", "श्री ब्रह्मण्य तीर्थ", "", "", R.drawable.acharya_17_bramhanya_tirtha),
        Guru(18, "Vyasa Teertha", "श्री व्यास तीर्थ", "Sri Vyasaraja", "श्री व्यासराज", R.drawable.acharya_18_yasatirtha),
        Guru(19, "Lakshmipati Teertha", "श्री लक्ष्मीपत्ती तीर्थ", "", "", R.drawable.acharya_19_lakshmipati_tirtha),
        Guru(20, "Madhavendra Puri", "श्री माधवेंद्र पुरी गोस्वामी", "Gaudiya beej", "गौड़ीय बीज", R.drawable.acharya_20_madhavendra_puri),

        Guru(21, "Ishvara Puri", "श्री ईश्वर पुरी", "", "", R.drawable.acharya_21_isvara_puri),
        Guru(21, "Nityananda Prabhu", "श्री नित्यानंद प्रभू", "", "", R.drawable.acharya_21_nityananda_prabhu),
        Guru(21, "Advaita Acharya", "श्री अद्वैत आचार्य", "", "", R.drawable.acharya_21_advaita_prabhu),
        
        Guru(22, "Chaitanya Mahaprabhu", "श्री चैतन्य महाप्रभू", "Yuga-Avatara", "युग-अवतार", R.drawable.acharya_22_chaitanya_mahaprabhu),
        
        Guru(23, "Rupa Goswami", "श्री रूप गोस्वामी प्रभूपाद", "Prabhupada", "प्रभूपाद", R.drawable.acharya_23_rupa_goswami),
        Guru(23, "Sanatana Goswami", "श्री सनातन गोस्वामी", "", "", R.drawable.acharya_23_sanatana_goswami),

        Guru(24, "Raghunatha Dasa", "श्री रघुनाथ दास गोस्वामी", "", "", R.drawable.acharya_24_raghunatha_dasa_goswami),
        Guru(24, "Jiva Goswami", "श्री जीव गोस्वामी", "", "", R.drawable.acharya_24_jiva_goswami),

        Guru(25, "Krishnadasa Kaviraja", "श्री कृष्णदास कविराज गोस्वामी", "Lekhak", "लेखक", R.drawable.acharya_25_krishnadasa_kaviraja_goswami),
        Guru(26, "Narottama Dasa Thakura", "श्री नरोत्तम दास ठाकूर", "", "", R.drawable.acharya_26_narottama_dasa_thakura),
        Guru(27, "Vishvanatha Chakravarti", "श्री विश्वनाथ चक्रवर्ती ठाकूर", "", "", R.drawable.acharya_27_vishvanath_chakravarti_thakura),
        
        Guru(28, "Baladeva Vidyabhushana", "श्री बलदेव विद्याभूषण", "", "", R.drawable.acharya_28_baladeva_vidyabhusana),
        Guru(28, "Jagannatha Dasa Babaji", "श्री जगन्नाथ दास बाबाजी", "", "", R.drawable.acharya_28_jagannath_das_babaji),
        
        Guru(29, "Bhaktivinoda Thakura", "श्री सच्चिदानंद भक्तिविनोद ठाकूर", "Sachidananda", "सच्चिदानंद", R.drawable.acharya_29_srila_bhakti_vinod_thakur),
        Guru(30, "Gaurakishora Dasa", "श्री गौरकिशोर दास बाबाजी महाराज", "Maharaja", "महाराज", R.drawable.acharya_30_gaura_kishora_dasa_babaji_maharaja),
        Guru(31, "Bhaktisiddhanta Sarasvati", "श्री श्रीमद् भक्तिसिद्धांत सरस्वती ठाकूर", "Prabhupada", "प्रभूपाद", R.drawable.acharya_31_bhaktisidhant_saraswati_thakur),
        Guru(32, "A.C. Bhaktivedanta Swami", "ए.सी. भक्तिवेदांत स्वामी प्रभूपाद", "Srila Prabhupada", "श्रील प्रभूपाद", R.drawable.acharya_32_prabhupada)
    )
}
