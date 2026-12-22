package com.example

import com.example.data.ai.LessonPlanAiRepository
import com.example.data.ai.StructuredLessonPlanRequest
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.LessonPlanMarkdownFormatter
import com.example.data.model.LessonPlanTemplate
import com.example.data.model.TeacherProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LessonPlanParsingAndFormattingTest {

    @Test
    fun parseLessonPlanJson_andFormatToMarkdown_preservesAllComponents() {
        val profile = TeacherProfile.sampleDefault("u1")
        val request = StructuredLessonPlanRequest(
            template = LessonPlanTemplate.KEMENDIKDASMEN_STANDARD,
            educationLevel = "SMP/MTs",
            phase = "Fase D (Kelas 7-9)",
            grade = "Kelas 7 / Semester 1",
            subject = "IPA",
            topic = "Ekosistem Sawah Gondang",
            duration = "2 x 40 Menit",
            principles = DeepLearningCatalog.principles,
            dimensions = listOf("Penalaran Kritis", "Kolaborasi"),
            differentiationNotes = "Konteks lingkungan sekitar sekolah",
            profile = profile
        )

        val sampleAiJson = """
            {
              "title": "RPP+ IPA: Ekosistem Sawah Gondang",
              "objectives": {
                "capaianPembelajaran": "Peserta didik menganalisis interaksi antarkomponen ekosistem.",
                "tujuanPembelajaran": [
                  "Mengidentifikasi komponen biotik dan abiotik di ekosistem sawah.",
                  "Merancang upaya pelestarian keseimbangan rantai makanan lokal."
                ],
                "pemahamanBermakna": "Setiap makhluk hidup saling bergantung menjaga keseimbangan alam.",
                "pertanyaanPemantik": [
                  "Apa dampak jika populasi ular sawah menurun drastis?"
                ]
              },
              "activities": [
                {
                  "phaseTitle": "Kegiatan Awal (Orientasi Berkesadaran)",
                  "durationMinutes": "10 Menit",
                  "deepLearningFocus": "Berkesadaran (Mindful)",
                  "teacherSteps": ["Membuka kelas dengan teknik STOP singkat"],
                  "studentActivities": ["Mengamati foto sawah lokal"]
                },
                {
                  "phaseTitle": "Inti 1: Memahami",
                  "durationMinutes": "20 Menit",
                  "deepLearningFocus": "Bermakna",
                  "teacherSteps": ["Membimbing diskusi komponen ekosistem"],
                  "studentActivities": ["Memetakan jaring-jaring makanan"]
                },
                {
                  "phaseTitle": "Inti 2: Mengaplikasi",
                  "durationMinutes": "30 Menit",
                  "deepLearningFocus": "Menggembirakan",
                  "teacherSteps": ["Memfasilitasi proyek mini solusi ekosistem"],
                  "studentActivities": ["Membuat poster kampanye pelestarian sawah"]
                },
                {
                  "phaseTitle": "Inti 3: Merefleksi",
                  "durationMinutes": "10 Menit",
                  "deepLearningFocus": "Berkesadaran",
                  "teacherSteps": ["Memandu refleksi 3-2-1"],
                  "studentActivities": ["Menuliskan makna belajar hari ini"]
                },
                {
                  "phaseTitle": "Penutup",
                  "durationMinutes": "10 Menit",
                  "deepLearningFocus": "Bermakna",
                  "teacherSteps": ["Menyimpulkan dan memberi umpan balik"],
                  "studentActivities": ["Menyampaikan kesimpulan bersama"]
                }
              ],
              "assessments": {
                "asesmenAwal": "Kuis singkat 3 pertanyaan prasyarat.",
                "asesmenFormatif": "Lembar observasi diskusi kelompok dan peta konsep.",
                "asesmenSumatif": "Penilaian poster solusi dan soal uraian HOTS.",
                "rubrikKktp": [
                  {"level": "Perlu Bimbingan", "criteria": "Belum tepat membedakan biotik dan abiotik."},
                  {"level": "Cukup", "criteria": "Mampu menyebutkan komponen tetapi belum menganalisis hubungan."},
                  {"level": "Baik", "criteria": "Mampu menganalisis jaring makanan secara tepat."},
                  {"level": "Sangat Baik", "criteria": "Mampu merancang solusi pelestarian ekosistem berbasis data."}
                ],
                "pengayaanDanRemedial": "Pengayaan riset mini hama ramah lingkungan; remedial pendampingan kartu gambar."
              }
            }
        """.trimIndent()

        val parsed = LessonPlanAiRepository.parseLessonPlanJson(sampleAiJson, request)
        assertEquals("RPP+ IPA: Ekosistem Sawah Gondang", parsed.title)
        assertEquals(2, parsed.objectives.tujuanPembelajaran.size)
        assertEquals(5, parsed.activities.size)
        assertEquals(4, parsed.assessments.rubrikKktp.size)

        val markdown = LessonPlanMarkdownFormatter.toMarkdown(parsed, profile)
        assertTrue(markdown.contains("SMPN 1 GONDANG KAB. MOJOKERTO (NPSN: 20502646)"))
        assertTrue(markdown.contains("Komponen Tujuan Pembelajaran (Objectives)"))
        assertTrue(markdown.contains("Komponen Kegiatan Pembelajaran Deep Learning (Activities)"))
        assertTrue(markdown.contains("Komponen Asesmen & Rubrik KKTP (Assessments)"))
        assertTrue(markdown.contains("Powered by Ilyas Auliya Alqarany @2026"))
        assertTrue(markdown.contains("Subai, S.Pd."))
        assertTrue(markdown.contains("Ilyas, S.Pd."))
    }
}
