package app.lclock.ui.sheets

import app.lclock.core.CatalogueCity
import app.lclock.core.*
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.zip.GZIPInputStream

class LocationChoicesTest {
    companion object {
        private fun asset(name: String) = File("src/main/assets/$name")
        private val cities by lazy {
            GZIPInputStream(asset("world-cities.tsv.gzip").inputStream()).reader().use { readCityCatalogue(it) }
        }
        // Read straight from the file, so the search is checked against every bundled name.
        private val aliases by lazy {
            GZIPInputStream(asset("world-cities.tsv.gzip").inputStream()).reader().useLines { lines ->
                lines.filter { it.isNotBlank() }.map { it.split('\t') }
                    .associate { f -> "geonames:${f[0]}" to f[8].split('|').filter { it.isNotBlank() } }
            }
        }
    }

    @Test fun exactNameMatchesWholeNamesOnlyAndNotRegionOrCountry() {
        val entry = CatalogueCity(
            WorldCity(java.time.ZoneId.of("Europe/London"), "London", "England", "geonames:2", 51.5, -0.1),
            "GB",
            listOf("London", "Londres"),
        )
        assertTrue(entry.hasExactName("london"))
        assertTrue(entry.hasExactName("londres"))
        assertFalse(entry.hasExactName("lond"))
        assertFalse(entry.hasExactName("gb"))
        assertFalse(entry.hasExactName("england"))
    }

    @Test fun cityWithATimeZoneUnknownToThePhoneIsLeftOutAndTheRestStillLoad() {
        val lines = "1\tCoyhaique\tAysen, Chile\tCL\tAmerica/Coyhaique\t-45.5\t-72.0\t50000\tCoyhaique\n" +
            "2\tLondon\tEngland\tGB\tEurope/London\t51.5\t-0.1\t9000000\tLondon\n"
        val loaded = readCityCatalogue(lines.reader()) { id ->
            if (id == "America/Coyhaique") null else java.time.ZoneId.of(id)
        }
        assertEquals(listOf("London"), loaded.map { it.location.city })
    }

    @Test fun everyBundledRecordHasUniqueIdentityValidZoneAndCoordinatesAndCountryCoverageIsUnchanged() {
        val manifest = JSONObject(asset("world-cities-manifest.json").readText())
        assertEquals(manifest.getInt("cities"), cities.size)
        assertEquals(cities.size, cities.map { it.location.id }.toSet().size)
        val counts = cities.groupingBy { it.countryCode }.eachCount()
        val expected = manifest.getJSONObject("countries")
        assertEquals(expected.length(), counts.size)
        expected.keys().forEach { assertEquals(it, expected.getInt(it), counts[it]) }
        for (entry in cities) {
            val city = entry.location
            assertTrue(city.city.isNotBlank())
            assertTrue(city.region.isNotBlank())
            assertTrue(city.latitude!! in -90.0..90.0)
            assertTrue(city.longitude!! in -180.0..180.0)
            assertTrue(aliases.getValue(city.id).isNotEmpty())
            city.timeAt(Instant.parse("2026-01-01T00:00:00Z").toEpochMilli())
            city.timeAt(Instant.parse("2026-07-01T00:00:00Z").toEpochMilli())
        }
    }

    @Test fun everyBundledCityAndAliasMatchesTheProductionSearchPredicate() {
        for (entry in cities) {
            for (name in aliases.getValue(entry.location.id) + entry.location.city + entry.location.region + entry.countryCode) {
                val tokens = normalizeCitySearch(name).split(Regex("\\s+")).filter { it.isNotEmpty() }
                assertTrue("Unsearchable name: $name (${entry.location.id})", entry.matches(tokens))
            }
        }
    }

    @Test fun independentMajorCityAndCapitalExamplesAreSearchable() {
        // Deliberately maintained separately from the generator and its input data.
        val examples = mapOf(
            "Mumbai" to "IN", "Delhi" to "IN", "Chennai" to "IN", "Kolkata" to "IN",
            "Bangalore" to "IN", "Bombay" to "IN", "Karachi" to "PK", "Lahore" to "PK",
            "Islamabad" to "PK", "Rawalpindi" to "PK", "Dhaka" to "BD", "Kathmandu" to "NP",
            "Colombo" to "LK", "Kabul" to "AF", "Thimphu" to "BT", "Male" to "MV",
            "Tokyo" to "JP", "Beijing" to "CN", "Seoul" to "KR", "Bangkok" to "TH",
            "Jakarta" to "ID", "Manila" to "PH", "Hanoi" to "VN", "Singapore" to "SG",
            "London" to "GB", "Paris" to "FR", "Berlin" to "DE", "Rome" to "IT",
            "Kyiv" to "UA", "Cairo" to "EG", "Nairobi" to "KE", "Lagos" to "NG",
            "Accra" to "GH", "Pretoria" to "ZA", "Ottawa" to "CA", "New York" to "US",
            "Mexico City" to "MX", "Brasilia" to "BR", "Buenos Aires" to "AR",
            "Canberra" to "AU", "Wellington" to "NZ", "Suva" to "FJ", "Apia" to "WS",
            "Reykjavik" to "IS", "Vatican City" to "VA", "Funafuti" to "TV"
        )
        for ((query, country) in examples) {
            val ids = cities.filter { it.countryCode == country }.map { it.location.id }.toSet()
            assertTrue("Missing $query ($country)", searchCityCatalogue(cities, emptyList(), query).any { it.id in ids })
        }
    }

    @Test fun countrySearchesAndAccentInsensitiveSearchWork() {
        for (country in listOf("India", "Pakistan", "France", "United States", "Brazil", "South Africa", "New Zealand")) {
            assertTrue(country, searchCityCatalogue(cities, emptyList(), country).isNotEmpty())
        }
        assertEquals(searchCityCatalogue(cities, emptyList(), "São Paulo").first().id,
            searchCityCatalogue(cities, emptyList(), " sao PAULO ").first().id)
        assertTrue(searchCityCatalogue(cities, emptyList(), "no-such-city-xyz").isEmpty())
    }

    @Test fun sharedTimezoneCitiesRemainDistinctAndOnlySavedLocationIsExcluded() {
        val mumbai = searchCityCatalogue(cities, emptyList(), "Mumbai").first()
        val delhi = searchCityCatalogue(cities, emptyList(), "Delhi").first()
        assertEquals(mumbai.zone, delhi.zone)
        assertNotEquals(mumbai.id, delhi.id)
        assertFalse(mumbai.sameLocation(delhi))
        assertFalse(searchCityCatalogue(cities, listOf(mumbai), "Mumbai").any { it.id == mumbai.id })
        assertTrue(searchCityCatalogue(cities, listOf(mumbai), "Delhi").any { it.id == delhi.id })
        val legacy = WorldCity(ZoneId.of("Asia/Calcutta"), "Mumbai", "Asia")
        assertTrue(legacy.sameLocation(mumbai))
        assertFalse(searchCityCatalogue(cities, listOf(legacy), "Mumbai").any { it.id == mumbai.id })
    }
}
