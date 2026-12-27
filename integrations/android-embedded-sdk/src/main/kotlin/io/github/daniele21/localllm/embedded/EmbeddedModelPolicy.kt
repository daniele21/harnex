package io.github.daniele21.localllm.embedded

import io.github.daniele21.localllm.catalog.CatalogAvailability
import io.github.daniele21.localllm.catalog.CatalogModelRelease
import io.github.daniele21.localllm.catalog.CuratedModelCatalog
import io.github.daniele21.localllm.catalog.EmbeddedCatalogTargets
import io.github.daniele21.localllm.catalog.EmbeddedMedGemmaRelease
import io.github.daniele21.localllm.contracts.ApplicationId
import io.github.daniele21.localllm.contracts.UseCaseId
import io.github.daniele21.localllm.models.AppModelBinding
import io.github.daniele21.localllm.models.ArtifactSource
import io.github.daniele21.localllm.models.GenerationDefaults
import io.github.daniele21.localllm.models.GgufArtifact
import io.github.daniele21.localllm.models.GgufModelProfile
import io.github.daniele21.localllm.models.OutputMode
import io.github.daniele21.localllm.models.Qwen35GenerationProfiles
import io.github.daniele21.localllm.models.Qwen35ModelTier
import io.github.daniele21.localllm.models.Qwen35RuntimeTuningProfiles
import io.github.daniele21.localllm.models.ResolvedUseCase
import io.github.daniele21.localllm.models.RuntimeCapabilityProfile
import io.github.daniele21.localllm.models.UseCaseCachePolicy
import io.github.daniele21.localllm.models.UseCaseProfile

/**
 * Explicit, reviewed embedded model policy. A commercial app cannot request arbitrary GGUF
 * bytes, native load parameters or a hidden model fallback through this SDK.
 */
internal object EmbeddedModelPolicy {
    const val INITIAL_MODEL_ID = "qwen35-2b-q4-k-m"
    val applicationId = ApplicationId("harnex-embedded")
    val useCaseId = UseCaseId("local-text-generation")

    private val releases = listOf(
        CuratedModelCatalog.releases.single { it.id.modelId.value == INITIAL_MODEL_ID },
        EmbeddedMedGemmaRelease.candidate,
    ).associateBy { it.id.modelId.value }

    fun supportedModelIds(): List<String> = releases.keys.toList()

    fun releaseFor(modelId: String): CatalogModelRelease {
        val release = requireNotNull(releases[modelId]) { "Unsupported embedded model selection" }
        require(release.availability == CatalogAvailability.ACTIVE || release.availability == CatalogAvailability.CANDIDATE) {
            "Embedded model is unavailable"
        }
        require(EmbeddedCatalogTargets.LOCAL_TEXT_GENERATION in release.allowedTargets) {
            "Model is not authorized for embedded inference"
        }

        return release
    }

    fun resolve(configuration: EmbeddedConfiguration, availableProcessors: Int): ResolvedUseCase {
        val release = releaseFor(configuration.modelId)
        val artifact = GgufArtifact(
            digest = release.artifact.digest,
            fileName = release.artifact.fileName,
            sizeBytes = release.artifact.sizeBytes,
            architecture = release.artifact.architecture,
            quantization = release.artifact.quantization,
            source = ArtifactSource.Download(release.artifact.downloadUri.toString()),
        )
        val medical = when (configuration.modelId) {
            INITIAL_MODEL_ID -> false
            EmbeddedMedGemmaRelease.ID -> true
            else -> error("Missing embedded tuning profile")
        }
        val model = if (medical) medGemma(artifact, availableProcessors) else qwen(artifact, availableProcessors, release)
        val generation = if (medical) {
            GenerationDefaults(maxOutputTokens = 1024, temperature = 0.1f)
        } else {
            Qwen35GenerationProfiles.defaultForTier(Qwen35ModelTier.B2)
        }
        return bind(model, generation, configuration)
    }

    private fun medGemma(artifact: GgufArtifact, processors: Int): GgufModelProfile {
        val context = 4096
        val threads = processors.coerceIn(1, 4)
        return GgufModelProfile(
            id = "embedded-${EmbeddedMedGemmaRelease.ID}-ctx$context-v1",
            artifact = artifact,
            contextSize = context,
            batchSize = 128,
            microBatchSize = 64,
            cpuThreads = threads,
            batchThreads = threads,
            gpuLayers = 0,
            runtimeCapabilities = RuntimeCapabilityProfile(
                requiredBackendId = "llama.cpp",
                requiredBackendRevision = Qwen35RuntimeTuningProfiles.LLAMA_CPP_REVISION,
                approvedContextTiers = listOf(context),
                supportsStatelessContextReuse = false,
            ),
        )
    }

    private fun qwen(artifact: GgufArtifact, availableProcessors: Int, release: CatalogModelRelease): GgufModelProfile {
        val tuningProfile = Qwen35RuntimeTuningProfiles.candidateForTier(Qwen35ModelTier.B2)
        val tuning = tuningProfile.resolve(availableProcessors)
        return GgufModelProfile(
            id = "embedded-" + release.profileKey.value + "-tuning-v" + tuning.profileVersion,
            artifact = artifact,
            contextSize = tuning.contextTokens,
            batchSize = tuning.batchSize,
            microBatchSize = tuning.microBatchSize,
            cpuThreads = tuning.cpuThreads,
            batchThreads = tuning.batchThreads,
            gpuLayers = 0,
            useMmap = tuning.useMmap,
            useMlock = tuning.useMlock,
            flashAttention = tuning.flashAttention,
            runtimeCapabilities = tuningProfile.runtimeCapabilities(),
        )
    }

    private fun bind(
        model: GgufModelProfile,
        generation: GenerationDefaults,
        configuration: EmbeddedConfiguration,
    ): ResolvedUseCase {
        val useCase =
            UseCaseProfile(
                id = "embedded-local-text-v1",
                modelProfileId = model.id,
                systemPromptVersion = "embedded-instructions-v1",
                systemPrompt = configuration.systemInstructions,
                generationDefaults = generation,
                outputMode = OutputMode.TEXT,
                cachePolicy =
                UseCaseCachePolicy(
                    retainModelWarmMs = 0,
                    reuseStatelessContext = false,
                    enablePrefixSnapshot = false,
                    enableDeterministicResultCache = false,
                ),
                healthSuiteId = "embedded-local-text-health-v1",
            )
        return ResolvedUseCase(
            binding = AppModelBinding(applicationId, useCaseId, useCase.id),
            useCase = useCase,
            model = model,
        )
    }
}
