package moe.shizuku.plugin.wallyou

/**
 * Deterministic selection policy shared by scheduled and manually-triggered rotation.
 * Keeping it pure makes rotation behavior testable without Android framework services.
 */
internal object WallYouRotationPolicy {
    fun select(
        candidates: List<String>,
        shuffle: Boolean,
        lastSelected: String?,
        sequentialIndex: Int
    ): String {
        require(candidates.isNotEmpty()) { "At least one wallpaper candidate is required" }
        if (!shuffle) return candidates[Math.floorMod(sequentialIndex, candidates.size)]

        val fresh = if (candidates.size > 1 && lastSelected != null) {
            candidates.filterNot { it == lastSelected }
        } else {
            candidates
        }
        return fresh.random()
    }
}
