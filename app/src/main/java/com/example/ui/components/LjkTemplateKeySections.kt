package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GradeColumnKey
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.LjkAnswerKey
import com.example.data.model.LjkMatrixLabelMode
import com.example.data.model.LjkPresets
import com.example.data.model.LjkScoringEngine
import com.example.data.model.LjkScoringMode
import com.example.data.model.LjkTemplate

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.ljkTemplateItems(
    template: LjkTemplate,
    availableClasses: List<String>,
    isScanningTemplate: Boolean,
    onApplyPreset: (LjkTemplate) -> Unit,
    onUpdateTemplate: (LjkTemplate) -> Unit,
    onScanTemplateGallery: () -> Unit,
    onScanTemplateCamera: () -> Unit,
    onExportBlankPdf: () -> Unit
) {
    item {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DocTypeBadge(text = "DETEKSI OTOMATIS AI VISION")
                Text(
                    "Sesuaikan Template dari Foto LJK",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "Unggah atau foto LJK kosong agar jumlah soal PG, PG Kompleks, Matriks B/R–S/TR, dan Uraian terdeteksi otomatis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onScanTemplateGallery,
                        enabled = !isScanningTemplate,
                        modifier = Modifier.weight(1f).testTag("ljk_scan_tpl_gallery_btn")
                    ) {
                        if (isScanningTemplate) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(end = 6.dp))
                        } else {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Dari Foto")
                    }
                    OutlinedButton(
                        onClick = onScanTemplateCamera,
                        enabled = !isScanningTemplate,
                        modifier = Modifier.weight(1f).testTag("ljk_scan_tpl_cam_btn")
                    ) {
                        Text("Kamera")
                    }
                }
                OutlinedButton(
                    onClick = onExportBlankPdf,
                    modifier = Modifier.fillMaxWidth().testTag("ljk_export_blank_pdf_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Cetak PDF LJK Kosong (A4)")
                }
            }
        }
    }

    item {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Preset Template Siap Pakai", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = template.pgCount == 30 && template.complexCount == 5 && template.matrixCount == 5,
                        onClick = { onApplyPreset(LjkPresets.standardAsasTemplate(template.subject, template.className)) },
                        label = { Text("ASAS Standar (Foto)") }
                    )
                    FilterChip(
                        selected = template.pgCount == 40 && template.complexCount == 0,
                        onClick = { onApplyPreset(LjkPresets.pg40Template(template.subject, template.className)) },
                        label = { Text("40 PG (A–D)") }
                    )
                    FilterChip(
                        selected = template.pgCount == 35 && template.pgOptionsCount == 5,
                        onClick = { onApplyPreset(LjkPresets.sma35EssayTemplate(template.subject, template.className)) },
                        label = { Text("SMA 35 PG (A–E) + 5") }
                    )
                }
            }
        }
    }

    item {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pengaturan Ujian & Sinkronisasi Nilai", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = template.examTitle,
                    onValueChange = { onUpdateTemplate(template.copy(examTitle = it)) },
                    label = { Text("Judul Ujian") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = template.subject,
                        onValueChange = { onUpdateTemplate(template.copy(subject = it)) },
                        label = { Text("Mata Pelajaran") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = template.className,
                        onValueChange = { onUpdateTemplate(template.copy(className = it)) },
                        label = { Text("Kelas") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (availableClasses.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableClasses.forEach { cls ->
                            FilterChip(
                                selected = template.className.equals(cls, true),
                                onClick = { onUpdateTemplate(template.copy(className = cls)) },
                                label = { Text(cls) }
                            )
                        }
                    }
                }
                Text("Target Kolom Buku Nilai", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GradeColumnKey.entries.forEach { col ->
                        FilterChip(
                            selected = template.targetColumn == col,
                            onClick = { onUpdateTemplate(template.copy(targetColumn = col)) },
                            label = { Text(col.shortLabel) }
                        )
                    }
                }
            }
        }
    }

    item {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Struktur Soal & Bobot (Total: ${GradebookReportBuilder.formatNum(template.totalMaxPoints())} poin)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                SectionNumberPair(
                    title = "I. PG",
                    count = template.pgCount,
                    weight = template.pgWeightPoints,
                    onCount = { onUpdateTemplate(template.copy(pgCount = it.coerceIn(0, 60))) },
                    onWeight = { onUpdateTemplate(template.copy(pgWeightPoints = it.coerceIn(0.0, 200.0))) }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(4 to "Opsi A–D", 5 to "Opsi A–E").forEach { (n, lbl) ->
                        FilterChip(
                            selected = template.pgOptionsCount == n,
                            onClick = { onUpdateTemplate(template.copy(pgOptionsCount = n)) },
                            label = { Text(lbl) }
                        )
                    }
                }
                SectionNumberPair(
                    title = "II. PG Kompleks",
                    count = template.complexCount,
                    weight = template.complexWeightPoints,
                    onCount = { onUpdateTemplate(template.copy(complexCount = it.coerceIn(0, 20))) },
                    onWeight = { onUpdateTemplate(template.copy(complexWeightPoints = it.coerceIn(0.0, 200.0))) }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LjkScoringMode.entries.forEach { m ->
                        FilterChip(
                            selected = template.complexScoringMode == m,
                            onClick = { onUpdateTemplate(template.copy(complexScoringMode = m)) },
                            label = { Text(m.label) }
                        )
                    }
                }
                SectionNumberPair(
                    title = "III. Matriks",
                    count = template.matrixCount,
                    weight = template.matrixWeightPoints,
                    onCount = { onUpdateTemplate(template.copy(matrixCount = it.coerceIn(0, 20))) },
                    onWeight = { onUpdateTemplate(template.copy(matrixWeightPoints = it.coerceIn(0.0, 200.0))) }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LjkMatrixLabelMode.entries.forEach { m ->
                        FilterChip(
                            selected = template.matrixLabelMode == m,
                            onClick = { onUpdateTemplate(template.copy(matrixLabelMode = m)) },
                            label = { Text("${m.leftLabel} / ${m.rightLabel}") }
                        )
                    }
                }
                SectionNumberPair(
                    title = "IV. Uraian",
                    count = template.essayCount,
                    weight = template.essayWeightPoints,
                    onCount = { onUpdateTemplate(template.copy(essayCount = it.coerceIn(0, 15))) },
                    onWeight = { onUpdateTemplate(template.copy(essayWeightPoints = it.coerceIn(0.0, 200.0))) }
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SectionNumberPair(
    title: String,
    count: Int,
    weight: Double,
    onCount: (Int) -> Unit,
    onWeight: (Double) -> Unit
) {
    var countText by remember(title, count) { mutableStateOf(count.toString()) }
    var weightText by remember(title, weight) { mutableStateOf(GradebookReportBuilder.formatNum(weight)) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = countText,
            onValueChange = {
                countText = it
                it.toIntOrNull()?.let(onCount)
            },
            label = { Text("$title (Jml)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = weightText,
            onValueChange = {
                weightText = it
                it.replace(',', '.').toDoubleOrNull()?.let(onWeight)
            },
            label = { Text("Bobot Poin") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.ljkAnswerKeyItems(
    template: LjkTemplate,
    answerKey: LjkAnswerKey,
    quickPgInput: String,
    isScanningKey: Boolean = false,
    hasCbtSessions: Boolean = false,
    onQuickPgInputChange: (String) -> Unit,
    onApplyQuickPg: () -> Unit,
    onScanKeyPhoto: () -> Unit = {},
    onImportKeyFromCbt: () -> Unit = {},
    onUpdateKey: (LjkAnswerKey) -> Unit
) {
    item {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Input Cepat Kunci Jawaban", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Foto LJK Kunci (AI), tarik dari Ujian CBT, atau tempel ABCDABCD... / 1.A 2.C 3.B",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onScanKeyPhoto,
                        enabled = !isScanningKey,
                        modifier = Modifier.weight(1f).testTag("ljk_scan_key_photo_btn")
                    ) {
                        if (isScanningKey) CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Filled.DocumentScanner, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Scan Foto Kunci")
                    }
                    if (hasCbtSessions) {
                        OutlinedButton(
                            onClick = onImportKeyFromCbt,
                            modifier = Modifier.weight(1f).testTag("ljk_import_cbt_key_btn")
                        ) {
                            Text("Dari Ujian CBT")
                        }
                    }
                }
                OutlinedTextField(
                    value = quickPgInput,
                    onValueChange = onQuickPgInputChange,
                    label = { Text("Tempel Kunci Jawaban PG") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = onApplyQuickPg,
                    modifier = Modifier.fillMaxWidth().testTag("ljk_apply_quick_key_btn")
                ) {
                    Text("Terapkan ke Bagian I (PG)")
                }
            }
        }
    }

    if (template.pgCount > 0) {
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("I. Kunci Pilihan Ganda (${template.pgCount})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    val letters = template.optionLetters()
                    (1..template.pgCount).forEach { q ->
                        val cur = answerKey.pg[q].orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$q.", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(26.dp))
                            letters.forEach { l ->
                                FilterChip(
                                    selected = cur.equals(l, true),
                                    onClick = { onUpdateKey(answerKey.copy(pg = answerKey.pg + (q to l))) },
                                    label = { Text(l) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (template.complexCount > 0) {
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("II. Kunci PG Kompleks (1–${template.complexOptionsCount})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    (1..template.complexCount).forEach { q ->
                        val set = answerKey.complex[q].orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$q.", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(26.dp))
                            (1..template.complexOptionsCount).forEach { n ->
                                val sel = n in set
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        val next = if (sel) set - n else set + n
                                        onUpdateKey(answerKey.copy(complex = answerKey.complex + (q to next)))
                                    },
                                    label = { Text(n.toString()) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (template.matrixCount > 0 && template.matrixSubItems > 0) {
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "III. Kunci Matriks ${template.matrixLabelMode.leftLabel} / ${template.matrixLabelMode.rightLabel}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    (1..template.matrixCount).forEach { q ->
                        val row = answerKey.matrix[q].orEmpty()
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Nomor $q", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    (1..template.matrixSubItems).forEach { s ->
                                        val cur = row[s].orEmpty()
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("${'a' + (s - 1)}:", style = MaterialTheme.typography.labelSmall)
                                            FilterChip(
                                                selected = cur == "L",
                                                onClick = {
                                                    val next = row + (s to "L")
                                                    onUpdateKey(answerKey.copy(matrix = answerKey.matrix + (q to next)))
                                                },
                                                label = { Text(template.matrixLabelMode.leftLabel) }
                                            )
                                            FilterChip(
                                                selected = cur == "R",
                                                onClick = {
                                                    val next = row + (s to "R")
                                                    onUpdateKey(answerKey.copy(matrix = answerKey.matrix + (q to next)))
                                                },
                                                label = { Text(template.matrixLabelMode.rightLabel) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (template.essayCount > 0) {
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val defaultMax = template.essayWeightPoints / template.essayCount
                    Text("IV. Skor Maksimal per Soal Uraian", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..template.essayCount).forEach { q ->
                            val curMax = answerKey.essayMaxPerQuestion[q]?.takeIf { it > 0.0 } ?: defaultMax
                            var txt by remember(template.id, q, curMax) { mutableStateOf(GradebookReportBuilder.formatNum(curMax)) }
                            OutlinedTextField(
                                value = txt,
                                onValueChange = { next ->
                                    txt = next
                                    next.replace(',', '.').toDoubleOrNull()?.let { v ->
                                        onUpdateKey(answerKey.copy(essayMaxPerQuestion = answerKey.essayMaxPerQuestion + (q to v.coerceAtLeast(0.5))))
                                    }
                                },
                                label = { Text("Maks #$q") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(0.46f)
                            )
                        }
                    }
                }
            }
        }
    }
}
