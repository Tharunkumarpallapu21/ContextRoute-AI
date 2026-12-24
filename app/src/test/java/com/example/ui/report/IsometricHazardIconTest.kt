package com.example.ui.report

import com.example.data.model.HazardCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IsometricHazardIconTest {
    @Test fun everyHazardHasDistinctArtwork() {
        val resources = HazardCategory.entries.map(::hazardIllustrationResource)
        assertEquals(13, resources.size)
        assertTrue(resources.all { it != 0 })
        assertEquals(resources.size, resources.toSet().size)
    }
}
