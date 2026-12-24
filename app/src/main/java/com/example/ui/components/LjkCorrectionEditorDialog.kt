package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.LjkAnswerKey
import com.example.data.model.LjkScoringEngine
import com.example.data.model.LjkStudentCorrection
import com.example.data.model.LjkTemplate
import com.example.data.model.RosterStudent

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LjkCorrectionEditorDialog(
    initial: LjkStudentCorrection,
    template: LjkTemplate,
    answerKey: LjkAnswerKey,
    classStudents: List<RosterStudent>,
    previewPhoto: Bitmap? = null,
    onSave: (LjkStudentCorrection) -> Unit,
    onDismiss: () -> Unit
) {
    var studentName by remember(initial.id) { mutableStateOf(initial.studentName) }
    var nisn by remember(initial.id) { mutableStateOf(initial.nisn) }
    var participantNo by remember(initial.id) { mutableStateOf(initial.participantNumber) }
    var pgMap by remember(initial.id) { mutableStateOf(initial.pgAnswers) }
    var cxMap by remember(initial.id) { mutableStateOf(initial.complexAnswers) }
    var mxMap by remember(initial.id) { mutableStateOf(initial.matrixAnswers) }
    var essayMap by remember(initial.id) { mutableStateOf(initial.essayScores) }
    var verified by remember(initial.id) { mutableStateOf(true) }
    var note by remember(initial.id) { mutableStateOf(initial.note) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val draft = remember(studentName, nisn, participantNo, pgMap, cxMap, mxMap, essayMap, verified, note) {
        initial.copy(
            studentName = studentName.trim().ifBlank { "Siswa" },
            nisn = nisn.trim(),
            participantNumber = participantNo.trim(),
            pgAnswers = pgMap,
            complexAnswers = cxMap,
            matrixAnswers = mxMap,
            essayScores = essayMap,
            verifiedByTeacher = verified,
            note = note.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
    }
    val breakdown = remember(draft, template, answerKey) {
        LjkScoringEngine.scoreStudent(template, answerKey, draft)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Koreksi Manual LJK", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Skor Sementara: ${GradebookReportBuilder.formatNum(breakdown.finalScore100)} / 100",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (previewPhoto != null) {
                    Image(
                        bitmap = previewPhoto.asImageBitmap(),
                        contentDescription = "Foto LJK siswa yang dipindai",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (initial.flaggedQuestions.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Perlu dicek guru: ${initial.flaggedQuestions.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (classStudents.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = studentName,
                            onValueChange = { studentName = it },
                            label = { Text("Pilih Nama dari Daftar Kelas") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            classStudents.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text("${s.name} (${s.nisn.ifBlank { s.className }})") },
                                    onClick = {
                                        studentName = s.name
                                        nisn = s.nisn
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Nama Siswa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = participantNo,
                        onValueChange = { participantNo = it },
                        label = { Text("No. Peserta") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nisn,
                        onValueChange = { nisn = it },
                        label = { Text("NISN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live score strip
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PG: ${breakdown.pgCorrect}/${breakdown.pgTotal} (${GradebookReportBuilder.formatNum(breakdown.pgPoints)}) • " +
                            "Kplx: ${GradebookReportBuilder.formatNum(breakdown.complexPoints)} • " +
                            "${template.matrixLabelMode.leftLabel}/${template.matrixLabelMode.rightLabel}: ${GradebookReportBuilder.formatNum(breakdown.matrixPoints)} • " +
                            "Uraian: ${GradebookReportBuilder.formatNum(breakdown.essayPoints)}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                // Section I: PG
                if (template.pgCount > 0) {
                    HorizontalDivider()
                    Text("I. Pilihan Ganda (${template.pgCount} Soal)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    val letters = template.optionLetters()
                    (1..template.pgCount).forEach { q ->
                        val ans = pgMap[q].orEmpty()
                        val key = answerKey.pg[q].orEmpty()
                        val statusColor = when {
                            ans.isBlank() || ans == "DOUBLE" -> MaterialTheme.colorScheme.tertiaryContainer
                            key.isNotBlank() && ans.equals(key, true) -> MaterialTheme.colorScheme.primaryContainer
                            key.isNotBlank() -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Surface(
                            color = statusColor.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$q.",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(end = 2.dp)
                                )
                                letters.forEach { l ->
                                    val selected = ans.equals(l, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val next = if (selected) "" else l
                                            pgMap = pgMap + (q to next)
                                        },
                                        label = { Text(l) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (key.equals(l, true))
                                                MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                                if (key.isNotBlank()) {
                                    Spacer(Modifier.weight(1f))
                                    Text("K:$key", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Section II: PG Kompleks
                if (template.complexCount > 0) {
                    HorizontalDivider()
                    Text("II. PG Kompleks / Pilihan Angka (${template.complexCount} Soal)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    (1..template.complexCount).forEach { q ->
                        val chosen = cxMap[q].orEmpty()
                        val keySet = answerKey.complex[q].orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$q.", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            (1..template.complexOptionsCount).forEach { num ->
                                val sel = num in chosen
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        val nextSet = if (sel) chosen - num else chosen + num
                                        cxMap = cxMap + (q to nextSet)
                                    },
                                    label = { Text(num.toString()) }
                                )
                            }
                            if (keySet.isNotEmpty()) {
                                Spacer(Modifier.weight(1f))
                                Text("K:${keySet.sorted().joinToString(",")}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Section III: Matrix
                if (template.matrixCount > 0 && template.matrixSubItems > 0) {
                    HorizontalDivider()
                    Text(
                        "III. Matriks ${template.matrixLabelMode.leftLabel} / ${template.matrixLabelMode.rightLabel}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    (1..template.matrixCount).forEach { q ->
                        val rowAns = mxMap[q].orEmpty()
                        val rowKey = answerKey.matrix[q].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Nomor $q", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..template.matrixSubItems).forEach { s ->
                                    val cur = rowAns[s].orEmpty()
                                    val exp = rowKey[s].orEmpty()
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${'a' + (s - 1)}:", style = MaterialTheme.typography.labelSmall)
                                        FilterChip(
                                            selected = cur == "L",
                                            onClick = {
                                                mxMap = mxMap + (q to (rowAns + (s to if (cur == "L") "" else "L")))
                                            },
                                            label = { Text(template.matrixLabelMode.leftLabel) }
                                        )
                                        FilterChip(
                                            selected = cur == "R",
                                            onClick = {
                                                mxMap = mxMap + (q to (rowAns + (s to if (cur == "R") "" else "R")))
                                            },
                                            label = { Text(template.matrixLabelMode.rightLabel) }
                                        )
                                        if (exp.isNotBlank()) {
                                            Text(
                                                if (exp == "L") "(${template.matrixLabelMode.leftLabel})" else "(${template.matrixLabelMode.rightLabel})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section IV: Essay manual scoring
                if (template.essayCount > 0) {
                    HorizontalDivider()
                    val defaultMax = template.essayWeightPoints / template.essayCount
                    Text("IV. Skor Uraian / Esai (Manual)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..template.essayCount).forEach { q ->
                            val cap = answerKey.essayMaxPerQuestion[q]?.takeIf { it > 0.0 } ?: defaultMax
                            var txt by remember(initial.id, q) {
                                mutableStateOf(essayMap[q]?.let { GradebookReportBuilder.formatNum(it) } ?: "")
                            }
                            OutlinedTextField(
                                value = txt,
                                onValueChange = { next ->
                                    txt = next
                                    val v = next.replace(',', '.').toDoubleOrNull()
                                    if (v != null) {
                                        essayMap = essayMap + (q to v.coerceIn(0.0, cap))
                                    }
                                },
                                label = { Text("No.$q (/${GradebookReportBuilder.formatNum(cap)})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(0.47f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan Koreksi Guru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = verified, onCheckedChange = { verified = it })
                    Text("Tandai sudah diverifikasi guru", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("ljk_save_correction_btn")
            ) {
                Text("Simpan Skor (${GradebookReportBuilder.formatNum(breakdown.finalScore100)})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
