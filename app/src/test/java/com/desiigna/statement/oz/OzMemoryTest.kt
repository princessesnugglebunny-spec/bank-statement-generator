package com.desiigna.statement.oz

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OzMemoryTest {
    @Test
    fun `sha256 is deterministic`() {
        val a = OzHash.sha256("hello|world")
        val b = OzHash.sha256("hello|world")
        val c = OzHash.sha256("hello|world2")
        assertEquals(a, b)
        assertTrue(a != c)
        assertEquals(64, a.length)
    }

    @Test
    fun `business model round trips json`() {
        val b = Business(name = "Cafe One", category = "cafe", suburb = "Surry Hills", postcode = "2010", lat = -33.88, lon = 151.21, source = "import", license = "CC-BY")
        val restored = Business.fromJson(b.toJson())
        assertEquals(b.name, restored.name)
        assertEquals(b.postcode, restored.postcode)
        assertEquals(b.contentHash, restored.contentHash)
        assertEquals(b.lat, restored.lat)
    }

    @Test
    fun `csv import parses businesses`() {
        val csv = """name,category,suburb,postcode,lat,lon,source,license
Woolworths,supermarket,Surry Hills,2010,-33.88,151.21,osm,ODbL
Local Cafe,cafe,Surry Hills,2010,-33.881,151.211,osm,ODbL
"""
        val items = OzScout().parseImport(csv)
        assertEquals(2, items.size)
        assertEquals("Woolworths", items[0].name)
        assertEquals("2010", items[0].postcode)
        assertEquals("cafe", items[1].category)
        assertEquals("Local Cafe", items[1].name)
    }

    @Test
    fun `geojson import parses businesses`() {
        val json = """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"name":"Test Shop","category":"shop","suburb":"Newtown","postcode":"2042"},"geometry":{"type":"Point","coordinates":[151.18,-33.9]}}]}"""
        val items = OzScout().parseImport(json)
        assertEquals(1, items.size)
        assertEquals("Test Shop", items[0].name)
        assertEquals("2042", items[0].postcode)
    }

    @Test
    fun `haversine is stable`() {
        val km = OzMemoryStore.haversineKm(-33.8688, 151.2093, -33.8731, 151.2070) // Sydney CBD short distance
        assertTrue(km > 0.3 && km < 1.0, "expected ~0.5km got $km")
    }
}
