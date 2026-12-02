package com.example

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PipEligibilityTest {

    @Test
    fun `shouldEnterPipOnUserLeave returns true when active navigation is running`() {
        assertTrue(shouldEnterPipOnUserLeave(isNavigating = true))
    }

    @Test
    fun `shouldEnterPipOnUserLeave returns false when active navigation is not running`() {
        assertFalse(shouldEnterPipOnUserLeave(isNavigating = false))
    }
}
