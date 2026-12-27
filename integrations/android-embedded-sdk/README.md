# Embedded Android model selection

One explicit model per runtime. Existing LocalMaind callers continue to request `qwen35-2b-q4-k-m`. Close the previous runtime before switching. Never swap bytes beneath a live session. Unknown IDs fail without fallback.

```kotlin
// Worker thread. Select only after the user has reviewed applicable terms.
val id = "medgemma-2-e4b-it-ud-q3-k-xl"
require(id in EmbeddedRuntime.supportedModelIds())
val engine = EmbeddedRuntime.open(context, EmbeddedConfiguration(modelId = id))
// Existing modelReadiness, verified download, install, prepare and session APIs apply.
// Close sessions, then engine.close() on a worker thread.
```

Discovery indicates SDK eligibility only. Check readiness separately. No current SDK binary or LocalMaind dependency is updated by this source change. Use a fresh immutable Maven version. LocalMaind must explicitly select the new ID for a MedGemma build. The candidate is text-only. Do not access vision or enable Qwen thinking for this model.

## Experimental device gate

Unsloth [MedGemma 2 E4B IT](https://huggingface.co/unsloth/medgemma-2-E4B-it-GGUF/tree/2b6419abdd5464520b48c3e62415c9f18e5dd2c2) UD-Q3_K_XL, 4,588,408,032 bytes. See [Health AI Developer Foundations terms](https://developers.google.com/health-ai-developer-foundations/terms). SHA-256 from the pinned LFS manifest. Installation must verify the complete artifact. No weights in the SDK. No change to Host or phone playground eligibility. Catalog RAM numbers are planning assumptions, not tested thresholds.

Candidate profile uses 4096 context, 256 token reserve, 128/64 batch, CPU up to four threads and mmap. Confirm free storage for download and staging. No clinical or physical-device qualification. Before promotion run SDK unit and lint gates, publish to isolated Maven staging, compile a clean external LocalMaind consumer and verify JNI packaging. On ARM64 verify download, interrupted resume, SHA, install, cold prepare, template admission, Italian text and JSON, cancellation, close, reopen offline and switch back to Qwen. Record first-token latency, peak PSS, sustained decode, thermal state and failures without recording case text. Verify the Qwen projector path still works independently.
