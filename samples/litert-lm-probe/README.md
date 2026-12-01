# Standalone LiteRT-LM Android qualification probe

Developer-only experiment; no Harnex SDK or production backend integration yet.
Pinned Android AAR 0.16.1 (candidate compatible with Kotlin 2.2), AGP 9.3.1,
ARM64, API 26+. No network permission, no bundled weights or real Property data.
Uses upstream Kotlin Engine and direct streaming callbacks; requests CPU or GPU
explicitly without fallback. Does not certify NPU support or effective placement.

From the Harnex root with the usual Android build prerequisites:

```bash
./gradlew -p samples/litert-lm-probe :app:assembleDebug :app:assembleDebugAndroidTest
```

For physical discovery, the initial candidate is `gemma-4-E2B-it.litertlm`
from [litert-community/gemma-4-E2B-it-litert-lm](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm).
The publisher's [LFS pointer](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/raw/main/gemma-4-E2B-it.litertlm)
reports SHA-256 `181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`
and 2588147712 bytes. The model card lists Apache-2.0. A
[third-party pin snapshot](https://kai9000.com/docs/knowledge/litert/models/)
reports matching identity at revision `9262660a1676eed6d0c477ab1a86344430854664`;
this revision is a candidate until independently confirmed against the publisher's
pinned LFS pointer/tree. Do not promote it to a production catalog on this evidence.
The test uses the expected SHA and size, not the filename or a mutable URL.
Set MODEL to the reviewed local file, and use the expected values below.
Do not derive the expected identity from downloaded bytes. Review terms and
compatibility before admission. Install both APKs,
then provision the model into the debug app's private directory:

```bash
EXPECTED_SHA256=181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c
EXPECTED_SIZE_BYTES=2588147712
PKG=io.github.daniele21.localllm.litertprobe
adb install -r samples/litert-lm-probe/app/build/outputs/apk/debug/app-debug.apk
adb install -r samples/litert-lm-probe/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell run-as "$PKG" mkdir -p files
adb shell -T "run-as $PKG sh -c 'cat > files/probe.litertlm'" < "$MODEL"
for backend in cpu gpu; do
  adb shell am force-stop "$PKG"
  adb shell am instrument -w -e backend "$backend" \
    -e sha256 "$EXPECTED_SHA256" -e sizeBytes "$EXPECTED_SIZE_BYTES" \
    "$PKG.test/androidx.test.runner.AndroidJUnitRunner"
done
adb logcat -d -s HarnexLiteRtProbe:I
```

Record exact app revision, AAR, model digest/size, device/OS/SoC, requested
backend, status and content-free timings. The test verifies bytes before
initialization and checks that streamed synthetic output contains 42.
First chunk latency is not necessarily TTFT; no token counts are inferred.
The 60-second callback wait is not native cancellation proof. Engine initialization
and native teardown still require an external test watchdog and physical
lifecycle qualification. Do not use the probe for sensitive inputs.

Remove test and model data when finished with `adb uninstall "$PKG.test"`
and `adb uninstall "$PKG"`. See the [workstream](../../docs/workstreams/litert-lm-backend-qualification.md)
for later adapter/model-store/SDK/Property integration gates.
