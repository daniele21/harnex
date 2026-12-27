package io.github.daniele21.localllm.embedded

import android.content.Context
import io.github.daniele21.localllm.download.AllowedSourceHost
import io.github.daniele21.localllm.download.AllowlistedHttpsSourcePolicy
import io.github.daniele21.localllm.download.DownloadCancellationToken
import io.github.daniele21.localllm.download.DownloadProgressObserver
import io.github.daniele21.localllm.download.FileSystemVerifiedDownloadAccess
import io.github.daniele21.localllm.download.ModelDownloadRequest
import io.github.daniele21.localllm.download.ModelDownloadResult
import io.github.daniele21.localllm.download.SecureModelDownloader
import io.github.daniele21.localllm.download.VerifiedDownloadCopyRequest
import io.github.daniele21.localllm.download.VerifiedDownloadCopyResult
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * Model-specific image projector. The fixed source is never a consumer-supplied URL.
 * Reuses the SDK's secure download and copy verification; the backend opens only this private file.
 */
internal class EmbeddedVisionProjector(
    context: Context,
    spec: ProjectorSpec = EmbeddedVisionPolicy.resolve(EmbeddedModelPolicy.INITIAL_MODEL_ID),
    private val mode: EmbeddedVisionMode = EmbeddedVisionMode.ON_DEMAND,
) {
    private val artifact = spec.artifact
    private val directory = File(context.noBackupFilesDir, spec.folder)
    val file = File(directory, "mmproj-f16.gguf")
    private val downloadsDirectory = File(directory, "verified-downloads")
    private val downloader = SecureModelDownloader(
        rootDirectory = downloadsDirectory,
        sourcePolicy = AllowlistedHttpsSourcePolicy(
            setOf(
                AllowedSourceHost("huggingface.co", includeSubdomains = true),
                AllowedSourceHost("hf.co", includeSubdomains = true),
            ),
        ),
    )
    private val verifiedAccess = FileSystemVerifiedDownloadAccess(downloadsDirectory)

    fun verified(): Boolean = mode != EmbeddedVisionMode.DISABLED && file.isFile &&
        file.length() == artifact.sizeBytes && sha256(file) == artifact.digest.sha256

    @Synchronized
    fun ensureReady(cancel: DownloadCancellationToken, progress: DownloadProgressObserver) {
        check(mode != EmbeddedVisionMode.DISABLED) { "Vision disabled" }
        if (verified()) return
        EmbeddedVisionPolicy.requireDownload(mode)
        downloader.recoverInterruptedDownloads()
        check(!cancel.isCancelled()) { "Vision preparation cancelled" }
        val result = downloader.download(ModelDownloadRequest(artifact, preservePartialOnCancel = true), progress, cancel)
        val handle = when (result) {
            is ModelDownloadResult.Success -> result.handle
            is ModelDownloadResult.Cancelled -> error("Vision download cancelled")
            is ModelDownloadResult.Failure -> error("Vision download failed: ${result.failure.code}")
            is ModelDownloadResult.AlreadyRunning -> error("Vision download already running")
        }
        check(!cancel.isCancelled()) { "Vision preparation cancelled" }
        check(directory.isDirectory || directory.mkdirs()) { "Cannot create private vision directory" }
        val temporary = File.createTempFile("projector-", ".part", directory)
        try {
            val copied = verifiedAccess.copyTo(
                VerifiedDownloadCopyRequest(handle, artifact.digest, artifact.sizeBytes),
                temporary,
            )
            check(copied is VerifiedDownloadCopyResult.Success) {
                "Vision projector failed integrity verification"
            }
            check(!cancel.isCancelled()) { "Vision preparation cancelled" }
            try {
                Files.move(
                    temporary.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            check(verified()) { "Vision projector integrity verification failed after installation" }
            verifiedAccess.discard(handle)
        } finally {
            temporary.delete()
        }
    }

    private fun sha256(value: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        value.inputStream().buffered().use { stream ->
            val bytes = ByteArray(64 * 1024)
            while (true) {
                val length = stream.read(bytes)
                if (length < 0) break
                digest.update(bytes, 0, length)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }
}
