package com.mangaultra.app.ui

import android.os.Environment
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.mangaultra.app.data.LocalMangaFile
import com.mangaultra.app.data.MangaBookmarkEntity
import com.mangaultra.app.data.MangaDao
import com.mangaultra.app.data.MangaHistoryEntity
import com.mangaultra.app.data.MangaPrefs
import com.mangaultra.app.data.OfflineMangaFiles
import com.mangaultra.app.data.OfflineThumbInfo
import java.io.File

enum class BrowserTab(val label: String) {
    STORAGE("Storage"),
    DIRECTORY("Directory"),
    HISTORY("History"),
    BOOKMARK("Bookmark")
}

private val BgDark = Color(0xFF141414)
private val TopBarDark = Color(0xFF202020)
private val TileDark = Color(0xFF242424)
private val DividerDark = Color(0xFF2C2C2C)
private val AccentBlue = Color(0xFF4FA3E3)
private val FolderLavender = Color(0xFFB39DDB)
private val UltraGreen = Color(0xFF22C55E)
private val SubtleGray = Color(0xFFA0A0A0)

@Composable
fun StoragePermissionScreen(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(TileDark)
                .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = FolderLavender,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "MangaUltra Offline",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Phone ke folders aur downloaded .cbz / .pdf manga seedha open karne ke liye Storage permission allow karo.",
            color = SubtleGray,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentBlue,
                contentColor = Color.Black
            ),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Allow Storage Access",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
