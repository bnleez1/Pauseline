package com.voiceprompt.teleprompter.importdoc

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DocxTextExtractorTest {

    @Test
    fun `extracts paragraphs and line breaks from docx xml`() {
        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p>
                  <w:r><w:t>First paragraph </w:t></w:r>
                  <w:r><w:t>continues here.</w:t></w:r>
                </w:p>
                <w:p>
                  <w:r><w:t>Second paragraph.</w:t></w:r>
                </w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val extracted = DocxTextExtractor.extract(ByteArrayInputStream(baos.toByteArray()))
        assertEquals("First paragraph continues here.\n\nSecond paragraph.", extracted)
    }
}
