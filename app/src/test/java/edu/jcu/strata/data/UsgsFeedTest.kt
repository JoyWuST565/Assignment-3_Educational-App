package edu.jcu.strata.data

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class UsgsFeedTest {
    @Test fun parserUsesDepthCoordinateAndSkipsMissingOrUnrelatedRecords() {
        val feature = """{"id":"us1","properties":{"type":"earthquake","place":"Basin","mag":3.13,"time":60021},
            "geometry":{"type":"Point","coordinates":[100.2,-12.0,18.61]}}"""
        val rows = listOf(
            feature, feature, feature.replace("earthquake","explosion"),
            feature.replace("\"Basin\"", "null"), feature.replace("18.61", "null")
        )
        val json = """{"type":"FeatureCollection","features":[${rows.joinToString()}]}"""
        val result = UsgsFeed.parse(json)
        assertEquals(1, result.size)
        assertEquals(18.6, result.single().depthKm, 0.0)
        assertEquals(3.1, result.single().magnitude, 0.0)
        assertEquals(60_000L, result.single().timeMillis)
    }

    @Test fun acceptsAValidEmptyCollectionForRepositoryValidation() {
        val empty = UsgsFeed.parse("""{"type":"FeatureCollection","features":[]}""")
        assertEquals(0, empty.size)
    }

    @Test(expected = IOException::class)
    fun rejectsInvalidEnvelope() {
        UsgsFeed.parse("""{"type":"FeatureCollection","features":null}""")
    }
}
