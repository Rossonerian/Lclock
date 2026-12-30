package app.lclock.ui.sheets

import android.content.res.AssetManager
import app.lclock.core.CatalogueCity
import app.lclock.core.readCityCatalogue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId
import java.util.zip.GZIPInputStream

internal object OfflineCityCatalogue {
    @Volatile private var cached: List<CatalogueCity>? = null

    suspend fun load(assets: AssetManager): List<CatalogueCity> = withContext(Dispatchers.IO) {
        cached ?: GZIPInputStream(assets.open("world-cities.tsv.gzip")).reader(Charsets.UTF_8).use { reader ->
            // Thousands of cities share a few hundred time zones, so look each one up once.
            val zones = HashMap<String, ZoneId?>()
            readCityCatalogue(reader) { id ->
                zones.getOrPut(id) { runCatching { ZoneId.of(id) }.getOrElse {
                    // Android's ICU may retain an older canonical spelling (e.g. Kiev/Kyiv).
                    runCatching { ZoneId.of(android.icu.util.TimeZone.getCanonicalID(id) ?: id) }.getOrNull()
                } }
            }
        }.also { cached = it }
    }
}
