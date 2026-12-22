package com.mangaultra.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.mangaultra.app.data.AniListCharacter
import com.mangaultra.app.data.AniListMangaClient
import com.mangaultra.app.data.AniListMangaMatch
import com.mangaultra.app.data.MangaBookmarkEntity
import com.mangaultra.app.data.MangaChapterEntity
import com.mangaultra.app.data.MangaDao
import com.mangaultra.app.data.MangaSeriesEntity
import kotlinx.coroutines.launch
import java.io.File

private val AmoledBlack = Color(0xFF000000)
private val CardDark = Color(0xFF141414)
private val PillDark = Color(0xFF1E1E1E)
private val CrimsonAccent = Color(0xFFE53945)
private val CrimsonDeep = Color(0xFF8E1B28)
private val UltraGreen = Color(0xFF22C55E)
private val SubtleText = Color(0xFF9E9E9E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaHomeScreen(
    allSeries: List<MangaSeriesEntity>,
    continueReading: List<MangaSeriesEntity>,
    bookmarks: List<MangaBookmarkEntity>,
    isScanning: Boolean,
    scanStatus: String,
    hasFolderSelected: Boolean,
    onPickFolder: () -> Unit,
    onRescanFolder: () -> Unit,
    onOpenSeries: (MangaSeriesEntity) -> Unit,
    onQuickReadSeries: (MangaSeriesEntity) -> Unit,
    onOpenBookmark: (MangaBookmarkEntity) -> Unit,
    onDeleteBookmark: (MangaBookmarkEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showBookmarksSheet by remember { mutableStateOf(false) }

    val filteredSeries = remember(allSeries, searchQuery) {
        if (searchQuery.isBlank()) {
            allSeries
        } else {
            val q = searchQuery.trim().lowercase()
            allSeries.filter {
                it.title.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    it.genres.lowercase().contains(q)
            }
        }
    }

    val heroSeries = remember(continueReading, allSeries) {
        continueReading.firstOrNull()
            ?: allSeries.firstOrNull { !it.bannerUrl.isNullOrBlank() || !it.coverUrl.isNullOrBlank() }
            ?: allSeries.firstOrNull()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
    ) {
        if (!hasFolderSelected && allSeries.isEmpty() && !isScanning) {
            EmptyFolderState(onPickFolder = onPickFolder)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Hero Banner + Top Header + Search Bar + Corner Folder Button
                item(span = { GridItemSpan(maxLineSpan) }, key = "hero_header") {
                    HomeHeroHeaderSection(
                        heroSeries = if (searchQuery.isBlank()) heroSeries else null,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        bookmarkCount = bookmarks.size,
                        isScanning = isScanning,
                        scanStatus = scanStatus,
                        onPickFolder = onPickFolder,
                        onRescanFolder = onRescanFolder,
                        onOpenBookmarks = { showBookmarksSheet = true },
                        onQuickReadHero = { heroSeries?.let(onQuickReadSeries) },
                        onOpenHeroDetails = { heroSeries?.let(onOpenSeries) }
                    )
                }

                // Continue Reading horizontal carousel
                if (continueReading.isNotEmpty() && searchQuery.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "continue_header") {
                        SectionTitleRow(
                            title = "Continue Reading",
                            accentColor = UltraGreen,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }, key = "continue_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(continueReading, key = { "cr_${it.id}" }) { series ->
                                CompactContinuePosterCard(
                                    series = series,
                                    onClick = { onQuickReadSeries(series) },
                                    onLongDetails = { onOpenSeries(series) }
                                )
                            }
                        }
                    }
                }

                // Main Library Grid Header
                item(span = { GridItemSpan(maxLineSpan) }, key = "library_header") {
                    SectionTitleRow(
                        title = if (searchQuery.isBlank()) "Your Library (${filteredSeries.size})" else "Results (${filteredSeries.size})",
                        accentColor = CrimsonAccent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                }

                if (filteredSeries.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty_results") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isScanning) "Folder scan ho raha hai..." else "Koi manga nahi mila",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "Corner ke Folder button se apna .cbz ya .pdf wala manga folder select karo."
                                } else {
                                    "Search clear karke dobara check karo."
                                },
                                color = SubtleText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(filteredSeries, key = { it.id }) { series ->
                        val itemIndex = filteredSeries.indexOf(series)
                        val col = itemIndex % 3
                        val startPad = if (col == 0) 14.dp else 0.dp
                        val endPad = if (col == 2) 14.dp else 0.dp
                        LibraryPosterGridCard(
                            series = series,
                            onClick = { onOpenSeries(series) },
                            modifier = Modifier.padding(start = startPad, end = endPad)
                        )
                    }
                }
            }
        }
    }

    if (showBookmarksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF141414),
            contentColor = Color.White
        ) {
            BookmarksSheetContent(
                bookmarks = bookmarks,
                onOpenBookmark = {
                    showBookmarksSheet = false
                    onOpenBookmark(it)
                },
                onDeleteBookmark = onDeleteBookmark
            )
        }
    }
}

