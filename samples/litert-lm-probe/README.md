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

For a physical test, obtain a reviewed compatible Gemma 4 E2B .litertlm artifact
and its expected SHA-256 and size from a trusted independent manifest/source.
Set MODEL, EXPECTED_SHA256 and EXPECTED_SIZE_BYTES to those values. Do not
derive the expected identity from an untrusted download. Install both APKs,
then provision the model into the debug app's private directory:

```bash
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
