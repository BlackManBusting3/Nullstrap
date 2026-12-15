package com.chevstrap.rbx.utility.fflags

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastFlagValidatorTest {

    private val allowlist = setOf("FFlagAllowed", "DFIntAllowed")

    @Test
    fun validationOffAllowsEverything() {
        val flags = mapOf("FFlagUnknown" to "true")
        assertTrue(FastFlagValidator.isAllowed("FFlagUnknown", allowlist, false))
        assertTrue(FastFlagValidator.disallowedFlags(flags, allowlist, false).isEmpty())
    }

    @Test
    fun validationOnFlagsUnknownKeys() {
        val flags = mapOf("FFlagUnknown" to "true", "FFlagAllowed" to "true")
        assertEquals(listOf("FFlagUnknown"), FastFlagValidator.disallowedFlags(flags, allowlist))
        assertFalse(FastFlagValidator.isAllowed("FFlagUnknown", allowlist, true))
        assertTrue(FastFlagValidator.isAllowed(" FFlagAllowed ", allowlist, true))
    }

    @Test
    fun cleanRemovesDisallowedAndNormalizesKeys() {
        val flags = linkedMapOf(
            " FFlagAllowed " to "true",
            "FFlagUnknown" to "false",
            "" to "ignored"
        )
        val cleaned = FastFlagValidator.clean(flags, allowlist)
        assertEquals(mapOf("FFlagAllowed" to "true"), cleaned)
    }

    @Test
    fun summaryReportsCounts() {
        val flags = mapOf("FFlagAllowed" to "1", "FFlagUnknown" to "2", "Other" to "3")
        val summary = FastFlagValidator.summary(flags, allowlist, true)
        assertTrue(summary.contains("2 of 3"))
    }
}
