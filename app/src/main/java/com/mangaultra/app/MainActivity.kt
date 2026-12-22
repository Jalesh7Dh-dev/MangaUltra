package com.mangaultra.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mangaultra.app.data.MangaChapterEntity
import com.mangaultra.app.data.MangaDatabase
import com.mangaultra.app.data.MangaLibraryScanner
import com.mangaultra.app.data.MangaPrefs
import com.mangaultra.app.data.MangaSeriesEntity
import com.mangaultra.app.reader.MangaReaderScreen
import com.mangaultra.app.ui.MangaDetailScreen
import com.mangaultra.app.ui.MangaHomeScreen
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

private data class ReaderSession(
    val series: MangaSeriesEntity,
    val chapter: MangaChapterEntity,
    val initialPage: Int
)

class MainActivity : ComponentActivity() {

    private lateinit var prefs: MangaPrefs
    private val volumeKeyEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    private var isReaderActive: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        prefs = MangaPrefs(this)
        val db = MangaDatabase.getInstance(this)
        val dao = db.mangaDao()
        val scanner = MangaLibraryScanner(this, dao)

        setContent {
            val amoledColors = darkColorScheme(
                primary = Color(0xFFE53945),
                secondary = Color(0xFF22C55E),
                background = Color(0xFF000000),
                surface = Color(0xFF141414),
                onBackground = Color.White,
                onSurface = Color.White
            )

            MaterialTheme(colorScheme = amoledColors) {
                MangaUltraAppRoot(
                    dao = dao,
                    prefs = prefs,
                    scanner = scanner,
                    volumeKeyEvents = volumeKeyEvents,
                    onReaderActiveChanged = { active -> isReaderActive = active },
                    onTakeTreePermission = { uri ->
                        runCatching {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                    },
                    onShowToast = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isReaderActive && prefs.volumeKeyNavigation) {
            if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    volumeKeyEvents.tryEmit(+1)
                }
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    volumeKeyEvents.tryEmit(-1)
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun MangaUltraAppRoot(
    dao: com.mangaultra.app.data.MangaDao,
    prefs: MangaPrefs,
    scanner: MangaLibraryScanner,
    volumeKeyEvents: MutableSharedFlow<Int>,
    onReaderActiveChanged: (Boolean) -> Unit,
    onTakeTreePermission: (Uri) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()

    val allSeries by dao.observeAllSeries().collectAsState(initial = emptyList())
    val continueReading by dao.observeContinueReading().collectAsState(initial = emptyList())
    val bookmarks by dao.observeAllBookmarks().collectAsState(initial = emptyList())

    var selectedFolderUri by remember { mutableStateOf(prefs.libraryTreeUri) }
    var isScanning by remember { mutableStateOf(false) }
    var scanStatus by remember { mutableStateOf("") }

    var activeSeriesId by remember { mutableStateOf<String?>(null) }
    var readerSession by remember { mutableStateOf<ReaderSession?>(null) }

    LaunchedEffect(readerSession) {
        onReaderActiveChanged(readerSession != null)
    }

    fun triggerScan(uriString: String) {
        if (isScanning) return
        scope.launch {
            isScanning = true
            scanStatus = "Scanning manga folder..."
            try {
                val summary = scanner.scanFolder(
                    treeUri = Uri.parse(uriString),
                    fetchMetadata = true,
                    onStatus = { status -> scanStatus = status }
                )
                onShowToast("Found ${summary.seriesCount} manga (${summary.chapterCount} files)")
            } catch (e: Exception) {
                onShowToast("Scan error: ${e.message ?: "Folder access check karo"}")
            } finally {
                isScanning = false
                scanStatus = ""
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            onTakeTreePermission(uri)
            val uriStr = uri.toString()
            prefs.libraryTreeUri = uriStr
            selectedFolderUri = uriStr
            triggerScan(uriStr)
        }
    }

    // Step-by-step Back Navigation: Reader -> Detail -> Home -> Exit
    BackHandler(enabled = readerSession != null || activeSeriesId != null) {
        when {
            readerSession != null -> readerSession = null
            activeSeriesId != null -> activeSeriesId = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val currentSession = readerSession
        val currentDetailId = activeSeriesId

        when {
            currentSession != null -> {
                val liveSeries by dao.observeSeriesById(currentSession.series.id)
                    .collectAsState(initial = currentSession.series)
                val seriesChapters by dao.observeChaptersForSeries(currentSession.series.id)
                    .collectAsState(initial = listOf(currentSession.chapter))

                MangaReaderScreen(
                    series = liveSeries ?: currentSession.series,
                    chapter = currentSession.chapter,
                    chapters = seriesChapters,
                    initialPage = currentSession.initialPage,
                    dao = dao,
                    prefs = prefs,
                    volumeKeyEvents = volumeKeyEvents,
                    onOpenChapter = { nextChapter, startPage ->
                        readerSession = ReaderSession(
                            series = liveSeries ?: currentSession.series,
                            chapter = nextChapter,
                            initialPage = startPage
                        )
                    },
                    onBack = { readerSession = null }
                )
            }

            currentDetailId != null -> {
                MangaDetailScreen(
                    seriesId = currentDetailId,
                    dao = dao,
                    onOpenChapter = { series, chapter, startPage ->
                        readerSession = ReaderSession(
                            series = series,
                            chapter = chapter,
                            initialPage = startPage
                        )
                    },
                    onBack = { activeSeriesId = null }
                )
            }

            else -> {
                MangaHomeScreen(
                    allSeries = allSeries,
                    continueReading = continueReading,
                    bookmarks = bookmarks,
                    isScanning = isScanning,
                    scanStatus = scanStatus,
                    hasFolderSelected = !selectedFolderUri.isNullOrBlank(),
                    onPickFolder = { folderPickerLauncher.launch(null) },
                    onRescanFolder = {
                        val saved = selectedFolderUri
                        if (saved != null) {
                            triggerScan(saved)
                        } else {
                            folderPickerLauncher.launch(null)
                        }
                    },
                    onOpenSeries = { series -> activeSeriesId = series.id },
                    onQuickReadSeries = { series ->
                        scope.launch {
                            val chapters = dao.getChaptersForSeriesOnce(series.id)
                            val target = chapters.firstOrNull { it.id == series.lastReadChapterId }
                                ?: chapters.firstOrNull { !it.isCompleted }
                                ?: chapters.firstOrNull()
                            if (target != null) {
                                activeSeriesId = series.id
                                readerSession = ReaderSession(
                                    series = series,
                                    chapter = target,
                                    initialPage = if (target.isCompleted) 0 else target.lastReadPage
                                )
                            } else {
                                activeSeriesId = series.id
                            }
                        }
                    },
                    onOpenBookmark = { bm ->
                        scope.launch {
                            val series = dao.getSeriesById(bm.seriesId)
                            val chapter = dao.getChapterById(bm.chapterId)
                            if (series != null && chapter != null) {
                                activeSeriesId = series.id
                                readerSession = ReaderSession(
                                    series = series,
                                    chapter = chapter,
                                    initialPage = bm.pageIndex
                                )
                            } else {
                                onShowToast("Bookmarked file ab folder me nahi hai")
                            }
                        }
                    },
                    onDeleteBookmark = { bm ->
                        scope.launch { dao.deleteBookmark(bm.id) }
                    }
                )
            }
        }
    }
}
