package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

enum class CbtQuestionType(val label: String, val shortLabel: String) {
    PG("Pilihan Ganda", "PG"),
    PG_KOMPLEKS("PG Kompleks (Multi-Jawaban)", "PGK"),
    BENAR_SALAH("Benar / Salah", "B/S"),
    ISIAN("Isian Singkat", "Isian"),
    URAIAN("Uraian / Esai", "Esai")
}

data class CbtQuestion(
    val id: String,
    val type: CbtQuestionType = CbtQuestionType.PG,
    val prompt: String,
    val options: List<String> = emptyList(),
    val correctKey: String = "",
    val rubricOrExplanation: String = "",
    val points: Double = 10.0
)

data class CbtSession(
    val id: String,
    val title: String,
    val subject: String = "IPA",
    val className: String = "Kelas 7A",
    val token: String = CbtAnalyticsEngine.generateToken(),
    val durationMinutes: Int = 60,
    val maxViolations: Int = 3,
    val shuffleQuestions: Boolean = true,
    val shuffleOptions: Boolean = true,
    val isActive: Boolean = true,
    val scheduleText: String = "Sesuai Jadwal Sekolah",
    val teacherWhatsApp: String = "628315882350",
    val questions: List<CbtQuestion> = emptyList()
) {
    val totalMaxPoints: Double get() = questions.sumOf { it.points.coerceAtLeast(1.0) }.coerceAtLeast(1.0)
}

data class CbtSubmission(
    val id: String,
    val sessionId: String,
    val studentName: String,
    val nisn: String = "",
    val className: String = "",
    val answers: Map<String, String> = emptyMap(),
    val violationCount: Int = 0,
    val violationLog: String = "",
    val durationSeconds: Int = 0,
    val submittedAtIso: String = "",
    val manualEssayBonus: Double = 0.0
) {
    fun isFlaggedCheating(maxAllowed: Int): Boolean = violationCount >= maxAllowed
}

data class CbtItemAnalysis(
    val questionId: String,
    val number: Int,
    val shortPrompt: String,
    val type: CbtQuestionType,
    val correctCount: Int,
    val totalRespondents: Int,
    val difficultyIndex: Double,
    val distractorCounts: Map<String, Int>
) {
    val difficultyLabel: String
        get() = when {
            totalRespondents == 0 -> "Belum ada data"
            difficultyIndex >= 0.71 -> "Mudah"
            difficultyIndex >= 0.31 -> "Sedang"
            else -> "Sukar"
        }
}

object CbtAnalyticsEngine {
    private val TOKEN_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generateToken(): String = buildString {
        repeat(6) { append(TOKEN_CHARS[Random.nextInt(TOKEN_CHARS.length)]) }
    }

    fun scoreQuestion(q: CbtQuestion, rawAnswer: String): Double {
        val ans = rawAnswer.trim()
        if (ans.isEmpty()) return 0.0
        val pts = q.points.coerceAtLeast(1.0)
        return when (q.type) {
            CbtQuestionType.PG, CbtQuestionType.BENAR_SALAH ->
                if (ans.equals(q.correctKey.trim(), ignoreCase = true)) pts else 0.0
            CbtQuestionType.PG_KOMPLEKS -> {
                val expected = q.correctKey.split(",", ";").map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
                val actual = ans.split(",", ";").map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
                if (expected.isEmpty()) 0.0 else if (expected == actual) pts else 0.0
            }
            CbtQuestionType.ISIAN ->
                if (ans.equals(q.correctKey.trim(), ignoreCase = true)) pts else 0.0
            CbtQuestionType.URAIAN -> 0.0 // Graded manually or via AI rubric draft
        }
    }

    fun objectivePoints(session: CbtSession, sub: CbtSubmission): Double =
        session.questions.sumOf { q -> scoreQuestion(q, sub.answers[q.id].orEmpty()) }

    fun finalScore100(session: CbtSession, sub: CbtSubmission): Double {
        val total = objectivePoints(session, sub) + sub.manualEssayBonus.coerceAtLeast(0.0)
        val pct = (total / session.totalMaxPoints) * 100.0
        return ((pct * 10.0).roundToInt() / 10.0).coerceIn(0.0, 100.0)
    }

    fun analyzeItems(session: CbtSession, subs: List<CbtSubmission>): List<CbtItemAnalysis> =
        session.questions.mapIndexed { idx, q ->
            val counts = mutableMapOf<String, Int>()
            var correct = 0
            subs.forEach { s ->
                val ans = s.answers[q.id].orEmpty().trim()
                if (ans.isNotEmpty()) {
                    val key = ans.uppercase(Locale.ROOT).take(12)
                    counts[key] = (counts[key] ?: 0) + 1
                }
                if (scoreQuestion(q, ans) > 0.0) correct++
            }
            val total = subs.size
            val p = if (total == 0) 0.0 else ((correct.toDouble() / total) * 100.0).roundToInt() / 100.0
            CbtItemAnalysis(
                questionId = q.id,
                number = idx + 1,
                shortPrompt = q.prompt.take(55),
                type = q.type,
                correctCount = correct,
                totalRespondents = total,
                difficultyIndex = p,
                distractorCounts = counts
            )
        }

