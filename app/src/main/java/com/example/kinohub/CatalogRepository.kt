package com.example.kinohub

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class CatalogRepository(private val store: AppStore) {

    fun loadAll(): List<MediaItem> {
        val result = ArrayList<MediaItem>()
        result.addAll(demoCatalog())

        val jsonUrl = store.getJsonCatalogUrl()
        if (jsonUrl.isNotBlank()) {
            runCatching { parseJsonCatalog(httpGet(jsonUrl)) }.getOrNull()?.let { result.addAll(it) }
        }

        val m3uUrl = store.getM3uUrl()
        if (m3uUrl.isNotBlank()) {
            runCatching { parseM3uPlaylist(httpGet(m3uUrl)) }.getOrNull()?.let { result.addAll(it) }
        }

        return result
    }

    private fun httpGet(urlString: String): String {
        val conn = URL(urlString).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 10000
        conn.instanceFollowRedirects = true
        return try {
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseJsonCatalog(raw: String): List<MediaItem> {
        val trimmed = raw.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("items") ?: JSONArray()
        }
        val list = ArrayList<MediaItem>()
        val palette = arrayOf("#2563EB", "#7C3AED", "#DB2777", "#059669", "#D97706", "#0891B2")

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isEmpty()) continue

            val type = when (obj.optString("type", "movie").lowercase()) {
                "series", "show" -> MediaType.SERIES
                "channel", "tv", "iptv" -> MediaType.CHANNEL
                else -> MediaType.MOVIE
            }
            val episodes = ArrayList<Episode>()
            val epArr = obj.optJSONArray("episodes")
            if (epArr != null) {
                for (j in 0 until epArr.length()) {
                    val eo = epArr.optJSONObject(j) ?: continue
                    val stream = eo.optString("streamUrl").trim()
                    if (stream.isEmpty()) continue
                    episodes.add(
                        Episode(
                            number = eo.optInt("number", j + 1),
                            title = eo.optString("title", "Серия ${j + 1}"),
                            streamUrl = stream
                        )
                    )
                }
            }
            val streamUrl = obj.optString("streamUrl").trim()
            if (streamUrl.isEmpty() && episodes.isEmpty()) continue

            list.add(
                MediaItem(
                    id = obj.optString("id", "json_${title.hashCode()}_$i"),
                    title = title,
                    type = type,
                    year = obj.optInt("year", 2026),
                    rating = obj.optDouble("rating", 7.5),
                    genre = obj.optString("genre", "Каталог"),
                    country = obj.optString("country", ""),
                    duration = obj.optString("duration", ""),
                    quality = obj.optString("quality", "HD"),
                    description = obj.optString("description", "Добавлено из пользовательского JSON-каталога."),
                    posterUrl = obj.optString("posterUrl", ""),
                    streamUrl = streamUrl,
                    episodes = episodes,
                    accentHex = palette[i % palette.size]
                )
            )
        }
        return list
    }

    private fun parseM3uPlaylist(raw: String): List<MediaItem> {
        val list = ArrayList<MediaItem>()
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val palette = arrayOf("#0284C7", "#0D9488", "#4F46E5", "#9333EA", "#C026D3")

        var currentTitle = ""
        var currentGroup = "ТВ"
        var currentLogo = ""
        var idx = 0

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    currentTitle = line.substringAfterLast(",", "").trim()
                    currentGroup = extractAttr(line, "group-title").ifBlank { "ТВ" }
                    currentLogo = extractAttr(line, "tvg-logo")
                }
                line.startsWith("#") -> Unit
                line.startsWith("http://", true) || line.startsWith("https://", true) -> {
                    val name = currentTitle.ifBlank { "Канал ${idx + 1}" }
                    list.add(
                        MediaItem(
                            id = "m3u_${line.hashCode()}",
                            title = name,
                            type = MediaType.CHANNEL,
                            year = 2026,
                            rating = 0.0,
                            genre = currentGroup,
                            country = "IPTV",
                            duration = "LIVE",
                            quality = if (line.contains("m3u8", true)) "HLS" else "HD",
                            description = "Поток из подключённого плейлиста M3U ($currentGroup).",
                            posterUrl = currentLogo,
                            streamUrl = line,
                            accentHex = palette[idx % palette.size]
                        )
                    )
                    idx++
                    currentTitle = ""
                    currentGroup = "ТВ"
                    currentLogo = ""
                }
            }
        }
        return list
    }

    private fun extractAttr(extInf: String, attr: String): String {
        val regex = Regex("$attr=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
        return regex.find(extInf)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun demoCatalog(): List<MediaItem> = listOf(
        MediaItem(
            id = "demo_tears_of_steel",
            title = "Слёзы стали",
            type = MediaType.MOVIE,
            year = 2012,
            rating = 8.3,
            genre = "Фантастика, Боевик",
            country = "Нидерланды",
            duration = "12 мин",
            quality = "FHD",
            description = "В футуристическом Амстердаме группа учёных и бойцов пытается остановить восстание роботов, воссоздав воспоминания прошлого.",
            streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            accentHex = "#1D4ED8"
        ),
        MediaItem(
            id = "demo_sintel",
            title = "Синтел",
            type = MediaType.MOVIE,
            year = 2010,
            rating = 8.6,
            genre = "Фэнтези, Приключения",
            country = "Нидерланды",
            duration = "15 мин",
            quality = "FHD",
            description = "Девушка по имени Синтел отправляется в опасное путешествие через пустыни и заснеженные горы, чтобы найти похищенного дракончика.",
            streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            accentHex = "#B45309"
        ),
        MediaItem(
            id = "demo_big_buck_bunny",
            title = "Большой кролик Бак",
            type = MediaType.MOVIE,
            year = 2008,
            rating = 7.9,
            genre = "Мультфильм, Комедия",
            country = "Нидерланды",
            duration = "10 мин",
            quality = "FHD",
            description = "Добродушный гигантский кролик решает проучить трёх наглых лесных грызунов после того, как они переходят все границы.",
            streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            accentHex = "#047857"
        ),
        MediaItem(
            id = "demo_elephants_dream",
            title = "Сон слонов",
            type = MediaType.MOVIE,
            year = 2006,
            rating = 7.4,
            genre = "Фантастика, Сюрреализм",
            country = "Нидерланды",
            duration = "11 мин",
            quality = "HD",
            description = "Двое странников исследуют таинственный гигантский механизм — первый открытый короткометражный фильм студии Blender.",
            streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            accentHex = "#6D28D9"
        ),
        MediaItem(
            id = "demo_series_showcase",
            title = "Истории экрана (Сезон 1)",
            type = MediaType.SERIES,
            year = 2024,
            rating = 8.1,
            genre = "Сборник, Короткометражки",
            country = "США",
            duration = "3 серии",
            quality = "FHD",
            description = "Демонстрационный сериал для проверки переключения серий, сохранения прогресса просмотра и работы встроенного плеера.",
            episodes = listOf(
                Episode(1, "Пламя", "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"),
                Episode(2, "Побег", "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"),
                Episode(3, "Путешествие", "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4")
            ),
            accentHex = "#BE185D"
        ),
        MediaItem(
            id = "demo_channel_cinema",
            title = "KinoHub Демо ТВ",
            type = MediaType.CHANNEL,
            year = 2026,
            rating = 0.0,
            genre = "Кино, Демо",
            country = "Online",
            duration = "LIVE",
            quality = "HD",
            description = "Тестовый канал. Чтобы загрузить свой список ТВ-каналов, добавьте ссылку на плейлист M3U/M3U8 в разделе «Источники».",
            streamUrl = "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
            accentHex = "#0369A1"
        )
    )
}
