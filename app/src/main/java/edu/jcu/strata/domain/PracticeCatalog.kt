package edu.jcu.strata.domain

/** Fictional observations for offline practice. Times are milliseconds since the Unix epoch. */
object PracticeCatalog {
    private const val MIDNIGHT_UTC = 1_767_225_600_000L // 1 January 2026

    val events = listOf(
        Event("p01", "Alder Basin", 3.2, 12.0, MIDNIGHT_UTC - 42 * 60_000L),
        Event("p02", "Juniper Ridge", 4.6, 84.5, MIDNIGHT_UTC + 16 * 60_000L),
        Event("p03", "Slate Valley", 3.7, 18.2, MIDNIGHT_UTC + 89 * 60_000L),
        Event("p04", "Copper Inlet", 5.1, 41.6, MIDNIGHT_UTC + 123 * 60_000L),
        Event("p05", "Cedar Shelf", 4.1, 125.8, MIDNIGHT_UTC + 202 * 60_000L),
        Event("p06", "Willow Sound", 2.8, 6.4, MIDNIGHT_UTC + 259 * 60_000L),
        Event("p07", "Fern Plateau", 4.9, 32.1, MIDNIGHT_UTC + 313 * 60_000L),
        Event("p08", "Quartz Bay", 3.5, 63.7, MIDNIGHT_UTC + 390 * 60_000L)
    )
}
