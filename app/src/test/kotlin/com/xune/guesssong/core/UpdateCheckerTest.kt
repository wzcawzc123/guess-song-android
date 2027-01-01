package com.xune.guesssong.core

import com.xune.guesssong.data.UpdateChecker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun semverCompareWorks() {
        assertTrue(UpdateChecker.isNewer("2.1.1", "2.1.0"))
        assertTrue(UpdateChecker.isNewer("2.2.0", "2.1.9"))
        assertTrue(UpdateChecker.isNewer("3.0.0", "2.9.9"))
        assertTrue(UpdateChecker.isNewer("v2.1.1", "2.1.0"))
        assertFalse(UpdateChecker.isNewer("2.1.0", "2.1.0"))
        assertFalse(UpdateChecker.isNewer("2.0.9", "2.1.0"))
        assertFalse(UpdateChecker.isNewer("2.1.0", "2.1.1"))
    }
}
