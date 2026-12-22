package com.mangaultra.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlin.math.max
import kotlin.math.roundToInt

object NaturalOrderComparator : Comparator<String> {
    private val TOKEN_REGEX = Regex("(\\d+|\\D+)")

    override fun compare(a: String, b: String): Int {
        val tokensA = TOKEN_REGEX.findAll(a.lowercase()).map { it.value }.toList()
        val tokensB = TOKEN_REGEX.findAll(b.lowercase()).map { it.value }.toList()
        val minSize = minOf(tokensA.size, tokensB.size)

        for (i in 0 until minSize) {
            val partA = tokensA[i]
            val partB = tokensB[i]
            val numA = partA.toBigIntegerOrNull()
            val numB = partB.toBigIntegerOrNull()
            val cmp = if (numA != null && numB != null) {
                numA.compareTo(numB)
            } else {
                partA.compareTo(partB)
            }
            if (cmp != 0) return cmp
        }
        return tokensA.size.compareTo(tokensB.size)
    }
}

data class LocalMangaFile(
    val filePath: String,
    val fileName: String,
    val title: String,
    val folderPath: String,
    val folderName: String,
    val fileType: String,
    val fileSizeBytes: Long,
    val sortOrder: Double
)

data class OfflineThumbInfo(
    val thumbPath: String?,
    val pageCount: Int
)

object OfflineMangaFiles {

    private val VOLUME_HINT_REGEX = Regex("\\b(vol\\.?|volume|v\\d+)", RegexOption.IGNORE_CASE)
    private val CHAPTER_HINT_REGEX = Regex("\\b(ch\\.?|chapter|ep\\.?|episode)", RegexOption.IGNORE_CASE)
    private val ORDER_REGEX = Regex(
        "(?:vol(?:ume)?|v|ch(?:apter)?|c|#)[\\s._-]*(\\d+(?:\\.\\d+)?)",
        RegexOption.IGNORE_CASE
    )
    private val NUMBER_REGEX = Regex("(\\d+(?:\\.\\d+)?)")

