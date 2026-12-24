package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ExamItemStat
import com.example.data.model.GradebookReportBuilder
import com.example.data.model.ScoreDistributionBucket
import kotlin.math.roundToInt

/**
 * Clean Material 3 bar chart displaying class score distribution across 6 bands.
 */
@Composable
fun ScoreDistributionHistogramCard(
    buckets: List<ScoreDistributionBucket>,
    kktpThreshold: Double,
    enrichmentThreshold: Double,
    totalStudents: Int,
    modifier: Modifier = Modifier
) {
    val maxCount = (buckets.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Grafik Sebaran Nilai Kelas ($totalStudents siswa)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            if (totalStudents == 0) {
                Text(
                    "Belum ada data nilai siswa untuk ditampilkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Count labels row above chart
                Row(modifier = Modifier.fillMaxWidth()) {
                    buckets.forEach { b ->
                        Text(
                            text = "${b.count}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                b.isBelowKktp -> errorColor
                                b.isEnrichment -> tertiaryColor
                                else -> primaryColor
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                ) {
                    val count = buckets.size.coerceAtLeast(1)
                    val slotW = size.width / count
                    val barW = (slotW * 0.58f).coerceAtMost(48.dp.toPx())
                    buckets.forEachIndexed { idx, b ->
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        val frac = (b.count.toFloat() / maxCount).coerceIn(0f, 1f)
                        val barH = if (b.count > 0) (size.height * frac).coerceAtLeast(8f) else 0f
                        if (barH > 0f) {
                            val color = when {
                                b.isBelowKktp -> errorColor
                                b.isEnrichment -> tertiaryColor
                                else -> primaryColor
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    buckets.forEach { b ->
                        Text(
                            text = b.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(errorColor, "Remedial (<${GradebookReportBuilder.formatNum(kktpThreshold)})")
                    LegendDot(primaryColor, "Tuntas")
                    LegendDot(tertiaryColor, "Pengayaan (≥${GradebookReportBuilder.formatNum(enrichmentThreshold)})")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Shows distractor option breakdown pills and mini fill bars per PG / B-S item.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemDistractorBreakdownRow(
    stat: ExamItemStat,
    modifier: Modifier = Modifier
) {
    if (stat.optionCounts.isEmpty() || stat.totalStudents <= 0) return
    val dead = stat.nonFunctioningDistractors()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Spacer(Modifier.height(2.dp))
        Text(
            "Distribusi Jawaban / Pengecoh:",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            stat.optionCounts.entries.sortedBy { it.key }.forEach { (opt, cnt) ->
                val isKey = opt.equals(stat.keyDisplay, ignoreCase = true)
                val pct = ((cnt * 100.0) / stat.totalStudents).roundToInt()
                val bg = when {
                    isKey -> MaterialTheme.colorScheme.primaryContainer
                    cnt == 0 -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val fg = when {
                    isKey -> MaterialTheme.colorScheme.onPrimaryContainer
                    cnt == 0 -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${if (isKey) "$opt✓" else opt}: $cnt ($pct%)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        if (dead.isNotEmpty()) {
            Text(
                "Catatan pengecoh: opsi ${dead.joinToString(", ")} belum dipilih siswa (0%), pertimbangkan revisi pengecoh.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
