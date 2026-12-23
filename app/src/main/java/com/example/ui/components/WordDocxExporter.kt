package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.TeacherProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure Kotlin OpenXML (.docx) exporter requiring zero third-party libraries.
 * Generates genuine Microsoft Word / Google Docs / LibreOffice compatible files
 * with school letterhead, metadata table, formatted headings/bullets, signature block, and footer.
 */
object WordDocxExporter {

    private const val DOCX_MIME =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    fun buildDocxBytes(
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "word/_rels/document.xml.rels", documentRelsXml())
            writeZipEntry(zip, "word/styles.xml", stylesXml())
            writeZipEntry(
                zip,
                "word/document.xml",
                documentXml(title, docTypeLabel, metadataRows, markdown, profile)
            )
        }
        return bos.toByteArray()
    }

    fun exportAndShareMarkdownDocx(
        context: Context,
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): Result<File> = runCatching {
        val bytes = buildDocxBytes(title, docTypeLabel, metadataRows, markdown, profile)
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9_-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(42)
            .ifBlank { "perangkat_ajar" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.docx")
        FileOutputStream(file).use { it.write(bytes) }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = DOCX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Ekspor & Bagikan File Word (.docx)"))
        file
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private val XML_INVALID_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]")

    private fun escapeXml(raw: String): String = raw
        .replace(XML_INVALID_CHARS, "")
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private fun documentRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
    <w:name w:val="Normal"/>
    <w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/><w:sz w:val="21"/><w:color w:val="16201F"/></w:rPr>
    <w:pPr><w:spacing w:after="100" w:line="260" w:lineRule="auto"/></w:pPr>
  </w:style>
</w:styles>"""

    private fun paragraph(
        text: String,
        bold: Boolean = false,
        sizeHalfPts: Int = 21,
        colorHex: String = "16201F",
        align: String = "left",
        spaceAfter: Int = 90,
        bottomBorderHex: String? = null
    ): String {
        val borderXml = if (bottomBorderHex != null) {
            """<w:pBdr><w:bottom w:val="single" w:sz="12" w:space="4" w:color="$bottomBorderHex"/></w:pBdr>"""
        } else ""
        val boldXml = if (bold) "<w:b/>" else ""
        return """<w:p>
  <w:pPr><w:jc w:val="$align"/><w:spacing w:after="$spaceAfter"/>$borderXml</w:pPr>
  <w:r>
    <w:rPr>$boldXml<w:color w:val="$colorHex"/><w:sz w:val="$sizeHalfPts"/><w:szCs w:val="$sizeHalfPts"/></w:rPr>
    <w:t xml:space="preserve">${escapeXml(text)}</w:t>
  </w:r>
</w:p>"""
    }

    private fun richParagraph(rawLine: String, indentLeft: Int = 0, prefix: String = ""): String {
        val indentXml = if (indentLeft > 0) """<w:ind w:left="$indentLeft"/>""" else ""
        val sb = StringBuilder()
        sb.append("""<w:p><w:pPr>$indentXml<w:spacing w:after="70"/></w:pPr>""")
        if (prefix.isNotEmpty()) {
            sb.append("""<w:r><w:rPr><w:b/><w:color w:val="0D4F4B"/><w:sz w:val="21"/></w:rPr><w:t xml:space="preserve">${escapeXml(prefix)}</w:t></w:r>""")
        }
        val parts = rawLine.split("**")
        parts.forEachIndexed { idx, part ->
            if (part.isNotEmpty()) {
                val isBold = idx % 2 == 1
                val clean = if (part.startsWith("*") && part.endsWith("*") && part.length > 2) {
                    part.substring(1, part.length - 1)
                } else part
                val bTag = if (isBold) "<w:b/>" else ""
                sb.append("""<w:r><w:rPr>$bTag<w:sz w:val="21"/><w:szCs w:val="21"/></w:rPr><w:t xml:space="preserve">${escapeXml(clean)}</w:t></w:r>""")
            }
        }
        sb.append("</w:p>")
        return sb.toString()
    }

    private fun documentXml(
        title: String,
        docTypeLabel: String,
        metadataRows: List<Pair<String, String>>,
        markdown: String,
        profile: TeacherProfile
    ): String {
        val body = StringBuilder()

        // School letterhead (Kop Surat)
        val npsnPart = profile.schoolNpsn.trim().takeIf { it.isNotEmpty() }?.let { " (NPSN: $it)" } ?: ""
        body.append(paragraph("${docTypeLabel.uppercase()} — KURIKULUM MERDEKA & DEEP LEARNING", sizeHalfPts = 17, colorHex = "4A5B59", align = "center", spaceAfter = 30))
        body.append(paragraph("${profile.schoolName}$npsnPart", bold = true, sizeHalfPts = 28, colorHex = "0D4F4B", align = "center", spaceAfter = 30))
        body.append(paragraph(profile.schoolAddress.ifBlank { "-" }, sizeHalfPts = 18, colorHex = "4A5B59", align = "center", spaceAfter = 140, bottomBorderHex = "0D4F4B"))

        // Title block
        body.append(paragraph(title.ifBlank { docTypeLabel }, bold = true, sizeHalfPts = 26, colorHex = "16201F", spaceAfter = 60))
        body.append(paragraph("Disusun oleh ${profile.teacherName} • ${profile.schoolName}", sizeHalfPts = 19, colorHex = "4A5B59", spaceAfter = 120))

        // Metadata table
        if (metadataRows.isNotEmpty()) {
            body.append("""<w:tbl>
  <w:tblPr>
    <w:tblW w:w="9000" w:type="dxa"/>
    <w:tblBorders>
      <w:top w:val="single" w:sz="4" w:color="98C2BD"/>
      <w:left w:val="single" w:sz="4" w:color="98C2BD"/>
      <w:bottom w:val="single" w:sz="4" w:color="98C2BD"/>
      <w:right w:val="single" w:sz="4" w:color="98C2BD"/>
      <w:insideH w:val="single" w:sz="4" w:color="D0DBD8"/>
      <w:insideV w:val="single" w:sz="4" w:color="D0DBD8"/>
    </w:tblBorders>
  </w:tblPr>""")
            metadataRows.forEach { (k, v) ->
                body.append("""<w:tr>
  <w:tc><w:tcPr><w:tcW w:w="2800" w:type="dxa"/><w:shd w:val="clear" w:fill="EBF5F4"/></w:tcPr>${paragraph(k, bold = true, sizeHalfPts = 19, colorHex = "0D4F4B", spaceAfter = 30)}</w:tc>
  <w:tc><w:tcPr><w:tcW w:w="6200" w:type="dxa"/></w:tcPr>${paragraph(v, sizeHalfPts = 19, spaceAfter = 30)}</w:tc>
</w:tr>""")
            }
            body.append("</w:tbl>")
            body.append(paragraph("", spaceAfter = 100))
        }

        // Markdown content body
        markdown.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> body.append(paragraph("", spaceAfter = 40))
                line.trim() == "---" -> body.append(paragraph("", spaceAfter = 60, bottomBorderHex = "D0DBD8"))
                line.startsWith("# ") -> body.append(paragraph(line.removePrefix("# ").replace("**", "").trim(), bold = true, sizeHalfPts = 24, colorHex = "0D4F4B", spaceAfter = 80))
                line.startsWith("## ") -> body.append(paragraph(line.removePrefix("## ").replace("**", "").trim(), bold = true, sizeHalfPts = 22, colorHex = "0D4F4B", spaceAfter = 70, bottomBorderHex = "98C2BD"))
                line.startsWith("### ") -> body.append(paragraph(line.removePrefix("### ").replace("**", "").trim(), bold = true, sizeHalfPts = 21, colorHex = "B45309", spaceAfter = 60))
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                    body.append(richParagraph(line.trimStart().drop(2), indentLeft = 360, prefix = "• "))
                }
                else -> body.append(richParagraph(line))
            }
        }

        // Signature block
        body.append(paragraph("", spaceAfter = 120, bottomBorderHex = "B45309"))
        body.append("""<w:tbl>
  <w:tblPr>
    <w:tblW w:w="9000" w:type="dxa"/>
    <w:tblBorders>
      <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>
      <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
    </w:tblBorders>
  </w:tblPr>
  <w:tr>
    <w:tc><w:tcPr><w:tcW w:w="4500" w:type="dxa"/></w:tcPr>
      ${paragraph("Mengetahui,", sizeHalfPts = 20, spaceAfter = 20)}
      ${paragraph("Kepala ${profile.schoolName}", sizeHalfPts = 20, spaceAfter = 420)}
      ${paragraph(profile.principalName, bold = true, sizeHalfPts = 20, spaceAfter = 20)}
      ${paragraph("NIP. ${profile.principalNip}", sizeHalfPts = 18, colorHex = "4A5B59", spaceAfter = 20)}
    </w:tc>
    <w:tc><w:tcPr><w:tcW w:w="4500" w:type="dxa"/></w:tcPr>
      ${paragraph("${profile.signatureCity()}, ________________________", sizeHalfPts = 20, spaceAfter = 20)}
      ${paragraph("Guru Mata Pelajaran / Penyusun", sizeHalfPts = 20, spaceAfter = 420)}
      ${paragraph(profile.teacherName, bold = true, sizeHalfPts = 20, spaceAfter = 20)}
      ${paragraph("NIP. ${profile.nip}", sizeHalfPts = 18, colorHex = "4A5B59", spaceAfter = 20)}
    </w:tc>
  </w:tr>
</w:tbl>""")

        // Dynamic footer attribution
        body.append(paragraph("", spaceAfter = 120))
        body.append(paragraph(TeacherProfile.footerAttribution(), sizeHalfPts = 17, colorHex = "4A5B59", align = "center", spaceAfter = 20, bottomBorderHex = "D0DBD8"))

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $body
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1020" w:right="1020" w:bottom="1020" w:left="1020" w:header="567" w:footer="567"/>
    </w:sectPr>
  </w:body>
</w:document>"""
    }
}
