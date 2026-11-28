package com.vimalchaudhary07.neurogenai.ui.exercises

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.JavascriptInterface
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.CircularProgressIndicator
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.util.Log
import kotlinx.coroutines.launch

private val Purple = Color(0xFF7B5EA7)
private val Teal = Color(0xFF4A9B8E)
private val NeutralGray = Color(0xFF8B8B9E)
private val Gold = Color(0xFFFFB800)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    currentMoodScore: Int = 5,
    currentEmotions: List<String> = emptyList(),
    userConditions: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    onSaveRecord: (suspend (String) -> Unit)? = null,
    history: com.vimalchaudhary07.neurogenai.viewmodel.ExerciseViewModel.HistoryState? = null,
    onOpenRecord: (String) -> Unit = {},
    onRetryHistory: () -> Unit = {},
) {
    val pagerState = rememberPagerState(pageCount = { if (history == null) 2 else 3 })
    val coroutineScope = rememberCoroutineScope()
    val tabs = listOf("For You", "Body Map") + if (history != null) listOf("History") else emptyList()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val hPad: Dp = when {
        screenWidthDp > 840.dp -> 48.dp
        screenWidthDp > 600.dp -> 32.dp
        else -> 20.dp
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Purple.copy(alpha = 0.13f), Color.Transparent),
                    ),
                )
                .padding(horizontal = hPad, vertical = 18.dp),
        ) {
            Column {
                Text(
                    text = "Exercise Library",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Purple,
                )
                Text(
                    text = "Mind & body exercises personalised for you",
                    fontSize = 14.sp,
                    color = NeutralGray,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent,
            contentColor = Purple,
            indicator = { tabPositions ->
                if (pagerState.currentPage < tabPositions.size) {
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                        color = Purple,
                    )
                }
            },
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.sp,
                        )
                    },
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> RecommendedTab(
                    moodScore = currentMoodScore,
                    emotions = currentEmotions,
                    conditions = userConditions,
                    hPad = hPad,
                    onSaveRecord = onSaveRecord,
                )
                1 -> BodyMapTab(hPad = hPad, onSaveRecord = onSaveRecord)
                2 -> history?.let { ExerciseHistoryScreen(it, onOpenRecord, onRetryHistory) }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Tab 1 — Recommended
// ──────────────────────────────────────────────────────────────

