package moe.shizuku.plugin.wallyou

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WallYouRotationPolicyTest {
    @Test
    fun sequentialRotationWrapsAroundCandidateList() {
        val candidates = listOf("one", "two", "three")

        assertEquals("one", WallYouRotationPolicy.select(candidates, false, null, 3))
        assertEquals("three", WallYouRotationPolicy.select(candidates, false, null, -1))
    }

    @Test
    fun shuffleAvoidsImmediatelyRepeatingPreviousWallpaperWhenPossible() {
        val candidates = listOf("one", "two", "three")

        repeat(100) {
            assertNotEquals(
                "one",
                WallYouRotationPolicy.select(candidates, true, "one", 0)
            )
        }
    }

    @Test
    fun oneCandidateRemainsSelectable() {
        assertEquals(
            "only",
            WallYouRotationPolicy.select(listOf("only"), true, "only", 99)
        )
    }

    @Test
    fun emptyCandidateListIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            WallYouRotationPolicy.select(emptyList(), true, null, 0)
        }
    }
}
