package com.voiceprompt.teleprompter.importdoc

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/**
 * Lightweight, pure-JVM extractor for Word .docx files (reads word/document.xml inside the ZIP).
 * Works identically on Android and in JVM unit tests without Apache POI overhead.
 */
object DocxTextExtractor {

    fun extract(inputStream: InputStream): String {
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    return parseDocumentXml(zip)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return ""
    }

    private fun parseDocumentXml(xmlStream: InputStream): String {
        val paragraphs = mutableListOf<String>()
        val currentParagraph = StringBuilder()
        var inTextNode = false

        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val parser = factory.newSAXParser()

        parser.parse(xmlStream, object : DefaultHandler() {
            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                val tag = localName?.ifEmpty { qName } ?: qName ?: ""
                when {
                    tag == "p" || qName == "w:p" -> {
                        currentParagraph.clear()
                    }
                    tag == "t" || qName == "w:t" -> {
                        inTextNode = true
                    }
                    tag == "tab" || qName == "w:tab" -> {
                        currentParagraph.append(" ")
                    }
                    tag == "br" || qName == "w:br" -> {
                        currentParagraph.append("\n")
                    }
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inTextNode) {
                    currentParagraph.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = localName?.ifEmpty { qName } ?: qName ?: ""
                when {
                    tag == "t" || qName == "w:t" -> {
                        inTextNode = false
                    }
                    tag == "p" || qName == "w:p" -> {
                        paragraphs.add(currentParagraph.toString().trimEnd())
                    }
                }
            }
        })

        return paragraphs
            .joinToString("\n\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
