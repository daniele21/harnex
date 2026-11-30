package io.github.daniele21.localllm.litertprobe

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class LiteRtProbeTest {
    @Test
    fun verifiedModelStreamsSyntheticAnswer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val arguments = InstrumentationRegistry.getArguments()
        val context = instrumentation.targetContext
        val placement = requireNotNull(arguments.getString("backend"))
        val backend =
            when (placement) {
                "cpu" -> Backend.CPU()
                "gpu" -> Backend.GPU()
                else -> error("Explicit cpu or gpu backend required")
            }
        val model = File(context.filesDir, "probe.litertlm")
        val expected = requireNotNull(arguments.getString("sha256"))
        require(Regex("[0-9a-f]{64}").matches(expected))
        val expectedSize = requireNotNull(arguments.getString("sizeBytes")).toLong()
        require(expectedSize > 0 && model.isFile && model.length() == expectedSize)
        require(sha256(model) == expected) { "Probe artifact digest mismatch" }

        val started = SystemClock.elapsedRealtime()
        Engine(
            EngineConfig(
                modelPath = model.absolutePath,
                backend = backend,
                maxNumTokens = 2048,
                cacheDir = context.cacheDir.absolutePath,
            ),
        ).use { engine ->
            engine.initialize()
            val initMs = SystemClock.elapsedRealtime() - started
            engine.createConversation().use { conversation ->
                val requestStart = SystemClock.elapsedRealtime()
                var firstChunkMs: Long? = null
                val output = StringBuilder()
                runBlocking {
                    withTimeout(60_000L) {
                        conversation.sendMessageAsync("What is 6 times 7? Reply with only the number.").collect { message ->
                            val chunk = message.toString()
                            if (chunk.isNotBlank()) {
                                if (firstChunkMs == null) {
                                    firstChunkMs = SystemClock.elapsedRealtime() - requestStart
                                }
                                output.append(chunk)
                            }
                        }
                    }
                }
                val durationMs = SystemClock.elapsedRealtime() - requestStart
                assertTrue("No streamed content", firstChunkMs != null)
                assertTrue("Synthetic answer did not include 42", Regex("\\b42\\b").containsMatchIn(output))
                Log.i(
                    "HarnexLiteRtProbe",
                    "requestedBackend=$placement sha256=$expected initMs=$initMs " +
                        "firstChunkMs=$firstChunkMs durationMs=$durationMs",
                )
            }
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
