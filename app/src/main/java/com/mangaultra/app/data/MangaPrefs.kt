package com.mangaultra.app.data

import android.content.Context
import android.os.Environment

enum class ReadingMode(val label: String) {
    STANDARD("Standard"),
    RTL("R-to-L"),
    VERTICAL("Vertical"),
    WEBTOON("Webtoon")
}

data class ReaderColorFilter(
    val enabled: Boolean = false,
    val brightness: Float = 1.0f,
    val warmth: Float = 0.0f,
    val invert: Boolean = false,
    val grayscale: Boolean = false
)

class MangaPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("manga_ultra_prefs", Context.MODE_PRIVATE)

    var defaultReadingMode: ReadingMode
        get() {
            val saved = prefs.getString(KEY_READING_MODE, ReadingMode.RTL.name)
            return runCatching { ReadingMode.valueOf(saved ?: ReadingMode.RTL.name) }
                .getOrDefault(ReadingMode.RTL)
        }
        set(value) = prefs.edit().putString(KEY_READING_MODE, value.name).apply()

    fun getReadingModeForFolder(folderPath: String): ReadingMode {
        val saved = prefs.getString("$KEY_FOLDER_MODE_PREFIX$folderPath", null)
        return if (saved != null) {
            runCatching { ReadingMode.valueOf(saved) }.getOrDefault(defaultReadingMode)
        } else {
            defaultReadingMode
        }
    }

    fun setReadingModeForFolder(folderPath: String, mode: ReadingMode) {
        prefs.edit().putString("$KEY_FOLDER_MODE_PREFIX$folderPath", mode.name).apply()
    }

    var progressBarRtl: Boolean
        get() = prefs.getBoolean(KEY_PROGRESS_BAR_RTL, false)
        set(value) = prefs.edit().putBoolean(KEY_PROGRESS_BAR_RTL, value).apply()

    var volumeKeyNavigation: Boolean
        get() = prefs.getBoolean(KEY_VOLUME_KEYS, true)
        set(value) = prefs.edit().putBoolean(KEY_VOLUME_KEYS, value).apply()

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()

    var autoNextChapter: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NEXT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_NEXT, value).apply()

    var tapZoneNavigation: Boolean
        get() = prefs.getBoolean(KEY_TAP_ZONES, true)
        set(value) = prefs.edit().putBoolean(KEY_TAP_ZONES, value).apply()

    var alwaysShowProgressBar: Boolean
        get() = prefs.getBoolean(KEY_ALWAYS_SHOW_BAR, true)
        set(value) = prefs.edit().putBoolean(KEY_ALWAYS_SHOW_BAR, value).apply()

    var autoScrollSpeed: Float
        get() = prefs.getFloat(KEY_AUTO_SCROLL_SPEED, 1.0f).coerceIn(0.3f, 3.0f)
        set(value) = prefs.edit().putFloat(KEY_AUTO_SCROLL_SPEED, value.coerceIn(0.3f, 3.0f)).apply()

    var lastDirectoryPath: String
        get() = prefs.getString(
            KEY_LAST_DIRECTORY,
            Environment.getExternalStorageDirectory().absolutePath
        ) ?: Environment.getExternalStorageDirectory().absolutePath
        set(value) = prefs.edit().putString(KEY_LAST_DIRECTORY, value).apply()

    var favoriteFolders: Set<String>
        get() = prefs.getStringSet(KEY_FAVORITE_FOLDERS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_FAVORITE_FOLDERS, value).apply()

    fun toggleFavoriteFolder(path: String): Boolean {
        val current = favoriteFolders.toMutableSet()
        val added = if (current.contains(path)) {
            current.remove(path)
            false
        } else {
            current.add(path)
            true
        }
        favoriteFolders = current
        return added
    }

    fun getColorFilter(): ReaderColorFilter {
        return ReaderColorFilter(
            enabled = prefs.getBoolean(KEY_CF_ENABLED, false),
            brightness = prefs.getFloat(KEY_CF_BRIGHTNESS, 1.0f).coerceIn(0.25f, 1.0f),
            warmth = prefs.getFloat(KEY_CF_WARMTH, 0.0f).coerceIn(0.0f, 0.65f),
            invert = prefs.getBoolean(KEY_CF_INVERT, false),
            grayscale = prefs.getBoolean(KEY_CF_GRAYSCALE, false)
        )
    }

    fun saveColorFilter(filter: ReaderColorFilter) {
        prefs.edit()
            .putBoolean(KEY_CF_ENABLED, filter.enabled)
            .putFloat(KEY_CF_BRIGHTNESS, filter.brightness.coerceIn(0.25f, 1.0f))
            .putFloat(KEY_CF_WARMTH, filter.warmth.coerceIn(0.0f, 0.65f))
            .putBoolean(KEY_CF_INVERT, filter.invert)
            .putBoolean(KEY_CF_GRAYSCALE, filter.grayscale)
            .apply()
    }

    companion object {
        private const val KEY_READING_MODE = "reading_mode"
        private const val KEY_FOLDER_MODE_PREFIX = "folder_mode_"
        private const val KEY_PROGRESS_BAR_RTL = "progress_bar_rtl"
        private const val KEY_VOLUME_KEYS = "volume_key_navigation"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_AUTO_NEXT = "auto_next_chapter"
        private const val KEY_TAP_ZONES = "tap_zone_navigation"
        private const val KEY_ALWAYS_SHOW_BAR = "always_show_progress_bar"
        private const val KEY_AUTO_SCROLL_SPEED = "auto_scroll_speed"
        private const val KEY_LAST_DIRECTORY = "last_directory_path"
        private const val KEY_FAVORITE_FOLDERS = "favorite_folders"
        private const val KEY_CF_ENABLED = "cf_enabled"
        private const val KEY_CF_BRIGHTNESS = "cf_brightness"
        private const val KEY_CF_WARMTH = "cf_warmth"
        private const val KEY_CF_INVERT = "cf_invert"
        private const val KEY_CF_GRAYSCALE = "cf_grayscale"
    }
}
