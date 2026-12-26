package com.desiigna.statement.oz

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ScoutResult(val candidates: List<Business>, val errors: List<String> = emptyList(), val centerLat: Double? = null, val centerLon: Double? = null)

class OzScout {
    suspend fun geocodeAu(postcode: String, suburb: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode("$suburb $postcode Australia".trim(), "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=au&q=$q")
            val body = getJson(url) ?: return@runCatching null
            val arr = JSONArray(body)
            val o = arr.optJSONObject(0) ?: return@runCatching null
            val lat = o.optString("lat").toDoubleOrNull() ?: return@runCatching null
            val lon = o.optString("lon").toDoubleOrNull() ?: return@runCatching null
            lat to lon
        }.getOrNull()
    }

    suspend fun searchNominatim(
        postcode: String,
        suburb: String,
        category: String,
        radiusKm: Double,
        center: Pair<Double, Double>?,
    ): ScoutResult = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode("$category $suburb $postcode Australia".trim(), "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=30&addressdetails=1&countrycodes=au&q=$q")
            val body = getJson(url)
            if (body == null) {
                ScoutResult(emptyList(), listOf("Nominatim: no response"))
            } else {
                val arr = JSONArray(body)
                val out = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i) }.mapNotNull { o ->
                    parseNominatimResult(o, postcode, suburb, category, radiusKm, center)
                }
                ScoutResult(out.distinctBy { it.contentHash }, emptyList(), center?.first, center?.second)
            }
        }.getOrElse { ScoutResult(emptyList(), listOf("Nominatim: ${it.message}")) }
    }

    private fun parseNominatimResult(
        o: JSONObject,
        postcode: String,
        suburb: String,
        category: String,
        radiusKm: Double,
        center: Pair<Double, Double>?,
    ): Business? {
        val lat = o.optString("lat").toDoubleOrNull()
        val lon = o.optString("lon").toDoubleOrNull()
        val withinRadius = center == null || lat == null || lon == null ||
            OzMemoryStore.haversineKm(center.first, center.second, lat, lon) <= radiusKm
        val name = o.optString("display_name").substringBefore(",").trim().ifBlank { o.optString("name") }
        if (!withinRadius || name.isBlank()) return null
        val addr = o.optJSONObject("address")
        val bSuburb = addr?.optString("suburb")?.ifBlank { addr.optString("city_district") }?.ifBlank { addr.optString("town") }?.ifBlank { suburb }.orEmpty()
        val bPc = addr?.optString("postcode")?.ifBlank { postcode }.orEmpty()
        return Business(
            name = name.take(80),
            category = o.optString("type").ifBlank { category }.take(40),
            suburb = bSuburb.take(40),
            postcode = bPc.take(4),
            lat = lat, lon = lon,
            source = "nominatim",
            license = "ODbL/OpenStreetMap",
            sourceUrl = "https://www.openstreetmap.org/${o.optString("osm_type")}/${o.optString("osm_id")}",
        )
    }

    suspend fun searchGooglePlaces(
        apiKey: String,
        postcode: String,
        suburb: String,
        category: String,
        radiusKm: Double,
        center: Pair<Double, Double>?,
    ): ScoutResult = withContext(Dispatchers.IO) {
        when {
            apiKey.isBlank() -> ScoutResult(emptyList(), listOf("Google Places key missing"))
            center == null -> ScoutResult(emptyList(), listOf("Google Places needs geocoded center"))
            else -> runCatching {
                val radiusM = (radiusKm * 1000).toInt().coerceIn(100, 50000)
                val keyword = URLEncoder.encode(category, "UTF-8")
                val url = URL("https://maps.googleapis.com/maps/api/place/nearbysearch/json?location=${center.first},${center.second}&radius=$radiusM&keyword=$keyword&key=${URLEncoder.encode(apiKey, "UTF-8")}")
                val body = getJson(url, userAgent = "Pirax/1.0")
                parseGoogleResponse(body, postcode, suburb, category, center)
            }.getOrElse { ScoutResult(emptyList(), listOf("Google Places: ${it.message}")) }
        }
    }

    private fun parseGoogleResponse(body: String?, postcode: String, suburb: String, category: String, center: Pair<Double, Double>): ScoutResult {
        if (body == null) return ScoutResult(emptyList(), listOf("Google Places: no response"))
        val root = JSONObject(body)
        val status = root.optString("status")
        val ok = status == "OK" || status == "ZERO_RESULTS"
        return if (!ok) {
            ScoutResult(emptyList(), listOf("Google Places: $status ${root.optString("error_message")}"))
        } else {
            val arr = root.optJSONArray("results") ?: JSONArray()
            val out = (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i) }.mapNotNull { o ->
                parseGoogleResult(o, postcode, suburb, category)
            }
            ScoutResult(out.distinctBy { it.contentHash }, emptyList(), center.first, center.second)
        }
    }

    private fun parseGoogleResult(o: JSONObject, postcode: String, suburb: String, category: String): Business? {
        val name = o.optString("name").trim()
        if (name.isBlank()) return null
        val loc = o.optJSONObject("geometry")?.optJSONObject("location")
        val types = o.optJSONArray("types")?.let { t -> (0 until t.length()).joinToString(",") { idx -> t.optString(idx) } }.orEmpty()
        return Business(
            name = name.take(80),
            category = types.substringBefore(",").ifBlank { category }.take(40),
            suburb = suburb.take(40),
            postcode = postcode.take(4),
            lat = loc?.optDouble("lat"), lon = loc?.optDouble("lng"),
            source = "google_places",
            license = "Google Places API terms apply",
            sourceUrl = o.optString("place_id").let { if (it.isBlank()) "" else "https://www.google.com/maps/place/?q=place_id:$it" },
        )
    }

    /** Parse a simple CSV/GeoJSON import. CSV columns: name,category,suburb,postcode,lat,lon,source,license */
    fun parseImport(text: String, defaultSource: String = "import"): List<Business> {
        val trimmed = text.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return parseGeoJson(trimmed, defaultSource)
        return parseCsv(trimmed, defaultSource)
    }

    private fun parseCsv(text: String, defaultSource: String): List<Business> {
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val header = lines.first().split(",").map { it.trim().lowercase() }
        val hasHeader = header.contains("name")
        val start = if (hasHeader) 1 else 0
        fun col(cols: List<String>, name: String, idx: Int): String = header.indexOf(name).takeIf { hasHeader && it >= 0 }?.let { cols.getOrNull(it) } ?: cols.getOrNull(idx).orEmpty()
        return lines.drop(start).mapNotNull { line ->
            val cols = line.split(",").map { it.trim().trim('"') }
            val name = col(cols, "name", 0)
            if (name.isBlank()) return@mapNotNull null
            Business(
                name = name.take(80),
                category = col(cols, "category", 1).take(40),
                suburb = col(cols, "suburb", 2).take(40),
                postcode = col(cols, "postcode", 3).filter { it.isDigit() }.take(4),
                lat = col(cols, "lat", 4).toDoubleOrNull(),
                lon = col(cols, "lon", 5).toDoubleOrNull(),
                source = col(cols, "source", 6).ifBlank { defaultSource },
                license = col(cols, "license", 7),
            )
        }
    }

    private fun parseGeoJson(text: String, defaultSource: String): List<Business> {
        val root = runCatching { JSONObject(text) }.getOrNull()
        val features = root?.optJSONArray("features")
        if (features == null) return emptyList()
        return (0 until features.length()).mapNotNull { i -> features.optJSONObject(i) }.mapNotNull { f ->
            val props = f.optJSONObject("properties") ?: JSONObject()
            val name = props.optString("name").ifBlank { props.optString("title") }
            if (name.isBlank()) {
                null
            } else {
                val geom = f.optJSONObject("geometry")
                val coords = geom?.optJSONArray("coordinates")
                Business(
                    name = name.take(80),
                    category = props.optString("category").ifBlank { props.optString("shop") }.take(40),
                    suburb = props.optString("suburb").ifBlank { props.optString("addr:suburb") }.take(40),
                    postcode = props.optString("postcode").ifBlank { props.optString("addr:postcode") }.filter { it.isDigit() }.take(4),
                    lat = coords?.optDouble(1), lon = coords?.optDouble(0),
                    source = props.optString("source").ifBlank { defaultSource },
                    license = props.optString("license").ifBlank { "check source license" },
                )
            }
        }
    }

    private fun getJson(url: URL, userAgent: String = "Pirax/1.0 (local research; contact=local)"): String? {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000; readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent)
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            stream?.bufferedReader()?.use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
