package io.github.daniele21.localllm.embedded

import io.github.daniele21.localllm.catalog.EmbeddedMedGemmaRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EmbeddedVisionPolicyTest {
    @Test
    fun isolatesMedicalWeightsAndPreservesLegacyQwenCache() {
        val qwen = EmbeddedVisionPolicy.resolve(EmbeddedModelPolicy.INITIAL_MODEL_ID)
        val med = EmbeddedVisionPolicy.resolve(EmbeddedMedGemmaRelease.ID)
        assertEquals("harnex-embedded-vision", qwen.folder)
        assertEquals(668_227_264L, qwen.artifact.sizeBytes)
        assertNotEquals(qwen.folder, med.folder)
        assertNotEquals(qwen.artifact.digest, med.artifact.digest)
        assertEquals(990_372_800L, med.artifact.sizeBytes)
        assertEquals("20a9200140cd7d1d9fd53e050f78ea50b1c50aa8b53752f834e07e95bda0470e", med.artifact.digest.sha256)
        val text = EmbeddedMedGemmaRelease.candidate.artifact.downloadUri
        assertEquals(text.resolve("."), med.artifact.downloadUri.resolve("."))
        assertThrows(IllegalArgumentException::class.java) { EmbeddedVisionPolicy.resolve("unknown") }
    }

    @Test
    fun transferRequiresExplicitOnDemandMode() {
        for (mode in listOf(EmbeddedVisionMode.DISABLED, EmbeddedVisionMode.INSTALLED_ONLY)) {
            assertThrows(IllegalStateException::class.java) { EmbeddedVisionPolicy.requireDownload(mode) }
        }
        EmbeddedVisionPolicy.requireDownload(EmbeddedVisionMode.ON_DEMAND)
    }
}
