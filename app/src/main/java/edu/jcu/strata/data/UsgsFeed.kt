package edu.jcu.strata.data

import edu.jcu.strata.domain.Event
import edu.jcu.strata.domain.LessonPlanner
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

fun interface EventFeed {
    suspend fun load(): List<Event>
}

class UsgsFeed : EventFeed {
    override suspend fun load(): List<Event> = withContext(Dispatchers.IO) {
        val connection = URL(URL_STRING).openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 12_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/geo+json, application/json")
            if (connection.responseCode != 200) throw IOException("The USGS feed is temporarily unavailable.")
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val text = StringBuilder()
                val buffer = CharArray(8192)
                var count = reader.read(buffer)
                while (count >= 0) {
                    if (text.length + count > MAX_BODY) throw IOException("The USGS response is too large.")
                    text.append(buffer, 0, count)
                    count = reader.read(buffer)
                }
                text.toString()
            }
            parse(body)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val URL_STRING = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/2.5_day.geojson"
        private const val MAX_BODY = 4_000_000

        internal fun parse(json: String): List<Event> {
            val features = try {
                val root = JSONObject(json)
                if (root.optString("type") != "FeatureCollection") throw IOException("Unexpected feed format.")
                root.getJSONArray("features")
            } catch (error: JSONException) {
                throw IOException("The USGS feed could not be read.", error)
            }
            val events = buildList {
                for (index in 0 until features.length()) {
                    val feature = features.optJSONObject(index) ?: continue
                    val properties = feature.optJSONObject("properties") ?: continue
                    if (properties.optString("type") != "earthquake") continue
                    val geometry = feature.optJSONObject("geometry") ?: continue
                    if (geometry.optString("type") != "Point") continue
                    val coordinates = geometry.optJSONArray("coordinates") ?: continue
                    val id = (feature.opt("id") as? String)?.trim().orEmpty()
                    val place = (properties.opt("place") as? String)?.trim().orEmpty()
                    val magnitude = (properties.opt("mag") as? Number)?.toDouble() ?: continue
                    val depth = (coordinates.opt(2) as? Number)?.toDouble() ?: continue
                    val time = (properties.opt("time") as? Number)?.toLong() ?: continue
                    add(Event(id, place, magnitude, depth, time))
                }
            }
            return LessonPlanner.prepare(events)
        }
    }
}
