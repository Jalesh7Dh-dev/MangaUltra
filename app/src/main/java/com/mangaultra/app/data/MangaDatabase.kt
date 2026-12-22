package com.mangaultra.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "manga_series")
data class MangaSeriesEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderName: String,
    val folderUri: String,
    val coverUrl: String? = null,
    val localThumbPath: String? = null,
    val bannerUrl: String? = null,
    val year: Int? = null,
    val description: String = "",
    val genres: String = "",
    val author: String = "",
    val status: String = "",
    val averageScore: Int? = null,
    val anilistId: Int? = null,
    val isMetadataFetched: Boolean = false,
    val lastReadAt: Long = 0L,
    val lastReadChapterId: String? = null,
    val totalChapters: Int = 0,
    val completedChapters: Int = 0,
    val charactersJson: String = ""
)

@Entity(
    tableName = "manga_chapters",
    indices = [Index(value = ["seriesId"])]
)
data class MangaChapterEntity(
    @PrimaryKey val id: String,
    val seriesId: String,
    val fileName: String,
    val title: String,
    val fileUri: String,
    val fileType: String,
    val sortOrder: Double,
    val totalPages: Int = 0,
    val lastReadPage: Int = 0,
    val isCompleted: Boolean = false,
    val lastReadAt: Long = 0L,
    val thumbPath: String? = null,
    val fileSizeBytes: Long = 0L
)

@Entity(
    tableName = "manga_bookmarks",
    indices = [Index(value = ["seriesId"]), Index(value = ["chapterId"])]
)
data class MangaBookmarkEntity(
    @PrimaryKey val id: String,
    val seriesId: String,
    val seriesTitle: String,
    val chapterId: String,
    val chapterTitle: String,
    val pageIndex: Int,
    val totalPages: Int,
    val createdAt: Long
)

@Dao
interface MangaDao {

    @Query("SELECT * FROM manga_series ORDER BY title COLLATE NOCASE ASC")
    fun observeAllSeries(): Flow<List<MangaSeriesEntity>>

    @Query("SELECT * FROM manga_series WHERE lastReadAt > 0 ORDER BY lastReadAt DESC LIMIT 12")
    fun observeContinueReading(): Flow<List<MangaSeriesEntity>>

    @Query("SELECT * FROM manga_series WHERE id = :seriesId LIMIT 1")
    fun observeSeriesById(seriesId: String): Flow<MangaSeriesEntity?>

    @Query("SELECT * FROM manga_series WHERE id = :seriesId LIMIT 1")
    suspend fun getSeriesById(seriesId: String): MangaSeriesEntity?

