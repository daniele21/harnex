# LiteRT-LM backend qualification

Status: active
Document type: workstream
Owner: backend SPI / model lifecycle / embedded SDK
Canonical scope: workstream.litert-lm-backend-qualification
Read when: adding or qualifying LiteRT-LM or Gemma 4 as a second execution backend
Last reviewed: 2026-12-01

## Product intent

PRODUCT_FEATURE. Android integrators, initially LocalMaind Property, need efficient
on-device generation without duplicating resource/lifecycle policy. BUILD a bounded
qualification slice first; expand only after evidence. No cloud, automatic model
substitution, new consumer workflow, generic tool execution or production support
claim in this slice. Preserve llama.cpp, Binder authorization and app-owned data.

Risks: VALUE medium (task-level gain unmeasured); USABILITY low for the initial
developer-only probe; FEASIBILITY high (model format, token admission, cancellation,
GPU/OEM behavior and Kotlin compatibility); VIABILITY medium (artifact licensing,
size, native packaging and pinned dependency maintenance). Test assumptions with
exact artifacts and a physical device, not simulated speed or native placement.

Acceptance: a pinned standalone Android probe compiles and executes a verified
synthetic request with explicit CPU/GPU selection; the eventual adapter passes
existing lifecycle/conformance gates and retains the old backend behavior.
Outcome: Property can select a qualified explicit Gemma backend through its
existing SDK boundary. Impact: better successful-task latency/quality/resource
trade-offs, demonstrated by matched evaluation, not feature count.
Post-release question: do representative Property tasks complete more reliably
with acceptable memory and thermal cost? Use consented, content-free local evidence.

## Findings and constraints

- Baseline inspected: `732d99f3bf7dfc798bb924baac6e33669b139636` (dev).
- ADR 0014 isolates the backend SPI, but `InferenceBackend.loadModel/createContext`
  and prompt planning still carry GGUF-specific profiles/template semantics.
  Do not cast a LiteRT artifact to GGUF or fabricate token counts.