@Composable
private fun RecommendedTab(
    moodScore: Int,
    emotions: List<String>,
    conditions: List<String>,
    hPad: Dp,
    onSaveRecord: (suspend (String) -> Unit)?,
) {
    var showBreathing by remember { mutableStateOf(false) }
    if (showBreathing) GentleBreathingDialog { showBreathing = false }
    val recommended = remember(moodScore, emotions, conditions) {
        getRecommendedExercises(moodScore, emotions, conditions)
    }
    val remaining = remember(recommended) {
        EXERCISE_CATALOGUE.filter { ex -> recommended.none { it.id == ex.id } }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = hPad,
            end = hPad,
            top = 12.dp,
            bottom = 40.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { MoodBanner(moodScore) }
        item {
            Button(onClick = { showBreathing = true }, modifier = Modifier.fillMaxWidth()) { Text("One-minute guided breathing") }
        }
        items(recommended, key = { it.id }) { ExerciseCard(it, onSaveRecord) }
        if (remaining.isNotEmpty()) {
            item {
                Text(
                    text = "All Exercises",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Purple,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            items(remaining, key = { "all_${it.id}" }) { ExerciseCard(it, onSaveRecord) }
        }
    }
}

@Composable
private fun MoodBanner(moodScore: Int) {
    val (emoji, msg) = when {
        moodScore <= 3 -> "💙" to "Gentle, restorative exercises chosen for low mood"
        moodScore <= 6 -> "🌿" to "Exercises to help you feel balanced and grounded"
        else -> "⚡" to "You're doing well! These will amplify your energy"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Purple.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = emoji, fontSize = 24.sp)
            Text(text = msg, fontSize = 13.sp, color = Purple, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ExerciseCard(exercise: Exercise, onSaveRecord: (suspend (String) -> Unit)? = null) {
    var showGuide by remember { mutableStateOf(false) }
    if (showGuide) GuidedExerciseDialog(exercise, { showGuide = false }, onSaveRecord)
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title row
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Purple.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = exercise.category.emoji, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(exercise.category.label, fontSize = 12.sp, color = Purple)
                        Text("·", fontSize = 12.sp, color = NeutralGray)
                        Text("${exercise.durationMinutes} min", fontSize = 12.sp, color = NeutralGray)
                        Text("·", fontSize = 12.sp, color = NeutralGray)
                        // Difficulty dots
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (i < exercise.difficulty) Teal else NeutralGray.copy(alpha = 0.3f),
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = NeutralGray,
                    )
                }
            }

            // Description
            Text(
                text = exercise.description,
                fontSize = 13.sp,
                color = NeutralGray,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 8.dp),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Mood target chips
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                exercise.moodTargets.take(3).forEach { target ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Teal.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = target.label,
                            fontSize = 11.sp,
                            color = Teal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Button(onClick = { showGuide = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Start offline exercise")
            }

            // Expanded detail
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "How to do it:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Purple,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    exercise.steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(Purple, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = step,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Benefits card
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Gold.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "✨ ${exercise.benefits}",
                            fontSize = 12.sp,
                            color = Color(0xFFB8860B),
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    // YouTube button
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(exercise.youtubeUrl()))
                            try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
                                android.widget.Toast.makeText(context, "No browser is available. Use the offline guide instead.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCC0000)),
                        border = BorderStroke(1.dp, Color(0xFFCC0000).copy(alpha = 0.5f)),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watch on YouTube", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Tab 2 — Body Map
// ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyMapTab(hPad: Dp, onSaveRecord: (suspend (String) -> Unit)?) {
    val context = LocalContext.current
    var selectedGender by remember { mutableStateOf("male") }
    var selectedView by remember { mutableStateOf("parts") }
    var selectedRegion by remember { mutableStateOf<BodyRegion?>(null) }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    var rawHtml by remember(selectedGender, selectedView) { mutableStateOf<String?>(null) }
    var isLoading by remember(selectedGender, selectedView) { mutableStateOf(true) }
    var loadError by remember(selectedGender, selectedView) { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedGender, selectedView) {
        isLoading = true
        loadError = null
        Log.d("BODYMAP_DEBUG", "BODYMAP_DEBUG: bodyMapDecodeStarted - loading ${selectedGender}_${selectedView}")
        withContext(Dispatchers.IO) {
            try {
                val text = context.assets.open("body_map/${selectedGender}_${selectedView}.html")
                    .bufferedReader().use { it.readText() }
                rawHtml = text
                Log.d("BODYMAP_DEBUG", "BODYMAP_DEBUG: bodyMapDecodeFinished - successfully read ${selectedGender}_${selectedView}")
                Log.d("BODYMAP_DEBUG", "BODYMAP_DEBUG: bodyMapLoaded - successfully loaded ${selectedGender}_${selectedView}")
            } catch (e: Exception) {
                Log.e("BODYMAP_DEBUG", "BODYMAP_DEBUG: bodyMapLoadFailed: ${e.message}")
                loadError = e.localizedMessage ?: "Unknown error"
            } finally {
                isLoading = false
            }
        }
    }

    val fullHtml = remember(rawHtml) {
        if (rawHtml == null) return@remember ""
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <style>
                body {
                    margin: 0;
                    padding: 0;
                    background-color: transparent;
                    display: flex;
                    justify-content: center;
                    align-items: center;
                    width: 100%;
                    height: 100vh;
                    overflow: hidden;
                }
                svg {
                    width: 100% !important;
                    height: 100% !important;
                    max-height: 95vh;
                }
                .bodymap, .joints {
                    cursor: pointer;
                    transition: fill 0.2s, stroke 0.2s, opacity 0.2s;
                }
                .bodymap:hover, .joints:hover {
                    filter: brightness(1.2) drop-shadow(0px 0px 6px rgba(123, 94, 167, 0.5));
                }
                .bodymap.selected, .joints.selected {
                    fill: #7B5EA7 !important;
                    stroke: #4A9B8E !important;
                    stroke-width: 4px !important;
                    opacity: 1 !important;
                }
                .bodymap.selected path, .joints.selected path, .bodymap.selected ellipse, .joints.selected ellipse {
                    fill: #7B5EA7 !important;
                    stroke: #4A9B8E !important;
                    stroke-width: 4px !important;
                    opacity: 1 !important;
                }
            </style>
        </head>
        <body>
            $rawHtml
            <script>
                function initBodyMap() {
                    var elements = document.querySelectorAll(".bodymap, .joints");
                    elements.forEach(function(el) {
                        el.style.cursor = "pointer";
                        el.addEventListener("click", function(e) {
                            e.preventDefault();
                            e.stopPropagation();
                            
                            elements.forEach(function(other) {
                                other.classList.remove("selected");
                            });
                            
                            el.classList.add("selected");
                            
                            if (window.BodyMapInterface && window.BodyMapInterface.onRegionClick) {
                                window.BodyMapInterface.onRegionClick(el.id);
                            }
                        });
                    });
                }
                initBodyMap();
                window.onload = initBodyMap;
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = hPad, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Tap a body zone or joint to see targeted exercises",
            fontSize = 14.sp,
            color = NeutralGray,
            textAlign = TextAlign.Center
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SelectionCapsule(
                options = listOf("male" to "Male ♂", "female" to "Female ♀"),
                selectedId = selectedGender,
                onSelect = { selectedGender = it }
            )

            SelectionCapsule(
                options = listOf("parts" to "Body Parts", "joints" to "Joints"),
                selectedId = selectedView,
                onSelect = { selectedView = it }
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    loadError != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Alert",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "Unable to load interactive Body Map",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = loadError ?: "Unknown error",
                                color = NeutralGray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    val currentGender = selectedGender
                                    selectedGender = ""
                                    selectedGender = currentGender
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Retry Loading")
                            }
                        }
                    }
                    rawHtml != null -> {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = false
                                    settings.blockNetworkLoads = true
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = true
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean = true
                                    }
                                    addJavascriptInterface(object {
                                        @JavascriptInterface
                                        fun onRegionClick(id: String) {
                                            post {
                                                val mapped = mapSvgIdToBodyRegion(id)
                                                if (mapped != null) {
                                                    selectedRegion = mapped
                                                    coroutineScope.launch { sheetState.show() }
                                                }
                                            }
                                        }
                                    }, "BodyMapInterface")
                                }
                            },
                            update = { webView ->
                                webView.loadDataWithBaseURL("file:///android_asset/body_map/", fullHtml, "text/html", "UTF-8", null)
                            },
                            modifier = Modifier.fillMaxSize(),
                            onRelease = { view ->
                                view.removeJavascriptInterface("BodyMapInterface")
                                view.destroy()
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Interactive Local offline mapping",
            fontSize = 11.sp,
            color = NeutralGray.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }

    if (selectedRegion != null) {
        ModalBottomSheet(
            onDismissRequest = {
                selectedRegion = null
                coroutineScope.launch { sheetState.hide() }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            val region = selectedRegion!!
            val exercises = EXERCISE_CATALOGUE.filter { region in it.bodyRegions }

            Column(modifier = Modifier.padding(bottom = 40.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(text = region.emoji, fontSize = 28.sp)
                    Column {
                        Text(
                            text = region.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Purple,
                        )
                        Text(
                            text = "${exercises.size} exercise${if (exercises.size != 1) "s" else ""} available",
                            fontSize = 13.sp,
                            color = NeutralGray,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(8.dp))

                if (exercises.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No targeted exercises for this area yet.\nCheck the 'For You' tab!",
                            textAlign = TextAlign.Center,
                            color = NeutralGray,
                            fontSize = 14.sp,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        exercises.forEach { exercise -> ExerciseCard(exercise, onSaveRecord) }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCapsule(
    options: List<Pair<String, String>>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (id, label) ->
            val isSelected = selectedId == id
            val bg = if (isSelected) Purple else Color.Transparent
            val tc = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable { onSelect(id) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tc)
            }
        }
    }
}

private fun mapSvgIdToBodyRegion(id: String): BodyRegion? {
    return when (id.lowercase()) {
        "head" -> BodyRegion.HEAD
        "neck" -> BodyRegion.NECK
        "front-shoulders", "shoulders", "traps" -> BodyRegion.NECK
        "chest" -> BodyRegion.CHEST
        "arms", "biceps", "triceps", "forearms", "hands", "elbow", "wrist" -> BodyRegion.ARMS
        "back", "lowerback", "traps-middle" -> BodyRegion.BACK
        "core", "abdominals", "obliques" -> BodyRegion.CORE
        "legs", "quads", "calves", "hamstrings", "glutes", "hips", "knees" -> BodyRegion.LEGS
        "feet", "ankles" -> BodyRegion.FEET
        else -> null
    }
}
