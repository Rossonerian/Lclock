package app.lclock.ui

import app.lclock.ui.screens.SINGLE_PANE_CITY_HEADER_COUNT
import app.lclock.ui.screens.TWO_PANE_CITY_HEADER_COUNT
import app.lclock.ui.screens.cityMoveBounds
import app.lclock.ui.screens.listIndexToCityIndex
import app.lclock.ui.screens.moveItemInList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CityReorderTest {

    @Test
    fun mapsFirstAndLastCityIndexesInSinglePane() {
        val headerCount = SINGLE_PANE_CITY_HEADER_COUNT
        val cityCount = 5
        assertEquals(0, listIndexToCityIndex(headerCount, headerCount, cityCount))
        assertEquals(4, listIndexToCityIndex(headerCount + cityCount - 1, headerCount, cityCount))
    }

    @Test
    fun mapsFirstAndLastCityIndexesInTwoPane() {
        val headerCount = TWO_PANE_CITY_HEADER_COUNT
        val cityCount = 3
        assertEquals(0, listIndexToCityIndex(headerCount, headerCount, cityCount))
        assertEquals(2, listIndexToCityIndex(headerCount + cityCount - 1, headerCount, cityCount))
    }

    @Test
    fun oneStepMoveMapsCorrectly() {
        val headerCount = SINGLE_PANE_CITY_HEADER_COUNT
        val bounds = cityMoveBounds(
            fromListIndex = headerCount,
            toListIndex = headerCount + 1,
            headerCount = headerCount,
            cityCount = 4,
        )
        assertEquals(0 to 1, bounds)

        val reordered = moveItemInList(listOf("London", "New York", "Tokyo", "Sydney"), 0, 1)
        assertEquals(listOf("New York", "London", "Tokyo", "Sydney"), reordered)
    }

    @Test
    fun firstToLastAndLastToFirstMoves() {
        val headerCount = SINGLE_PANE_CITY_HEADER_COUNT
        val cities = listOf("London", "New York", "Tokyo")

        val firstToLast = cityMoveBounds(headerCount, headerCount + 2, headerCount, cities.size)
        assertEquals(0 to 2, firstToLast)
        assertEquals(listOf("New York", "Tokyo", "London"), moveItemInList(cities, 0, 2))

        val lastToFirst = cityMoveBounds(headerCount + 2, headerCount, headerCount, cities.size)
        assertEquals(2 to 0, lastToFirst)
        assertEquals(listOf("Tokyo", "London", "New York"), moveItemInList(cities, 2, 0))
    }

    @Test
    fun outOfRangeAndNoOpMovesReturnNullOrUnchanged() {
        val headerCount = SINGLE_PANE_CITY_HEADER_COUNT
        val cities = listOf("London", "New York")

        // Header items before cities
        assertNull(listIndexToCityIndex(0, headerCount, cities.size))
        assertNull(listIndexToCityIndex(headerCount - 1, headerCount, cities.size))
        // Negative or past end
        assertNull(listIndexToCityIndex(-1, headerCount, cities.size))
        assertNull(listIndexToCityIndex(headerCount + cities.size, headerCount, cities.size))
        // Empty cities
        assertNull(listIndexToCityIndex(headerCount, headerCount, 0))

        // Dragging onto header or past end
        assertNull(cityMoveBounds(headerCount, headerCount - 1, headerCount, cities.size))
        assertNull(cityMoveBounds(headerCount, headerCount + cities.size, headerCount, cities.size))
        // Same index
        assertNull(cityMoveBounds(headerCount, headerCount, headerCount, cities.size))

        // moveItemInList out-of-range
        assertEquals(cities, moveItemInList(cities, -1, 1))
        assertEquals(cities, moveItemInList(cities, 0, 5))
        assertEquals(cities, moveItemInList(cities, 1, 1))
    }
}
