package com.mrdartsidetm.wasm.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import java.io.File

sealed interface StagedSharePayload {
    data class SingleArchive(
        val platform: DetectedArchivePlatform,
        val fileName: String?,
        val file: File
    ) : StagedSharePayload

    data class WhatsAppMultiFile(
        val chatFile: File,
        val chatFileName: String?,
        val mediaFiles: List<Pair<String, File>>
    ) : StagedSharePayload

    data object Unsupported : StagedSharePayload
}

/**
 * Extracts, stages, and classifies WhatsApp / Instagram chat exports received via
 * Android Share Sheet (`ACTION_SEND`, `ACTION_SEND_MULTIPLE`) or file open (`ACTION_VIEW`).
 */
object ShareImportHelper {

    fun hasImportableShareIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        return extractUris(intent).isNotEmpty()
    }

    fun extractUris(intent: Intent): List<Uri> {
        val uris = LinkedHashSet<Uri>()
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                intent.data?.let { uris.add(it) }
            }
            Intent.ACTION_SEND -> {
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.let { uris.add(it) }
                collectClipDataUris(intent, uris)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.forEach { uris.add(it) }
                collectClipDataUris(intent, uris)
            }
        }
        return uris.toList()
    }

    private fun collectClipDataUris(intent: Intent, out: MutableSet<Uri>) {
        val clip = intent.clipData ?: return
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i)?.uri?.let { out.add(it) }
        }
    }

    /**
     * Immediately copies all shared URIs into app cache so temporary URI grants can expire safely.
     * Must be called off the main thread (`Dispatchers.IO`).
     */
    fun stageShareIntent(context: Context, intent: Intent): StagedSharePayload {
        val uris = extractUris(intent)
        if (uris.isEmpty()) return StagedSharePayload.Unsupported

        val rootDir = File(context.cacheDir, "shared_imports").apply {
            mkdirs()
            // Clean previous staging sessions so cache stays bounded
            listFiles()?.forEach { it.deleteRecursively() }
        }
        val sessionDir = File(rootDir, "share_${System.currentTimeMillis()}").apply { mkdirs() }
        val canonicalSession = sessionDir.canonicalPath + File.separator

        val stagedFiles = mutableListOf<Pair<String, File>>()
        uris.forEachIndexed { index, uri ->
            val rawName = resolveDisplayName(context, uri)
            val safeName = sanitizeFileName(rawName, index, context.contentResolver.getType(uri))
            val destFile = resolveUniqueFile(sessionDir, safeName)
            if (!destFile.canonicalPath.startsWith(canonicalSession)) return@forEachIndexed

            val copied = try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                    true
                } ?: false
            } catch (_: Exception) {
                destFile.delete()
                false
            }
            if (copied && destFile.exists()) {
                stagedFiles.add(safeName to destFile)
            }
        }

        return classifyStagedFiles(stagedFiles)
    }

    /**
     * Pure-Kotlin classification of staged files into either a single WhatsApp/Instagram archive
     * or a multi-file WhatsApp export (`.txt` transcript + individual media attachments).
     */
    fun classifyStagedFiles(stagedFiles: List<Pair<String, File>>): StagedSharePayload {
        if (stagedFiles.isEmpty()) return StagedSharePayload.Unsupported

        if (stagedFiles.size == 1) {
            val (fileName, file) = stagedFiles.first()
            val platform = ZipArchiveDetector.detectFromFile(file, fileName)
            return if (platform == DetectedArchivePlatform.UNKNOWN) {
                StagedSharePayload.Unsupported
            } else {
                StagedSharePayload.SingleArchive(platform, fileName, file)
            }
        }

        // Prefer a .txt transcript accompanied by media files (standard WhatsApp "Include media" Android share)
        val txtCandidates = stagedFiles.filter { (name, _) -> name.endsWith(".txt", ignoreCase = true) }
        if (txtCandidates.isNotEmpty()) {
            val primaryTxt = txtCandidates.firstOrNull { (name, _) ->
                name.contains("whatsapp", ignoreCase = true)
            } ?: txtCandidates.maxByOrNull { (_, file) -> file.length() }!!

            val mediaFiles = stagedFiles.filter { (name, file) ->
                file != primaryTxt.second &&
                    !name.endsWith(".txt", ignoreCase = true) &&
                    !name.endsWith(".vcf", ignoreCase = true)
            }
            return StagedSharePayload.WhatsAppMultiFile(
                chatFile = primaryTxt.second,
                chatFileName = primaryTxt.first,
                mediaFiles = mediaFiles
            )
        }

        // Fallback: if multiple files include a .zip archive, inspect the first recognized archive
        val zipCandidate = stagedFiles.firstOrNull { (name, _) -> name.endsWith(".zip", ignoreCase = true) }
        if (zipCandidate != null) {
            val (name, file) = zipCandidate
            val platform = ZipArchiveDetector.detectFromFile(file, name)
            if (platform != DetectedArchivePlatform.UNKNOWN) {
                return StagedSharePayload.SingleArchive(platform, name, file)
            }
        }

        return StagedSharePayload.Unsupported
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore provider query failures and fall back to URI path segment
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    private fun sanitizeFileName(rawName: String?, index: Int, mimeType: String?): String {
        val base = rawName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.trim()
            ?.takeIf { it.isNotBlank() && it != "." && it != ".." }
        if (base != null) return base

        val ext = when {
            mimeType == "text/plain" -> ".txt"
            mimeType == "application/zip" || mimeType == "application/x-zip-compressed" -> ".zip"
            else -> ""
        }
        return "shared_item_${index + 1}$ext"
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        val initial = File(dir, fileName)
        if (!initial.exists()) return initial
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (true) {
            val candidate = File(dir, "${stem}_$counter$ext")
            if (!candidate.exists()) return candidate
            counter++
        }
    }
}