- Current build pins Kotlin 2.2.10. Upstream
  [Kotlin guide](https://github.com/google-ai-edge/LiteRT-LM/blob/main/docs/api/kotlin/getting_started.md)
  documents 0.16.1 compatibility with Kotlin 2.2 and metadata incompatibility
  for 0.17/0.18 with that compiler. Pin 0.16.1 for discovery only; validate resolved
  AAR/ABI, then separately assess an upgrade to a maintained compatible release.
- The probe is independent of root module and publication graphs. It is not a
  Harnex adapter, catalog admission, runtime capability declaration or SDK release.
- Gemma E2B precedes E4B. Require reviewed model source/revision, terms, expected
  digest and byte size before admission. Do not commit weights.
- Requested CPU/GPU is not proof of effective hardware placement. NPU remains
  unavailable until compatible SoC/artifact/libraries are explicitly verified.

## Outcomes and dependency DAG

| ID | State | Outcome / owns | Depends | Iteration proof |
| --- | --- | --- | --- | --- |
| LRT-00 | ACTIVE | Independent Android probe; pinned AAR, explicit CPU/GPU, digest verification, streaming and cleanup; sample only | — | isolated assemble, physical synthetic run per backend |
| LRT-10A | READY | Backend-neutral artifact/profile contract; model-profile, SPI, existing fakes/consumers | LRT-00 compile | existing GGUF tests + explicit format mismatch tests |
| LRT-10B | READY | Verified format-aware install/store and catalog qualification; model lifecycle owners | LRT-10A contract | exact SHA/size, interrupted transfer, atomic publish, legacy GGUF regression |
| LRT-20 | READY | LiteRT adapter; opaque handles, lifecycle, prompt planning, bounded streaming/cancel/error mapping; backends/litert-lm | LRT-00 device proof + LRT-10A | shared conformance, unsupported capabilities fail closed, close/reload/cancel tests |
| LRT-30 | READY | Explicit backend resolution in embedded composition; keep existing SDK default and compatible API | LRT-10B, LRT-20 | independent Maven-only app, ARM64 packaging, no silent fallback |
| LRT-40 | READY | Gemma E2B CPU/GPU candidate evidence then E4B if budget permits | LRT-30 | physical model hash, build, context, TTFT/latency, PSS/thermal, recovery |
| LRT-50 | READY | LocalMaind Property matched synthetic/consented task evaluation and explicit backend selection | LRT-40 | same fixture/schema, field accuracy, grounded chat, latency and resource evidence |
| LRT-60 | READY | Explicit bounded policy from evidence, shared Host integration if justified | LRT-50 | no policy bypass; authorization, scheduling, direct consumer and physical proof |

Parallel work after the probe: design model/profile migration and review
artifact identity/terms without overlapping writes; adapter implementation and
store implementation converge at LRT-30. No automatic routing until measured
evidence and explicit authorization of the policy. No changes to Property until
a compatible embedded SDK candidate exists.

## Contract and validation gates

Preserve digest identity and single canonical model state. Backend-native types
never leave the adapter. Keep true prompt token accounting, context budget,
output limits, grammar/reasoning/vision capabilities and stop reasons; if a
backend cannot support a requested behavior, report typed unsupported rather
than silently degrading. Cancellation must acknowledge real terminal cleanup,
not just a cancelled coroutine. Use fresh technical sessions for stateless
messages and avoid double chat templating. Do not equate chunk count with tokens.
Prove no model leak or stale result on shutdown, pressure, cancellation and reload.

ITERATION: focused sample build and tests, formatting/guards. INTEGRATION:
risk-selected STRONG for lifecycle/contract/native packaging; FULL for global
toolchain changes; exact head/base and affected consumer evidence. RELEASE:
FULL plus representative physical ARM64, device-specific CPU/GPU/NPU (as
applicable), quality, memory/thermal and lifecycle evidence. Existing release
obligations remain independent. Missing deterministic tooling is REMOTE_AUTOMATED.
No production capability claim from the probe alone.

Durable docs affected as later outcomes land: architecture, ADR 0014 successor
if necessary, model installation/catalog, embedded SDK contract and release/device
evidence. Retire this workstream after transfer.

First CI attempt: normal Validate passed; probe failed before compilation because
bootstrap regenerated an already pinned wrapper without its checksum. Reuse the
tracked wrapper. Documentation gates rejected the current-state context budget;
retain workstream reachability via the active workstreams index instead. Upstream
[issue #3334](https://github.com/google-ai-edge/LiteRT-LM/issues/3334) reports a
0.16.1 Flow terminal callback linkage failure; use the documented direct callback
API for discovery, not a claim that the upstream defect is fixed.

Second CI attempt: all three repository/documentation gates passed, and the
probe reached Android packaging with the LiteRT AAR resolved. Instrumentation
classpath resolution failed because the now-unused explicit coroutines 1.10.2
conflicted with the app's resolved 1.9.0. Remove that test-only dependency;
retain upstream runtime dependencies and direct callbacks.

## Next contract slice (design, not implemented)

- `Profiles.kt`: retain GGUF profiles and exact existing behavior, extract common
  artifact identity and runtime profile fields, with typed backend-specific
  execution options rather than adding LiteRT fields to GGUF.
- `InferenceBackend.kt` and `StoredModelBackendSource.kt`: enforce profile,
  artifact-format and selected-backend agreement before native initialization;
  use truthful prompt admission. Do not model a Conversation as reusable KV
  context until its lifecycle and token accounting are demonstrated.
- `ModelStore.kt` / `FileSystemModelStore.kt`: retain existing digest and GGUF
  filesystem layout; extend the canonical store to explicitly identify format,
  reject conflicting format claims for one digest and preserve atomic verification.
- `ModelInstallation.kt`: preserve existing GGUF inspection and Qwen manifests;
  route by explicit format to the responsible inspector, not filename heuristics.
  The catalog remains fail-closed until LiteRT artifact and installer proof exist.

Model candidate identity and upstream links are in the probe README. Full source
revision attestation, device compatibility and numeric fidelity remain open.

Next discriminating action: compile the standalone probe with the pinned AAR,
then run the exact E2B artifact on CPU and GPU separately; collect failures as
evidence rather than introducing fallback. No measured results yet.
