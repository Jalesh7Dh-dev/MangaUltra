package com.mangaultra.app.data

import android.content.Context

enum class ReadingMode {
    RTL,
    LTR,
    WEBTOON
}

class MangaPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("manga_ultra_prefs", Context.MODE_PRIVATE)

    var libraryTreeUri: String?
        get() = prefs.getString(KEY_LIBRARY_URI, null)
        set(value) = prefs.edit().putString(KEY_LIBRARY_URI, value).apply()

    var readingMode: ReadingMode
        get() {
            val saved = prefs.getString(KEY_READING_MODE, ReadingMode.RTL.name)
            return runCatching { ReadingMode.valueOf(saved ?: ReadingMode.RTL.name) }
                .getOrDefault(ReadingMode.RTL)
        }
        set(value) = prefs.edit().putString(KEY_READING_MODE, value.name).apply()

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

    var showPageNumberBar: Boolean
        get() = prefs.getBoolean(KEY_SHOW_PAGE_BAR, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_PAGE_BAR, value).apply()

    companion object {
        private const val KEY_LIBRARY_URI = "library_tree_uri"
        private const val KEY_READING_MODE = "reading_mode"
        private const val KEY_VOLUME_KEYS = "volume_key_navigation"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_AUTO_NEXT = "auto_next_chapter"
        private const val KEY_TAP_ZONES = "tap_zone_navigation"
        private const val KEY_SHOW_PAGE_BAR = "show_page_number_bar"
    }
}