@Composable
private fun HomeHeroHeaderSection(
    heroSeries: MangaSeriesEntity?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    bookmarkCount: Int,
    isScanning: Boolean,
    scanStatus: String,
    onPickFolder: () -> Unit,
    onRescanFolder: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onQuickReadHero: () -> Unit,
    onOpenHeroDetails: () -> Unit
) {
    val heroModel = remember(heroSeries) {
        heroSeries?.let { s ->
            when {
                !s.bannerUrl.isNullOrBlank() -> s.bannerUrl
                !s.coverUrl.isNullOrBlank() -> s.coverUrl
                !s.localThumbPath.isNullOrBlank() -> File(s.localThumbPath)
                else -> null
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (heroSeries != null && heroModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(heroModel)
                    .crossfade(true)
                    .build(),
                contentDescription = heroSeries.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color(0xCC000000),
                                0.35f to Color(0x55000000),
                                0.72f to Color(0xDD000000),
                                1.0f to AmoledBlack
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top Bar: Reading title + Corner Folder & Utility Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Reading",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Local manga, manhwa and comics.",
                        color = Color(0xFFCCCCCC),
                        fontSize = 13.sp
                    )
                }

                if (bookmarkCount > 0) {
                    IconButton(
                        onClick = onOpenBookmarks,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x88141414))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "Bookmarks",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }

                IconButton(
                    onClick = onRescanFolder,
                    enabled = !isScanning,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x88141414))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Rescan",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Corner Folder Selection Button
                IconButton(
                    onClick = onPickFolder,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC1E1E1E))
                        .border(1.dp, Color(0xFF3A3A3A), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = "Select Folder",
                        tint = UltraGreen,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search bar matching screenshot style
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search a title",
                            color = Color(0xFFA0A0A0),
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = Color(0xFFA0A0A0)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xAA161616),
                        unfocusedContainerColor = Color(0x99161616),
                        focusedBorderColor = Color(0xFF444444),
                        unfocusedBorderColor = Color(0xFF2B2B2B),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = CrimsonAccent
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (isScanning) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        color = UltraGreen,
                        trackColor = Color(0xFF262626),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    if (scanStatus.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = scanStatus,
                            color = Color(0xFFCCCCCC),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Dynamic Hero Info Overlay
            if (heroSeries != null) {
                Spacer(modifier = Modifier.height(54.dp))

                Surface(
                    color = CrimsonDeep.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "MANGA",
                        color = Color(0xFFFFB4BC),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = heroSeries.title,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 34.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                val metaLine = buildString {
                    val genres = heroSeries.genres
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(3)
                        .joinToString(" · ")
                    if (genres.isNotBlank()) append(genres)
                    if (heroSeries.averageScore != null) {
                        if (isNotEmpty()) append(" · ")
                        append("★ ${String.format("%.1f", heroSeries.averageScore / 10.0)}")
                    } else if (isEmpty()) {
                        append("${heroSeries.totalChapters} items offline")
                    }
                }
                Text(
                    text = metaLine,
                    color = Color(0xFFD6D6D6),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onQuickReadHero,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonDeep,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, CrimsonAccent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoStories,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (heroSeries.lastReadAt > 0L) "Resume" else "Read",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenHeroDetails,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0x99161616),
                            contentColor = Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF3A3A3A)),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Details",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitleRow(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CompactContinuePosterCard(
    series: MangaSeriesEntity,
    onClick: () -> Unit,
    onLongDetails: () -> Unit
) {
    val coverModel = remember(series.coverUrl, series.localThumbPath) {
        when {
            !series.coverUrl.isNullOrBlank() -> series.coverUrl
            !series.localThumbPath.isNullOrBlank() -> File(series.localThumbPath)
            else -> null
        }
    }
    val progress = if (series.totalChapters > 0) {
        (series.completedChapters.toFloat() / series.totalChapters.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardDark)
        ) {
            if (coverModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(coverModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = series.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (series.averageScore != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "★ ${String.format("%.1f", series.averageScore / 10.0)}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Thin green progress bar at bottom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color(0x66000000))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.08f))
                        .height(3.dp)
                        .background(UltraGreen)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = series.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
            modifier = Modifier.clickable(onClick = onLongDetails)
        )
        Text(
            text = "${series.completedChapters}/${series.totalChapters} read",
            color = SubtleText,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun LibraryPosterGridCard(
    series: MangaSeriesEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverModel = remember(series.coverUrl, series.localThumbPath) {
        when {
            !series.coverUrl.isNullOrBlank() -> series.coverUrl
            !series.localThumbPath.isNullOrBlank() -> File(series.localThumbPath)
            else -> null
        }
    }
    val isAllCompleted = series.totalChapters > 0 && series.completedChapters >= series.totalChapters
    val progress = if (series.totalChapters > 0) {
        (series.completedChapters.toFloat() / series.totalChapters.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.67f)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark)
        ) {
            if (coverModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(coverModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = series.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = series.title,
                        color = SubtleText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )
                }
            }

            // Top-right rating badge like screenshot 2 (85%, 87%, etc.)
            if (series.averageScore != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${series.averageScore}%",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isAllCompleted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Completed",
                    tint = UltraGreen,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(AmoledBlack)
                )
            }

            if (series.lastReadAt > 0L || series.completedChapters > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x66000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.08f))
                            .height(3.dp)
                            .background(UltraGreen)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = series.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp
        )

        val firstGenre = series.genres.split(",").firstOrNull()?.trim().orEmpty()
        val subtitle = buildString {
            if (series.year != null) append(series.year)
            if (firstGenre.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(firstGenre)
            }
            if (isEmpty()) {
                append("${series.totalChapters} files")
            }
        }
        Text(
            text = subtitle,
            color = SubtleText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyFolderState(onPickFolder: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CardDark)
                .border(1.dp, Color(0xFF2B2B2B), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = UltraGreen,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "MangaUltra",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Apna downloaded Manga folder select karo jisme .cbz ya .pdf volumes/chapters rakhe hain.",
            color = SubtleText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onPickFolder,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonAccent,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Icon(imageVector = Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Select Manga Folder",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun BookmarksSheetContent(
    bookmarks: List<MangaBookmarkEntity>,
    onOpenBookmark: (MangaBookmarkEntity) -> Unit,
    onDeleteBookmark: (MangaBookmarkEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "Bookmarks (${bookmarks.size})",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        if (bookmarks.isEmpty()) {
            Text(
                text = "Abhi koi bookmark nahi hai. Reader ke andar 'Add bookmark' tap karke page save kar sakte ho.",
                color = SubtleText,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(320.dp)
            ) {
                items(bookmarks, key = { it.id }) { bm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1F1F1F))
                            .clickable { onOpenBookmark(bm) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bm.seriesTitle,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${bm.chapterTitle} · Page ${bm.pageIndex + 1}/${bm.totalPages.coerceAtLeast(1)}",
                                color = UltraGreen,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteBookmark(bm) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete",
                                tint = SubtleText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MangaDetailScreen(
    seriesId: String,
    dao: MangaDao,
    onOpenChapter: (MangaSeriesEntity, MangaChapterEntity, Int) -> Unit,
    onBack: () -> Unit
) {
    val series by dao.observeSeriesById(seriesId).collectAsState(initial = null)
    val chapters by dao.observeChaptersForSeries(seriesId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showFixMatchDialog by remember { mutableStateOf(false) }
    var expandSynopsis by remember { mutableStateOf(false) }
    var sortDescending by remember { mutableStateOf(false) }
    var selectedRangeIndex by remember { mutableIntStateOf(0) }

    val looksLikeVolumes = remember(chapters) {
        if (chapters.isEmpty()) {
            false
        } else {
            val volRegex = Regex("\\b(vol\\.?|volume|v\\d+)", RegexOption.IGNORE_CASE)
            val volCount = chapters.count { volRegex.containsMatchIn(it.fileName) }
            volCount >= (chapters.size / 2).coerceAtLeast(1)
        }
    }
    var userGridOverride by remember(seriesId) { mutableStateOf<Boolean?>(null) }
    val showAsVolumeGrid = userGridOverride ?: looksLikeVolumes

    val activeSeries = series
    val characters: List<AniListCharacter> = remember(activeSeries?.charactersJson) {
        AniListMangaClient.parseCharactersJson(activeSeries?.charactersJson.orEmpty())
    }

    // Automatically fetch AniList characters once if metadata exists but characters weren't saved yet
    LaunchedEffect(activeSeries?.id, activeSeries?.anilistId, activeSeries?.charactersJson) {
        val s = activeSeries ?: return@LaunchedEffect
        if (s.charactersJson.isBlank() && s.anilistId != null) {
            val fetched = AniListMangaClient.fetchCharactersById(s.anilistId)
            if (fetched.isNotEmpty()) {
                dao.updateSeriesCharacters(s.id, AniListMangaClient.serializeCharacters(fetched))
            }
        }
    }

    if (activeSeries == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AmoledBlack),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = UltraGreen)
        }
        return
    }

    val resumeTarget = remember(activeSeries, chapters) {
        val byLastId = chapters.firstOrNull { it.id == activeSeries.lastReadChapterId }
        val firstUnread = chapters.firstOrNull { !it.isCompleted }
        byLastId ?: firstUnread ?: chapters.firstOrNull()
    }

    // Chapter ranges (0-100, 101-200, etc.) for big chapter lists
    val chunkSize = 100
    val rangeCount = remember(chapters.size) {
        if (chapters.isEmpty()) 0 else ((chapters.size - 1) / chunkSize) + 1
    }
    val safeRangeIndex = selectedRangeIndex.coerceIn(0, (rangeCount - 1).coerceAtLeast(0))

    val displayedChapters = remember(chapters, sortDescending, safeRangeIndex, showAsVolumeGrid) {
        val base = if (!showAsVolumeGrid && chapters.size > chunkSize) {
            val start = safeRangeIndex * chunkSize
            val end = minOf(start + chunkSize, chapters.size)
            chapters.subList(start, end)
        } else {
            chapters
        }
        if (sortDescending) base.reversed() else base
    }

    val bannerModel = remember(activeSeries) {
        when {
            !activeSeries.bannerUrl.isNullOrBlank() -> activeSeries.bannerUrl
            !activeSeries.coverUrl.isNullOrBlank() -> activeSeries.coverUrl
            !activeSeries.localThumbPath.isNullOrBlank() -> File(activeSeries.localThumbPath)
            else -> null
        }
    }

    val posterModel = remember(activeSeries) {
        when {
            !activeSeries.coverUrl.isNullOrBlank() -> activeSeries.coverUrl
            !activeSeries.localThumbPath.isNullOrBlank() -> File(activeSeries.localThumbPath)
            else -> null
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .navigationBarsPadding()
    ) {
        // Banner + Overlapping Poster + Meta + Primary Start/Resume Button
        item(span = { GridItemSpan(maxLineSpan) }, key = "detail_hero") {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (bannerModel != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(bannerModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = activeSeries.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x88000000),
                                        Color(0x44000000),
                                        AmoledBlack
                                    )
                                )
                            )
                    )
                }

                // Top Back & 3-dot Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA161616))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { showOptionsMenu = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xAA161616))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Options",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            containerColor = Color(0xFF1C1C1C)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select / Fix AniList Data", color = Color.White) },
                                onClick = {
                                    showOptionsMenu = false
                                    showFixMatchDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset Metadata", color = Color(0xFFFF8A80)) },
                                onClick = {
                                    showOptionsMenu = false
                                    scope.launch {
                                        dao.clearSeriesMetadata(activeSeries.id, activeSeries.folderName)
                                    }
                                }
                            )
                        }
                    }
                }

                // Overlapping Cover + Info Column
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 150.dp, start = 14.dp, end = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(114.dp)
                                .aspectRatio(0.67f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardDark)
                                .border(1.dp, Color(0xFF2B2B2B), RoundedCornerShape(12.dp))
                        ) {
                            if (posterModel != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(posterModel)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = activeSeries.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = CrimsonDeep.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "MANGA",
                                        color = Color(0xFFFFB4BC),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (activeSeries.averageScore != null) {
                                    Surface(
                                        color = PillDark,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFFD54F),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = String.format("%.1f", activeSeries.averageScore / 10.0),
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = activeSeries.title,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 26.sp
                            )

                            if (activeSeries.author.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = activeSeries.author,
                                    color = Color(0xFFC8C8C8),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (activeSeries.genres.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = activeSeries.genres.replace(", ", " · "),
                                    color = SubtleText,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Primary Start / Resume Reading Button
                    if (resumeTarget != null) {
                        val isResuming = resumeTarget.lastReadPage > 0
                        Button(
                            onClick = {
                                val startPage = if (resumeTarget.isCompleted) 0 else resumeTarget.lastReadPage
                                onOpenChapter(activeSeries, resumeTarget, startPage)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAccent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isResuming) {
                                    "Resume · ${resumeTarget.title} (p.${resumeTarget.lastReadPage + 1})"
                                } else {
                                    "Start reading"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Synopsis
                    if (activeSeries.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = activeSeries.description,
                            color = Color(0xFFBDBDBD),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = if (expandSynopsis) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { expandSynopsis = !expandSynopsis }
                        )
                    }
                }
            }
        }

        // Characters Row (Circular Avatars matching screenshot 3)
        if (characters.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "characters_section") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Characters",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(characters, key = { it.name }) { character ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(68.dp)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(character.imageUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = character.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(CardDark)
                                        .border(1.dp, Color(0xFF2D2D2D), CircleShape)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = character.name,
                                    color = Color(0xFFD0D0D0),
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Volumes / Chapters Header + Grid/List Toggle + Sort + Range Chips
        item(span = { GridItemSpan(maxLineSpan) }, key = "chapters_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showAsVolumeGrid) "Volumes (${chapters.size})" else "Chapters (${chapters.size})",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { userGridOverride = !showAsVolumeGrid },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PillDark)
                    ) {
                        Icon(
                            imageVector = if (showAsVolumeGrid) Icons.Filled.ViewList else Icons.Filled.GridView,
                            contentDescription = "Switch View",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { sortDescending = !sortDescending },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(PillDark)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Sort",
                            tint = if (sortDescending) UltraGreen else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Range chips (1-100, 101-200...) for large chapter lists matching screenshot 4
                if (!showAsVolumeGrid && rangeCount > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rangeCount) { rangeIdx ->
                            val startNum = (rangeIdx * chunkSize) + 1
                            val endNum = minOf((rangeIdx + 1) * chunkSize, chapters.size)
                            val isSelected = (rangeIdx == safeRangeIndex)
                            Surface(
                                onClick = { selectedRangeIndex = rangeIdx },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) Color.White else PillDark
                            ) {
                                Text(
                                    text = "$startNum–$endNum",
                                    color = if (isSelected) Color.Black else Color(0xFFBDBDBD),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Either 3-Column Volume Cover Grid (One Piece screenshot) OR Clean Chapters List (Dandadan screenshot)
        if (showAsVolumeGrid) {
            items(displayedChapters, key = { it.id }) { chapter ->
                val idx = displayedChapters.indexOf(chapter)
                val col = idx % 3
                val startPad = if (col == 0) 14.dp else 0.dp
                val endPad = if (col == 2) 14.dp else 0.dp
                VolumeCoverGridCard(
                    chapter = chapter,
                    fallbackCover = posterModel,
                    onClick = {
                        val startPage = if (chapter.isCompleted) 0 else chapter.lastReadPage
                        onOpenChapter(activeSeries, chapter, startPage)
                    },
                    modifier = Modifier.padding(start = startPad, end = endPad)
                )
            }
        } else {
            items(
                items = displayedChapters,
                span = { GridItemSpan(maxLineSpan) },
                key = { "row_${it.id}" }
            ) { chapter ->
                ChapterListRow(
                    chapter = chapter,
                    onOpen = {
                        val startPage = if (chapter.isCompleted) 0 else chapter.lastReadPage
                        onOpenChapter(activeSeries, chapter, startPage)
                    },
                    onToggleCompleted = {
                        scope.launch {
                            val newState = !chapter.isCompleted
                            val now = System.currentTimeMillis()
                            dao.markChapterCompleted(chapter.id, newState, now)
                            val latest = dao.getChaptersForSeriesOnce(activeSeries.id)
                            val doneCount = latest.count { it.isCompleted }
                            dao.updateSeriesReadState(
                                seriesId = activeSeries.id,
                                lastChapterId = activeSeries.lastReadChapterId ?: chapter.id,
                                timestamp = activeSeries.lastReadAt.coerceAtLeast(now),
                                completedCount = doneCount,
                                totalCount = latest.size
                            )
                        }
                    }
                )
            }
        }
    }

    if (showFixMatchDialog) {
        AniListSearchDialog(
            initialQuery = activeSeries.folderName,
            onDismiss = { showFixMatchDialog = false },
            onSelectMatch = { match ->
                showFixMatchDialog = false
                scope.launch {
                    dao.updateSeriesMetadataFull(
                        seriesId = activeSeries.id,
                        title = match.title,
                        coverUrl = match.coverUrl,
                        bannerUrl = match.bannerUrl,
                        year = match.year,
                        description = match.description,
                        genres = match.genres.joinToString(", "),
                        author = match.author,
                        status = match.status,
                        averageScore = match.averageScore,
                        anilistId = match.id,
                        charactersJson = AniListMangaClient.serializeCharacters(match.characters)
                    )
                }
            }
        )
    }
}

@Composable
private fun VolumeCoverGridCard(
    chapter: MangaChapterEntity,
    fallbackCover: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverModel = remember(chapter.thumbPath, fallbackCover) {
        if (!chapter.thumbPath.isNullOrBlank() && File(chapter.thumbPath).exists()) {
            File(chapter.thumbPath)
        } else {
            fallbackCover
        }
    }
    val progress = if (chapter.totalPages > 0 && (chapter.lastReadPage > 0 || chapter.isCompleted)) {
        if (chapter.isCompleted) 1f else ((chapter.lastReadPage + 1).toFloat() / chapter.totalPages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.67f)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark)
        ) {
            if (coverModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(coverModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = chapter.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (chapter.isCompleted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Read",
                    tint = UltraGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(AmoledBlack)
                )
            }

            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x66000000))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(UltraGreen)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = chapter.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val progressText = when {
            chapter.totalPages > 0 && chapter.lastReadPage > 0 ->
                "Manga · ${chapter.lastReadPage + 1}/${chapter.totalPages}"
            chapter.totalPages > 0 ->
                "${chapter.fileType} · ${chapter.totalPages}p"
            else ->
                chapter.fileType
        }
        Text(
            text = progressText,
            color = if (chapter.isCompleted) UltraGreen else SubtleText,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChapterListRow(
    chapter: MangaChapterEntity,
    onOpen: () -> Unit,
    onToggleCompleted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.title,
                    color = if (chapter.isCompleted) Color(0xFF9E9E9E) else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val info = buildString {
                    append(chapter.fileType)
                    if (chapter.totalPages > 0) {
                        append(" · ")
                        if (chapter.lastReadPage > 0 && !chapter.isCompleted) {
                            append("Page ${chapter.lastReadPage + 1}/${chapter.totalPages}")
                        } else {
                            append("${chapter.totalPages} pages")
                        }
                    }
                }
                Text(
                    text = info,
                    color = if (chapter.lastReadPage > 0 && !chapter.isCompleted) UltraGreen else SubtleText,
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = onToggleCompleted) {
                Icon(
                    imageVector = if (chapter.isCompleted) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Outlined.CheckCircle
                    },
                    contentDescription = "Mark Read",
                    tint = if (chapter.isCompleted) UltraGreen else Color(0xFF555555),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        HorizontalDivider(color = Color(0xFF1A1A1A), thickness = 1.dp)
    }
}

@Composable
private fun AniListSearchDialog(
    initialQuery: String,
    onDismiss: () -> Unit,
    onSelectMatch: (AniListMangaMatch) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(AniListMangaClient.cleanSearchQuery(initialQuery)) }
    var results by remember { mutableStateOf<List<AniListMangaMatch>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    fun runSearch() {
        scope.launch {
            isLoading = true
            results = AniListMangaClient.searchManga(query, limit = 10)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (query.isNotBlank()) runSearch()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF161616),
        titleContentColor = Color.White,
        title = { Text("Select Manga Data (AniList)", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Manga name...", color = SubtleText) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = UltraGreen,
                            unfocusedBorderColor = Color(0xFF3A3A3A)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = ::runSearch,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(UltraGreen)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = Color.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = UltraGreen)
                        }
                    }

                    results.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Koi result nahi mila. Naam thoda simple likh kar search karo.", color = SubtleText, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }

                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.height(280.dp)
                        ) {
                            items(results, key = { it.id }) { match ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF222222))
                                        .clickable { onSelectMatch(match) }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = match.coverUrl,
                                        contentDescription = match.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(44.dp)
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CardDark)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = match.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = listOfNotNull(
                                            match.year?.toString(),
                                            match.status.takeIf { it.isNotBlank() },
                                            match.averageScore?.let { "${it}%" }
                                        ).joinToString(" · ")
                                        if (meta.isNotBlank()) {
                                            Text(text = meta, color = SubtleText, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color.White)
            }
        }
    )
}
