package com.example

import com.example.data.ai.AiStudioRepository
import com.example.data.ai.LkpdGenerationRequest
import com.example.data.audio.VoiceAudioRecorder
import com.example.data.model.LkpdMarkdownFormatter
import com.example.data.model.LkpdTemplateDefaults
import com.example.data.model.LkpdTemplateStyle
import com.example.data.model.TeacherProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiStudioParsingAndWavTest {

    @Test
    fun `parseLkpdJson maps structured missions, visual prompt, and teacher notes`() {
        val profile = TeacherProfile.sampleDefault("u1")
        val request = LkpdGenerationRequest(
            templateStyle = LkpdTemplateStyle.EKSPERIMEN_SAINS,
            educationLevel = "SMP / MTs",
            phase = "Fase D",
            grade = "Kelas 7 / Semester 1",
            subject = "IPA",
            topic = "Perubahan Wujud Zat",
            duration = "2 x 40 Menit",
            dimensions = listOf("Penalaran Kritis", "Kolaborasi"),
            customVisualNote = "Ilustrasi lab siswa SMP",
            profile = profile
        )

        val json = """
            {
              "title": "LKPD Detektif Perubahan Wujud Zat",
              "subtitle": "Eksperimen Sains Berkesadaran",
              "learningObjectives": [
                "Mengidentifikasi proses mencair, menguap, dan mengembun."
              ],
              "mindfulGuide": [
                "Tarik napas sejenak dan baca instruksi dengan teliti."
              ],
              "visualPromptEn": "2D animated cartoon science lab with Indonesian middle school students observing ice melting and steam",
              "visualCaption": "Amati perubahan wujud es batu menjadi air dan uap.",
              "activities": [
                {
                  "stageTitle": "Misi 1 — Memahami Visual",
                  "deepLearningBadge": "Understand • Mindful",
                  "instructions": "Amati gambar animasi lab di atas.",
                  "tasks": ["Sebutkan dua perubahan wujud pada gambar!"],
                  "studentResponseHint": "Tulis di kotak observasi."
                }
              ],
              "selfAssessmentChecklist": [
                "Saya aktif berdiskusi bersama kelompok."
              ],
              "teacherNotesAndKey": "Es mencair karena menyerap kalor."
            }
        """.trimIndent()

        val parsed = AiStudioRepository.parseLkpdJson(json, request)
        assertEquals("LKPD Detektif Perubahan Wujud Zat", parsed.title)
        assertEquals(LkpdTemplateStyle.EKSPERIMEN_SAINS, parsed.templateStyle)
        assertEquals(1, parsed.activities.size)
        assertTrue(parsed.visualPromptEn.contains("animated cartoon"))
        assertEquals("Es mencair karena menyerap kalor.", parsed.teacherNotesAndKey)
    }

    @Test
    fun `LkpdMarkdownFormatter includes school identity, approval block, and attribution`() {
        val profile = TeacherProfile.sampleDefault("u1")
        val lkpd = LkpdTemplateDefaults.emptySkeleton()
        val md = LkpdMarkdownFormatter.toMarkdown(lkpd, profile)

        assertTrue(md.contains("SMPN 1 GONDANG KAB. MOJOKERTO"))
        assertTrue(md.contains("20502646"))
        assertTrue(md.contains("Subai, S.Pd."))
        assertTrue(md.contains("Ilyas, S.Pd."))
        assertTrue(md.contains(TeacherProfile.POWERED_BY_ATTRIBUTION))
    }

    @Test
    fun `VoiceAudioRecorder buildWavBytes produces valid 44-byte RIFF WAVE header`() {
        val pcm = ByteArray(320) { 1 }
        val wav = VoiceAudioRecorder.buildWavBytes(pcm, sampleRate = 16_000)

        assertEquals(44 + pcm.size, wav.size)
        assertEquals('R'.code.toByte(), wav[0])
        assertEquals('I'.code.toByte(), wav[1])
        assertEquals('F'.code.toByte(), wav[2])
        assertEquals('F'.code.toByte(), wav[3])
        assertEquals('W'.code.toByte(), wav[8])
        assertEquals('A'.code.toByte(), wav[9])
        assertEquals('V'.code.toByte(), wav[10])
        assertEquals('E'.code.toByte(), wav[11])
    }
}
