package com.chevstrap.rbx.utility.mods

/**
 * A mod that writes into a shared target slot (e.g. a font, death sound, skybox or texture).
 * Two enabled mods targeting the same slot conflict because only one can win.
 */
data class ModTarget(
    val id: String,
    val target: String,
    val priority: Int = 0,
    val enabled: Boolean = true
)

data class ModConflict(
    val target: String,
    val winner: String,
    val disabled: List<String>
)

data class ModResolution(
    val enabled: List<String>,
    val disabled: List<String>,
    val conflicts: List<ModConflict>
)

/**
 * Deterministic conflict resolution: within a target slot the enabled mod with the highest
 * priority wins; ties go to the mod declared later (most recently added). Pure and unit tested.
 */
object ModConflictResolver {

    fun resolve(mods: List<ModTarget>): ModResolution {
        val enabled = mods.filter { it.enabled }
        val conflicts = mutableListOf<ModConflict>()
        val winners = mutableListOf<String>()
        val losers = mutableListOf<String>()

        enabled.groupBy { it.target.trim().lowercase() }
            .filterKeys { it.isNotEmpty() }
            .forEach { (target, group) ->
                val ordered = group.withIndex()
                    .sortedWith(compareByDescending<IndexedValue<ModTarget>> { it.value.priority }.thenByDescending { it.index })
                val winner = ordered.first()
                winners.add(winner.value.id)
                val dropped = ordered.drop(1).map { it.value.id }
                if (dropped.isNotEmpty()) {
                    losers.addAll(dropped)
                    conflicts.add(
                        ModConflict(
                            target = target,
                            winner = winner.value.id,
                            disabled = dropped
                        )
                    )
                }
            }

        return ModResolution(
            enabled = mods.filter { it.enabled && it.id in winners }.map { it.id },
            disabled = losers,
            conflicts = conflicts
        )
    }
}