fun OfflineBrowserScreen(
    selectedTab: BrowserTab,
    currentDirPath: String,
    favoriteFolders: Set<String>,
    latestRecent: MangaHistoryEntity?,
    historyList: List<MangaHistoryEntity>,
    bookmarks: List<MangaBookmarkEntity>,
    dao: MangaDao,
    prefs: MangaPrefs,
    onSelectTab: (BrowserTab) -> Unit,
    onNavigateToDirectory: (String) -> Unit,
    onToggleFavoriteFolder: (String) -> Unit,
    onOpenMangaFile: (LocalMangaFile, Int) -> Unit,
    onOpenRecentHistory: (MangaHistoryEntity) -> Unit,
    onOpenBookmark: (MangaBookmarkEntity) -> Unit,
    onDeleteHistory: (MangaHistoryEntity) -> Unit,
    onClearAllHistory: () -> Unit,
    onDeleteBookmark: (MangaBookmarkEntity) -> Unit
) {
    val rootStoragePath = remember { Environment.getExternalStorageDirectory().absolutePath }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortDescending by remember { mutableStateOf(false) }
    var viewOverrideGrid by remember(currentDirPath) { mutableStateOf<Boolean?>(null) }

    val currentDirFile = remember(currentDirPath) { File(currentDirPath) }
    val currentTitle = remember(selectedTab, currentDirPath, rootStoragePath) {
        when (selectedTab) {
            BrowserTab.STORAGE -> "0"
            BrowserTab.DIRECTORY -> {
                if (currentDirPath == rootStoragePath) "0"
                else currentDirFile.name.ifBlank { "Storage" }
            }
            BrowserTab.HISTORY -> "History"
            BrowserTab.BOOKMARK -> "Bookmark"
        }
    }
    val canGoParent = currentDirPath != rootStoragePath && currentDirFile.parentFile != null
    val isCurrentStarred = favoriteFolders.contains(currentDirPath)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar (ComicScreen dark header)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TopBarDark)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedTab == BrowserTab.DIRECTORY && canGoParent) {
                        IconButton(
                            onClick = {
                                val parent = currentDirFile.parentFile?.absolutePath ?: rootStoragePath
                                onNavigateToDirectory(parent)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Parent folder",
                                tint = Color.White
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    Text(
                        text = currentTitle,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (selectedTab == BrowserTab.DIRECTORY) {
                        IconButton(onClick = { onToggleFavoriteFolder(currentDirPath) }) {
                            Icon(
                                imageVector = if (isCurrentStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Star folder",
                                tint = if (isCurrentStarred) Color(0xFFFFD54F) else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                searchOpen = !searchOpen
                                if (!searchOpen) searchQuery = ""
                            }
                        ) {
                            Icon(
                                imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = Color.White
                            )
                        }
                    } else if (selectedTab == BrowserTab.HISTORY && historyList.isNotEmpty()) {
                        IconButton(onClick = onClearAllHistory) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Clear history",
                                tint = SubtleGray
                            )
                        }
                    }
                }

                if (searchOpen && selectedTab == BrowserTab.DIRECTORY) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter folder / file...", color = SubtleGray, fontSize = 13.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = BgDark,
                            unfocusedContainerColor = BgDark,
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = DividerDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // 4 ComicScreen-style Tabs: Storage | Directory | History | Bookmark
                Row(modifier = Modifier.fillMaxWidth()) {
                    BrowserTab.entries.forEach { tab ->
                        val active = (tab == selectedTab)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    searchOpen = false
                                    searchQuery = ""
                                    onSelectTab(tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) Color.White else SubtleGray,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 11.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(if (active) AccentBlue else Color.Transparent)
                            )
                        }
                    }
                }
            }

            // Tab Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    BrowserTab.STORAGE -> {
                        StorageTabContent(
                            rootPath = rootStoragePath,
                            latestRecent = latestRecent,
                            favoriteFolders = favoriteFolders,
                            onOpenRecent = { latestRecent?.let(onOpenRecentHistory) },
                            onOpenFolder = { path ->
                                prefs.lastDirectoryPath = path
                                onNavigateToDirectory(path)
                                onSelectTab(BrowserTab.DIRECTORY)
                            },
                            onRemoveFavorite = onToggleFavoriteFolder
                        )
                    }

                    BrowserTab.DIRECTORY -> {
                        DirectoryTabContent(
                            dirPath = currentDirPath,
                            rootPath = rootStoragePath,
                            searchQuery = searchQuery,
                            sortDescending = sortDescending,
                            viewOverrideGrid = viewOverrideGrid,
                            latestRecent = latestRecent,
                            dao = dao,
                            onOpenFolder = { path ->
                                searchQuery = ""
                                prefs.lastDirectoryPath = path
                                onNavigateToDirectory(path)
                            },
                            onOpenFile = onOpenMangaFile,
                            onGoParent = {
                                val parent = currentDirFile.parentFile?.absolutePath ?: rootStoragePath
                                onNavigateToDirectory(parent)
                            },
                            onOpenRecent = { latestRecent?.let(onOpenRecentHistory) },
                            onToggleView = { currentIsGrid -> viewOverrideGrid = !currentIsGrid },
                            onToggleSort = { sortDescending = !sortDescending }
                        )
                    }

                    BrowserTab.HISTORY -> {
                        HistoryTabContent(
                            historyList = historyList,
                            onOpenHistory = onOpenRecentHistory,
                            onDeleteHistory = onDeleteHistory
                        )
                    }

                    BrowserTab.BOOKMARK -> {
                        BookmarkTabContent(
                            bookmarks = bookmarks,
                            onOpenBookmark = onOpenBookmark,
                            onDeleteBookmark = onDeleteBookmark
                        )
                    }
                }
            }
        }

        // Bottom-right blue Resume FAB on Storage tab (ComicScreen style)
        if (selectedTab == BrowserTab.STORAGE && latestRecent != null) {
            FloatingActionButton(
                onClick = { onOpenRecentHistory(latestRecent) },
                containerColor = Color(0xFF1E88E5),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Resume recent",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun StorageTabContent(
    rootPath: String,
    latestRecent: MangaHistoryEntity?,
    favoriteFolders: Set<String>,
    onOpenRecent: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit
) {
    val downloadDir = remember(rootPath) {
        File(rootPath, "Download").takeIf { it.exists() && it.isDirectory }
    }
    val validFavorites = remember(favoriteFolders) {
        favoriteFolders.map { File(it) }.filter { it.exists() && it.isDirectory }
            .sortedBy { it.name.lowercase() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        // Recent row right at the top (ComicScreen screenshot 1)
        if (latestRecent != null) {
            item(key = "storage_recent") {
                val pageInfo = if (latestRecent.totalPages > 0) {
                    " · ${latestRecent.lastReadPage + 1}/${latestRecent.totalPages}"
                } else {
                    ""
                }
                StorageListRow(
                    icon = Icons.Filled.Schedule,
                    iconTint = Color.White,
                    title = "Recent",
                    subtitle = "${latestRecent.filePath}$pageInfo",
                    onClick = onOpenRecent
                )
                HorizontalDivider(color = DividerDark, thickness = 1.dp)
            }
        }

        // Device root storage row
        item(key = "storage_device") {
            StorageListRow(
                icon = Icons.Filled.PhoneAndroid,
                iconTint = Color.White,
                title = "Device",
                subtitle = rootPath,
                onClick = { onOpenFolder(rootPath) }
            )
            HorizontalDivider(color = DividerDark, thickness = 1.dp)
        }

        // Quick Download folder shortcut
        if (downloadDir != null) {
            item(key = "storage_download") {
                StorageListRow(
                    icon = Icons.Filled.Folder,
                    iconTint = FolderLavender,
                    title = "Download",
                    subtitle = downloadDir.absolutePath,
                    onClick = { onOpenFolder(downloadDir.absolutePath) }
                )
                HorizontalDivider(color = DividerDark, thickness = 1.dp)
            }
        }

        // User-starred quick folders
        if (validFavorites.isNotEmpty()) {
            item(key = "fav_header") {
                Text(
                    text = "Pinned Folders",
                    color = AccentBlue,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp)
                )
            }
            items(validFavorites, key = { "fav_${it.absolutePath}" }) { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenFolder(folder.absolutePath) }
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = folder.absolutePath,
                            color = SubtleGray,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onRemoveFavorite(folder.absolutePath) }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Unpin",
                            tint = SubtleGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                HorizontalDivider(color = DividerDark, thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun StorageListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color(0xFFC8C8C8),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DirectoryTabContent(
    dirPath: String,
    rootPath: String,
    searchQuery: String,
    sortDescending: Boolean,
    viewOverrideGrid: Boolean?,
    latestRecent: MangaHistoryEntity?,
    dao: MangaDao,
    onOpenFolder: (String) -> Unit,
    onOpenFile: (LocalMangaFile, Int) -> Unit,
    onGoParent: () -> Unit,
    onOpenRecent: () -> Unit,
    onToggleView: (Boolean) -> Unit,
    onToggleSort: () -> Unit
) {
    var folders by remember(dirPath) { mutableStateOf<List<File>>(emptyList()) }
    var mangaFiles by remember(dirPath) { mutableStateOf<List<LocalMangaFile>>(emptyList()) }
    var isLoading by remember(dirPath) { mutableStateOf(true) }

    val folderHistory by dao.observeHistoryForFolder(dirPath).collectAsState(initial = emptyList())
    val historyMap = remember(folderHistory) { folderHistory.associateBy { it.filePath } }

    LaunchedEffect(dirPath, sortDescending) {
        isLoading = true
        val listed = OfflineMangaFiles.listDirectory(File(dirPath), sortDescending = sortDescending)
        folders = listed.first
        mangaFiles = listed.second
        isLoading = false
    }

    val filteredFolders = remember(folders, searchQuery) {
        if (searchQuery.isBlank()) folders
        else folders.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val filteredFiles = remember(mangaFiles, searchQuery) {
        if (searchQuery.isBlank()) mangaFiles
        else mangaFiles.filter {
            it.title.contains(searchQuery.trim(), ignoreCase = true) ||
                it.fileName.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    val autoVolumeGrid = remember(filteredFiles) {
        OfflineMangaFiles.looksLikeVolumeList(filteredFiles)
    }
    val showFilesAsGrid = viewOverrideGrid ?: autoVolumeGrid
    val canGoParent = dirPath != rootPath && File(dirPath).parentFile != null

    Column(modifier = Modifier.fillMaxSize()) {
        // Current directory path bar (matches ComicScreen screenshot 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1A1A1A))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dirPath,
                color = AccentBlue,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (filteredFiles.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${filteredFiles.size} files",
                    color = SubtleGray,
                    fontSize = 11.sp
                )
            }
        }

        // Main Directory Content (12-span grid -> 4 cols for folders, 3 cols for volume covers, 1 col for chapter list)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (filteredFiles.isNotEmpty() && filteredFolders.isEmpty() && showFilesAsGrid) Color.Black else BgDark)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AccentBlue)
                }
            } else if (filteredFolders.isEmpty() && filteredFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "Is folder me koi subfolder ya .cbz/.pdf file nahi hai." else "Koi match nahi mila.",
                        color = SubtleGray,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(12),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 4-Column Folder Tiles (ComicScreen style)
                    if (filteredFolders.isNotEmpty()) {
                        items(
                            items = filteredFolders,
                            span = { GridItemSpan(3) },
                            key = { "dir_${it.absolutePath}" }
                        ) { folder ->
                            DirectoryFolderTile(
                                folder = folder,
                                onClick = { onOpenFolder(folder.absolutePath) }
                            )
                        }
                    }

                    // Spacer between folders and manga files when both exist
                    if (filteredFolders.isNotEmpty() && filteredFiles.isNotEmpty()) {
                        item(span = { GridItemSpan(12) }, key = "files_divider") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp, start = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showFilesAsGrid) "Volumes (${filteredFiles.size})" else "Chapters (${filteredFiles.size})",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Manga Files: Volume Cover Grid (3 cols) OR Cover List (1 col)
                    if (filteredFiles.isNotEmpty()) {
                        if (showFilesAsGrid) {
                            items(
                                items = filteredFiles,
                                span = { GridItemSpan(4) },
                                key = { "vol_${it.filePath}" }
                            ) { file ->
                                val history = historyMap[file.filePath]
                                VolumeGridCard(
                                    file = file,
                                    history = history,
                                    onClick = {
                                        val startPage = if (history != null && !history.isCompleted) history.lastReadPage else 0
                                        onOpenFile(file, startPage)
                                    }
                                )
                            }
                        } else {
                            items(
                                items = filteredFiles,
                                span = { GridItemSpan(12) },
                                key = { "ch_${it.filePath}" }
                            ) { file ->
                                val history = historyMap[file.filePath]
                                ChapterFileRow(
                                    file = file,
                                    history = history,
                                    onClick = {
                                        val startPage = if (history != null && !history.isCompleted) history.lastReadPage else 0
                                        onOpenFile(file, startPage)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Toolbar (Matches ComicScreen Directory bottom bar: Up | Recent | View | Sort)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TopBarDark)
                .navigationBarsPadding()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DirectoryBottomButton(
                icon = Icons.Filled.ArrowUpward,
                label = "Up",
                enabled = canGoParent,
                active = false,
                onClick = onGoParent,
                modifier = Modifier.weight(1f)
            )
            DirectoryBottomButton(
                icon = Icons.Filled.History,
                label = "Recent",
                enabled = latestRecent != null,
                active = false,
                onClick = onOpenRecent,
                modifier = Modifier.weight(1f)
            )
            DirectoryBottomButton(
                icon = if (showFilesAsGrid) Icons.Filled.GridView else Icons.Filled.ViewList,
                label = if (showFilesAsGrid) "Grid" else "List",
                enabled = true,
                active = true,
                onClick = { onToggleView(showFilesAsGrid) },
                modifier = Modifier.weight(1f)
            )
            DirectoryBottomButton(
                icon = Icons.Filled.SwapVert,
                label = if (sortDescending) "Z-A" else "A-Z",
                enabled = true,
                active = sortDescending,
                onClick = onToggleSort,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DirectoryFolderTile(
    folder: File,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(TileDark)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Folder,
            contentDescription = folder.name,
            tint = FolderLavender,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = folder.name,
            color = Color.White,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp
        )
    }
}

@Composable
private fun VolumeGridCard(
    file: LocalMangaFile,
    history: MangaHistoryEntity?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbInfo by remember(file.filePath) {
        mutableStateOf(
            OfflineThumbInfo(
                thumbPath = history?.thumbPath,
                pageCount = history?.totalPages ?: 0
            )
        )
    }

    LaunchedEffect(file.filePath) {
        if (thumbInfo.thumbPath == null || !File(thumbInfo.thumbPath!!).exists() || thumbInfo.pageCount <= 0) {
            thumbInfo = OfflineMangaFiles.getOrCreateThumbInfo(context, file)
        }
    }

    val totalPages = (history?.totalPages ?: 0).takeIf { it > 0 } ?: thumbInfo.pageCount
    val lastPage = history?.lastReadPage ?: 0
    val isCompleted = history?.isCompleted == true
    val progress = if (totalPages > 0 && (lastPage > 0 || isCompleted)) {
        if (isCompleted) 1f else ((lastPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.67f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1A1A))
        ) {
            val coverPath = thumbInfo.thumbPath
            if (coverPath != null && File(coverPath).exists()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(coverPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = file.title,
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
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = SubtleGray,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Read",
                    tint = UltraGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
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

        Spacer(modifier = Modifier.height(5.dp))

        Text(
            text = file.title,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        val subtitle = when {
            totalPages > 0 && (lastPage > 0 || isCompleted) ->
                "Manga · ${lastPage + 1}/$totalPages"
            totalPages > 0 ->
                "${file.fileType} · ${totalPages}p"
            else ->
                file.fileType
        }
        Text(
            text = subtitle,
            color = if (isCompleted) UltraGreen else SubtleGray,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChapterFileRow(
    file: LocalMangaFile,
    history: MangaHistoryEntity?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbInfo by remember(file.filePath) {
        mutableStateOf(
            OfflineThumbInfo(
                thumbPath = history?.thumbPath,
                pageCount = history?.totalPages ?: 0
            )
        )
    }

    LaunchedEffect(file.filePath) {
        if (thumbInfo.thumbPath == null || !File(thumbInfo.thumbPath!!).exists() || thumbInfo.pageCount <= 0) {
            thumbInfo = OfflineMangaFiles.getOrCreateThumbInfo(context, file)
        }
    }

    val totalPages = (history?.totalPages ?: 0).takeIf { it > 0 } ?: thumbInfo.pageCount
    val lastPage = history?.lastReadPage ?: 0
    val isCompleted = history?.isCompleted == true
    val progress = if (totalPages > 0 && (lastPage > 0 || isCompleted)) {
        if (isCompleted) 1f else ((lastPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1B1B1B))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cover Thumbnail (Left side)
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(74.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF242424)),
            contentAlignment = Alignment.Center
        ) {
            val coverPath = thumbInfo.thumbPath
            if (coverPath != null && File(coverPath).exists()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(coverPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = file.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = null,
                    tint = SubtleGray,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Name & Details (Right side)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.title,
                color = if (isCompleted) SubtleGray else Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            val meta = buildString {
                append(file.fileType)
                if (totalPages > 0) {
                    append(" · ")
                    if (lastPage > 0 || isCompleted) {
                        append("Page ${lastPage + 1}/$totalPages")
                    } else {
                        append("$totalPages pages")
                    }
                }
            }
            Text(
                text = meta,
                color = if (lastPage > 0 && !isCompleted) UltraGreen else SubtleGray,
                fontSize = 12.sp
            )
            if (progress > 0f) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF2D2D2D))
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

        if (isCompleted) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Read",
                tint = UltraGreen,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DirectoryBottomButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = when {
        !enabled -> Color(0xFF555555)
        active -> AccentBlue
        else -> Color(0xFFD0D0D0)
    }
    Column(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryTabContent(
    historyList: List<MangaHistoryEntity>,
    onOpenHistory: (MangaHistoryEntity) -> Unit,
    onDeleteHistory: (MangaHistoryEntity) -> Unit
) {
    val context = LocalContext.current
    if (historyList.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Abhi tak koi manga nahi padha gaya. Directory se koi .cbz ya .pdf kholo.",
                color = SubtleGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        items(historyList, key = { it.filePath }) { item ->
            val progress = if (item.totalPages > 0) {
                if (item.isCompleted) 1f else ((item.lastReadPage + 1).toFloat() / item.totalPages.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenHistory(item) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(68.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(TileDark),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbPath.isNullOrBlank() && File(item.thumbPath).exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(item.thumbPath))
                                .crossfade(true)
                                .build(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = SubtleGray
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.folderName,
                        color = SubtleGray,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (item.totalPages > 0) {
                            "Page ${item.lastReadPage + 1} / ${item.totalPages}"
                        } else {
                            item.fileType
                        },
                        color = if (item.isCompleted) UltraGreen else AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (progress > 0f) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF2D2D2D))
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
                IconButton(onClick = { onDeleteHistory(item) }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Remove",
                        tint = SubtleGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = DividerDark, thickness = 1.dp)
        }
    }
}

@Composable
private fun BookmarkTabContent(
    bookmarks: List<MangaBookmarkEntity>,
    onOpenBookmark: (MangaBookmarkEntity) -> Unit,
    onDeleteBookmark: (MangaBookmarkEntity) -> Unit
) {
    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Abhi koi bookmark nahi hai. Reader ke andar 'Add bookmark' tap karke koi bhi page save kar sakte ho.",
                color = SubtleGray,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        items(bookmarks, key = { it.id }) { bm ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBookmark(bm) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Bookmark,
                    contentDescription = null,
                    tint = UltraGreen,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bm.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Page ${bm.pageIndex + 1} / ${bm.totalPages.coerceAtLeast(1)}",
                        color = AccentBlue,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = { onDeleteBookmark(bm) }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete bookmark",
                        tint = SubtleGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = DividerDark, thickness = 1.dp)
        }
    }
}
