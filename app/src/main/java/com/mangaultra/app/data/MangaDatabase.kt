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

@Entity(
    tableName = "manga_history",
    indices = [Index(value = ["folderPath"]), Index(value = ["lastReadAt"])]
)
data class MangaHistoryEntity(
    @PrimaryKey val filePath: String,
    val fileName: String,
    val title: String,
    val folderPath: String,
    val folderName: String,
    val fileType: String,
    val lastReadPage: Int = 0,
    val totalPages: Int = 0,
    val isCompleted: Boolean = false,
    val lastReadAt: Long = 0L,
    val thumbPath: String? = null
)

@Entity(
    tableName = "manga_bookmarks",
    indices = [Index(value = ["filePath"])]
)
data class MangaBookmarkEntity(
    @PrimaryKey val id: String,
    val filePath: String,
    val title: String,
    val folderPath: String,
    val fileType: String,
    val pageIndex: Int,
    val totalPages: Int,
    val createdAt: Long
)

@Dao
interface MangaDao {

    @Query("SELECT * FROM manga_history ORDER BY lastReadAt DESC")
    fun observeHistory(): Flow<List<MangaHistoryEntity>>

    @Query("SELECT * FROM manga_history ORDER BY lastReadAt DESC LIMIT 1")
    fun observeLatestRecent(): Flow<MangaHistoryEntity?>

    @Query("SELECT * FROM manga_history WHERE folderPath = :folderPath")
    fun observeHistoryForFolder(folderPath: String): Flow<List<MangaHistoryEntity>>

    @Query("SELECT * FROM manga_history WHERE filePath = :filePath LIMIT 1")
    suspend fun getHistoryByPath(filePath: String): MangaHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: MangaHistoryEntity)

    @Query("DELETE FROM manga_history WHERE filePath = :filePath")
    suspend fun deleteHistory(filePath: String)

    @Query("DELETE FROM manga_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM manga_bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<MangaBookmarkEntity>>

    @Query("SELECT * FROM manga_bookmarks WHERE filePath = :filePath ORDER BY pageIndex ASC")
    fun observeBookmarksForFile(filePath: String): Flow<List<MangaBookmarkEntity>>

    @Query("SELECT * FROM manga_bookmarks WHERE id = :id LIMIT 1")
    suspend fun getBookmark(id: String): MangaBookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: MangaBookmarkEntity)

    @Query("DELETE FROM manga_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)
}

@Database(
    entities = [MangaHistoryEntity::class, MangaBookmarkEntity::class],
    version = 3,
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
