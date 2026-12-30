package app.lclock.core

import java.io.Reader
import java.text.Normalizer
import java.time.ZoneId
import java.util.Locale

private val combiningMarks = Regex("\\p{M}+")

internal fun normalizeCitySearch(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD)
    .replace(combiningMarks, "").lowercase(Locale.ROOT).trim()

/**
 * One searchable city. The list holds over 34,000 of these, so each keeps a single search string
 * instead of a set of names: with sets the list did not fit in a phone's app memory.
 */
internal class CatalogueCity(val location: WorldCity, val countryCode: String, names: Collection<String>) {
    // Each name sits between line breaks, then the region, country code and time zone follow.
    private val searchText: String
    private val namesEnd: Int

    init {
        val normalizedNames = "\n" + normalizeCitySearch(names.joinToString("\n")) + "\n"
        namesEnd = normalizedNames.length
        searchText = normalizedNames + normalizeCitySearch("${location.region}\n$countryCode\n${location.zone.id}")
    }

    /** True when [query], already normalized, is one of this city's names. */
    fun hasExactName(query: String): Boolean {
        val at = searchText.indexOf("\n$query\n")
        return at >= 0 && at + query.length + 2 <= namesEnd
    }

    fun matches(tokens: List<String>): Boolean = tokens.all { it in searchText }
}

/**
 * Population-ordered GeoNames records. Malformed records throw. A city whose time zone is newer
 * than the phone's time zone data is left out, because its time cannot be shown and one such
 * city must not hide the whole list.
 */
internal fun readCityCatalogue(reader: Reader, resolveZone: (String) -> ZoneId? = ZoneId::of): List<CatalogueCity> =
    reader.buffered().lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
        val f = line.split('\t')
        require(f.size == 9) { "Invalid city catalogue record" }
        val zone = resolveZone(f[4]) ?: return@mapNotNull null
        val city = WorldCity(zone, f[1], f[2], "geonames:${f[0]}", f[5].toDouble(), f[6].toDouble())
        require(city.latitude!! in -90.0..90.0 && city.longitude!! in -180.0..180.0)
        CatalogueCity(city, f[3], (f[8].split('|') + city.city).filter { it.isNotBlank() }.toSet())
    }.toList()

private val suggestedCityIds = listOf("2643743", "1850147", "5128581", "2988507", "1880252", "2147714", "5368361", "292223")
    .map { "geonames:$it" }

internal fun searchCityCatalogue(all: List<CatalogueCity>, existing: List<WorldCity>, query: String): List<WorldCity> {
    val q = normalizeCitySearch(query)
    val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val matches = all.asSequence().filter { entry -> entry.matches(tokens) }
        .filterNot { entry -> existing.any { it.sameLocation(entry.location) } }
    if (q.isEmpty()) return matches.sortedBy {
        suggestedCityIds.indexOf(it.location.id).let { rank -> if (rank < 0) Int.MAX_VALUE else rank }
    }.take(6).map { it.location }.toList()
    // Exact names take precedence over aliases containing the query and country-wide matches.
    return matches.sortedBy { entry ->
        when {
            entry.hasExactName(q) -> 0
            normalizeCitySearch(entry.location.city).startsWith(q) -> 1
            else -> 2
        }
    }.take(if (q.isEmpty()) 6 else 200).map { it.location }.toList()
}