    @Query("SELECT * FROM manga_series")
    suspend fun getAllSeriesOnce(): List<MangaSeriesEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeries(series: MangaSeriesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllSeries(list: List<MangaSeriesEntity>)

    @Query("DELETE FROM manga_series WHERE id NOT IN (:validIds)")
    suspend fun deleteSeriesNotIn(validIds: List<String>)

    @Query("DELETE FROM manga_series")
    suspend fun deleteAllSeries()

    @Query("SELECT * FROM manga_chapters WHERE seriesId = :seriesId ORDER BY sortOrder ASC, fileName COLLATE NOCASE ASC")
    fun observeChaptersForSeries(seriesId: String): Flow<List<MangaChapterEntity>>

    @Query("SELECT * FROM manga_chapters WHERE seriesId = :seriesId ORDER BY sortOrder ASC, fileName COLLATE NOCASE ASC")
    suspend fun getChaptersForSeriesOnce(seriesId: String): List<MangaChapterEntity>

    @Query("SELECT * FROM manga_chapters WHERE id = :chapterId LIMIT 1")
    suspend fun getChapterById(chapterId: String): MangaChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: MangaChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllChapters(list: List<MangaChapterEntity>)

    @Query("DELETE FROM manga_chapters WHERE seriesId = :seriesId AND id NOT IN (:validIds)")
    suspend fun deleteChaptersForSeriesNotIn(seriesId: String, validIds: List<String>)

    @Query("DELETE FROM manga_chapters WHERE seriesId NOT IN (:validSeriesIds)")
    suspend fun deleteChaptersNotInSeries(validSeriesIds: List<String>)

    @Query("DELETE FROM manga_chapters")
    suspend fun deleteAllChapters()

    @Query(
        """
        UPDATE manga_chapters
        SET lastReadPage = :page,
            totalPages = CASE WHEN :totalPages > 0 THEN :totalPages ELSE totalPages END,
            isCompleted = :completed,
            lastReadAt = :timestamp
        WHERE id = :chapterId
        """
    )
    suspend fun updateChapterProgress(
        chapterId: String,
        page: Int,
        totalPages: Int,
        completed: Boolean,
        timestamp: Long
    )

    @Query(
        """
        UPDATE manga_chapters
        SET isCompleted = :completed,
            lastReadPage = CASE WHEN :completed = 1 AND totalPages > 0 THEN totalPages - 1 ELSE 0 END,
            lastReadAt = :timestamp
        WHERE id = :chapterId
        """
    )
    suspend fun markChapterCompleted(
        chapterId: String,
        completed: Boolean,
        timestamp: Long
    )

    @Query(
        """
        UPDATE manga_series
        SET lastReadChapterId = :lastChapterId,
            lastReadAt = :timestamp,
            completedChapters = :completedCount,
            totalChapters = :totalCount
        WHERE id = :seriesId
        """
    )
    suspend fun updateSeriesReadState(
        seriesId: String,
        lastChapterId: String?,
        timestamp: Long,
        completedCount: Int,
        totalCount: Int
    )

    @Query(
        """
        UPDATE manga_series
        SET title = :title,
            coverUrl = :coverUrl,
            bannerUrl = :bannerUrl,
            year = :year,
            description = :description,
            genres = :genres,
            author = :author,
            status = :status,
            averageScore = :averageScore,
            anilistId = :anilistId,
            isMetadataFetched = 1
        WHERE id = :seriesId
        """
    )
    suspend fun updateSeriesMetadata(
        seriesId: String,
        title: String,
        coverUrl: String?,
        bannerUrl: String?,
        year: Int?,
        description: String,
        genres: String,
        author: String,
        status: String,
        averageScore: Int?,
        anilistId: Int?
    )

    @Query(
        """
        UPDATE manga_series
        SET title = :title,
            coverUrl = :coverUrl,
            bannerUrl = :bannerUrl,
            year = :year,
            description = :description,
            genres = :genres,
            author = :author,
            status = :status,
            averageScore = :averageScore,
            anilistId = :anilistId,
            charactersJson = :charactersJson,
            isMetadataFetched = 1
        WHERE id = :seriesId
        """
    )
    suspend fun updateSeriesMetadataFull(
        seriesId: String,
        title: String,
        coverUrl: String?,
        bannerUrl: String?,
        year: Int?,
        description: String,
        genres: String,
        author: String,
        status: String,
        averageScore: Int?,
        anilistId: Int?,
        charactersJson: String
    )

    @Query("UPDATE manga_series SET charactersJson = :charactersJson WHERE id = :seriesId")
    suspend fun updateSeriesCharacters(seriesId: String, charactersJson: String)

    @Query(
        """
        UPDATE manga_series
        SET title = :fallbackTitle,
            coverUrl = NULL,
            bannerUrl = NULL,
            year = NULL,
            description = '',
            genres = '',
            author = '',
            status = '',
            averageScore = NULL,
            anilistId = NULL,
            charactersJson = '',
            isMetadataFetched = 0
        WHERE id = :seriesId
        """
    )
    suspend fun clearSeriesMetadata(seriesId: String, fallbackTitle: String)

    @Query("SELECT * FROM manga_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<MangaBookmarkEntity>>

    @Query("SELECT * FROM manga_bookmarks WHERE chapterId = :chapterId ORDER BY pageIndex ASC")
    fun observeBookmarksForChapter(chapterId: String): Flow<List<MangaBookmarkEntity>>

    @Query("SELECT * FROM manga_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: String): MangaBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: MangaBookmarkEntity)

    @Query("DELETE FROM manga_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)
}

@Database(
    entities = [MangaSeriesEntity::class, MangaChapterEntity::class, MangaBookmarkEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MangaDatabase : RoomDatabase() {
    abstract fun mangaDao(): MangaDao

    companion object {
        @Volatile
        private var INSTANCE: MangaDatabase? = null

        fun getInstance(context: Context): MangaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MangaDatabase::class.java,
                    "manga_ultra.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