    fun parseSubmissionJsonOrCode(raw: String, fallbackSessionId: String): CbtSubmission? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val jsonText = if (trimmed.startsWith("{")) {
            trimmed
        } else {
            runCatching {
                val decoded = android.util.Base64.decode(trimmed, android.util.Base64.DEFAULT)
                String(decoded, Charsets.UTF_8)
            }.getOrNull() ?: return null
        }
        return runCatching {
            val o = JSONObject(jsonText)
            val ansObj = o.optJSONObject("answers") ?: JSONObject()
            val ansMap = mutableMapOf<String, String>()
            val keys = ansObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                ansMap[k] = ansObj.optString(k)
            }
            CbtSubmission(
                id = "sub_${System.currentTimeMillis()}_${Random.nextInt(999)}",
                sessionId = o.optString("sessionId", fallbackSessionId).ifBlank { fallbackSessionId },
                studentName = o.optString("studentName").trim().ifBlank { "Peserta Ujian" },
                nisn = o.optString("nisn").trim(),
                className = o.optString("className").trim(),
                answers = ansMap,
                violationCount = o.optInt("violations", 0).coerceAtLeast(0),
                violationLog = o.optString("violationLog").take(300),
                durationSeconds = o.optInt("durationSeconds", 0).coerceAtLeast(0),
                submittedAtIso = o.optString("submittedAt")
            )
        }.getOrNull()
    }

    fun encodeSessionPackageJson(session: CbtSession, schoolName: String): String {
        val qArr = JSONArray()
        session.questions.forEach { q ->
            val optArr = JSONArray()
            q.options.forEach { optArr.put(it) }
            // Security: deliberately omit correctKey from student-facing exam package!
            qArr.put(JSONObject().apply {
                put("id", q.id)
                put("type", q.type.name)
                put("prompt", q.prompt)
                put("options", optArr)
                put("points", q.points)
            })
        }
        return JSONObject().apply {
            put("sessionId", session.id)
            put("title", session.title)
            put("subject", session.subject)
            put("className", session.className)
            put("schoolName", schoolName)
            put("token", session.token)
            put("durationMinutes", session.durationMinutes)
            put("maxViolations", session.maxViolations)
            put("shuffleQuestions", session.shuffleQuestions)
            put("shuffleOptions", session.shuffleOptions)
            put("teacherWhatsApp", session.teacherWhatsApp.filter { it.isDigit() })
            put("questions", qArr)
        }.toString()
    }

    fun buildParticipantCardsMarkdown(
        profile: TeacherProfile,
        session: CbtSession,
        roster: List<RosterStudent>
    ): String = buildString {
        appendLine("# KARTU PESERTA UJIAN ONLINE (CBT)")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        appendLine("- **Ujian**: ${session.title}")
        appendLine("- **Mata Pelajaran**: ${session.subject} | **Kelas**: ${session.className}")
        appendLine("- **Jadwal**: ${session.scheduleText} | **Durasi**: ${session.durationMinutes} Menit")
        appendLine("- **Token Ruang Ujian**: **${session.token}**")
        appendLine()
        if (roster.isEmpty()) {
            appendLine("- Tambahkan daftar siswa di menu Daftar Siswa untuk mencetak kartu tiap peserta.")
        } else {
            roster.forEachIndexed { idx, s ->
                appendLine("## ${idx + 1}. ${s.name} — NISN: ${s.nisn.ifBlank { "-" }} (${s.className})")
                appendLine("Token Akses: **${session.token}** • Durasi: ${session.durationMinutes} menit • Jaga kejujuran akademik.")
                appendLine()
            }
        }
    }

    fun buildAttendanceSheetMarkdown(
        profile: TeacherProfile,
        session: CbtSession,
        roster: List<RosterStudent>
    ): String = buildString {
        appendLine("# DAFTAR HADIR PESERTA UJIAN ONLINE (CBT)")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        appendLine("- **Ujian**: ${session.title} (${session.subject})")
        appendLine("- **Kelas**: ${session.className} | **Token**: ${session.token}")
        appendLine("- **Jadwal**: ${session.scheduleText}")
        appendLine()
        if (roster.isEmpty()) {
            appendLine("- Daftar siswa belum dimuat.")
        } else {
            roster.forEachIndexed { idx, s ->
                appendLine("${idx + 1}. **${s.name}** (NISN: ${s.nisn.ifBlank { "-" }}) — [  ] Hadir  [  ] Tidak Hadir | Paraf: ________")
            }
        }
    }

    fun buildExamMinutesMarkdown(
        profile: TeacherProfile,
        session: CbtSession,
        subs: List<CbtSubmission>
    ): String = buildString {
        val avg = if (subs.isEmpty()) 0.0 else subs.map { finalScore100(session, it) }.average()
        val flagged = subs.count { it.isFlaggedCheating(session.maxViolations) }
        appendLine("# BERITA ACARA PELAKSANAAN UJIAN ONLINE (CBT)")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        appendLine("- **Nama Ujian**: ${session.title}")
        appendLine("- **Mata Pelajaran / Kelas**: ${session.subject} / ${session.className}")
        appendLine("- **Token Sesi**: ${session.token}")
        appendLine("- **Durasi / Batas Pindah Tab**: ${session.durationMinutes} menit / ${session.maxViolations}x")
        appendLine("- **Jumlah Peserta Mengumpulkan**: ${subs.size}")
        appendLine("- **Rata-rata Skor**: ${String.format(Locale.US, "%.1f", avg)}")
        appendLine("- **Catatan Pelanggaran Anti-Curang**: $flagged peserta mencapai batas peringatan pindah tab")
        appendLine()
        appendLine("## Rekap Nilai Peserta")
        subs.forEachIndexed { idx, s ->
            val sc = String.format(Locale.US, "%.1f", finalScore100(session, s))
            appendLine("${idx + 1}. **${s.studentName}** (${s.nisn.ifBlank { "-" }}) — Skor: **$sc** | Pindah Tab: ${s.violationCount}x")
        }
    }
}
