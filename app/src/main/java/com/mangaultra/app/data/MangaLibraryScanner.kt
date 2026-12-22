package com.mangaultra.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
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

data class ScanSummary(
    val seriesCount: Int,
    val chapterCount: Int
)

class MangaLibraryScanner(
    private val context: Context,
    private val dao: MangaDao
) {

    private val thumbDir: File by lazy {
        File(context.filesDir, "manga_thumbs").apply { mkdirs() }
    }

    suspend fun scanFolder(
        treeUri: Uri,
        fetchMetadata: Boolean = true,
        onStatus: (String) -> Unit = {}
    ): ScanSummary = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext ScanSummary(0, 0)

        onStatus("Scanning folder...")

        val existingSeriesMap = dao.getAllSeriesOnce().associateBy { it.id }
        val discoveredSeries = mutableListOf<MangaSeriesEntity>()
        val allChapters = mutableListOf<MangaChapterEntity>()
        val validSeriesIds = mutableListOf<String>()

        val looseRootFiles = mutableListOf<DocumentFile>()
        val children = rootDoc.listFiles().sortedWith(
            compareBy(NaturalOrderComparator) { it.name.orEmpty() }
        )

        for (child in children) {
            if (child.isDirectory) {
                val folderName = child.name?.trim().orEmpty()
                if (folderName.isBlank() || folderName.startsWith(".")) continue

                val mediaFiles = collectSupportedFiles(child)
                if (mediaFiles.isEmpty()) continue

                val seriesId = "folder:${child.uri}"
                validSeriesIds.add(seriesId)

                val result = buildSeriesAndChapters(
                    seriesId = seriesId,
                    folderName = folderName,
                    folderUri = child.uri.toString(),
                    files = mediaFiles,
                    existingSeries = existingSeriesMap[seriesId]
                )
                discoveredSeries.add(result.first)
                allChapters.addAll(result.second)
            } else if (child.isFile && isSupportedMangaFile(child.name.orEmpty())) {
                looseRootFiles.add(child)
            }
        }

        if (looseRootFiles.isNotEmpty()) {
            val grouped = looseRootFiles.groupBy { extractSeriesNameFromFile(it.name.orEmpty()) }
            for ((groupName, files) in grouped) {
                val seriesId = "group:${groupName.lowercase()}"
                validSeriesIds.add(seriesId)

                val result = buildSeriesAndChapters(
                    seriesId = seriesId,
                    folderName = groupName,
                    folderUri = rootDoc.uri.toString(),
                    files = files,
                    existingSeries = existingSeriesMap[seriesId]
                )
                discoveredSeries.add(result.first)
                allChapters.addAll(result.second)
            }
        }

        if (validSeriesIds.isEmpty()) {
            dao.deleteAllChapters()
            dao.deleteAllSeries()
            return@withContext ScanSummary(0, 0)
        }

        dao.upsertAllSeries(discoveredSeries)
        dao.upsertAllChapters(allChapters)

        for (series in discoveredSeries) {
            val chapterIds = allChapters.filter { it.seriesId == series.id }.map { it.id }
            if (chapterIds.isNotEmpty()) {
                dao.deleteChaptersForSeriesNotIn(series.id, chapterIds)
            }
        }
        dao.deleteChaptersNotInSeries(validSeriesIds)
        dao.deleteSeriesNotIn(validSeriesIds)

        if (fetchMetadata) {
            val needsMetadata = discoveredSeries.filter { !it.isMetadataFetched }
            needsMetadata.forEachIndexed { index, series ->
                onStatus("Fetching info (${index + 1}/${needsMetadata.size}): ${series.folderName}")
                val match = AniListMangaClient.findBestMatch(series.folderName)
                if (match != null) {
                    dao.updateSeriesMetadata(
                        seriesId = series.id,
                        title = match.title,
                        coverUrl = match.coverUrl,
                        bannerUrl = match.bannerUrl,
                        year = match.year,
                        description = match.description,
                        genres = match.genres.joinToString(", "),
                        author = match.author,
                        status = match.status,
                        averageScore = match.averageScore,
                        anilistId = match.id
                    )
                }
                if (index < needsMetadata.lastIndex) {
                    delay(350L)
                }
            }
        }

        ScanSummary(seriesCount = discoveredSeries.size, chapterCount = allChapters.size)
    }

    private suspend fun buildSeriesAndChapters(
        seriesId: String,
        folderName: String,
        folderUri: String,
        files: List<DocumentFile>,
        existingSeries: MangaSeriesEntity?
    ): Pair<MangaSeriesEntity, List<MangaChapterEntity>> {
        val existingChapters = dao.getChaptersForSeriesOnce(seriesId).associateBy { it.id }
        val sortedFiles = files.sortedWith(
            compareBy<DocumentFile> { extractSortOrder(it.name.orEmpty()) }
                .thenBy(NaturalOrderComparator) { it.name.orEmpty() }
        )

        val chapterEntities = mutableListOf<MangaChapterEntity>()
        var firstThumbPath: String? = existingSeries?.localThumbPath

        for ((index, file) in sortedFiles.withIndex()) {
            val fileName = file.name.orEmpty()
            val fileType = detectFileType(fileName)
            val chapterId = file.uri.toString()
            val old = existingChapters[chapterId]

            val thumbAndPages = if (old?.thumbPath != null && File(old.thumbPath).exists()) {
                Pair(old.thumbPath, old.totalPages)
            } else {
                generateThumbnailAndPageCount(file.uri, fileType, chapterId)
            }

            if (firstThumbPath == null || !File(firstThumbPath).exists()) {
                firstThumbPath = thumbAndPages.first
            }

            val totalPages = when {
                old != null && old.totalPages > 0 -> old.totalPages
                thumbAndPages.second > 0 -> thumbAndPages.second
                else -> 0
            }

            chapterEntities.add(
                MangaChapterEntity(
                    id = chapterId,
                    seriesId = seriesId,
                    fileName = fileName,
                    title = formatChapterTitle(fileName, index + 1),
                    fileUri = chapterId,
                    fileType = fileType,
                    sortOrder = extractSortOrder(fileName),
                    totalPages = totalPages,
                    lastReadPage = old?.lastReadPage ?: 0,
                    isCompleted = old?.isCompleted ?: false,
                    lastReadAt = old?.lastReadAt ?: 0L,
                    thumbPath = thumbAndPages.first,
                    fileSizeBytes = file.length()
                )
            )
        }

        val completedCount = chapterEntities.count { it.isCompleted }
        val validLastChapterId = existingSeries?.lastReadChapterId?.takeIf { lastId ->
            chapterEntities.any { it.id == lastId }
        }

        val seriesEntity = MangaSeriesEntity(
            id = seriesId,
            title = existingSeries?.title ?: folderName,
            folderName = folderName,
            folderUri = folderUri,
            coverUrl = existingSeries?.coverUrl,
            localThumbPath = firstThumbPath,
            bannerUrl = existingSeries?.bannerUrl,
            year = existingSeries?.year,
            description = existingSeries?.description ?: "",
            genres = existingSeries?.genres ?: "",
            author = existingSeries?.author ?: "",
            status = existingSeries?.status ?: "",
            averageScore = existingSeries?.averageScore,
            anilistId = existingSeries?.anilistId,
            isMetadataFetched = existingSeries?.isMetadataFetched ?: false,
            lastReadAt = existingSeries?.lastReadAt ?: 0L,
            lastReadChapterId = validLastChapterId,
            totalChapters = chapterEntities.size,
            completedChapters = completedCount
        )

        return Pair(seriesEntity, chapterEntities)
    }

    private fun collectSupportedFiles(folder: DocumentFile): List<DocumentFile> {
        val result = mutableListOf<DocumentFile>()
        for (item in folder.listFiles()) {
            if (item.isDirectory) {
                val name = item.name.orEmpty()
                if (!name.startsWith(".")) {
                    result.addAll(collectSupportedFiles(item))
                }
            } else if (item.isFile && isSupportedMangaFile(item.name.orEmpty())) {
                result.add(item)
            }
        }
        return result
    }

    private fun generateThumbnailAndPageCount(
        uri: Uri,
        fileType: String,
        uniqueKey: String
    ): Pair<String?, Int> {
        val outFile = File(thumbDir, "${sha1(uniqueKey)}.jpg")
        return try {
            when (fileType) {
                "PDF" -> extractPdfThumb(uri, outFile)
                else -> extractCbzThumb(uri, outFile)
            }
        } catch (_: Exception) {
            Pair(null, 0)
        }
    }

    private fun extractPdfThumb(uri: Uri, outFile: File): Pair<String?, Int> {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val pageCount = renderer.pageCount
                if (pageCount <= 0) return Pair(null, 0)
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
                return Pair(outFile.absolutePath, pageCount)
            }
        }
        return Pair(null, 0)
    }

    private fun extractCbzThumb(uri: Uri, outFile: File): Pair<String?, Int> {
        context.contentResolver.openInputStream(uri)?.use { rawStream ->
            ZipInputStream(rawStream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory && !name.contains("__MACOSX") && isImageFile(name)) {
                        val buffer = ByteArrayOutputStream()
                        val chunk = ByteArray(16 * 1024)
                        var bytesRead = zip.read(chunk)
                        while (bytesRead != -1) {
                            buffer.write(chunk, 0, bytesRead)
                            bytesRead = zip.read(chunk)
                        }
                        val imageBytes = buffer.toByteArray()
                        val scaled = decodeSampledBitmap(imageBytes, 360)
                        if (scaled != null) {
                            saveBitmapJpeg(scaled, outFile)
                            scaled.recycle()
                            return Pair(outFile.absolutePath, 0)
                        }
                    }
                    entry = zip.nextEntry
                }
            }
        }
        return Pair(null, 0)
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= reqWidth) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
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

    companion object {
        private val VOLUME_REGEX = Regex(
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
            val volMatch = VOLUME_REGEX.find(base)
            if (volMatch != null) {
                return volMatch.groupValues[1].toDoubleOrNull() ?: Double.MAX_VALUE
            }
            val anyNum = NUMBER_REGEX.findAll(base).lastOrNull()
            return anyNum?.groupValues?.get(1)?.toDoubleOrNull() ?: Double.MAX_VALUE
        }

        fun formatChapterTitle(fileName: String, fallbackIndex: Int): String {
            val base = fileName.substringBeforeLast('.')
                .replace('_', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()
            return base.ifBlank { "Volume $fallbackIndex" }
        }

        fun extractSeriesNameFromFile(fileName: String): String {
            val base = fileName.substringBeforeLast('.')
            val cleaned = AniListMangaClient.cleanSearchQuery(base)
            return cleaned.ifBlank { base }
        }
    }
}
