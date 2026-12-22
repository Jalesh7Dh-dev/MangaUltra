package com.mangaultra.app.reader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mangaultra.app.data.MangaBookmarkEntity
import com.mangaultra.app.data.MangaChapterEntity
import com.mangaultra.app.data.MangaDao
import com.mangaultra.app.data.MangaPrefs
import com.mangaultra.app.data.MangaSeriesEntity
import com.mangaultra.app.data.ReaderColorFilter
import com.mangaultra.app.data.ReadingMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderScreen(
    series: MangaSeriesEntity,
    chapter: MangaChapterEntity,
    chapters: List<MangaChapterEntity>,
    initialPage: Int,
    dao: MangaDao,
    prefs: MangaPrefs,
    volumeKeyEvents: Flow<Int>,
    onOpenChapter: (MangaChapterEntity, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()

    var readingMode by remember(series.id) {
        mutableStateOf(prefs.getReadingModeForSeries(series.id))
    }
    var colorFilter by remember { mutableStateOf(prefs.getColorFilter()) }
    var keepScreenOn by remember { mutableStateOf(prefs.keepScreenOn) }
    var volumeKeyNav by remember { mutableStateOf(prefs.volumeKeyNavigation) }
    var autoNextChapter by remember { mutableStateOf(prefs.autoNextChapter) }
    var tapZoneNav by remember { mutableStateOf(prefs.tapZoneNavigation) }
    var alwaysShowProgressBar by remember { mutableStateOf(prefs.alwaysShowProgressBar) }
    var autoScrollSpeed by remember { mutableFloatStateOf(prefs.autoScrollSpeed) }

    var pageSource by remember(chapter.id) { mutableStateOf<MangaPageSource?>(null) }
    var pageCount by remember(chapter.id) { mutableIntStateOf(chapter.totalPages) }
    var isLoading by remember(chapter.id) { mutableStateOf(true) }
    var loadError by remember(chapter.id) { mutableStateOf<String?>(null) }

    var currentPage by remember(chapter.id) { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var showTopHud by remember { mutableStateOf(false) }
    var showReaderMenuSheet by remember { mutableStateOf(false) }
    var showColorFilterSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var jumpRequest by remember(chapter.id) { mutableStateOf<Pair<Int, Int>?>(null) }

    val chapterBookmarks by dao.observeBookmarksForChapter(chapter.id)
        .collectAsState(initial = emptyList())
    val isCurrentPageBookmarked = chapterBookmarks.any { it.pageIndex == currentPage }

    val currentChapterIndex = remember(chapters, chapter.id) {
        chapters.indexOfFirst { it.id == chapter.id }
    }
    val prevChapter = chapters.getOrNull(currentChapterIndex - 1)
    val nextChapter = chapters.getOrNull(currentChapterIndex + 1)

    DisposableEffect(keepScreenOn, activity) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(chapter.id) {
        val source = MangaPageSource(
            context = context,
            fileUri = Uri.parse(chapter.fileUri),
            fileType = chapter.fileType
        )
        pageSource = source
        isLoading = true
        loadError = null

        val job = scope.launch {
            try {
                val count = source.open()
                pageCount = count
                if (count <= 0) {
                    loadError = "Is file me koi readable page nahi mila."
                } else {
                    val safeStart = initialPage.coerceIn(0, count - 1)
                    currentPage = safeStart
                    source.preloadAround(safeStart)
                }
            } catch (e: Exception) {
                loadError = e.message ?: "File open nahi ho paayi."
            } finally {
                isLoading = false
            }
        }

        onDispose {
            job.cancel()
            source.close()
        }
    }

    LaunchedEffect(currentPage, pageCount, chapter.id) {
        if (pageCount <= 0) return@LaunchedEffect
        val clamped = currentPage.coerceIn(0, pageCount - 1)
        pageSource?.preloadAround(clamped)
        val completed = clamped >= (pageCount - 1)
        val now = System.currentTimeMillis()
        dao.updateChapterProgress(
            chapterId = chapter.id,
            page = clamped,
            totalPages = pageCount,
            completed = completed || chapter.isCompleted,
            timestamp = now
        )
        val allChapters = dao.getChaptersForSeriesOnce(series.id)
        val completedCount = allChapters.count { it.isCompleted || (it.id == chapter.id && completed) }
        dao.updateSeriesReadState(
            seriesId = series.id,
            lastChapterId = chapter.id,
            timestamp = now,
            completedCount = completedCount,
            totalCount = allChapters.size
        )
    }

    fun requestJumpToPage(target: Int) {
        if (pageCount <= 0) return
        val clamped = target.coerceIn(0, pageCount - 1)
        currentPage = clamped
        jumpRequest = Pair(clamped, (jumpRequest?.second ?: 0) + 1)
    }

    fun stepPage(delta: Int) {
        if (pageCount <= 0) return
        val next = currentPage + delta
        if (next in 0 until pageCount) {
            requestJumpToPage(next)
        } else if (next >= pageCount && autoNextChapter && nextChapter != null) {
            onOpenChapter(nextChapter, 0)
        } else if (next < 0 && prevChapter != null) {
            val prevStart = (prevChapter.totalPages - 1).coerceAtLeast(0)
            onOpenChapter(prevChapter, prevStart)
        }
    }

    LaunchedEffect(volumeKeyNav) {
        volumeKeyEvents.collect { delta ->
            if (volumeKeyNav && !showReaderMenuSheet && !showColorFilterSheet && !showSettingsSheet) {
                stepPage(delta)
            }
        }
    }

    fun handleTapZone(zone: Int) {
        if (zone == 0) {
            showTopHud = !showTopHud
            return
        }
        if (!tapZoneNav) {
            showTopHud = !showTopHud
            return
        }
        when (readingMode) {
            ReadingMode.RTL -> {
                if (zone < 0) stepPage(+1) else stepPage(-1)
            }
            ReadingMode.STANDARD, ReadingMode.VERTICAL, ReadingMode.WEBTOON -> {
                if (zone < 0) stepPage(-1) else stepPage(+1)
            }
        }
    }

    val imageColorFilter = remember(colorFilter) {
        buildImageColorFilter(colorFilter)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFF22C55E))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading ${chapter.title}...",
                            color = Color(0xFFB3B3B3),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            loadError != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = loadError ?: "Error",
                            color = Color.White,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                        ) {
                            Text("Wapas Jao", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            pageSource != null && pageCount > 0 -> {
                val activeSource = pageSource!!
                when (readingMode) {
                    ReadingMode.STANDARD, ReadingMode.RTL -> {
                        val pagerState = rememberPagerState(
                            initialPage = currentPage.coerceIn(0, pageCount - 1),
                            pageCount = { pageCount }
                        )

                        LaunchedEffect(pagerState) {
                            snapshotFlow { pagerState.currentPage }
                                .distinctUntilChanged()
                                .collect { page -> currentPage = page }
                        }

                        LaunchedEffect(jumpRequest) {
                            val req = jumpRequest ?: return@LaunchedEffect
                            if (pagerState.currentPage != req.first) {
                                pagerState.scrollToPage(req.first)
                            }
                        }

                        LaunchedEffect(isAutoScrolling, autoScrollSpeed, pageCount) {
                            while (isAutoScrolling && isActive) {
                                val delayMs = (3500f / autoScrollSpeed).toLong().coerceIn(800L, 8000L)
                                delay(delayMs)
                                if (!isAutoScrolling) break
                                if (pagerState.currentPage < pageCount - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                } else {
                                    isAutoScrolling = false
                                }
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            reverseLayout = (readingMode == ReadingMode.RTL),
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIdx ->
                            ZoomableMangaPage(
                                source = activeSource,
                                pageIndex = pageIdx,
                                colorFilter = imageColorFilter,
                                fillWidthOnly = false,
                                onTapZone = ::handleTapZone
                            )
                        }
                    }

                    ReadingMode.VERTICAL -> {
                        val pagerState = rememberPagerState(
                            initialPage = currentPage.coerceIn(0, pageCount - 1),
                            pageCount = { pageCount }
                        )

                        LaunchedEffect(pagerState) {
                            snapshotFlow { pagerState.currentPage }
                                .distinctUntilChanged()
                                .collect { page -> currentPage = page }
                        }

                        LaunchedEffect(jumpRequest) {
                            val req = jumpRequest ?: return@LaunchedEffect
                            if (pagerState.currentPage != req.first) {
                                pagerState.scrollToPage(req.first)
                            }
                        }

                        LaunchedEffect(isAutoScrolling, autoScrollSpeed, pageCount) {
                            while (isAutoScrolling && isActive) {
                                val delayMs = (3500f / autoScrollSpeed).toLong().coerceIn(800L, 8000L)
                                delay(delayMs)
                                if (!isAutoScrolling) break
                                if (pagerState.currentPage < pageCount - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                } else {
                                    isAutoScrolling = false
                                }
                            }
                        }

                        VerticalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize()
                        ) { pageIdx ->
                            ZoomableMangaPage(
                                source = activeSource,
                                pageIndex = pageIdx,
                                colorFilter = imageColorFilter,
                                fillWidthOnly = false,
                                onTapZone = ::handleTapZone
                            )
                        }
                    }

                    ReadingMode.WEBTOON -> {
                        val listState = rememberLazyListState(
                            initialFirstVisibleItemIndex = currentPage.coerceIn(0, pageCount - 1)
                        )

                        LaunchedEffect(listState) {
                            snapshotFlow { listState.firstVisibleItemIndex }
                                .distinctUntilChanged()
                                .collect { idx -> currentPage = idx.coerceIn(0, pageCount - 1) }
                        }

                        LaunchedEffect(jumpRequest) {
                            val req = jumpRequest ?: return@LaunchedEffect
                            listState.scrollToItem(req.first)
                        }

                        LaunchedEffect(isAutoScrolling, autoScrollSpeed) {
                            while (isAutoScrolling && isActive) {
                                val stepPx = 4.5f * autoScrollSpeed
                                val consumed = listState.scrollBy(stepPx)
                                if (consumed == 0f && !listState.canScrollForward) {
                                    isAutoScrolling = false
                                    break
                                }
                                delay(16L)
                            }
                        }

                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(count = pageCount, key = { it }) { pageIdx ->
                                ZoomableMangaPage(
                                    source = activeSource,
                                    pageIndex = pageIdx,
                                    colorFilter = imageColorFilter,
                                    fillWidthOnly = true,
                                    onTapZone = ::handleTapZone
                                )
                            }
                            if (nextChapter != null) {
                                item(key = "next_chapter_footer") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF0E0E0E))
                                            .padding(horizontal = 20.dp, vertical = 32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Button(
                                            onClick = { onOpenChapter(nextChapter, 0) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF22C55E),
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Next: ${nextChapter.title}",
                                                fontWeight = FontWeight.Bold,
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

        // Brightness & warmth color filter overlays
        if (colorFilter.enabled) {
            val dimAlpha = (1f - colorFilter.brightness).coerceIn(0f, 0.78f)
            if (dimAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = dimAlpha))
                )
            }
            if (colorFilter.warmth > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFF9E2C).copy(alpha = colorFilter.warmth * 0.42f))
                )
            }
        }

        // Top HUD (Back, Title, Reader Options Sheet trigger)
        AnimatedVisibility(
            visible = showTopHud,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xEE000000), Color(0xAA000000), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = series.title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${chapter.title} · ${readingMode.label}",
                        color = Color(0xFFBDBDBD),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (prevChapter != null) {
                    IconButton(onClick = { onOpenChapter(prevChapter, 0) }) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White
                        )
                    }
                }
                if (nextChapter != null) {
                    IconButton(onClick = { onOpenChapter(nextChapter, 0) }) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White
                        )
                    }
                }
                IconButton(onClick = { showReaderMenuSheet = true }) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Reader Options",
                        tint = Color.White
                    )
                }
            }
        }

        // Auto-scroll floating stop/speed control pill
        AnimatedVisibility(
            visible = isAutoScrolling,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = if (showTopHud) 68.dp else 14.dp, end = 14.dp)
        ) {
            Surface(
                color = Color(0xDD161616),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${String.format("%.1f", autoScrollSpeed)}x",
                        color = Color(0xFF22C55E),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                val nextSpeed = when {
                                    autoScrollSpeed < 1.0f -> 1.0f
                                    autoScrollSpeed < 1.5f -> 1.5f
                                    autoScrollSpeed < 2.2f -> 2.2f
                                    else -> 0.6f
                                }
                                autoScrollSpeed = nextSpeed
                                prefs.autoScrollSpeed = nextSpeed
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                    IconButton(
                        onClick = { isAutoScrolling = false },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Stop auto scroll",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // End of chapter floating Next pill
        if (pageCount > 0 && currentPage == pageCount - 1 && nextChapter != null && readingMode != ReadingMode.WEBTOON) {
            Surface(
                onClick = { onOpenChapter(nextChapter, 0) },
                color = Color(0xEE181818),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 14.dp, bottom = 92.dp)
                    .border(1.dp, Color(0xFF22C55E), RoundedCornerShape(24.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Next: ${nextChapter.title}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bottom Fast Page-Flip Progress Bar (Always visible when enabled, or whenever HUD is open)
        AnimatedVisibility(
            visible = pageCount > 0 && (alwaysShowProgressBar || showTopHud),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FastPageScrubBar(
                currentPage = currentPage,
                pageCount = pageCount,
                isRtl = (readingMode == ReadingMode.RTL),
                showQuickMenuIcon = showTopHud,
                onScrubPage = { target -> requestJumpToPage(target) },
                onOpenMenu = { showReaderMenuSheet = true }
            )
        }
    }

    // Main Reader Bottom Sheet (Matches user screenshot layout)
    if (showReaderMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReaderMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF161616),
            contentColor = Color.White
        ) {
            ReaderOptionsSheetContent(
                selectedMode = readingMode,
                isBookmarked = isCurrentPageBookmarked,
                isAutoScrolling = isAutoScrolling,
                isColorFilterActive = colorFilter.enabled,
                onSelectMode = { mode ->
                    readingMode = mode
                    prefs.setReadingModeForSeries(series.id, mode)
                },
                onToggleBookmark = {
                    scope.launch {
                        val bmId = "${chapter.id}#$currentPage"
                        val existing = dao.getBookmark(bmId)
                        if (existing != null) {
                            dao.deleteBookmark(bmId)
                            Toast.makeText(context, "Bookmark hataya gaya", Toast.LENGTH_SHORT).show()
                        } else {
                            dao.upsertBookmark(
                                MangaBookmarkEntity(
                                    id = bmId,
                                    seriesId = series.id,
                                    seriesTitle = series.title,
                                    chapterId = chapter.id,
                                    chapterTitle = chapter.title,
                                    pageIndex = currentPage,
                                    totalPages = pageCount,
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                            Toast.makeText(
                                context,
                                "Page ${currentPage + 1} bookmarked!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onToggleAutoScroll = {
                    isAutoScrolling = !isAutoScrolling
                    showReaderMenuSheet = false
                },
                onSavePage = {
                    scope.launch {
                        val ok = pageSource?.savePageToGallery(
                            pageIndex = currentPage,
                            baseName = "${series.title}_${chapter.title}"
                        ) ?: false
                        val msg = if (ok) {
                            "Page ${currentPage + 1} Pictures/MangaUltra me save ho gaya!"
                        } else {
                            "Page save nahi ho paaya"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onSharePage = {
                    scope.launch {
                        val intent = pageSource?.createShareIntent(
                            pageIndex = currentPage,
                            baseName = "${series.title}_${chapter.title}"
                        )
                        if (intent != null) {
                            context.startActivity(Intent.createChooser(intent, "Share manga page"))
                        } else {
                            Toast.makeText(context, "Share prepare nahi ho paaya", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onRotateScreen = {
                    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                    activity?.requestedOrientation = if (isLandscape) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    showReaderMenuSheet = false
                },
                onOpenColorFilter = {
                    showReaderMenuSheet = false
                    showColorFilterSheet = true
                },
                onOpenSettings = {
                    showReaderMenuSheet = false
                    showSettingsSheet = true
                }
            )
        }
    }

    // Color Filter Bottom Sheet
    if (showColorFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showColorFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF161616),
            contentColor = Color.White
        ) {
            ColorFilterSheetContent(
                filter = colorFilter,
                onFilterChange = { updated ->
                    colorFilter = updated
                    prefs.saveColorFilter(updated)
                },
                onClose = { showColorFilterSheet = false }
            )
        }
    }

    // Advanced Reader Settings Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF161616),
            contentColor = Color.White
        ) {
            ReaderAdvancedSettingsContent(
                volumeKeys = volumeKeyNav,
                keepScreenOn = keepScreenOn,
                autoNext = autoNextChapter,
                tapZones = tapZoneNav,
                alwaysShowBar = alwaysShowProgressBar,
                autoScrollSpeed = autoScrollSpeed,
                onVolumeKeysChange = {
                    volumeKeyNav = it
                    prefs.volumeKeyNavigation = it
                },
                onKeepScreenOnChange = {
                    keepScreenOn = it
                    prefs.keepScreenOn = it
                },
                onAutoNextChange = {
                    autoNextChapter = it
                    prefs.autoNextChapter = it
                },
                onTapZonesChange = {
                    tapZoneNav = it
                    prefs.tapZoneNavigation = it
                },
                onAlwaysShowBarChange = {
                    alwaysShowProgressBar = it
                    prefs.alwaysShowProgressBar = it
                },
                onAutoScrollSpeedChange = {
                    autoScrollSpeed = it
                    prefs.autoScrollSpeed = it
                }
            )
        }
    }
}

@Composable
private fun FastPageScrubBar(
    currentPage: Int,
    pageCount: Int,
    isRtl: Boolean,
    showQuickMenuIcon: Boolean,
    onScrubPage: (Int) -> Unit,
    onOpenMenu: () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    val displayPage = if (isDragging) dragValue.roundToInt() else currentPage
    val maxIdx = (pageCount - 1).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Floating page badge (e.g. "1 / 176") right above bottom bar
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xCC121212))
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "${displayPage + 1} / $pageCount",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Bottom dark scrub dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xEE1A1A1A))
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sliderVisualValue = if (isRtl) {
                (maxIdx - displayPage).toFloat()
            } else {
                displayPage.toFloat()
            }

            Slider(
                value = sliderVisualValue.coerceIn(0f, maxIdx.toFloat()),
                onValueChange = { raw ->
                    isDragging = true
                    val mapped = if (isRtl) (maxIdx - raw.roundToInt()) else raw.roundToInt()
                    val clamped = mapped.coerceIn(0, pageCount - 1)
                    dragValue = clamped.toFloat()
                    onScrubPage(clamped)
                },
                onValueChangeFinished = {
                    isDragging = false
                },
                valueRange = 0f..maxIdx.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF7CC6FE),
                    activeTrackColor = if (isRtl) Color(0xFF4A4A4A) else Color(0xFF7CC6FE),
                    inactiveTrackColor = if (isRtl) Color(0xFF7CC6FE) else Color(0xFF4A4A4A)
                ),
                modifier = Modifier.weight(1f)
            )

            if (showQuickMenuIcon) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Menu",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableMangaPage(
    source: MangaPageSource,
    pageIndex: Int,
    colorFilter: ColorFilter?,
    fillWidthOnly: Boolean,
    onTapZone: (Int) -> Unit
) {
    var bitmap by remember(source, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(source, pageIndex) { mutableStateOf(true) }

    var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
    var offset by remember(pageIndex) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(source, pageIndex) {
        isLoading = true
        bitmap = source.loadPageBitmap(pageIndex)
        isLoading = false
    }

    val boxModifier = if (fillWidthOnly) {
        val ratio = bitmap?.let { it.width.toFloat() / it.height.coerceAtLeast(1).toFloat() } ?: 0.7f
        Modifier
            .fillMaxWidth()
            .aspectRatio(ratio.coerceIn(0.35f, 2.5f))
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = boxModifier
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .pointerInput(pageIndex) {
                detectTapGestures(
                    onDoubleTap = { tapPos ->
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.4f
                            val centerX = containerSize.width / 2f
                            val centerY = containerSize.height / 2f
                            val maxX = (containerSize.width * (scale - 1f)) / 2f
                            val maxY = (containerSize.height * (scale - 1f)) / 2f
                            offset = Offset(
                                x = ((centerX - tapPos.x) * (scale - 1f)).coerceIn(-maxX, maxX),
                                y = ((centerY - tapPos.y) * (scale - 1f)).coerceIn(-maxY, maxY)
                            )
                        }
                    },
                    onTap = { tapPos ->
                        val width = containerSize.width.coerceAtLeast(1)
                        val relX = tapPos.x / width
                        val zone = when {
                            relX < 0.30f -> -1
                            relX > 0.70f -> 1
                            else -> 0
                        }
                        onTapZone(zone)
                    }
                )
            }
            .pointerInput(pageIndex, fillWidthOnly) {
                if (fillWidthOnly) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.count { it.pressed }
                        if (pointerCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val newScale = (scale * zoomChange).coerceIn(1f, 4.5f)
                            scale = newScale
                            if (newScale > 1.01f) {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            } else {
                                offset = Offset.Zero
                            }
                            event.changes.forEach { it.consume() }
                        } else if (pointerCount == 1 && scale > 1.02f) {
                            val panChange = event.calculatePan()
                            if (panChange != Offset.Zero) {
                                val maxX = (containerSize.width * (scale - 1f)) / 2f
                                val maxY = (containerSize.height * (scale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${pageIndex + 1}",
                contentScale = if (fillWidthOnly) ContentScale.FillWidth else ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        } else if (isLoading) {
            CircularProgressIndicator(
                color = Color(0xFF22C55E),
                strokeWidth = 2.dp,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Text(
                text = "Page ${pageIndex + 1} load nahi hua",
                color = Color(0xFF888888),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun ReaderOptionsSheetContent(
    selectedMode: ReadingMode,
    isBookmarked: Boolean,
    isAutoScrolling: Boolean,
    isColorFilterActive: Boolean,
    onSelectMode: (ReadingMode) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onSavePage: () -> Unit,
    onSharePage: () -> Unit,
    onRotateScreen: () -> Unit,
    onOpenColorFilter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 22.dp)
    ) {
        Text(
            text = "Read mode",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReadModeTile(
                label = "Standard",
                mode = ReadingMode.STANDARD,
                selected = selectedMode == ReadingMode.STANDARD,
                onClick = { onSelectMode(ReadingMode.STANDARD) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "R-to-L",
                mode = ReadingMode.RTL,
                selected = selectedMode == ReadingMode.RTL,
                onClick = { onSelectMode(ReadingMode.RTL) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "Vertical",
                mode = ReadingMode.VERTICAL,
                selected = selectedMode == ReadingMode.VERTICAL,
                onClick = { onSelectMode(ReadingMode.VERTICAL) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "Webtoon",
                mode = ReadingMode.WEBTOON,
                selected = selectedMode == ReadingMode.WEBTOON,
                onClick = { onSelectMode(ReadingMode.WEBTOON) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "The chosen configuration will be remembered for this manga",
            color = Color(0xFFB3B3B3),
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 2 x 3 Action Grid matching screenshot
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0E0E0E)),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SheetGridAction(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isBookmarked) "Bookmarked" else "Add bookmark",
                    highlighted = isBookmarked,
                    onClick = onToggleBookmark,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = if (isAutoScrolling) Icons.Filled.Pause else Icons.Filled.Timer,
                    label = if (isAutoScrolling) "Stop\nauto scroll" else "Automatic\nscroll",
                    highlighted = isAutoScrolling,
                    onClick = onToggleAutoScroll,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.Download,
                    label = "Save page",
                    highlighted = false,
                    onClick = onSavePage,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SheetGridAction(
                    icon = Icons.Filled.Share,
                    label = "Share page",
                    highlighted = false,
                    onClick = onSharePage,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.ScreenRotation,
                    label = "Rotate screen",
                    highlighted = false,
                    onClick = onRotateScreen,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.Palette,
                    label = "Color filter",
                    highlighted = isColorFilterActive,
                    onClick = onOpenColorFilter,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom Settings Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF222222))
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Advanced reader options",
                    color = Color(0xFFB3B3B3),
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2F2F2F)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ReadModeTile(
    label: String,
    mode: ReadingMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) Color.White else Color(0xFF3A3A3A)
    val borderWidth = if (selected) 2.5.dp else 1.dp

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF2A2A2A))
                .border(borderWidth, borderColor, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Subtle page preview shape behind arrow
            when (mode) {
                ReadingMode.STANDARD, ReadingMode.RTL -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF474747))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF474747))
                        )
                    }
                }
                ReadingMode.VERTICAL -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF474747))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFF474747))
                        )
                    }
                }
                ReadingMode.WEBTOON -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .background(Color(0xFF474747))
                    )
                }
            }

            val arrowIcon = when (mode) {
                ReadingMode.STANDARD -> Icons.AutoMirrored.Filled.ArrowForward
                ReadingMode.RTL -> Icons.AutoMirrored.Filled.ArrowBack
                ReadingMode.VERTICAL, ReadingMode.WEBTOON -> Icons.Filled.ArrowDownward
            }
            Icon(
                imageVector = arrowIcon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Color(0xFFBDBDBD),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun SheetGridAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(92.dp)
            .background(Color(0xFF222222))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) Color(0xFF22C55E) else Color.White,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = if (highlighted) Color(0xFF22C55E) else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            lineHeight = 15.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun ColorFilterSheetContent(
    filter: ReaderColorFilter,
    onFilterChange: (ReaderColorFilter) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Color filter",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = filter.enabled,
                onCheckedChange = { onFilterChange(filter.copy(enabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = Color(0xFF22C55E)
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Brightness (${(filter.brightness * 100).roundToInt()}%)",
            color = Color(0xFFD0D0D0),
            fontSize = 13.sp
        )
        Slider(
            value = filter.brightness,
            onValueChange = { onFilterChange(filter.copy(enabled = true, brightness = it)) },
            valueRange = 0.25f..1.0f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF22C55E),
                activeTrackColor = Color(0xFF22C55E)
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Warm night tint (${(filter.warmth * 100).roundToInt()}%)",
            color = Color(0xFFD0D0D0),
            fontSize = 13.sp
        )
        Slider(
            value = filter.warmth,
            onValueChange = { onFilterChange(filter.copy(enabled = true, warmth = it)) },
            valueRange = 0f..0.65f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFFFB74D),
                activeTrackColor = Color(0xFFFFB74D)
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        SettingsSwitchRow(
            title = "Grayscale mode",
            subtitle = "Pure black & white manga look",
            checked = filter.grayscale,
            onCheckedChange = { onFilterChange(filter.copy(enabled = true, grayscale = it)) }
        )

        SettingsSwitchRow(
            title = "Invert colors",
            subtitle = "Dark background night reading",
            checked = filter.invert,
            onCheckedChange = { onFilterChange(filter.copy(enabled = true, invert = it)) }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onFilterChange(ReaderColorFilter()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2A2A2A),
                    contentColor = Color.White
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Reset")
            }
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF22C55E),
                    contentColor = Color.Black
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReaderAdvancedSettingsContent(
    volumeKeys: Boolean,
    keepScreenOn: Boolean,
    autoNext: Boolean,
    tapZones: Boolean,
    alwaysShowBar: Boolean,
    autoScrollSpeed: Float,
    onVolumeKeysChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onTapZonesChange: (Boolean) -> Unit,
    onAlwaysShowBarChange: (Boolean) -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Advanced reader options",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        SettingsSwitchRow(
            title = "Always show progress bar",
            subtitle = "Neeche fast page-flip slider hamesha dikhe",
            checked = alwaysShowBar,
            onCheckedChange = onAlwaysShowBarChange
        )
        SettingsSwitchRow(
            title = "Volume buttons navigation",
            subtitle = "Volume Up/Down se page palto",
            checked = volumeKeys,
            onCheckedChange = onVolumeKeysChange
        )
        SettingsSwitchRow(
            title = "Tap zones",
            subtitle = "Left/Right side tap par page change",
            checked = tapZones,
            onCheckedChange = onTapZonesChange
        )
        SettingsSwitchRow(
            title = "Keep screen on",
            subtitle = "Padhte waqt screen off na ho",
            checked = keepScreenOn,
            onCheckedChange = onKeepScreenOnChange
        )
        SettingsSwitchRow(
            title = "Auto-next chapter/volume",
            subtitle = "Last page ke baad agla volume khule",
            checked = autoNext,
            onCheckedChange = onAutoNextChange
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Auto-scroll speed (${String.format("%.1f", autoScrollSpeed)}x)",
            color = Color(0xFFD0D0D0),
            fontSize = 13.sp
        )
        Slider(
            value = autoScrollSpeed,
            onValueChange = onAutoScrollSpeedChange,
            valueRange = 0.4f..2.8f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF22C55E),
                activeTrackColor = Color(0xFF22C55E)
            )
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = subtitle, color = Color(0xFF9A9A9A), fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color(0xFF22C55E)
            )
        )
    }
}

private fun buildImageColorFilter(filter: ReaderColorFilter): ColorFilter? {
    if (!filter.enabled) return null
    if (!filter.grayscale && !filter.invert) return null

    val matrix = ColorMatrix()
    if (filter.grayscale) {
        val gray = ColorMatrix().apply { setToSaturation(0f) }
        matrix.timesAssign(gray)
    }
    if (filter.invert) {
        val invert = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.timesAssign(invert)
    }
    return ColorFilter.colorMatrix(matrix)
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
