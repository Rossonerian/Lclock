package app.lclock.ui.screens

internal const val SINGLE_PANE_CITY_HEADER_COUNT = 3
internal const val TWO_PANE_CITY_HEADER_COUNT = 1

/**
 * Maps a LazyColumn item index to a city list index, accounting for [headerCount] items
 * preceding the city rows. Returns null when the index is outside the city range.
 */
internal fun listIndexToCityIndex(
    listIndex: Int,
    headerCount: Int,
    cityCount: Int,
): Int? {
    if (headerCount < 0 || cityCount <= 0) return null
    val cityIndex = listIndex - headerCount
    return cityIndex.takeIf { it in 0 until cityCount }
}

/**
 * Converts LazyColumn drag endpoints to a validated `(fromCityIndex, toCityIndex)` pair.
 * Returns null if either endpoint is outside the city rows or if no movement occurred.
 */
internal fun cityMoveBounds(
    fromListIndex: Int,
    toListIndex: Int,
    headerCount: Int,
    cityCount: Int,
): Pair<Int, Int>? {
    val fromCity = listIndexToCityIndex(fromListIndex, headerCount, cityCount) ?: return null
    val toCity = listIndexToCityIndex(toListIndex, headerCount, cityCount) ?: return null
    if (fromCity == toCity) return null
    return fromCity to toCity
}

/**
 * Reorders [items] by moving the element at [fromIndex] to [toIndex].
 * Returns [items] unchanged if either index is out of range or equal.
 */
internal fun <T> moveItemInList(
    items: List<T>,
    fromIndex: Int,
    toIndex: Int,
): List<T> {
    if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
        return items
    }
    return items.toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }
}
