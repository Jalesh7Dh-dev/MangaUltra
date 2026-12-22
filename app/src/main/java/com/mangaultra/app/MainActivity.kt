package com.mangaultra.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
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
import androidx.core.content.ContextCompat
import com.mangaultra.app.data.LocalMangaFile
import com.mangaultra.app.data.MangaDao
import com.mangaultra.app.data.MangaDatabase
import com.mangaultra.app.data.MangaPrefs
import com.mangaultra.app.data.OfflineMangaFiles
import com.mangaultra.app.reader.MangaReaderScreen
import com.mangaultra.app.ui.BrowserTab
import com.mangaultra.app.ui.OfflineBrowserScreen
import com.mangaultra.app.ui.StoragePermissionScreen
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import java.io.File

private data class OfflineReaderSession(
    val file: LocalMangaFile,
    val siblings: List<LocalMangaFile>,
    val initialPage: Int
)

class MainActivity : ComponentActivity() {

    private lateinit var prefs: MangaPrefs
    private val volumeKeyEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    private var isReaderActive: Boolean = false
    private var hasStorageAccess by mutableStateOf(false)

    private val legacyPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasStorageAccess = granted || checkStorageAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        prefs = MangaPrefs(this)
        hasStorageAccess = checkStorageAccess()

        val db = MangaDatabase.getInstance(this)
        val dao = db.mangaDao()

        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF4FA3E3),
                secondary = Color(0xFF22C55E),
                background = Color(0xFF141414),
                surface = Color(0xFF202020),
                onBackground = Color.White,
                onSurface = Color.White
            )

            MaterialTheme(colorScheme = darkColors) {
                if (!hasStorageAccess) {
                    StoragePermissionScreen(
                        onRequestPermission = { requestStorageAccess() }
                    )
                } else {
                    MangaUltraOfflineRoot(
                        dao = dao,
                        prefs = prefs,
                        volumeKeyEvents = volumeKeyEvents,
                        onReaderActiveChanged = { active -> isReaderActive = active },
                        onShowToast = { msg ->
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasStorageAccess = checkStorageAccess()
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

    private fun checkStorageAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {
                val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(fallback)
            }
        } else {
            legacyPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
}

@Composable
private fun MangaUltraOfflineRoot(
    dao: MangaDao,
    prefs: MangaPrefs,
    volumeKeyEvents: MutableSharedFlow<Int>,
    onReaderActiveChanged: (Boolean) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val rootPath = remember { Environment.getExternalStorageDirectory().absolutePath }

    val latestRecent by dao.observeLatestRecent().collectAsState(initial = null)
    val historyList by dao.observeHistory().collectAsState(initial = emptyList())
    val bookmarks by dao.observeAllBookmarks().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableStateOf(BrowserTab.STORAGE) }
    var currentDirPath by remember {
        mutableStateOf(
            prefs.lastDirectoryPath.takeIf { File(it).exists() && File(it).isDirectory } ?: rootPath
        )
    }
    var favoriteFolders by remember { mutableStateOf(prefs.favoriteFolders) }
    var readerSession by remember { mutableStateOf<OfflineReaderSession?>(null) }

    LaunchedEffect(readerSession) {
        onReaderActiveChanged(readerSession != null)
    }

    fun openFileInReader(file: LocalMangaFile, startPage: Int) {
        scope.launch {
            val f = File(file.filePath)
            if (!f.exists()) {
                onShowToast("File ab storage me nahi mili")
                return@launch
            }
            val siblings = OfflineMangaFiles.listSiblingMangaFiles(file.filePath)
            readerSession = OfflineReaderSession(
                file = file,
                siblings = siblings.ifEmpty { listOf(file) },
                initialPage = startPage.coerceAtLeast(0)
            )
        }
    }

    val canStepUpFolder = selectedTab == BrowserTab.DIRECTORY &&
        currentDirPath != rootPath &&
        File(currentDirPath).parentFile != null

    // Step-by-step Back Navigation: Reader -> Parent Folder -> Storage Tab -> Exit
    BackHandler(enabled = readerSession != null || canStepUpFolder || selectedTab != BrowserTab.STORAGE) {
        when {
            readerSession != null -> readerSession = null
            canStepUpFolder -> {
                val parent = File(currentDirPath).parentFile?.absolutePath ?: rootPath
                currentDirPath = parent
                prefs.lastDirectoryPath = parent
            }
            selectedTab != BrowserTab.STORAGE -> selectedTab = BrowserTab.STORAGE
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val activeSession = readerSession
        if (activeSession != null) {
            MangaReaderScreen(
                file = activeSession.file,
                siblingFiles = activeSession.siblings,
                initialPage = activeSession.initialPage,
                dao = dao,
                prefs = prefs,
                volumeKeyEvents = volumeKeyEvents,
                onOpenFile = { nextFile, page -> openFileInReader(nextFile, page) },
                onBack = { readerSession = null }
            )
        } else {
            OfflineBrowserScreen(
                selectedTab = selectedTab,
                currentDirPath = currentDirPath,
                favoriteFolders = favoriteFolders,
                latestRecent = latestRecent,
                historyList = historyList,
                bookmarks = bookmarks,
                dao = dao,
                prefs = prefs,
                onSelectTab = { selectedTab = it },
                onNavigateToDirectory = { newPath ->
                    currentDirPath = newPath
                    prefs.lastDirectoryPath = newPath
                },
                onToggleFavoriteFolder = { path ->
                    val added = prefs.toggleFavoriteFolder(path)
                    favoriteFolders = prefs.favoriteFolders
                    onShowToast(if (added) "Folder pinned to Storage" else "Folder unpinned")
                },
                onOpenMangaFile = { file, startPage -> openFileInReader(file, startPage) },
                onOpenRecentHistory = { item ->
                    val f = File(item.filePath)
                    if (!f.exists()) {
                        onShowToast("File ab storage me nahi mili")
                    } else {
                        val localFile = OfflineMangaFiles.toLocalMangaFile(f)
                        val startPage = if (item.isCompleted) 0 else item.lastReadPage
                        openFileInReader(localFile, startPage)
                    }
                },
                onOpenBookmark = { bm ->
                    val f = File(bm.filePath)
                    if (!f.exists()) {
                        onShowToast("Bookmarked file ab storage me nahi mili")
                    } else {
                        val localFile = OfflineMangaFiles.toLocalMangaFile(f)
                        openFileInReader(localFile, bm.pageIndex)
                    }
                },
                onDeleteHistory = { item ->
                    scope.launch { dao.deleteHistory(item.filePath) }
                },
                onClearAllHistory = {
                    scope.launch { dao.clearAllHistory() }
                },
                onDeleteBookmark = { bm ->
                    scope.launch { dao.deleteBookmark(bm.id) }
                }
            )
        }
    }
}
