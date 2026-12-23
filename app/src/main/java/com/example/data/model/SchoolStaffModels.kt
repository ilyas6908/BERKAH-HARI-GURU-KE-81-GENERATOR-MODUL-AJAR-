package com.example.data.model

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.example.data.agenda.CalendarDateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

enum class AppWorkMode(val label: String, val shortLabel: String, val subtitle: String) {
    GURU(
        "Mode Guru & Wali Kelas",
        "Guru / Wali",
        "Fokus perangkat ajar, penilaian, CBT, jurnal harian & laporan orang tua"
    ),
    TU_ADMIN(
        "Mode TU / Administrasi Sekolah",
        "TU / Admin",
        "Fokus direktori GTK & wali kelas, agenda surat masuk/keluar, surat resmi & sarpras"
    )
}

enum class StaffRole(val label: String, val shortLabel: String, val isHomeroomCapable: Boolean = false) {
    KEPALA_SEKOLAH("Kepala Sekolah", "Kepsek"),
    WAKASEK("Wakil Kepala Sekolah", "Wakasek"),
    WALI_KELAS("Wali Kelas", "Wali Kelas", isHomeroomCapable = true),
    GURU_MAPEL("Guru Mata Pelajaran", "Guru Mapel", isHomeroomCapable = true),
    GURU_BK("Guru BK / Konselor", "Guru BK"),
    TU_ADMIN("Tenaga Administrasi / TU", "TU / Admin"),
    OPERATOR("Operator Sekolah / Dapodik", "Operator"),
    PUSTAKAWAN("Pustakawan", "Pustaka"),
    LABORAN("Laboran", "Laboran"),
    KEUANGAN("Bendahara / Keuangan", "Keuangan"),
    LAINNYA("Tendik / Lainnya", "Lainnya");

    companion object {
        fun fromRaw(raw: String): StaffRole {
            val clean = raw.trim().lowercase()
            return when {
                clean.contains("kepala") || clean.contains("kepsek") -> KEPALA_SEKOLAH
                clean.contains("wakasek") || clean.contains("wakil") -> WAKASEK
                clean.contains("wali") -> WALI_KELAS
                clean.contains("bk") || clean.contains("konsel") -> GURU_BK
                clean.contains("operator") || clean.contains("dapodik") -> OPERATOR
                clean.contains("pustaka") -> PUSTAKAWAN
                clean.contains("laboran") || clean.contains("lab") -> LABORAN
                clean.contains("bendahara") || clean.contains("keuang") -> KEUANGAN
                clean.contains("tu") || clean.contains("tata usaha") || clean.contains("admin") -> TU_ADMIN
                clean.contains("guru") || clean.contains("mapel") -> GURU_MAPEL
                else -> entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: GURU_MAPEL
            }
        }
    }
}

data class SchoolStaffMember(
    val id: String,
    val name: String,
    val nipOrNuptk: String = "",
    val role: StaffRole = StaffRole.GURU_MAPEL,
    val subjectOrUnit: String = "",
    val homeroomClass: String = "",
    val phone: String = "",
    val email: String = "",
    val employmentStatus: String = "PNS"
)

enum class CorrespondenceType(val label: String, val shortLabel: String) {
    MASUK("Surat Masuk", "Masuk"),
    KELUAR("Surat Keluar", "Keluar")
}

data class SchoolCorrespondenceItem(
    val id: String,
    val type: CorrespondenceType = CorrespondenceType.MASUK,
    val letterNumber: String,
    val dateIso: String = CalendarDateUtils.todayIso(),
    val senderOrTarget: String,
    val subject: String,
    val dispositionOrNote: String = "",
    val status: String = "Diproses"
)

enum class InventoryCondition(val label: String) {
    BAIK("Baik"),
    RUSAK_RINGAN("Rusak Ringan"),
    RUSAK_BERAT("Rusak Berat")
}

data class SchoolInventoryItem(
    val id: String,
    val code: String,
    val name: String,
    val location: String = "Ruang Kelas",
    val quantity: Int = 1,
    val condition: InventoryCondition = InventoryCondition.BAIK,
    val note: String = ""
)

data class SchoolStaffSnapshot(
    val workMode: AppWorkMode = AppWorkMode.GURU,
    val staffList: List<SchoolStaffMember> = emptyList(),
    val correspondences: List<SchoolCorrespondenceItem> = emptyList(),
    val inventories: List<SchoolInventoryItem> = emptyList()
)

object StaffRosterParser {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_ROWS = 400

