package io.github.daniele21.localllm.embedded

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

class PerformanceLabTest {
    @Test
    fun filtersUnavailableCoresAndInvalidConfigurations() {
        val lab = PerformanceLab(listOf(4, 2, 4, 6), 2, 64, 4)
        assertEquals(listOf(4, 2), lab.profiles)
        assertNull(lab.fastest(emptyList()))
        assertTrue(runCatching { PerformanceLab(listOf(0), 1, 64) }.isFailure)
    }

    @Test
    fun excludesWarmupAndIncompleteProfiles() {
        val lab = PerformanceLab(listOf(2, 4), 2, 64, 4)
        var finished = false
        val test: suspend () -> Unit = {
            val result = lab.measure(2) { index, limit ->
                LabMeasurement(limit, if (index == 0) 99.0 else 3.0, null, 50, 20)
            }
            assertEquals(3.0, result.averageSpeed, 0.001)
            assertEquals(2, lab.fastest(listOf(result, LabResult(4, emptyList())))?.threads)
            assertTrue(runCatching { lab.measure(4) { _, _ -> LabMeasurement(1, 9.0, null, 12, 0) } }.isFailure)
            finished = true
        }
        test.startCoroutine(object : Continuation<Unit> {
            override val context = EmptyCoroutineContext
            override fun resumeWith(result: Result<Unit>) = result.getOrThrow()
        })
        assertTrue(finished)
    }
}
