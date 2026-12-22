package com.mangaultra.app.reader

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.LruCache
import androidx.core.content.FileProvider
import com.mangaultra.app.data.MangaLibraryScanner
import com.mangaultra.app.data.NaturalOrderComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.math.max
import kotlin.math.roundToInt

class MangaPageSource(
    private val context: Context,
    private val fileUri: Uri,
    private val fileType: String
) : Closeable {

    private val mutex = Mutex()
    private var localFile: File? = null
    private var zipFile: ZipFile? = null
    private var zipEntries: List<String> = emptyList()
    private var pdfDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null

    var pageCount: Int = 0
        private set

    private val bitmapCache: LruCache<Int, Bitmap> = object : LruCache<Int, Bitmap>(computeCacheSizeKb()) {
        override fun sizeOf(key: Int, value: Bitmap): Int {
            return max(1, value.byteCount / 1024)
        }
    }

    suspend fun open(): Int = withContext(Dispatchers.IO) {
        mutex.withLock {
            val cacheDir = File(context.cacheDir, "reader_cache").apply { mkdirs() }
            trimOldCacheFiles(cacheDir, maxFiles = 3)

            val ext = if (fileType.equals("PDF", ignoreCase = true)) "pdf" else "zip"
            val target = File(cacheDir, "${sha1(fileUri.toString())}.$ext")

            if (!target.exists() || target.length() == 0L) {
                context.contentResolver.openInputStream(fileUri)?.use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    }
                } ?: throw IllegalStateException("Cannot open manga file")
            }
            localFile = target

            if (fileType.equals("PDF", ignoreCase = true)) {
                val pfd = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                pdfDescriptor = pfd
                pdfRenderer = renderer
                pageCount = renderer.pageCount
            } else {
                val zf = ZipFile(target)
                val entries = zf.entries().toList()
                    .filter { !it.isDirectory && !it.name.contains("__MACOSX") && MangaLibraryScanner.isImageFile(it.name) }
                    .map { it.name }
                    .sortedWith(NaturalOrderComparator)
                zipFile = zf
                zipEntries = entries
                pageCount = entries.size
            }
            pageCount
        }
    }

    suspend fun loadPageBitmap(pageIndex: Int, maxDimension: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            if (pageIndex < 0 || pageIndex >= pageCount) return@withContext null

            synchronized(bitmapCache) {
                bitmapCache.get(pageIndex)
            }?.let { return@withContext it }

            val decoded = mutex.withLock {
                synchronized(bitmapCache) {
                    bitmapCache.get(pageIndex)
                }?.let { return@withLock it }

                if (fileType.equals("PDF", ignoreCase = true)) {
                    renderPdfPageLocked(pageIndex, maxDimension)
                } else {
                    decodeZipPageLocked(pageIndex, maxDimension)
                }
            }

            if (decoded != null) {
                synchronized(bitmapCache) {
                    bitmapCache.put(pageIndex, decoded)
                }
            }
            decoded
        }

    suspend fun preloadAround(currentIndex: Int) {
        withContext(Dispatchers.IO) {
            val targets = listOf(currentIndex + 1, currentIndex + 2, currentIndex - 1)
            for (idx in targets) {
                if (idx in 0 until pageCount) {
                    val alreadyCached = synchronized(bitmapCache) { bitmapCache.get(idx) != null }
                    if (!alreadyCached) {
                        runCatching { loadPageBitmap(idx) }
                    }
                }
            }
        }
    }

    suspend fun savePageToGallery(pageIndex: Int, baseName: String): Boolean =
        withContext(Dispatchers.IO) {
            val bytes = extractPageBytes(pageIndex) ?: return@withContext false
            val safeName = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(45)
            val fileName = "${safeName}_p${pageIndex + 1}.jpg"

            return@withContext try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/MangaUltra"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext false
                    resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    true
                } else {
                    val dir = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                        "MangaUltra"
                    ).apply { mkdirs() }
                    FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
                    true
                }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun createShareIntent(pageIndex: Int, baseName: String): Intent? =
        withContext(Dispatchers.IO) {
            val bytes = extractPageBytes(pageIndex) ?: return@withContext null
            return@withContext try {
                val shareDir = File(context.cacheDir, "shared_pages").apply { mkdirs() }
                val safeName = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
                val outFile = File(shareDir, "${safeName}_p${pageIndex + 1}.jpg")
                FileOutputStream(outFile).use { it.write(bytes) }

                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } catch (_: Exception) {
                null
            }
        }

    private suspend fun extractPageBytes(pageIndex: Int): ByteArray? {
        if (pageIndex < 0 || pageIndex >= pageCount) return null
        return mutex.withLock {
            if (fileType.equals("PDF", ignoreCase = true)) {
                val bmp = renderPdfPageLocked(pageIndex, maxDimension = 2200) ?: return@withLock null
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                bmp.recycle()
                out.toByteArray()
            } else {
                val zf = zipFile ?: return@withLock null
                val entryName = zipEntries.getOrNull(pageIndex) ?: return@withLock null
                val entry = zf.getEntry(entryName) ?: return@withLock null
                val raw = zf.getInputStream(entry).use { it.readBytes() }
                val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@withLock raw
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                bmp.recycle()
                out.toByteArray()
            }
        }
    }

    private fun renderPdfPageLocked(pageIndex: Int, maxDimension: Int): Bitmap? {
        val renderer = pdfRenderer ?: return null
        return try {
            renderer.openPage(pageIndex).use { page ->
                val maxSide = max(page.width, page.height).coerceAtLeast(1)
                val scale = (maxDimension.toFloat() / maxSide).coerceIn(1.0f, 3.0f)
                val width = (page.width * scale).roundToInt().coerceAtLeast(1)
                val height = (page.height * scale).roundToInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeZipPageLocked(pageIndex: Int, maxDimension: Int): Bitmap? {
        val zf = zipFile ?: return null
        val entryName = zipEntries.getOrNull(pageIndex) ?: return null
        val entry = zf.getEntry(entryName) ?: return null
        return try {
            val bytes = zf.getInputStream(entry).use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Exception) {
            null
        }
    }

    override fun close() {
        synchronized(bitmapCache) {
            bitmapCache.evictAll()
        }
        runCatching { pdfRenderer?.close() }
        runCatching { pdfDescriptor?.close() }
        runCatching { zipFile?.close() }
        pdfRenderer = null
        pdfDescriptor = null
        zipFile = null
    }

    private fun trimOldCacheFiles(dir: File, maxFiles: Int) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size <= maxFiles) return
        for (i in maxFiles until files.size) {
            runCatching { files[i].delete() }
        }
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun computeCacheSizeKb(): Int {
        val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        return (maxMemoryKb / 6).coerceIn(16 * 1024, 48 * 1024)
    }
}
