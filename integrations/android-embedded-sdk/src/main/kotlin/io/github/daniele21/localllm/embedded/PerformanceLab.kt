package io.github.daniele21.localllm.embedded

/** Fixed prompt and model belong to the caller. Never retain prompts or output in results. */
data class LabMeasurement(
    val tokens: Int,
    val tokensPerSecond: Double,
    val firstTokenMs: Long?,
    val elapsedMs: Long,
    val peakPssKiB: Long,
)

data class LabResult(val threads: Int, val samples: List<LabMeasurement>) {
    val averageSpeed: Double get() = samples.map { it.tokensPerSecond }.average()
}

/** Serial, stateless CPU sweep. Caller owns cancellation, runtime lifetime and thermal guards. */
class PerformanceLab(
    requested: List<Int>,
    val repetitions: Int,
    val tokenLimit: Int,
    available: Int = Runtime.getRuntime().availableProcessors(),
) {
    val profiles = requested.distinct().filter { it <= available }

    init {
        require(requested.size in 1..8 && requested.all { it in 1..8 })
        require(profiles.isNotEmpty())
        require(repetitions in 1..3 && tokenLimit in 32..256)
    }

    /** A zero round is a warm-up and never contributes to the ranking. */
    suspend fun measure(threads: Int, run: suspend (round: Int, limit: Int) -> LabMeasurement): LabResult {
        require(threads in profiles)
        run(0, 12)
        val samples = (1..repetitions).map { round ->
            run(round, tokenLimit).also {
                require(it.tokens >= tokenLimit / 2 && it.tokens <= tokenLimit)
                require(it.tokensPerSecond.isFinite() && it.tokensPerSecond > 0)
            }
        }
        return LabResult(threads, samples)
    }

    fun fastest(results: List<LabResult>): LabResult? = results
        .filter { it.threads in profiles && it.samples.size == repetitions }
        .maxByOrNull { it.averageSpeed }
}
