package com.voiceprompt.teleprompter.importdoc

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class ImportedScript(
    val title: String,
    val content: String
)

object DocumentImporter {

    private var pdfBoxInitialized = false

    val SUPPORTED_MIME_TYPES = arrayOf(
        "text/plain",
        "text/markdown",
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/octet-stream"
    )

    suspend fun importFromUri(context: Context, uri: Uri): Result<ImportedScript> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = resolveDisplayName(context, uri) ?: "Imported Script"
                val mimeType = context.contentResolver.getType(uri)?.lowercase().orEmpty()
                val lowerName = displayName.lowercase()

                val content = when {
                    lowerName.endsWith(".pdf") || mimeType == "application/pdf" -> {
                        extractPdf(context, uri)
                    }
                    lowerName.endsWith(".docx") ||
                        mimeType == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            DocxTextExtractor.extract(stream)
                        } ?: error("Unable to open .docx file")
                    }
                    else -> {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                        } ?: error("Unable to open text file")
                    }
                }.trim()

                require(content.isNotBlank()) { "The selected file did not contain readable text." }

                val cleanTitle = displayName
                    .substringBeforeLast('.')
                    .ifBlank { "Imported Script" }

                ImportedScript(title = cleanTitle, content = content)
            }
        }

    private fun extractPdf(context: Context, uri: Uri): String {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                PDFTextStripper().getText(doc)
            }
        } ?: error("Unable to open PDF file")
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment
    }
}