    suspend fun importFromUri(context: Context, uri: Uri): Result<List<SchoolStaffMember>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                    readBoundedBytes(input, MAX_IMPORT_BYTES)
                } ?: throw IllegalStateException("Tidak dapat membuka berkas yang dipilih.")
                require(bytes.isNotEmpty()) { "Berkas kosong." }

                val looksZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
                val isXlsx = looksZip && (mime.contains("spreadsheet") || uri.toString().lowercase().contains(".xlsx") || hasXlsxEntries(bytes))
                val rows = if (isXlsx) parseXlsxRows(bytes) else StudentRosterParser.parseCsvRows(String(bytes, Charsets.UTF_8))
                rowsToStaff(rows)
            }
        }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val buf = ByteArray(4096)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read == -1) break
            total += read
            require(total <= maxBytes) { "Ukuran berkas melebihi batas aman 2 MB." }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun hasXlsxEntries(bytes: ByteArray): Boolean = runCatching {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name.startsWith("xl/worksheets/")) return true
                entry = zis.nextEntry
            }
        }
        false
    }.getOrDefault(false)

    private fun parseXlsxRows(bytes: ByteArray): List<List<String>> {
        var sharedStringsXml: ByteArray? = null
        var firstSheetXml: ByteArray? = null
        var totalUnzipped = 0
        val maxUnzipped = 8 * 1024 * 1024

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                        val content = readBoundedBytes(zis, maxUnzipped - totalUnzipped)
                        totalUnzipped += content.size
                        sharedStringsXml = content
                    }
                    entry.name.equals("xl/worksheets/sheet1.xml", ignoreCase = true) ||
                        (firstSheetXml == null && entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml")) -> {
                        val content = readBoundedBytes(zis, maxUnzipped - totalUnzipped)
                        totalUnzipped += content.size
                        firstSheetXml = content
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetBytes = firstSheetXml ?: throw IllegalStateException("Sheet1 tidak ditemukan dalam file Excel.")
        val sharedStrings = sharedStringsXml?.let(::parseSharedStrings) ?: emptyList()
        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; sb.clear() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) sb.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; list.add(sb.toString()) }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow = mutableMapOf<Int, String>()
        var currentColIdx = 0
        var currentType = ""
        var inValue = false
        var inInlineT = false
        val valueBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_IMPORT_ROWS + 8) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r").orEmpty()
                        currentColIdx = columnIndexFromRef(ref).coerceAtLeast(currentRow.size)
                        currentType = parser.getAttributeValue(null, "t").orEmpty()
                        valueBuf.clear()
                    }
                    "v" -> inValue = true
                    "t" -> inInlineT = true
                }
                XmlPullParser.TEXT -> if (inValue || inInlineT) valueBuf.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineT = false
                    "c" -> {
                        val raw = valueBuf.toString()
                        val resolved = when (currentType) {
                            "s" -> sharedStrings.getOrNull(raw.trim().toIntOrNull() ?: -1).orEmpty()
                            else -> raw
                        }
                        currentRow[currentColIdx] = resolved
                        currentType = ""
                    }
                    "row" -> {
                        if (currentRow.isNotEmpty()) {
                            val maxCol = (currentRow.keys.maxOrNull() ?: 0).coerceAtMost(20)
                            rows.add((0..maxCol).map { currentRow[it].orEmpty() })
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String): Int {
        var idx = 0
        var found = false
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                found = true
                idx = idx * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else break
        }
        return if (found) idx - 1 else 0
    }

    fun rowsToStaff(rows: List<List<String>>): List<SchoolStaffMember> {
        if (rows.isEmpty()) return emptyList()
        var nameCol = -1
        var nipCol = -1
        var roleCol = -1
        var subjectCol = -1
        var homeroomCol = -1
        var phoneCol = -1
        var emailCol = -1
        var statusCol = -1
        var startRow = 0

        val scanLimit = minOf(8, rows.size)
        for (r in 0 until scanLimit) {
            val lower = rows[r].map { it.trim().lowercase() }
            val nIdx = lower.indexOfFirst { it.contains("nama") && !it.contains("sekolah") && !it.contains("mapel") }
            if (nIdx >= 0) {
                nameCol = nIdx
                nipCol = lower.indexOfFirst { it.contains("nip") || it.contains("nuptk") || it.contains("nik") }
                roleCol = lower.indexOfFirst { it.contains("jabatan") || it.contains("peran") || it.contains("tugas") }
                subjectCol = lower.indexOfFirst { it.contains("mapel") || it.contains("unit") || it.contains("bidang") }
                homeroomCol = lower.indexOfFirst { it.contains("wali") || it.contains("kelas") || it.contains("rombel") }
                phoneCol = lower.indexOfFirst { it.contains("hp") || it.contains("wa") || it.contains("telp") || it.contains("kontak") }
                emailCol = lower.indexOfFirst { it.contains("email") || it.contains("surel") }
                statusCol = lower.indexOfFirst { it.contains("status") || it.contains("kepegawaian") }
                startRow = r + 1
                break
            }
        }

        if (nameCol < 0) {
            val sample = rows.first()
            nameCol = if (sample.size >= 2 && sample[0].trim().all { it.isDigit() }) 1 else 0
            nipCol = nameCol + 1
            roleCol = nameCol + 2
            subjectCol = nameCol + 3
            homeroomCol = nameCol + 4
        }

        val out = mutableListOf<SchoolStaffMember>()
        for (r in startRow until rows.size) {
            if (out.size >= MAX_IMPORT_ROWS) break
            val row = rows[r]
            val name = StudentRosterParser.sanitizeCell(row.getOrElse(nameCol) { "" }, 90)
            if (name.isBlank() || name.equals("nama", ignoreCase = true) || name.length < 3) continue
            val nip = if (nipCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(nipCol) { "" }, 36) else ""
            val roleRaw = if (roleCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(roleCol) { "" }, 48) else ""
            val subject = if (subjectCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(subjectCol) { "" }, 60) else ""
            val homeroom = if (homeroomCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(homeroomCol) { "" }, 36) else ""
            val phone = if (phoneCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(phoneCol) { "" }, 24) else ""
            val email = if (emailCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(emailCol) { "" }, 64) else ""
            val status = if (statusCol >= 0) StudentRosterParser.sanitizeCell(row.getOrElse(statusCol) { "" }, 24).ifBlank { "PNS" } else "PNS"

            val role = when {
                roleRaw.isNotBlank() -> StaffRole.fromRaw(roleRaw)
                homeroom.isNotBlank() -> StaffRole.WALI_KELAS
                else -> StaffRole.GURU_MAPEL
            }
            out.add(
                SchoolStaffMember(
                    id = "stf_${System.currentTimeMillis()}_${out.size}",
                    name = name,
                    nipOrNuptk = nip,
                    role = role,
                    subjectOrUnit = subject,
                    homeroomClass = homeroom,
                    phone = phone,
                    email = email,
                    employmentStatus = status
                )
            )
        }
        return out
    }

    fun buildTemplateCsv(): String = buildString {
        appendLine("No,Nama Lengkap,NIP/NUPTK,Jabatan,Mapel/Unit,Wali Kelas,No HP/WA,Email,Status Kepegawaian")
        appendLine("1,Dr. Hendra Wijaya M.Pd,197504122000031002,Kepala Sekolah,Manajemen Sekolah,-,081234567801,kepsek@sekolah.sch.id,PNS")
        appendLine("2,Ilyas Auliya Alqarany S.Pd,199305102022211005,Wali Kelas,IPA,Kelas 7A,08315882350,ilyas@sekolah.sch.id,PPPK")
        appendLine("3,Siti Rahmawati S.Pd,198811202015042001,Guru Mapel,Bahasa Indonesia,-,081234567803,siti@sekolah.sch.id,PNS")
        appendLine("4,Agus Saputra S.E,199002152019031004,TU / Admin,Tata Usaha & Surat,-,081234567804,tu@sekolah.sch.id,PPPK")
        appendLine("5,Rina Kartika S.Kom,-,Operator Sekolah,Dapodik & CBT,-,081234567805,operator@sekolah.sch.id,PTT")
    }
}

