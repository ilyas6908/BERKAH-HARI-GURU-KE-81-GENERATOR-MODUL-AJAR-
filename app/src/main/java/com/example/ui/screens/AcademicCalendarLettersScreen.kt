package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.EffectiveWeeksSnapshot
import com.example.data.model.HolidayPeriod
import com.example.data.model.OfficialLetterBuilder
import com.example.data.model.OfficialLetterType
import com.example.data.model.RosterStudent
import com.example.data.model.SchoolStaffMember
import com.example.data.model.TeacherProfile
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.DocumentExporter
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicCalendarLettersScreen(
    effectiveWeeks: EffectiveWeeksSnapshot,
    rosterStudents: List<RosterStudent>,
    staffList: List<SchoolStaffMember> = emptyList(),
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onUpdateEffectiveWeeks: (EffectiveWeeksSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    // Effective Weeks form state
    var newHolidayLabel by remember { mutableStateOf("") }
    var newHolidayWeeks by remember { mutableStateOf("1") }

    // Official Letter form state
    var letterType by remember { mutableStateOf(OfficialLetterType.PANGGILAN_ORTU) }
    var letterNumber by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(CalendarDateUtils.formatDisplayDate(CalendarDateUtils.todayIso())) }
    var studentOrRecipient by remember { mutableStateOf("") }
    var nisnOrId by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("Kelas 7A") }
    var activityOrReason by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var eventPlace by remember { mutableStateOf(profile.schoolName) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Minggu Efektif & Surat Resmi",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kalkulator JP Prota/Prosem • Generator Surat Kop PDF",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${effectiveWeeks.semesterLabel} • ${effectiveWeeks.effectiveWeeks} Pekan Efektif (${effectiveWeeks.effectiveJp} JP)",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Minggu Efektif", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_effective_weeks")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Surat Resmi PDF", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_official_letters")
                    )
                }
            }

            if (selectedTab == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = effectiveWeeks.semesterLabel,
                                onValueChange = { onUpdateEffectiveWeeks(effectiveWeeks.copy(semesterLabel = it)) },
                                label = { Text("Label Semester / Tahun Ajaran") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Total Pekan Kalender: ${effectiveWeeks.totalCalendarWeeks} pekan",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = effectiveWeeks.totalCalendarWeeks.toFloat(),
                                onValueChange = { onUpdateEffectiveWeeks(effectiveWeeks.copy(totalCalendarWeeks = it.toInt())) },
                                valueRange = 14f..30f,
                                steps = 15
                            )
                            Text(
                                "Alokasi JP per Pekan: ${effectiveWeeks.jpPerWeek} JP",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = effectiveWeeks.jpPerWeek.toFloat(),
                                onValueChange = { onUpdateEffectiveWeeks(effectiveWeeks.copy(jpPerWeek = it.toInt())) },
                                valueRange = 1f..12f,
                                steps = 10
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WeeksKpi("Kalender", "${effectiveWeeks.totalCalendarWeeks}", Modifier.weight(1f))
                                WeeksKpi("Tdk Efektif", "${effectiveWeeks.nonEffectiveWeeks}", Modifier.weight(1f))
                                WeeksKpi("Efektif", "${effectiveWeeks.effectiveWeeks}", Modifier.weight(1f))
                                WeeksKpi("Total JP", "${effectiveWeeks.effectiveJp}", Modifier.weight(1f))
                            }

                            Button(
                                onClick = {
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "Rincian Minggu Efektif ${effectiveWeeks.semesterLabel}",
                                        docTypeLabel = "Lampiran Prota/Prosem",
                                        metadataRows = listOf(
                                            "Periode" to effectiveWeeks.semesterLabel,
                                            "Pekan Efektif" to "${effectiveWeeks.effectiveWeeks} pekan",
                                            "Total JP" to "${effectiveWeeks.effectiveJp} JP"
                                        ),
                                        markdown = effectiveWeeks.buildMarkdown(profile),
                                        profile = profile
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_effective_weeks_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cetak Lampiran Prota/Prosem PDF")
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tambah Pekan Tidak Efektif / Libur", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newHolidayLabel,
                                    onValueChange = { newHolidayLabel = it },
                                    label = { Text("Keterangan (mis. Libur Lebaran)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newHolidayWeeks,
                                    onValueChange = { newHolidayWeeks = it },
                                    label = { Text("Pekan") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.width(76.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val lbl = newHolidayLabel.trim()
                                    val w = (newHolidayWeeks.toIntOrNull() ?: 1).coerceIn(1, 12)
                                    if (lbl.isNotEmpty()) {
                                        val next = effectiveWeeks.holidays + HolidayPeriod("h_${System.currentTimeMillis()}", lbl, w)
                                        onUpdateEffectiveWeeks(effectiveWeeks.copy(holidays = next))
                                        newHolidayLabel = ""
                                        newHolidayWeeks = "1"
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tambah Periode")
                            }
                        }
                    }
                }

                items(effectiveWeeks.holidays, key = { it.id }) { h ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${h.weeks} pekan tidak efektif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    onUpdateEffectiveWeeks(effectiveWeeks.copy(holidays = effectiveWeeks.holidays.filterNot { it.id == h.id }))
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus periode", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Official Letters
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Pilih Template Surat Resmi", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OfficialLetterType.entries.forEach { t ->
                                    FilterChip(
                                        selected = letterType == t,
                                        onClick = { letterType = t },
                                        label = { Text(t.shortLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            DocTypeBadge(text = letterType.label)

                            if (rosterStudents.isNotEmpty() && letterType != OfficialLetterType.SK_PANITIA) {
                                Text("Isi cepat dari Daftar Siswa:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rosterStudents.take(8).forEach { r ->
                                        FilterChip(
                                            selected = studentOrRecipient == r.name,
                                            onClick = {
                                                studentOrRecipient = r.name
                                                nisnOrId = r.nisn
                                                className = r.className
                                            },
                                            label = { Text(r.name.substringBefore(" ")) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            } else if (staffList.isNotEmpty() && letterType == OfficialLetterType.SK_PANITIA) {
                                Text("Isi cepat dari Direktori GTK & TU:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    staffList.take(8).forEach { stf ->
                                        FilterChip(
                                            selected = studentOrRecipient == stf.name,
                                            onClick = {
                                                studentOrRecipient = stf.name
                                                nisnOrId = stf.nipOrNuptk
                                                className = stf.subjectOrUnit.ifBlank { stf.role.label }
                                            },
                                            label = { Text(stf.name.substringBefore(" ")) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(letterNumber, { letterNumber = it }, label = { Text("Nomor Surat (otomatis jika kosong)") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(dateLabel, { dateLabel = it }, label = { Text("Tanggal Surat") }, singleLine = true, modifier = Modifier.weight(0.9f))
                            }
                            OutlinedTextField(
                                value = studentOrRecipient,
                                onValueChange = { studentOrRecipient = it },
                                label = { Text(if (letterType == OfficialLetterType.SK_PANITIA) "Nama Guru / Penerima Tugas" else "Nama Siswa") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("letter_recipient_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(nisnOrId, { nisnOrId = it }, label = { Text(if (letterType == OfficialLetterType.SK_PANITIA) "NIP / ID" else "NISN") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(className, { className = it }, label = { Text(if (letterType == OfficialLetterType.SK_PANITIA) "Unit / Jabatan" else "Kelas") }, singleLine = true, modifier = Modifier.weight(0.9f))
                            }
                            OutlinedTextField(
                                value = activityOrReason,
                                onValueChange = { activityOrReason = it },
                                label = { Text("Keperluan / Nama Kegiatan / Uraian Tugas") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(eventDate, { eventDate = it }, label = { Text("Hari / Tanggal Acara") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(eventPlace, { eventPlace = it }, label = { Text("Tempat / Lokasi") }, singleLine = true, modifier = Modifier.weight(1f))
                            }

                            Button(
                                onClick = {
                                    val md = OfficialLetterBuilder.buildMarkdown(
                                        type = letterType,
                                        letterNumber = letterNumber,
                                        dateLabel = dateLabel,
                                        studentOrRecipient = studentOrRecipient,
                                        nisnOrId = nisnOrId,
                                        className = className,
                                        activityOrReason = activityOrReason,
                                        eventDate = eventDate,
                                        eventPlace = eventPlace,
                                        profile = profile
                                    )
                                    DocumentExporter.printMarkdownDocumentPdf(
                                        context = context,
                                        title = "${letterType.label} - ${studentOrRecipient.ifBlank { profile.teacherName }}",
                                        docTypeLabel = letterType.shortLabel,
                                        metadataRows = listOf(
                                            "Nomor Surat" to letterNumber.ifBlank { "${letterType.codePrefix}/042/2026" },
                                            "Tanggal" to dateLabel,
                                            "Satuan Pendidikan" to profile.schoolName
                                        ),
                                        markdown = md,
                                        profile = profile
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_official_letter_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cetak Surat Kop Resmi PDF")
                            }
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}

@Composable
private fun WeeksKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
