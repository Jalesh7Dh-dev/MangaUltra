package com.mangaultra.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AniListCharacter(
    val name: String,
    val imageUrl: String?
)

data class AniListMangaMatch(
    val id: Int,
    val title: String,
    val year: Int?,
    val coverUrl: String?,
    val bannerUrl: String?,
    val description: String,
    val genres: List<String>,
    val author: String,
    val status: String,
    val averageScore: Int?,
    val characters: List<AniListCharacter> = emptyList()
)

object AniListMangaClient {

    private const val ENDPOINT = "https://graphql.anilist.co"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private const val SEARCH_QUERY = """
        query (${'$'}search: String, ${'$'}perPage: Int) {
          Page(page: 1, perPage: ${'$'}perPage) {
            media(search: ${'$'}search, type: MANGA, sort: SEARCH_MATCH) {
              id
              title {
                english
                romaji
                native
              }
              startDate {
                year
              }
              coverImage {
                extraLarge
                large
              }
              bannerImage
              description(asHtml: false)
              genres
              status
              averageScore
              staff(perPage: 4, sort: RELEVANCE) {
                edges {
                  role
                  node {
                    name {
                      full
                    }
                  }
                }
              }
              characters(page: 1, perPage: 10, sort: [ROLE, FAVOURITES_DESC]) {
                nodes {
                  name {
                    full
                  }
                  image {
                    large
                    medium
                  }
                }
              }
            }
          }
        }
    """

    private const val CHARACTERS_BY_ID_QUERY = """
        query (${'$'}id: Int) {
          Media(id: ${'$'}id, type: MANGA) {
            characters(page: 1, perPage: 12, sort: [ROLE, FAVOURITES_DESC]) {
              nodes {
                name {
                  full
                }
                image {
                  large
                  medium
                }
              }
            }
          }
        }
    """

