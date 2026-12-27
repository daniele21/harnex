package io.github.daniele21.localllm.catalog

/** Opt-in SDK candidate. Deliberately absent from the Host and phone playground catalogs. */
object EmbeddedMedGemmaRelease {
    const val ID = "medgemma-1.5-4b-it-q4-k-m"
    private const val REPO = "https://huggingface.co/unsloth/medgemma-1.5-4b-it-GGUF"
    private const val REVISION = "3855f948626b7ae42bccd082757f15078c53e758"
    private const val FILE = "medgemma-1.5-4b-it-Q4_K_M.gguf"

    val candidate: CatalogModelRelease =
        CuratedModelReleaseFactory.release(
            modelId = ID,
            displayName = "MedGemma 1.5 4B IT Q4_K_M",
            description = "Unsloth GGUF, text-only device evaluation. Not clinically validated.",
            downloadUrl = "$REPO/resolve/$REVISION/$FILE?download=true",
            sha256 = "b31becdf4f39561800505514cce67681604fe449d04dd35c8c92fd7848c6d7bd",
            sizeBytes = 2_489_894_976L,
            fileName = FILE,
            architecture = "gemma3",
            quantization = "Q4_K_M",
            minRamBytes = 7_000_000_000L,
            recommendedRamBytes = 12_000_000_000L,
            profileKey = "$ID-ctx4096",
            licenseId = "health-ai-developer-foundations",
            sourceUrl = REPO,
            useCases = emptySet(),
            allowEmbeddedLocalTextGeneration = true,
        ).copy(allowedTargets = setOf(EmbeddedCatalogTargets.LOCAL_TEXT_GENERATION))
}
