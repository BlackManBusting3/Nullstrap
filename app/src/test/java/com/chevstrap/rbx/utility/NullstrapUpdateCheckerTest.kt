package com.chevstrap.rbx.utility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NullstrapUpdateCheckerTest {
    @Test fun comparesReleaseVersionsNumerically() {
        assertTrue(NullstrapUpdateChecker.isNewer("v.2.0.2", "2.0.1"))
        assertTrue(NullstrapUpdateChecker.isNewer("v2.1.0", "2.0.9"))
        assertFalse(NullstrapUpdateChecker.isNewer("v.2.0.1", "2.0.2"))
        assertFalse(NullstrapUpdateChecker.isNewer("v.2.0.2", "2.0.2"))
        assertFalse(NullstrapUpdateChecker.isNewer("bad-tag", "2.0.2"))
    }
}