    suspend fun searchManga(query: String, limit: Int = 8): List<AniListMangaMatch> =
        withContext(Dispatchers.IO) {
            val cleaned = cleanSearchQuery(query)
            if (cleaned.isBlank()) return@withContext emptyList()

            try {
                val variables = JSONObject().apply {
                    put("search", cleaned)
                    put("perPage", limit)
                }
                val payload = JSONObject().apply {
                    put("query", SEARCH_QUERY)
                    put("variables", variables)
                }

                val request = Request.Builder()
                    .url(ENDPOINT)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val bodyText = response.body?.string() ?: return@withContext emptyList()
                    parseSearchResponse(bodyText)
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun fetchCharactersById(anilistId: Int): List<AniListCharacter> =
        withContext(Dispatchers.IO) {
            try {
                val variables = JSONObject().apply { put("id", anilistId) }
                val payload = JSONObject().apply {
                    put("query", CHARACTERS_BY_ID_QUERY)
                    put("variables", variables)
                }
                val request = Request.Builder()
                    .url(ENDPOINT)
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    val bodyText = response.body?.string() ?: return@withContext emptyList()
                    val root = JSONObject(bodyText)
                    val charObj = root.optJSONObject("data")
                        ?.optJSONObject("Media")
                        ?.optJSONObject("characters")
                    parseCharactersObject(charObj)
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun findBestMatch(folderName: String): AniListMangaMatch? {
        return searchManga(folderName, limit = 3).firstOrNull()
    }

    fun serializeCharacters(characters: List<AniListCharacter>): String {
        val arr = JSONArray()
        for (c in characters) {
            val obj = JSONObject().apply {
                put("name", c.name)
                put("imageUrl", c.imageUrl ?: "")
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun parseCharactersJson(json: String): List<AniListCharacter> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = mutableListOf<AniListCharacter>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) continue
                val img = obj.optString("imageUrl", "").takeIf { it.isNotBlank() }
                result.add(AniListCharacter(name = name, imageUrl = img))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseSearchResponse(jsonText: String): List<AniListMangaMatch> {
        val results = mutableListOf<AniListMangaMatch>()
        val root = JSONObject(jsonText)
        val mediaArray = root
            .optJSONObject("data")
            ?.optJSONObject("Page")
            ?.optJSONArray("media")
            ?: return results

        for (i in 0 until mediaArray.length()) {
            val item = mediaArray.optJSONObject(i) ?: continue
            val id = item.optInt("id", -1)
            if (id <= 0) continue

            val titleObj = item.optJSONObject("title")
            val title = titleObj?.optStringOrNull("english")
                ?: titleObj?.optStringOrNull("romaji")
                ?: titleObj?.optStringOrNull("native")
                ?: continue

            val year = item.optJSONObject("startDate")
                ?.let { if (it.isNull("year")) null else it.optInt("year").takeIf { y -> y > 0 } }

            val coverObj = item.optJSONObject("coverImage")
            val coverUrl = coverObj?.optStringOrNull("extraLarge")
                ?: coverObj?.optStringOrNull("large")

            val bannerUrl = item.optStringOrNull("bannerImage")
            val rawDesc = item.optStringOrNull("description").orEmpty()
            val description = cleanDescription(rawDesc)

            val genres = mutableListOf<String>()
            val genresArr = item.optJSONArray("genres")
            if (genresArr != null) {
                for (g in 0 until genresArr.length()) {
                    val name = genresArr.optString(g)
                    if (name.isNotBlank()) genres.add(name)
                }
            }

            val status = formatStatus(item.optStringOrNull("status").orEmpty())
            val score = if (item.isNull("averageScore")) {
                null
            } else {
                item.optInt("averageScore").takeIf { it > 0 }
            }

            val author = extractAuthor(item.optJSONObject("staff"))
            val characters = parseCharactersObject(item.optJSONObject("characters"))

            results.add(
                AniListMangaMatch(
                    id = id,
                    title = title,
                    year = year,
                    coverUrl = coverUrl,
                    bannerUrl = bannerUrl,
                    description = description,
                    genres = genres,
                    author = author,
                    status = status,
                    averageScore = score,
                    characters = characters
                )
            )
        }
        return results
    }

    private fun parseCharactersObject(charObj: JSONObject?): List<AniListCharacter> {
        val nodes = charObj?.optJSONArray("nodes") ?: return emptyList()
        val list = mutableListOf<AniListCharacter>()
        for (i in 0 until nodes.length()) {
            val node = nodes.optJSONObject(i) ?: continue
            val name = node.optJSONObject("name")?.optStringOrNull("full") ?: continue
            val imgObj = node.optJSONObject("image")
            val img = imgObj?.optStringOrNull("large") ?: imgObj?.optStringOrNull("medium")
            list.add(AniListCharacter(name = name, imageUrl = img))
        }
        return list
    }

    private fun extractAuthor(staffObj: JSONObject?): String {
        val edges = staffObj?.optJSONArray("edges") ?: return ""
        val names = LinkedHashSet<String>()
        for (i in 0 until edges.length()) {
            val edge = edges.optJSONObject(i) ?: continue
            val role = edge.optStringOrNull("role").orEmpty().lowercase()
            val fullName = edge.optJSONObject("node")
                ?.optJSONObject("name")
                ?.optStringOrNull("full")
                ?: continue
            if (role.contains("story") || role.contains("art") || role.contains("original") || names.isEmpty()) {
                names.add(fullName)
            }
            if (names.size >= 2) break
        }
        return names.joinToString(" · ")
    }

    private fun formatStatus(raw: String): String {
        return when (raw.uppercase()) {
            "RELEASING" -> "Ongoing"
            "FINISHED" -> "Completed"
            "HIATUS" -> "Hiatus"
            "CANCELLED" -> "Cancelled"
            "NOT_YET_RELEASED" -> "Upcoming"
            else -> raw
        }
    }

    private fun cleanDescription(raw: String): String {
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    fun cleanSearchQuery(rawName: String): String {
        return rawName
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("\\b(vol\\.?|volume|ch\\.?|chapter|v|c)\\s*\\d+.*", RegexOption.IGNORE_CASE), " ")
            .replace('_', ' ')
            .replace('.', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (isNull(key)) return null
        val value = optString(key, "")
        return if (value.isBlank() || value.equals("null", ignoreCase = true)) null else value
    }
}
