package io.github.daniele21.localllm.embedded

import io.github.daniele21.localllm.contracts.ConversationMessage
import io.github.daniele21.localllm.contracts.ConversationRole
import io.github.daniele21.localllm.contracts.GenerationInput
import io.github.daniele21.localllm.models.OutputMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EmbeddedModelPolicyTest {
    @Test
    fun mapsTheOriginalQwenModelToStatelessTextInference() {
        val resolved =
            EmbeddedModelPolicy.resolve(
                EmbeddedConfiguration(
                    modelId = EmbeddedModelPolicy.INITIAL_MODEL_ID,
                    systemInstructions = "Only answer questions in Italian.",
                ),
                availableProcessors = 16,
            )

        assertEquals("harnex-embedded", resolved.binding.applicationId.value)
        assertEquals("local-text-generation", resolved.binding.useCaseId.value)
        assertEquals("qwen35", resolved.model.artifact.architecture)
        assertEquals("Q4_K_M", resolved.model.artifact.quantization)
        assertEquals(4, resolved.model.cpuThreads)
        assertEquals(OutputMode.TEXT, resolved.useCase.outputMode)
        assertEquals("Only answer questions in Italian.", resolved.useCase.systemPrompt)
        assertFalse(resolved.useCase.cachePolicy.reuseStatelessContext)
        assertFalse(resolved.useCase.cachePolicy.enableDeterministicResultCache)
    }

    @Test
    fun resolvesMedGemmaWithoutQwenGenerationSettingsOrArtifactFallback() {
        val id = "medgemma-2-e4b-it-ud-q3-k-xl"
        assertEquals(listOf(EmbeddedModelPolicy.INITIAL_MODEL_ID, id), EmbeddedModelPolicy.supportedModelIds())
        val release = EmbeddedModelPolicy.releaseFor(id)
        val resolved = EmbeddedModelPolicy.resolve(EmbeddedConfiguration(id), 16)
        val artifact = resolved.model.artifact
        assertEquals(id, release.id.modelId.value)
        assertEquals(1, release.allowedTargets.size)
        assertEquals("gemma4", artifact.architecture)
        assertEquals("UD-Q3_K_XL", artifact.quantization)
        assertEquals(4_588_408_032L, artifact.sizeBytes)
        assertEquals("6d68942c6c9f70d657c05e40471c20b60c5bc9bc5cb5bc3cc4429c995aa9ca08", artifact.digest.sha256)
        assertEquals(release.artifact.digest, artifact.digest)
        assertTrue(release.artifact.downloadUri.path.endsWith("/" + artifact.fileName))
        assertEquals(4096, resolved.model.contextSize)
        assertEquals(4, resolved.model.cpuThreads)
        assertEquals(1, EmbeddedModelPolicy.resolve(EmbeddedConfiguration(id), 0).model.cpuThreads)
        assertEquals("NONE", resolved.useCase.generationDefaults.reasoningStreamProtocol.name)
        assertFalse(resolved.model.runtimeCapabilities.supportsStatelessContextReuse)
        assertThrows(IllegalArgumentException::class.java) {
            EmbeddedModelPolicy.releaseFor("medgemma-unknown")
        }
    }

    @Test
    fun rejectsUnsupportedModelsAndUnboundedInstructionsWithoutFallback() {
        assertThrows(IllegalArgumentException::class.java) {
            EmbeddedModelPolicy.resolve(EmbeddedConfiguration("qwen35-4b-q4-k-m"), 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            EmbeddedConfiguration(EmbeddedModelPolicy.INITIAL_MODEL_ID, "x".repeat(4_097))
        }
        assertThrows(IllegalArgumentException::class.java) {
            EmbeddedConfiguration(EmbeddedModelPolicy.INITIAL_MODEL_ID, "a\u0000b")
        }
    }

    @Test
    fun rejectsOversizedHistorySnapshotsInsteadOfSilentlyDroppingMessages() {
        val tooMany = (1..129).map { index ->
            ConversationMessage(ConversationRole.USER, "user-$index")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GenerationInput.Messages(tooMany)
        }
        assertEquals(129, tooMany.size)

        val tooLong = listOf(
            ConversationMessage(ConversationRole.USER, "u".repeat(16_385)),
            ConversationMessage(ConversationRole.ASSISTANT, "a".repeat(16_385)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            GenerationInput.Messages(tooLong)
        }
        assertEquals(2, tooLong.size)
    }

    @Test
    fun passesExplicitHistoryAsBoundedTypedModelInput() {
        val history =
            listOf(
                ConversationMessage(ConversationRole.USER, "My name is Mario"),
                ConversationMessage(ConversationRole.ASSISTANT, "Hello Mario"),
                ConversationMessage(ConversationRole.USER, "What is my name?"),
            )

        val input = GenerationInput.Messages(history)

        assertEquals(history, input.values)
        assertTrue(input.values.last().role == ConversationRole.USER)
        assertThrows(IllegalArgumentException::class.java) {
            GenerationInput.Messages(emptyList())
        }
    }
}
