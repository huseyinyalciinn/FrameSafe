package com.huseyindev.framesafe.data.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogVersionComparatorTest {

    @Test
    fun `newer date segment is detected`() {
        assertTrue(CatalogVersionComparator.isNewer("2026.12.15.1", "2026.12.13.1"))
        assertFalse(CatalogVersionComparator.isNewer("2026.12.13.1", "2026.12.15.1"))
    }

    @Test
    fun `numeric comparison avoids lexicographical bug`() {
        assertTrue(CatalogVersionComparator.isNewer("2026.12.13.10", "2026.12.13.2"))
        assertFalse(CatalogVersionComparator.isNewer("2026.12.13.2", "2026.12.13.10"))
    }

    @Test
    fun `equal versions return zero`() {
        assertEquals(0, CatalogVersionComparator.compare("2026.12.13.1", "2026.12.13.1"))
        assertEquals(0, CatalogVersionComparator.compare("2026.12.13", "2026.12.13.0"))
        assertFalse(CatalogVersionComparator.isNewer("2026.12.13.1", "2026.12.13.1"))
    }
}
