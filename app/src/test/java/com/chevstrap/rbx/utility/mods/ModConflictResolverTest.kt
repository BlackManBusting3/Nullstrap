package com.chevstrap.rbx.utility.mods

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModConflictResolverTest {

    @Test
    fun keepsHighestPriorityModPerTarget() {
        val mods = listOf(
            ModTarget("font-a", "font", priority = 1),
            ModTarget("font-b", "font", priority = 5),
            ModTarget("sky-a", "sky", priority = 0)
        )

        val resolution = ModConflictResolver.resolve(mods)
        assertEquals(listOf("font-b", "sky-a"), resolution.enabled)
        assertEquals(listOf("font-a"), resolution.disabled)
        assertEquals(1, resolution.conflicts.size)
        assertEquals("font-b", resolution.conflicts.first().winner)
    }

    @Test
    fun tieBreaksOnLaterDeclaration() {
        val mods = listOf(
            ModTarget("first", "texture", priority = 2),
            ModTarget("second", "texture", priority = 2)
        )
        val resolution = ModConflictResolver.resolve(mods)
        assertEquals(listOf("second"), resolution.enabled)
        assertEquals(listOf("first"), resolution.disabled)
    }

    @Test
    fun disabledModsAreIgnored() {
        val mods = listOf(
            ModTarget("a", "sound", priority = 9, enabled = false),
            ModTarget("b", "sound", priority = 0, enabled = true)
        )
        val resolution = ModConflictResolver.resolve(mods)
        assertEquals(listOf("b"), resolution.enabled)
        assertTrue(resolution.disabled.isEmpty())
        assertTrue(resolution.conflicts.isEmpty())
    }

    @Test
    fun differentTargetsDoNotConflict() {
        val mods = listOf(
            ModTarget("a", "font"),
            ModTarget("b", "death-sound"),
            ModTarget("c", "skybox")
        )
        val resolution = ModConflictResolver.resolve(mods)
        assertEquals(listOf("a", "b", "c"), resolution.enabled)
        assertTrue(resolution.conflicts.isEmpty())
    }
}
