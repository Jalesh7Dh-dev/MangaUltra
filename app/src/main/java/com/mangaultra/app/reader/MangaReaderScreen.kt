package com.mangaultra.app.reader

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import com.mangaultra.app.data.LocalMangaFile
import com.mangaultra.app.data.MangaBookmarkEntity
import com.mangaultra.app.data.MangaDao
import com.mangaultra.app.data.MangaHistoryEntity
import com.mangaultra.app.data.MangaPrefs
import com.mangaultra.app.data.OfflineMangaFiles
import com.mangaultra.app.data.ReaderColorFilter
import com.mangaultra.app.data.ReadingMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private const val PREF_READER_DISPLAY_THEME = "reader_display_theme_mode"

private enum class ReaderDisplayTheme(val label: String, val key: String) {
    BRIGHT("Bright", "bright"),
    AMOLED("AMOLED Black", "amoled"),
    SYSTEM("System", "system");

    companion object {
        fun fromKey(key: String?): ReaderDisplayTheme =
            entries.firstOrNull { it.key == key } ?: BRIGHT
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaReaderScreen(
    file: LocalMangaFile,
    siblingFiles: List<LocalMangaFile>,
    initialPage: Int,
    dao: MangaDao,
    prefs: MangaPrefs,
    volumeKeyEvents: Flow<Int>,
    onOpenFile: (LocalMangaFile, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()

    val readerLocalPrefs = remember(context) {
        context.getSharedPreferences("mangaultra_reader_ui", Context.MODE_PRIVATE)
    }
    var displayTheme by remember {
        mutableStateOf(
            ReaderDisplayTheme.fromKey(
                readerLocalPrefs.getString(PREF_READER_DISPLAY_THEME, ReaderDisplayTheme.BRIGHT.key)
            )
        )
    }
    val isDarkReader = when (displayTheme) {
        ReaderDisplayTheme.BRIGHT -> false
        ReaderDisplayTheme.AMOLED -> true
        ReaderDisplayTheme.SYSTEM -> systemDark
    }
    val readerBgColor = if (isDarkReader) Color.Black else Color.White
    val hudSurfaceColor = if (isDarkReader) Color(0xEE181818) else Color(0xF2F4F4F6)
    val hudTextColor = if (isDarkReader) Color.White else Color(0xFF121212)
    val hudSubTextColor = if (isDarkReader) Color(0xFFBDBDBD) else Color(0xFF5A5A60)
    val hudPillBg = if (isDarkReader) Color(0xAA242424) else Color(0xCCE4E4E8)

    var readingMode by remember(file.folderPath) {
        mutableStateOf(prefs.getReadingModeForFolder(file.folderPath))
    }
    var progressBarRtl by remember { mutableStateOf(prefs.progressBarRtl) }
    var colorFilter by remember { mutableStateOf(prefs.getColorFilter()) }
    var keepScreenOn by remember { mutableStateOf(prefs.keepScreenOn) }
    var volumeKeyNav by remember { mutableStateOf(prefs.volumeKeyNavigation) }
    var autoNextChapter by remember { mutableStateOf(prefs.autoNextChapter) }
    var tapZoneNav by remember { mutableStateOf(prefs.tapZoneNavigation) }
    var alwaysShowProgressBar by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(prefs.autoScrollSpeed) }

    var pageSource by remember(file.filePath) { mutableStateOf<MangaPageSource?>(null) }
    var pageCount by remember(file.filePath) { mutableIntStateOf(0) }
    var cachedThumbPath by remember(file.filePath) { mutableStateOf<String?>(null) }
    var isLoading by remember(file.filePath) { mutableStateOf(true) }
    var loadError by remember(file.filePath) { mutableStateOf<String?>(null) }

    var currentPage by remember(file.filePath) { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var showTopHud by remember { mutableStateOf(false) }
    var showReaderMenuSheet by remember { mutableStateOf(false) }
    var showColorFilterSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var jumpRequest by remember(file.filePath) { mutableStateOf<Pair<Int, Int>?>(null) }

    val fileBookmarks by dao.observeBookmarksForFile(file.filePath)
        .collectAsState(initial = emptyList())
    val isCurrentPageBookmarked = fileBookmarks.any { it.pageIndex == currentPage }

    val currentIndex = remember(siblingFiles, file.filePath) {
        siblingFiles.indexOfFirst { it.filePath == file.filePath }
    }
    val prevFile = siblingFiles.getOrNull(currentIndex - 1)
    val nextFile = siblingFiles.getOrNull(currentIndex + 1)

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

    LaunchedEffect(file.filePath) {
        val existing = dao.getHistoryByPath(file.filePath)
        cachedThumbPath = existing?.thumbPath
            ?: OfflineMangaFiles.getOrCreateThumbInfo(context, file).thumbPath
    }

    DisposableEffect(file.filePath) {
        val source = MangaPageSource(
            context = context,
            filePath = file.filePath,
            fileType = file.fileType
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

    LaunchedEffect(currentPage, pageCount, file.filePath, cachedThumbPath) {
        if (pageCount <= 0) return@LaunchedEffect
        val clamped = currentPage.coerceIn(0, pageCount - 1)
        pageSource?.preloadAround(clamped)
        val existing = dao.getHistoryByPath(file.filePath)
        val completed = clamped >= (pageCount - 1) || (existing?.isCompleted == true)
        dao.upsertHistory(
            MangaHistoryEntity(
                filePath = file.filePath,
                fileName = file.fileName,
                title = file.title,
                folderPath = file.folderPath,
                folderName = file.folderName,
                fileType = file.fileType,
                lastReadPage = clamped,
                totalPages = pageCount,
                isCompleted = completed,
                lastReadAt = System.currentTimeMillis(),
                thumbPath = cachedThumbPath ?: existing?.thumbPath
            )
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
        } else if (next >= pageCount && autoNextChapter && nextFile != null) {
            onOpenFile(nextFile, 0)
        } else if (next < 0 && prevFile != null) {
            onOpenFile(prevFile, 0)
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
            .background(readerBgColor)
    ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFF4FA3E3))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Opening ${file.title}...",
                            color = hudSubTextColor,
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
                            color = hudTextColor,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4FA3E3))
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
                                backgroundColor = readerBgColor,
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
                                backgroundColor = readerBgColor,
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
                        var webtoonScale by remember { mutableFloatStateOf(1f) }
                        var webtoonOffsetX by remember { mutableFloatStateOf(0f) }
                        var webtoonContainerSize by remember { mutableStateOf(IntSize.Zero) }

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

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { webtoonContainerSize = it }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        do {
                                            val event = awaitPointerEvent()
                                            val pointerCount = event.changes.count { it.pressed }
                                            if (pointerCount >= 2) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val newScale = (webtoonScale * zoomChange).coerceIn(1f, 3.5f)
                                                webtoonScale = newScale
                                                if (newScale > 1.01f) {
                                                    val maxX = (webtoonContainerSize.width * (newScale - 1f)) / 2f
                                                    webtoonOffsetX = (webtoonOffsetX + panChange.x).coerceIn(-maxX, maxX)
                                                } else {
                                                    webtoonOffsetX = 0f
                                                }
                                                event.changes.forEach { it.consume() }
                                            } else if (pointerCount == 1 && webtoonScale > 1.05f) {
                                                val panChange = event.calculatePan()
                                                if (kotlin.math.abs(panChange.x) > kotlin.math.abs(panChange.y)) {
                                                    val maxX = (webtoonContainerSize.width * (webtoonScale - 1f)) / 2f
                                                    webtoonOffsetX = (webtoonOffsetX + panChange.x).coerceIn(-maxX, maxX)
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = webtoonScale
                                        scaleY = webtoonScale
                                        translationX = webtoonOffsetX
                                    }
                            ) {
                                items(count = pageCount, key = { it }) { pageIdx ->
                                    ZoomableMangaPage(
                                        source = activeSource,
                                        pageIndex = pageIdx,
                                        backgroundColor = readerBgColor,
                                        colorFilter = imageColorFilter,
                                        fillWidthOnly = true,
                                        onTapZone = ::handleTapZone
                                    )
                                }
                                if (nextFile != null) {
                                    item(key = "next_file_footer") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (isDarkReader) Color(0xFF0E0E0E) else Color(0xFFF2F2F5))
                                                .padding(horizontal = 20.dp, vertical = 32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Button(
                                                onClick = { onOpenFile(nextFile, 0) },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFF22C55E),
                                                    contentColor = Color.Black
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Next: ${nextFile.title}",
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

        // Top HUD (Clean — only shows on tap)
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
                            colors = if (isDarkReader) {
                                listOf(Color(0xEE000000), Color(0xAA000000), Color.Transparent)
                            } else {
                                listOf(Color(0xEEFFFFFF), Color(0xAAFFFFFF), Color.Transparent)
                            }
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(hudPillBg)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = hudTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = file.title,
                        color = hudTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${file.folderName} · ${readingMode.label}",
                        color = hudSubTextColor,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Auto-scroll floating speed/stop pill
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
                color = hudSurfaceColor,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.border(
                    1.dp,
                    if (isDarkReader) Color(0xFF333333) else Color(0xFFD0D0D8),
                    RoundedCornerShape(24.dp)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", autoScrollSpeed)}x",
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
                            tint = hudTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // End of file floating Next pill
        if (pageCount > 0 && currentPage == pageCount - 1 && nextFile != null && readingMode != ReadingMode.WEBTOON) {
            Surface(
                onClick = { onOpenFile(nextFile, 0) },
                color = hudSurfaceColor,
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
                        text = "Next: ${nextFile.title}",
                        color = hudTextColor,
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

        // Bottom Progress Bar — ONLY shows on tap (or if user explicitly turns on "Always show progress bar")
        AnimatedVisibility(
            visible = pageCount > 0 && (showTopHud || alwaysShowProgressBar),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FastPageScrubBar(
                currentPage = currentPage,
                pageCount = pageCount,
                isBarRtl = progressBarRtl,
                isDarkReader = isDarkReader,
                onScrubPage = { target -> requestJumpToPage(target) },
                onOpenMenu = { showReaderMenuSheet = true }
            )
        }
    }

    // Main Reader Bottom Sheet
    if (showReaderMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReaderMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (isDarkReader) Color(0xFF141416) else Color(0xFFF6F6F9),
            contentColor = hudTextColor
        ) {
            ReaderOptionsSheetContent(
                selectedMode = readingMode,
                progressBarRtl = progressBarRtl,
                displayTheme = displayTheme,
                isDark = isDarkReader,
                isBookmarked = isCurrentPageBookmarked,
                isAutoScrolling = isAutoScrolling,
                isColorFilterActive = colorFilter.enabled,
                onSelectMode = { mode ->
                    readingMode = mode
                    prefs.setReadingModeForFolder(file.folderPath, mode)
                },
                onSetProgressBarRtl = { rtl ->
                    progressBarRtl = rtl
                    prefs.progressBarRtl = rtl
                },
                onSelectDisplayTheme = { theme ->
                    displayTheme = theme
                    readerLocalPrefs.edit().putString(PREF_READER_DISPLAY_THEME, theme.key).apply()
                },
                onToggleBookmark = {
                    scope.launch {
                        val bmId = "${file.filePath}#$currentPage"
                        val existing = dao.getBookmark(bmId)
                        if (existing != null) {
                            dao.deleteBookmark(bmId)
                            Toast.makeText(context, "Bookmark hataya gaya", Toast.LENGTH_SHORT).show()
                        } else {
                            dao.upsertBookmark(
                                MangaBookmarkEntity(
                                    id = bmId,
                                    filePath = file.filePath,
                                    title = file.title,
                                    folderPath = file.folderPath,
                                    fileType = file.fileType,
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
                            baseName = file.title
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
                            baseName = file.title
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
            containerColor = if (isDarkReader) Color(0xFF141416) else Color(0xFFF6F6F9),
            contentColor = hudTextColor
        ) {
            ColorFilterSheetContent(
                filter = colorFilter,
                isDark = isDarkReader,
                onFilterChange = { updated ->
                    colorFilter = updated
                    prefs.saveColorFilter(updated)
                },
                onClose = { showColorFilterSheet = false }
            )
        }
    }

    // Modern Advanced Reader Settings Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (isDarkReader) Color(0xFF141416) else Color(0xFFF6F6F9),
            contentColor = hudTextColor
        ) {
            ReaderAdvancedSettingsContent(
                displayTheme = displayTheme,
                isDark = isDarkReader,
                progressBarRtl = progressBarRtl,
                volumeKeys = volumeKeyNav,
                keepScreenOn = keepScreenOn,
                autoNext = autoNextChapter,
                tapZones = tapZoneNav,
                alwaysShowBar = alwaysShowProgressBar,
                autoScrollSpeed = autoScrollSpeed,
                onDisplayThemeChange = { theme ->
                    displayTheme = theme
                    readerLocalPrefs.edit().putString(PREF_READER_DISPLAY_THEME, theme.key).apply()
                },
                onProgressBarRtlChange = {
                    progressBarRtl = it
                    prefs.progressBarRtl = it
                },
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
    isBarRtl: Boolean,
    isDarkReader: Boolean,
    onScrubPage: (Int) -> Unit,
    onOpenMenu: () -> Unit
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragValue by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    val displayPage = if (isDragging) dragValue.roundToInt() else currentPage
    val maxIdx = (pageCount - 1).coerceAtLeast(1)

    val pillBg = if (isDarkReader) Color(0xEE1E1E1E) else Color(0xF2EFEFF4)
    val counterBg = if (isDarkReader) Color(0xCC121212) else Color(0xE6FFFFFF)
    val textColor = if (isDarkReader) Color.White else Color(0xFF141414)
    val inactiveTrack = if (isDarkReader) Color(0xFF4A4A4A) else Color(0xFFC8C8D0)
    val accent = Color(0xFF4FA3E3)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(counterBg)
                .border(
                    1.dp,
                    if (isDarkReader) Color(0x33FFFFFF) else Color(0x22000000),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "${displayPage + 1} / $pageCount",
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(pillBg)
                .border(
                    1.dp,
                    if (isDarkReader) Color(0x22FFFFFF) else Color(0x1F000000),
                    RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sliderVisualValue = if (pageCount <= 1) {
                0f
            } else if (isBarRtl) {
                (maxIdx - displayPage).toFloat()
            } else {
                displayPage.toFloat()
            }

            Slider(
                value = sliderVisualValue.coerceIn(0f, maxIdx.toFloat()),
                enabled = pageCount > 1,
                onValueChange = { raw ->
                    if (pageCount <= 1) return@Slider
                    isDragging = true
                    val mapped = if (isBarRtl) (maxIdx - raw.roundToInt()) else raw.roundToInt()
                    val clamped = mapped.coerceIn(0, pageCount - 1)
                    dragValue = clamped.toFloat()
                    onScrubPage(clamped)
                },
                onValueChangeFinished = {
                    isDragging = false
                },
                valueRange = 0f..maxIdx.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = if (isDarkReader) Color.White else accent,
                    activeTrackColor = if (isBarRtl) inactiveTrack else accent,
                    inactiveTrackColor = if (isBarRtl) accent else inactiveTrack
                ),
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Reader Settings",
                    tint = textColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun ZoomableMangaPage(
    source: MangaPageSource,
    pageIndex: Int,
    backgroundColor: Color,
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
            .background(backgroundColor)
            .onSizeChanged { containerSize = it }
            .pointerInput(pageIndex) {
                detectTapGestures(
                    onDoubleTap = { tapPos ->
                        if (fillWidthOnly) return@detectTapGestures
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
                        if (!fillWidthOnly) {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                    }
            )
        } else if (isLoading) {
            CircularProgressIndicator(
                color = Color(0xFF4FA3E3),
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
    progressBarRtl: Boolean,
    displayTheme: ReaderDisplayTheme,
    isDark: Boolean,
    isBookmarked: Boolean,
    isAutoScrolling: Boolean,
    isColorFilterActive: Boolean,
    onSelectMode: (ReadingMode) -> Unit,
    onSetProgressBarRtl: (Boolean) -> Unit,
    onSelectDisplayTheme: (ReaderDisplayTheme) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onSavePage: () -> Unit,
    onSharePage: () -> Unit,
    onRotateScreen: () -> Unit,
    onOpenColorFilter: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF141414)
    val textSecondary = if (isDark) Color(0xFFB3B3B3) else Color(0xFF606068)
    val cardBg = if (isDark) Color(0xFF202024) else Color(0xFFFFFFFF)
    val gridContainerBg = if (isDark) Color(0xFF0E0E10) else Color(0xFFE7E7EC)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 22.dp)
    ) {
        Text(
            text = "Read mode",
            color = textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReadModeTile(
                label = "Standard",
                mode = ReadingMode.STANDARD,
                selected = selectedMode == ReadingMode.STANDARD,
                isDark = isDark,
                onClick = { onSelectMode(ReadingMode.STANDARD) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "R-to-L",
                mode = ReadingMode.RTL,
                selected = selectedMode == ReadingMode.RTL,
                isDark = isDark,
                onClick = { onSelectMode(ReadingMode.RTL) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "Vertical",
                mode = ReadingMode.VERTICAL,
                selected = selectedMode == ReadingMode.VERTICAL,
                isDark = isDark,
                onClick = { onSelectMode(ReadingMode.VERTICAL) },
                modifier = Modifier.weight(1f)
            )
            ReadModeTile(
                label = "Webtoon",
                mode = ReadingMode.WEBTOON,
                selected = selectedMode == ReadingMode.WEBTOON,
                isDark = isDark,
                onClick = { onSelectMode(ReadingMode.WEBTOON) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "The chosen configuration will be remembered for this manga",
            color = textSecondary,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Display",
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            ReaderDisplayTheme.entries.forEach { theme ->
                val selected = (displayTheme == theme)
                Surface(
                    onClick = { onSelectDisplayTheme(theme) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) Color(0xFF4FA3E3) else if (isDark) Color(0xFF333338) else Color(0xFFEBEBF0)
                ) {
                    Text(
                        text = if (theme == ReaderDisplayTheme.AMOLED) "AMOLED" else theme.label,
                        color = if (selected) Color.Black else textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Progress bar",
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            DirectionChip(
                text = "Left → Right",
                selected = !progressBarRtl,
                isDark = isDark,
                onClick = { onSetProgressBarRtl(false) }
            )
            DirectionChip(
                text = "Right → Left",
                selected = progressBarRtl,
                isDark = isDark,
                onClick = { onSetProgressBarRtl(true) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(gridContainerBg),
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
                    isDark = isDark,
                    onClick = onToggleBookmark,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = if (isAutoScrolling) Icons.Filled.Pause else Icons.Filled.Timer,
                    label = if (isAutoScrolling) "Stop\nauto scroll" else "Automatic\nscroll",
                    highlighted = isAutoScrolling,
                    isDark = isDark,
                    onClick = onToggleAutoScroll,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.Download,
                    label = "Save page",
                    highlighted = false,
                    isDark = isDark,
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
                    isDark = isDark,
                    onClick = onSharePage,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.ScreenRotation,
                    label = "Rotate screen",
                    highlighted = false,
                    isDark = isDark,
                    onClick = onRotateScreen,
                    modifier = Modifier.weight(1f)
                )
                SheetGridAction(
                    icon = Icons.Filled.Palette,
                    label = "Color filter",
                    highlighted = isColorFilterActive,
                    isDark = isDark,
                    onClick = onOpenColorFilter,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Settings",
                tint = textPrimary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Settings",
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Display & advanced reader options",
                    color = textSecondary,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF2F2F34) else Color(0xFFEBEBF0)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DirectionChip(
    text: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) Color(0xFF4FA3E3) else if (isDark) Color(0xFF333338) else Color(0xFFEBEBF0)
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else if (isDark) Color.White else Color(0xFF141414),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ReadModeTile(
    label: String,
    mode: ReadingMode,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) Color(0xFF4FA3E3) else if (isDark) Color(0xFF3A3A3A) else Color(0xFFD0D0D8)
    val borderWidth = if (selected) 2.5.dp else 1.dp
    val tileBg = if (isDark) Color(0xFF26262A) else Color(0xFFFFFFFF)
    val blockBg = if (isDark) Color(0xFF45454B) else Color(0xFFDCDCE2)
    val iconColor = if (isDark) Color.White else Color(0xFF1A1A1A)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(tileBg)
                .border(borderWidth, borderColor, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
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
                                .background(blockBg)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(blockBg)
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
                                .background(blockBg)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(blockBg)
                        )
                    }
                }
                ReadingMode.WEBTOON -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .background(blockBg)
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
                tint = iconColor,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (selected) Color(0xFF4FA3E3) else if (isDark) Color(0xFFBDBDBD) else Color(0xFF55555C),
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
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isDark) Color(0xFF202024) else Color(0xFFFFFFFF)
    val tint = when {
        highlighted -> Color(0xFF22C55E)
        isDark -> Color.White
        else -> Color(0xFF1A1A1A)
    }

    Column(
        modifier = modifier
            .height(88.dp)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            color = tint,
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
    isDark: Boolean,
    onFilterChange: (ReaderColorFilter) -> Unit,
    onClose: () -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF141414)
    val textSecondary = if (isDark) Color(0xFFD0D0D0) else Color(0xFF55555C)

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
                color = textPrimary,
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
            color = textSecondary,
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
            color = textSecondary,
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
            isDark = isDark,
            onCheckedChange = { onFilterChange(filter.copy(enabled = true, grayscale = it)) }
        )

        SettingsSwitchRow(
            title = "Invert colors",
            subtitle = "Dark background night reading",
            checked = filter.invert,
            isDark = isDark,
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
                    containerColor = if (isDark) Color(0xFF2A2A2A) else Color(0xFFE0E0E6),
                    contentColor = textPrimary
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
    displayTheme: ReaderDisplayTheme,
    isDark: Boolean,
    progressBarRtl: Boolean,
    volumeKeys: Boolean,
    keepScreenOn: Boolean,
    autoNext: Boolean,
    tapZones: Boolean,
    alwaysShowBar: Boolean,
    autoScrollSpeed: Float,
    onDisplayThemeChange: (ReaderDisplayTheme) -> Unit,
    onProgressBarRtlChange: (Boolean) -> Unit,
    onVolumeKeysChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onTapZonesChange: (Boolean) -> Unit,
    onAlwaysShowBarChange: (Boolean) -> Unit,
    onAutoScrollSpeedChange: (Float) -> Unit
) {
    val textPrimary = if (isDark) Color.White else Color(0xFF121212)
    val textSecondary = if (isDark) Color(0xFF9C9CA6) else Color(0xFF60606A)
    val cardBg = if (isDark) Color(0xFF1E1E22) else Color(0xFFFFFFFF)
    val dividerColor = if (isDark) Color(0xFF2B2B31) else Color(0xFFEAEAEF)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
                text = "Reader Settings",
                color = textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Text(
                text = "Display, controls aur reading experience customize karo",
                color = textSecondary,
                fontSize = 12.sp
            )
        }

        // Section 1: Display Theme
        SettingsSectionCard(title = "DISPLAY & THEME", isDark = isDark, cardBg = cardBg) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeOptionTile(
                    title = "Bright",
                    icon = Icons.Filled.LightMode,
                    selected = displayTheme == ReaderDisplayTheme.BRIGHT,
                    isDark = isDark,
                    onClick = { onDisplayThemeChange(ReaderDisplayTheme.BRIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ThemeOptionTile(
                    title = "AMOLED",
                    icon = Icons.Filled.DarkMode,
                    selected = displayTheme == ReaderDisplayTheme.AMOLED,
                    isDark = isDark,
                    onClick = { onDisplayThemeChange(ReaderDisplayTheme.AMOLED) },
                    modifier = Modifier.weight(1f)
                )
                ThemeOptionTile(
                    title = "System",
                    icon = Icons.Filled.BrightnessAuto,
                    selected = displayTheme == ReaderDisplayTheme.SYSTEM,
                    isDark = isDark,
                    onClick = { onDisplayThemeChange(ReaderDisplayTheme.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section 2: Progress Bar
        SettingsSectionCard(title = "PROGRESS BAR", isDark = isDark, cardBg = cardBg) {
            SettingsSwitchRow(
                title = "Right → Left Direction",
                subtitle = if (progressBarRtl) "Progress bar Right se Left chal raha hai" else "Progress bar Left se Right chal raha hai",
                checked = progressBarRtl,
                isDark = isDark,
                onCheckedChange = onProgressBarRtlChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                title = "Always Show Progress Bar",
                subtitle = "Off rakhne par tap karne se hi dikhega",
                checked = alwaysShowBar,
                isDark = isDark,
                onCheckedChange = onAlwaysShowBarChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        // Section 3: Navigation & Controls
        SettingsSectionCard(title = "NAVIGATION", isDark = isDark, cardBg = cardBg) {
            SettingsSwitchRow(
                title = "Tap Zones",
                subtitle = "Left/Right side tap se page palto",
                checked = tapZones,
                isDark = isDark,
                onCheckedChange = onTapZonesChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                title = "Volume Buttons Navigation",
                subtitle = "Volume Up/Down se page change karo",
                checked = volumeKeys,
                isDark = isDark,
                onCheckedChange = onVolumeKeysChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                title = "Keep Screen On",
                subtitle = "Padhte waqt screen off na ho",
                checked = keepScreenOn,
                isDark = isDark,
                onCheckedChange = onKeepScreenOnChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
            HorizontalDivider(color = dividerColor, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsSwitchRow(
                title = "Auto-Next Volume/Chapter",
                subtitle = "Last page ke baad agla volume khule",
                checked = autoNext,
                isDark = isDark,
                onCheckedChange = onAutoNextChange,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        // Section 4: Auto Scroll Speed
        SettingsSectionCard(title = "AUTO-SCROLL", isDark = isDark, cardBg = cardBg) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Scroll Speed",
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF4FA3E3).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.1f", autoScrollSpeed)}x",
                            color = Color(0xFF4FA3E3),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Slider(
                    value = autoScrollSpeed,
                    onValueChange = onAutoScrollSpeedChange,
                    valueRange = 0.4f..2.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF4FA3E3),
                        activeTrackColor = Color(0xFF4FA3E3),
                        inactiveTrackColor = if (isDark) Color(0xFF36363D) else Color(0xFFE0E0E6)
                    )
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    isDark: Boolean,
    cardBg: Color,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = if (isDark) Color(0xFF8E8E98) else Color(0xFF6B6B76),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBg)
                .border(
                    1.dp,
                    if (isDark) Color(0xFF2B2B31) else Color(0xFFE5E5EB),
                    RoundedCornerShape(16.dp)
                )
        ) {
            content()
        }
    }
}

@Composable
private fun ThemeOptionTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        selected -> Color(0xFF4FA3E3).copy(alpha = 0.18f)
        isDark -> Color(0xFF2A2A30)
        else -> Color(0xFFF2F2F7)
    }
    val border = if (selected) Color(0xFF4FA3E3) else Color.Transparent
    val tint = if (selected) Color(0xFF4FA3E3) else if (isDark) Color(0xFFD0D0D8) else Color(0xFF3A3A40)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.5.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            color = tint,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (isDark) Color.White else Color(0xFF141414),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = if (isDark) Color(0xFF9A9AA4) else Color(0xFF666670),
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF4FA3E3),
                uncheckedThumbColor = if (isDark) Color(0xFFB0B0B8) else Color(0xFF7A7A82),
                uncheckedTrackColor = if (isDark) Color(0xFF2E2E35) else Color(0xFFE0E0E6)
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
