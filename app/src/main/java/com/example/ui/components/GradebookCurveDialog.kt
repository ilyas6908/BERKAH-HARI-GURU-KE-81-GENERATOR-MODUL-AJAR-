package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GradebookEntry
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.ScoreCurveConfig
import com.example.data.model.ScoreCurveEngine
import com.example.data.model.ScoreCurveMethod
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GradebookCurveDialog(
    snapshot: GradebookSnapshot,
    visibleEntries: List<GradebookEntry>,
    profile: TeacherProfile,
    attendancePercentByStudent: Map<String, Double>,
    habitsPercentByStudent: Map<String, Double>,
    onApplyCurve: (ScoreCurveConfig, List<GradebookEntry>) -> Unit,
    onResetToRaw: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var config by remember(snapshot.lastCurveConfig) {
        mutableStateOf(
            if (snapshot.lastCurveConfig.method == ScoreCurveMethod.NONE) {
                snapshot.lastCurveConfig.copy(method = ScoreCurveMethod.LINEAR_MIN_MAX)
            } else snapshot.lastCurveConfig
        )
    }

    val previewRows = remember(
        visibleEntries, snapshot.kktpThreshold, snapshot.weights, config,
        attendancePercentByStudent, habitsPercentByStudent
    ) {
        ScoreCurveEngine.preview(
            entries = visibleEntries,
            kktpThreshold = snapshot.kktpThreshold,
            weights = snapshot.weights,
            config = config,
            attendancePercentByStudent = attendancePercentByStudent,
            habitsPercentByStudent = habitsPercentByStudent
        )
    }

    val beforeAvg = remember(previewRows) {
        if (previewRows.isEmpty()) 0.0 else previewRows.map { it.beforeScore }.average()
    }
    val afterAvg = remember(previewRows) {
        if (previewRows.isEmpty()) 0.0 else previewRows.map { it.afterScore }.average()
    }
    val beforePass = remember(previewRows, snapshot.kktpThreshold) {
        previewRows.count { it.beforeScore >= snapshot.kktpThreshold }
    }
    val afterPass = remember(previewRows, snapshot.kktpThreshold) {
        previewRows.count { it.afterScore >= snapshot.kktpThreshold }
    }
    val beforeHist = remember(previewRows) {
        ScoreCurveEngine.histogramBuckets(previewRows.map { it.beforeScore })
    }
    val afterHist = remember(previewRows) {
        ScoreCurveEngine.histogramBuckets(previewRows.map { it.afterScore })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Studio Katrol Nilai Transparan", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Nilai asli selalu terkunci aman sebagai arsip. Anda dapat membandingkan sebelum vs sesudah atau mengembalikan kapan saja.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScoreCurveMethod.entries.filter { it != ScoreCurveMethod.NONE }.forEach { method ->
                        FilterChip(
                            selected = config.method == method,
                            onClick = { config = config.copy(method = method) },
                            label = { Text(method.shortLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(config.method.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text(config.method.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                when (config.method) {
                    ScoreCurveMethod.LINEAR_MIN_MAX -> {
                        Text("Target Minimal: ${config.targetMin.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.targetMin.toFloat(),
                            onValueChange = {
                                val nextMin = it.toInt().toDouble()
                                config = config.copy(
                                    targetMin = nextMin,
                                    targetMax = config.targetMax.coerceAtLeast(nextMin + 5.0).coerceAtMost(100.0)
                                )
                            },
                            valueRange = 50f..90f
                        )
                        Text("Target Maksimal: ${config.targetMax.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.targetMax.toFloat(),
                            onValueChange = {
                                config = config.copy(targetMax = it.toInt().toDouble().coerceAtLeast(config.targetMin + 5.0))
                            },
                            valueRange = 75f..100f
                        )
                    }
                    ScoreCurveMethod.ADD_FIXED_CAP -> {
                        Text("Tambah Poin: +${config.fixedAdd.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.fixedAdd.toFloat(),
                            onValueChange = { config = config.copy(fixedAdd = it.toInt().toDouble()) },
                            valueRange = 1f..25f
                        )
                        Text("Plafon Maksimal: ${config.capMax.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.capMax.toFloat(),
                            onValueChange = { config = config.copy(capMax = it.toInt().toDouble()) },
                            valueRange = 75f..100f
                        )
                    }
                    ScoreCurveMethod.PARTICIPATION_BONUS -> {
                        Text("Bonus Maks Presensi: +${config.attendanceBonusMax.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.attendanceBonusMax.toFloat(),
                            onValueChange = { config = config.copy(attendanceBonusMax = it.toInt().toDouble()) },
                            valueRange = 0f..10f
                        )
                        Text("Bonus Maks 7 Kebiasaan: +${config.habitsBonusMax.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.habitsBonusMax.toFloat(),
                            onValueChange = { config = config.copy(habitsBonusMax = it.toInt().toDouble()) },
                            valueRange = 0f..10f
                        )
                    }
                    ScoreCurveMethod.SQUARE_ROOT -> {
                        Text("Plafon Maksimal: ${config.capMax.toInt()}", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = config.capMax.toFloat(),
                            onValueChange = { config = config.copy(capMax = it.toInt().toDouble()) },
                            valueRange = 80f..100f
                        )
                    }
                    else -> Unit
                }

                OutlinedTextField(
                    value = config.reason,
                    onValueChange = { config = config.copy(reason = it) },
                    label = { Text("Alasan Pedagogis (Berita Acara)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Rata-rata", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "${GradebookReportBuilder.formatNum(beforeAvg)} → ${GradebookReportBuilder.formatNum(afterAvg)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Siswa Tuntas", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "$beforePass → $afterPass / ${previewRows.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Sebaran Nilai Sebelum vs Sesudah (Histogram Canvas)
                val beforeColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                val afterColor = MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Sebaran Nilai (Abu: Asli • Warna: Sesudah)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val maxCount = (beforeHist.maxOfOrNull { it.second } ?: 1)
                            .coerceAtLeast(afterHist.maxOfOrNull { it.second } ?: 1)
                            .coerceAtLeast(1)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        ) {
                            val groupCount = beforeHist.size
                            val groupW = size.width / groupCount
                            val barW = groupW * 0.30f
                            val gap = groupW * 0.08f
                            beforeHist.forEachIndexed { idx, (_, bCount) ->
                                val aCount = afterHist[idx].second
                                val bH = (bCount.toFloat() / maxCount) * (size.height - 6f)
                                val aH = (aCount.toFloat() / maxCount) * (size.height - 6f)
                                val startX = idx * groupW + (groupW - (barW * 2 + gap)) / 2f
                                drawRoundRect(
                                    color = beforeColor,
                                    topLeft = Offset(startX, size.height - bH),
                                    size = Size(barW, bH.coerceAtLeast(4f)),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = afterColor,
                                    topLeft = Offset(startX + barW + gap, size.height - aH),
                                    size = Size(barW, aH.coerceAtLeast(4f)),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            beforeHist.forEach { (lbl, _) ->
                                Text(lbl, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (previewRows.isNotEmpty()) {
                    Text("Pratinjau Per Siswa (${previewRows.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    previewRows.take(15).forEach { r ->
                        val sign = if (r.delta >= 0) "+" else ""
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.studentName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(r.bonusDetail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${GradebookReportBuilder.formatNum(r.beforeScore)} → ${GradebookReportBuilder.formatNum(r.afterScore)} ($sign${GradebookReportBuilder.formatNum(r.delta)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (r.delta > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (previewRows.size > 15) {
                        Text(
                            "...dan ${previewRows.size - 15} siswa lainnya (terlihat lengkap di Berita Acara PDF).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val md = GradebookReportBuilder.buildCurveMinutesMarkdown(
                                subject = snapshot.subject,
                                className = snapshot.className,
                                kktpThreshold = snapshot.kktpThreshold,
                                config = config,
                                rows = previewRows
                            )
                            DocumentExporter.printMarkdownDocumentPdf(
                                context = context,
                                title = "Berita Acara Penyesuaian Nilai ${snapshot.subject}",
                                docTypeLabel = "Berita Acara Katrol Nilai",
                                metadataRows = listOf(
                                    "Mata Pelajaran" to snapshot.subject,
                                    "Kelas" to snapshot.className,
                                    "Metode" to config.method.label,
                                    "KKTP" to snapshot.kktpThreshold.toInt().toString()
                                ),
                                markdown = md,
                                profile = profile
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Berita Acara PDF")
                    }
                    OutlinedButton(
                        onClick = onResetToRaw,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Nilai Asli")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updatedAll = ScoreCurveEngine.apply(snapshot.entries, previewRows, config)
                    onApplyCurve(config, updatedAll)
                },
                enabled = visibleEntries.isNotEmpty(),
                modifier = Modifier.heightIn(min = 48.dp).testTag("apply_curve_button")
            ) {
                Text("Terapkan Katrol")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
