package io.github.daniele21.localllm.embedded

import io.github.daniele21.localllm.catalog.CatalogGgufArtifact
import io.github.daniele21.localllm.catalog.EmbeddedMedGemmaRelease
import io.github.daniele21.localllm.contracts.ModelDigest
import java.net.URI

/** No implicit transfer on open, text generation or readiness checks. */
enum class EmbeddedVisionMode {
    DISABLED,
    INSTALLED_ONLY,
    ON_DEMAND,
}

internal data class ProjectorSpec(val folder: String, val artifact: CatalogGgufArtifact)

internal object EmbeddedVisionPolicy {
    private const val PROJECTOR_BYTES = 668_227_264L
    private const val PROJECTOR_SHA256 = "7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7"
    private val qwen = CatalogGgufArtifact(
        digest = ModelDigest(PROJECTOR_SHA256),
        sizeBytes = PROJECTOR_BYTES,
        downloadUri = URI(
            "https://huggingface.co/unsloth/Qwen3.5-2B-GGUF/resolve/" +
                "1c466474d208da1a7c4b8cb87ebcdac78f160e34/mmproj-F16.gguf?download=true",
        ),
        architecture = "qwen35",
        quantization = "F16",
        fileName = "mmproj-F16.gguf",
    )

    private const val MED_BASE = "https://huggingface.co/unsloth/medgemma-2-E4B-it-GGUF/resolve/"
    private const val MED_REV = "2b6419abdd5464520b48c3e62415c9f18e5dd2c2"
    private val medical = CatalogGgufArtifact(
        digest = ModelDigest("20a9200140cd7d1d9fd53e050f78ea50b1c50aa8b53752f834e07e95bda0470e"),
        sizeBytes = 990_372_800L,
        downloadUri = URI("$MED_BASE$MED_REV/mmproj-F16.gguf?download=true"),
        architecture = "clip",
        quantization = "F16",
        fileName = "mmproj-F16.gguf",
    )

    fun resolve(modelId: String): ProjectorSpec = when (modelId) {
        EmbeddedModelPolicy.INITIAL_MODEL_ID -> ProjectorSpec("harnex-embedded-vision", qwen)
        EmbeddedMedGemmaRelease.ID -> ProjectorSpec("harnex-embedded-vision/$modelId/$MED_REV", medical)
        else -> throw IllegalArgumentException("No reviewed projector for selected model")
    }

    fun requireDownload(mode: EmbeddedVisionMode) {
        check(mode == EmbeddedVisionMode.ON_DEMAND) { "Vision downloads disabled for this runtime" }
    }
}