    fun isSupportedMangaFile(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".cbz") || lower.endsWith(".zip") || lower.endsWith(".pdf")
    }

    fun isImageFile(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".jpg") ||
            lower.endsWith(".jpeg") ||
            lower.endsWith(".png") ||
            lower.endsWith(".webp")
    }

    fun detectFileType(fileName: String): String {
        return if (fileName.lowercase().endsWith(".pdf")) "PDF" else "CBZ"
    }

    fun extractSortOrder(fileName: String): Double {
        val base = fileName.substringBeforeLast('.')
        val match = ORDER_REGEX.find(base)
        if (match != null) {
            return match.groupValues[1].toDoubleOrNull() ?: Double.MAX_VALUE
        }
        val anyNum = NUMBER_REGEX.findAll(base).lastOrNull()
        return anyNum?.groupValues?.get(1)?.toDoubleOrNull() ?: Double.MAX_VALUE
    }

    fun formatDisplayTitle(fileName: String): String {
        val base = fileName.substringBeforeLast('.')
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return base.ifBlank { fileName }
    }

    fun looksLikeVolumeList(files: List<LocalMangaFile>): Boolean {
        if (files.isEmpty()) return false
        val volMatches = files.count { VOLUME_HINT_REGEX.containsMatchIn(it.fileName) }
        val chMatches = files.count { CHAPTER_HINT_REGEX.containsMatchIn(it.fileName) }
        if (volMatches > 0 && volMatches >= chMatches) return true
        if (chMatches > 0) return false
        return false
    }

    fun toLocalMangaFile(file: File): LocalMangaFile {
        val parent = file.parentFile
        return LocalMangaFile(
            filePath = file.absolutePath,
            fileName = file.name,
            title = formatDisplayTitle(file.name),
            folderPath = parent?.absolutePath ?: "",
            folderName = parent?.name ?: "Storage",
            fileType = detectFileType(file.name),
            fileSizeBytes = file.length(),
            sortOrder = extractSortOrder(file.name)
        )
    }

    suspend fun listDirectory(
        dir: File,
        sortDescending: Boolean = false
    ): Pair<List<File>, List<LocalMangaFile>> = withContext(Dispatchers.IO) {
        val raw = dir.listFiles() ?: return@withContext Pair(emptyList(), emptyList())

        val folders = raw
            .filter { it.isDirectory && !it.name.startsWith(".") }
            .sortedWith(compareBy(NaturalOrderComparator) { it.name })
            .let { if (sortDescending) it.reversed() else it }

        val files = raw
            .filter { it.isFile && !it.name.startsWith(".") && isSupportedMangaFile(it.name) }
            .map { toLocalMangaFile(it) }
            .sortedWith(
                compareBy<LocalMangaFile> { it.sortOrder }
                    .thenBy(NaturalOrderComparator) { it.fileName }
            )
            .let { if (sortDescending) it.reversed() else it }

        Pair(folders, files)
    }

    suspend fun listSiblingMangaFiles(filePath: String): List<LocalMangaFile> =
        withContext(Dispatchers.IO) {
            val parent = File(filePath).parentFile ?: return@withContext emptyList()
            val raw = parent.listFiles() ?: return@withContext emptyList()
            raw.filter { it.isFile && !it.name.startsWith(".") && isSupportedMangaFile(it.name) }
                .map { toLocalMangaFile(it) }
                .sortedWith(
                    compareBy<LocalMangaFile> { it.sortOrder }
                        .thenBy(NaturalOrderComparator) { it.fileName }
                )
        }

    suspend fun getOrCreateThumbInfo(
        context: Context,
        file: LocalMangaFile
    ): OfflineThumbInfo = withContext(Dispatchers.IO) {
        val sourceFile = File(file.filePath)
        if (!sourceFile.exists()) return@withContext OfflineThumbInfo(null, 0)

        val thumbDir = File(context.filesDir, "offline_thumbs").apply { mkdirs() }
        val key = sha1("${file.filePath}_${sourceFile.length()}_${sourceFile.lastModified()}")
        val thumbFile = File(thumbDir, "$key.jpg")
        val metaFile = File(thumbDir, "$key.meta")

        if (thumbFile.exists() && metaFile.exists()) {
            val pages = runCatching { metaFile.readText().trim().toInt() }.getOrDefault(0)
            return@withContext OfflineThumbInfo(thumbFile.absolutePath, pages)
        }

        val extracted = try {
            if (file.fileType == "PDF") {
                extractPdfCover(sourceFile, thumbFile)
            } else {
                extractZipCover(sourceFile, thumbFile)
            }
        } catch (_: Exception) {
            OfflineThumbInfo(null, 0)
        }

        if (extracted.pageCount > 0) {
            runCatching { metaFile.writeText(extracted.pageCount.toString()) }
        }
        extracted
    }

    private fun extractPdfCover(sourceFile: File, outFile: File): OfflineThumbInfo {
        ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount
                if (count <= 0) return OfflineThumbInfo(null, 0)
                renderer.openPage(0).use { page ->
                    val targetWidth = 360
                    val scale = targetWidth.toFloat() / max(1, page.width)
                    val targetHeight = max(1, (page.height * scale).roundToInt())
                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    saveBitmapJpeg(bitmap, outFile)
                    bitmap.recycle()
                }
                return OfflineThumbInfo(outFile.absolutePath, count)
            }
        }
    }

    private fun extractZipCover(sourceFile: File, outFile: File): OfflineThumbInfo {
        ZipFile(sourceFile).use { zip ->
            val imageNames = zip.entries().toList()
                .filter { !it.isDirectory && !it.name.contains("__MACOSX") && isImageFile(it.name) }
                .map { it.name }
                .sortedWith(NaturalOrderComparator)

            if (imageNames.isEmpty()) return OfflineThumbInfo(null, 0)

            val firstEntry = zip.getEntry(imageNames.first()) ?: return OfflineThumbInfo(null, imageNames.size)
            val bytes = zip.getInputStream(firstEntry).use { it.readBytes() }
            val scaled = decodeSampledBitmap(bytes, 360)
            if (scaled != null) {
                saveBitmapJpeg(scaled, outFile)
                scaled.recycle()
                return OfflineThumbInfo(outFile.absolutePath, imageNames.size)
            }
            return OfflineThumbInfo(null, imageNames.size)
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= reqWidth) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun saveBitmapJpeg(bitmap: Bitmap, outFile: File) {
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
        }
    }

    private fun sha1(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