object StaffReportBuilder {
    fun buildCorrespondenceMarkdown(
        profile: TeacherProfile,
        items: List<SchoolCorrespondenceItem>
    ): String = buildString {
        appendLine("# BUKU AGENDA SURAT MASUK & SURAT KELUAR")
        appendLine("Administrasi Tata Usaha (TU) — ${profile.schoolName}")
        appendLine()
        appendLine("- **Total Surat**: ${items.size} (Masuk: ${items.count { it.type == CorrespondenceType.MASUK }} • Keluar: ${items.count { it.type == CorrespondenceType.KELUAR }})")
        appendLine()
        if (items.isEmpty()) {
            appendLine("- Belum ada catatan surat masuk/keluar.")
        } else {
            items.sortedByDescending { it.dateIso }.forEachIndexed { idx, c ->
                appendLine("${idx + 1}. **[${c.type.label}] ${c.letterNumber}** (${CalendarDateUtils.formatDisplayDate(c.dateIso)})")
                appendLine("   - Pengirim/Tujuan: ${c.senderOrTarget} • Perihal: **${c.subject}** • Status: ${c.status}")
                if (c.dispositionOrNote.isNotBlank()) appendLine("   - Disposisi/Catatan: ${c.dispositionOrNote}")
            }
        }
    }

    fun buildInventoryMarkdown(
        profile: TeacherProfile,
        items: List<SchoolInventoryItem>
    ): String = buildString {
        appendLine("# DAFTAR INVENTARIS & SARANA PRASARANA SEKOLAH")
        appendLine("Satuan Pendidikan: ${profile.schoolName}")
        appendLine()
        val totalUnit = items.sumOf { it.quantity.coerceAtLeast(0) }
        appendLine("- **Jenis Barang**: ${items.size} item • **Total Unit**: $totalUnit unit")
        appendLine("- **Kondisi Baik**: ${items.count { it.condition == InventoryCondition.BAIK }} • **Rusak Ringan**: ${items.count { it.condition == InventoryCondition.RUSAK_RINGAN }} • **Rusak Berat**: ${items.count { it.condition == InventoryCondition.RUSAK_BERAT }}")
        appendLine()
        if (items.isEmpty()) {
            appendLine("- Belum ada data inventaris sarpras.")
        } else {
            items.forEachIndexed { idx, inv ->
                appendLine("${idx + 1}. **[${inv.code.ifBlank { "-" }}] ${inv.name}** — ${inv.quantity} unit • Lokasi: ${inv.location} • Kondisi: **${inv.condition.label}**" +
                    (inv.note.takeIf { it.isNotBlank() }?.let { " | $it" } ?: ""))
            }
        }
    }
}
