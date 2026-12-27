package io.github.daniele21.localllm.catalog

/** Opt-in SDK candidate. Deliberately absent from the Host and phone playground catalogs. */
object EmbeddedMedGemmaRelease {
    const val ID = "medgemma-2-e4b-it-ud-q3-k-xl"
    private const val REPO = "https://huggingface.co/unsloth/medgemma-2-E4B-it-GGUF"
    private const val REVISION = "2b6419abdd5464520b48c3e62415c9f18e5dd2c2"
    private const val FILE = "medgemma-2-E4B-it-UD-Q3_K_XL.gguf"

    val candidate: CatalogModelRelease =
        CuratedModelReleaseFactory.release(
            modelId = ID,
            displayName = "MedGemma 2 E4B IT UD-Q3_K_XL",
            description = "Unsloth GGUF, text-only device evaluation. Not clinically validated.",
            downloadUrl = "$REPO/resolve/$REVISION/$FILE?download=true",
            sha256 = "6d68942c6c9f70d657c05e40471c20b60c5bc9bc5cb5bc3cc4429c995aa9ca08",
            sizeBytes = 4_588_408_032L,
            fileName = FILE,
            architecture = "gemma4",
            quantization = "UD-Q3_K_XL",
            minRamBytes = 7_000_000_000L,
            recommendedRamBytes = 12_000_000_000L,
            profileKey = "$ID-ctx4096",
            licenseId = "health-ai-developer-foundations",
            sourceUrl = REPO,
            useCases = emptySet(),
            allowEmbeddedLocalTextGeneration = true,
        ).copy(allowedTargets = setOf(EmbeddedCatalogTargets.LOCAL_TEXT_GENERATION))
}
