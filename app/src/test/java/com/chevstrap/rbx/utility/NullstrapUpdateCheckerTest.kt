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

    @Test fun warningStopsAfterThreeIgnoresAndResetsForNewRelease() {
        assertTrue(NullstrapUpdateChecker.shouldShowWarning("v2.0.4", null, 0))
        assertTrue(NullstrapUpdateChecker.shouldShowWarning("v2.0.4", "v2.0.4", 2))
        assertFalse(NullstrapUpdateChecker.shouldShowWarning("v2.0.4", "v2.0.4", 3))
        assertTrue(NullstrapUpdateChecker.shouldShowWarning("v2.0.5", "v2.0.4", 3))
    }

    @Test fun previewAccessUsesApprovedDiscordIds() {
        assertTrue(NullstrapUpdateChecker.isPreviewTester("552862591286771724"))
        assertTrue(NullstrapUpdateChecker.isPreviewTester("567808001763704853"))
        assertTrue(NullstrapUpdateChecker.isPreviewTester("1098248637789786165"))
        assertFalse(NullstrapUpdateChecker.isPreviewTester("his_starlight"))
        assertFalse(NullstrapUpdateChecker.isPreviewTester("0"))
    }
}
