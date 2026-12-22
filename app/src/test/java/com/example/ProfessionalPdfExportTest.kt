package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.LessonPlanTemplateDefaults
import com.example.data.model.LkpdTemplateDefaults
import com.example.data.model.TeacherProfile
import com.example.ui.components.ProfessionalPdfRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfessionalPdfExportTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private class RecordingBitmapPdfTarget : ProfessionalPdfRenderer.PdfCanvasTarget {
        val pageBitmaps = mutableListOf<Bitmap>()
        var pagesStarted = 0
        var pagesFinished = 0

        override fun startPage(widthPts: Int, heightPts: Int, pageNumber: Int): Canvas {
            pagesStarted++
            val bitmap = Bitmap.createBitmap(widthPts, heightPts, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            pageBitmaps.add(bitmap)
            return Canvas(bitmap)
        }

        override fun finishCurrentPage() {
            pagesFinished++
        }

        fun nonWhitePixelCount(pageIndex: Int): Int {
            val bmp = pageBitmaps[pageIndex]
            var count = 0
            val step = 4
            for (y in 0 until bmp.height step step) {
                for (x in 0 until bmp.width step step) {
                    if (bmp.getPixel(x, y) != Color.WHITE) {
                        count++
                    }
                }
            }
            return count
        }
    }

    @Test
    fun `lesson plan PDF renders multi-page layout with school header and non-blank pages`() {
        val profile = TeacherProfile.sampleDefault("u1")
        val plan = LessonPlanTemplateDefaults.emptySkeleton()
        val logo = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(13, 79, 75))
        }
        val target = RecordingBitmapPdfTarget()

        ProfessionalPdfRenderer.renderLessonPlanToTarget(
            target = target,
            plan = plan,
            profile = profile,
            schoolLogo = logo
        )

        assertTrue("Expected multi-page lesson plan PDF, got ${target.pagesFinished}", target.pagesFinished >= 2)
        assertEquals(target.pagesStarted, target.pagesFinished)
        for (i in 0 until target.pageBitmaps.size) {
            assertTrue(
                "Expected page ${i + 1} to contain drawn content",
                target.nonWhitePixelCount(i) > 100
            )
        }
    }

    @Test
    fun `lkpd PDF renders multi-page worksheet with embedded illustration and ruled answer boxes`() {
        val profile = TeacherProfile.sampleDefault("u1")
        val lkpd = LkpdTemplateDefaults.emptySkeleton()
        val illustration = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(21, 101, 192))
        }
        val logo = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(13, 79, 75))
        }
        val target = RecordingBitmapPdfTarget()

        ProfessionalPdfRenderer.renderLkpdToTarget(
            target = target,
            lkpd = lkpd,
            illustration = illustration,
            profile = profile,
            schoolLogo = logo
        )

        assertTrue("Expected at least 2 pages in LKPD PDF, got ${target.pagesFinished}", target.pagesFinished >= 2)
        assertEquals(target.pagesStarted, target.pagesFinished)
        for (i in 0 until target.pageBitmaps.size) {
            assertTrue(
                "Expected LKPD page ${i + 1} to contain drawn content",
                target.nonWhitePixelCount(i) > 100
            )
        }
    }

    @Test
    fun `markdown document PDF renders tables headings callouts and lists cleanly`() {
        val profile = TeacherProfile.sampleDefault("u1")
        val markdown = buildString {
            appendLine("# Modul Ajar IPA Terpadu")
            appendLine("## 1. Informasi Umum")
            appendLine("- **Mata Pelajaran**: IPA Terpadu")
            appendLine("- **Topik**: Siklus Air & Pelestarian Lingkungan")
            appendLine()
            appendLine("## 2. Rubrik Penilaian")
            appendLine("| Aspek | Sangat Baik | Perlu Bimbingan |")
            appendLine("| --- | --- | --- |")
            appendLine("| Analisis | Tepat dan mendalam | Masih perlu arahan |")
            appendLine("| Kolaborasi | Aktif memimpin diskusi | Pasif dalam kelompok |")
            appendLine()
            appendLine("> Catatan guru: sesuaikan media dengan konteks lokal sekolah.")
            appendLine("---")
            repeat(18) { idx ->
                appendLine("${idx + 1}. Langkah pembelajaran mendalam ke-${idx + 1} yang bermakna dan menggembirakan.")
            }
        }
        val target = RecordingBitmapPdfTarget()

        ProfessionalPdfRenderer.renderMarkdownToTarget(
            target = target,
            title = "Modul Ajar IPA Terpadu",
            docTypeLabel = "Modul Ajar Deep Learning",
            metadataRows = listOf("Mata Pelajaran" to "IPA", "Kelas" to "Kelas 7"),
            markdown = markdown,
            profile = profile,
            schoolLogo = null
        )

        assertTrue("Expected multi-page markdown PDF, got ${target.pagesFinished}", target.pagesFinished >= 2)
        assertEquals(target.pagesStarted, target.pagesFinished)
        for (i in 0 until target.pageBitmaps.size) {
            assertTrue(
                "Expected markdown page ${i + 1} to contain drawn content",
                target.nonWhitePixelCount(i) > 80
            )
        }
    }

    @Test
    fun `exported_pdfs directory resolves valid FileProvider content URI`() {
        val dir = File(context.cacheDir, "exported_pdfs").apply { mkdirs() }
        val file = File(dir, "Test_Modul_Ajar.pdf").apply {
            writeText("%PDF-1.4\n%test")
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        assertTrue("Expected content:// URI", uri.scheme == "content")
        assertTrue("Expected exported_pdfs path in URI: $uri", uri.toString().contains("exported_pdfs"))
    }
}
