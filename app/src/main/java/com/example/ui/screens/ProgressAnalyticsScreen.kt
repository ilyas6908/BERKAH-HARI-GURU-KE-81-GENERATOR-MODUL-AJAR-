package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analytics.DocTypeBreakdownItem
import com.example.data.analytics.DraftProgressItem
import com.example.data.analytics.ProgressAnalyticsCalculator
import com.example.data.analytics.ProgressAnalyticsSnapshot
import com.example.data.analytics.ProgressChartStyle
import com.example.data.analytics.ProgressDocFilter
import com.example.data.analytics.ProgressTimeBucket
import com.example.data.analytics.ProgressTimeRange
import com.example.data.model.DocType
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressAnalyticsScreen(
    docsState: UiState<List<TeachingDocument>>,
    profileState: UiState<TeacherProfile>,
    activeDrafts: List<DraftProgressItem>,
    onBack: () -> Unit,
    onNavigateToLessonPlan: () -> Unit,
    onNavigateToLkpdStudio: () -> Unit,
    onNavigateToGenerator: () -> Unit,
    onNavigateToCollection: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = System.currentTimeMillis()
) {
    BackHandler(onBack = onBack)

    var selectedRange by remember { mutableStateOf(ProgressTimeRange.SEVEN_DAYS) }
    var selectedFilter by remember { mutableStateOf(ProgressDocFilter.RPP_AND_LKPD) }
    var chartStyle by remember { mutableStateOf(ProgressChartStyle.GROUPED_BAR) }

    val docs = (docsState as? UiState.Success)?.data ?: emptyList()
    val profile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault()

    val snapshot = remember(docs, activeDrafts, selectedRange, selectedFilter, nowMillis) {
        ProgressAnalyticsCalculator.compute(
            docs = docs,
            activeDrafts = activeDrafts,
            timeRange = selectedRange,
            docFilter = selectedFilter,
            nowMillis = nowMillis
        )
    }

    var selectedBucketIndex by remember(selectedRange) {
        mutableIntStateOf((snapshot.buckets.lastIndex).coerceAtLeast(0))
    }
    LaunchedEffect(snapshot.buckets.size) {
        if (selectedBucketIndex !in snapshot.buckets.indices) {
            selectedBucketIndex = (snapshot.buckets.lastIndex).coerceAtLeast(0)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
                .testTag("progress_analytics_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("progress_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali ke Beranda"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dashboard Progres & Analitik",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Visualisasi pembuatan RPP+, LKPD & draf dari waktu ke waktu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.teacherName} • ${profile.schoolName}"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Rentang Waktu & Filter Perangkat",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ProgressTimeRange.entries) { range ->
                            FilterChip(
                                selected = selectedRange == range,
                                onClick = { selectedRange = range },
                                label = { Text(range.label) },
                                modifier = Modifier.testTag("range_chip_${range.name.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ProgressDocFilter.entries) { filter ->
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (docsState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (docsState is UiState.Error) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = docsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                item {
                    KpiSummaryGrid(
                        snapshot = snapshot,
                        isWide = isWide
                    )
                }

                item {
                    ProgressTimeSeriesChartCard(
                        snapshot = snapshot,
                        chartStyle = chartStyle,
                        selectedBucketIndex = selectedBucketIndex,
                        onSelectChartStyle = { chartStyle = it },
                        onSelectBucket = { selectedBucketIndex = it }
                    )
                }

                if (snapshot.plansCreatedTotal == 0 && snapshot.activeDrafts.isEmpty()) {
                    item {
                        EmptyProgressPromptCard(
                            onNavigateToLessonPlan = onNavigateToLessonPlan,
                            onNavigateToLkpdStudio = onNavigateToLkpdStudio
                        )
                    }
                } else {
                    item {
                        CompositionBreakdownCard(snapshot = snapshot)
                    }
                }

                item {
                    ActiveDraftsSectionCard(
                        activeDrafts = snapshot.activeDrafts,
                        onOpenDraft = { draft ->
                            when (draft.id) {
                                "draft_rpp" -> onNavigateToLessonPlan()
                                "draft_lkpd" -> onNavigateToLkpdStudio()
                                else -> onNavigateToGenerator()
                            }
                        }
                    )
                }

                if (snapshot.recentCreatedDocs.isNotEmpty()) {
                    item {
                        RecentCreatedPlansCard(
                            docs = snapshot.recentCreatedDocs,
                            onNavigateToCollection = onNavigateToCollection
                        )
                    }
                }
            }

            item {
                PoweredByFooter()
            }
        }
    }
}

@Composable
private fun KpiSummaryGrid(
    snapshot: ProgressAnalyticsSnapshot,
    isWide: Boolean
) {
    val cards = listOf(
        KpiMetricSpec(
            title = "Rencana Dibuat",
            value = "${snapshot.plansCreatedTotal}",
            subtitle = "+${snapshot.plansCreatedInRange} pada ${snapshot.timeRange.label}",
            icon = Icons.Filled.CheckCircle,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "kpi_plans_created"
        ),
        KpiMetricSpec(
            title = "Draf Aktif",
            value = "${snapshot.draftsTotal}",
            subtitle = "Belum disimpan ke koleksi",
            icon = Icons.Filled.EditNote,
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            accentColor = MaterialTheme.colorScheme.secondary,
            testTag = "kpi_drafts"
        ),
        KpiMetricSpec(
            title = "RPP+ / Modul Ajar",
            value = "${snapshot.rppCreatedTotal}",
            subtitle = "Tersimpan di Cloud",
            icon = Icons.Filled.AutoStories,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            accentColor = MaterialTheme.colorScheme.tertiary,
            testTag = "kpi_rpp_count"
        ),
        KpiMetricSpec(
            title = "LKPD & Rasio",
            value = "${snapshot.lkpdCreatedTotal} LKPD",
            subtitle = "${snapshot.completionRatePercent}% selesai vs draf",
            icon = Icons.Filled.Brush,
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
            accentColor = MaterialTheme.colorScheme.primary,
            testTag = "kpi_lkpd_count"
        )
    )

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            cards.forEach { spec ->
                KpiMetricCard(spec = spec, modifier = Modifier.weight(1f))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(spec = cards[0], modifier = Modifier.weight(1f))
                KpiMetricCard(spec = cards[1], modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(spec = cards[2], modifier = Modifier.weight(1f))
                KpiMetricCard(spec = cards[3], modifier = Modifier.weight(1f))
            }
        }
    }
}

private data class KpiMetricSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val accentColor: Color,
    val testTag: String
)

@Composable
private fun KpiMetricCard(
    spec: KpiMetricSpec,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = spec.containerColor),
        border = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.2f)),
        modifier = modifier.testTag(spec.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = spec.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = spec.value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressTimeSeriesChartCard(
    snapshot: ProgressAnalyticsSnapshot,
    chartStyle: ProgressChartStyle,
    selectedBucketIndex: Int,
    onSelectChartStyle: (ProgressChartStyle) -> Unit,
    onSelectBucket: (Int) -> Unit
) {
    val buckets = snapshot.buckets
    val safeSelectedIndex = selectedBucketIndex.coerceIn(0, (buckets.lastIndex).coerceAtLeast(0))
    val selectedBucket = buckets.getOrNull(safeSelectedIndex)

    var animateTarget by remember(snapshot.timeRange, snapshot.docFilter, chartStyle) {
        mutableStateOf(0f)
    }
    LaunchedEffect(snapshot.timeRange, snapshot.docFilter, chartStyle) {
        animateTarget = 1f
    }
    val animProgress by animateFloatAsState(
        targetValue = animateTarget,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "chart_entrance"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rencana Dibuat vs Draf",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${snapshot.timeRange.subtitle} • ${snapshot.docFilter.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DocTypeBadge(text = snapshot.timeRange.label)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendItem(
                        color = MaterialTheme.colorScheme.primary,
                        label = "Rencana Dibuat (${snapshot.plansCreatedInRange})"
                    )
                    ChartLegendItem(
                        color = MaterialTheme.colorScheme.secondary,
                        label = "Draf (${snapshot.draftsInRange})"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = chartStyle == ProgressChartStyle.GROUPED_BAR,
                        onClick = { onSelectChartStyle(ProgressChartStyle.GROUPED_BAR) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Batang") },
                        modifier = Modifier.testTag("chart_mode_bar")
                    )
                    FilterChip(
                        selected = chartStyle == ProgressChartStyle.LINE_AREA,
                        onClick = { onSelectChartStyle(ProgressChartStyle.LINE_AREA) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Garis") },
                        modifier = Modifier.testTag("chart_mode_line")
                    )
                }
            }

            TimeSeriesCanvasChart(
                buckets = buckets,
                chartStyle = chartStyle,
                selectedBucketIndex = safeSelectedIndex,
                animationProgress = animProgress,
                onSelectBucket = onSelectBucket
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(buckets.indices.toList()) { idx ->
                    val bucket = buckets[idx]
                    FilterChip(
                        selected = idx == safeSelectedIndex,
                        onClick = { onSelectBucket(idx) },
                        label = { Text(bucket.label) },
                        modifier = Modifier.testTag("bucket_chip_$idx")
                    )
                }
            }

            if (selectedBucket != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chart_inspector_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedBucket.fullRangeLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Rencana Dibuat: ${selectedBucket.plansCreatedCount} (RPP+: ${selectedBucket.rppCreatedCount}, LKPD: ${selectedBucket.lkpdCreatedCount})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Draf: ${selectedBucket.draftsCount}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimeSeriesCanvasChart(
    buckets: List<ProgressTimeBucket>,
    chartStyle: ProgressChartStyle,
    selectedBucketIndex: Int,
    animationProgress: Float,
    onSelectBucket: (Int) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textMeasurer = rememberTextMeasurer()

    val rawMax = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.plansCreatedCount, it.draftsCount) } ?: 0
    }
    val yAxisMax = remember(rawMax) {
        when {
            rawMax <= 4 -> 4
            else -> ceil(rawMax / 4f).toInt() * 4
        }
    }

    val axisStyle = TextStyle(
        color = labelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .pointerInput(buckets) {
                detectTapGestures { offset ->
                    if (buckets.isEmpty()) return@detectTapGestures
                    val leftPad = 30.dp.toPx()
                    val rightPad = 12.dp.toPx()
                    val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val relX = (offset.x - leftPad).coerceIn(0f, chartWidth)
                    val slotWidth = chartWidth / buckets.size.toFloat()
                    val tappedIndex = (relX / slotWidth).toInt().coerceIn(0, buckets.lastIndex)
                    onSelectBucket(tappedIndex)
                }
            }
            .testTag("progress_time_chart_canvas")
    ) {
        if (buckets.isEmpty()) return@Canvas

        val leftPad = 30.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 12.dp.toPx()
        val bottomPad = 28.dp.toPx()
        val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val stepCount = 4
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

        // Horizontal gridlines & Y-axis labels
        for (step in 0..stepCount) {
            val fraction = step.toFloat() / stepCount.toFloat()
            val y = topPad + chartHeight * (1f - fraction)
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(leftPad + chartWidth, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (step == 0) null else dashEffect
            )
            val tickVal = ((yAxisMax * step) / stepCount).toString()
            val measured = textMeasurer.measure(tickVal, style = axisStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = (y - measured.size.height / 2f).coerceIn(0f, size.height - measured.size.height)
                )
            )
        }

        val slotWidth = chartWidth / buckets.size.toFloat()

        // Highlight selected period slot
        if (selectedBucketIndex in buckets.indices) {
            val slotX = leftPad + selectedBucketIndex * slotWidth
            drawRoundRect(
                color = highlightBg,
                topLeft = Offset(slotX + 2.dp.toPx(), topPad),
                size = Size((slotWidth - 4.dp.toPx()).coerceAtLeast(1f), chartHeight),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
        }

        if (chartStyle == ProgressChartStyle.GROUPED_BAR) {
            val barWidth = (slotWidth * 0.28f).coerceIn(6.dp.toPx(), 22.dp.toPx())
            val barGap = 4.dp.toPx()

            buckets.forEachIndexed { index, bucket ->
                val centerX = leftPad + slotWidth * (index + 0.5f)
                val plansRatio = (bucket.plansCreatedCount.toFloat() / yAxisMax.toFloat()).coerceIn(0f, 1f)
                val draftsRatio = (bucket.draftsCount.toFloat() / yAxisMax.toFloat()).coerceIn(0f, 1f)

                val plansH = chartHeight * plansRatio * animationProgress
                val draftsH = chartHeight * draftsRatio * animationProgress

                if (plansH > 0f) {
                    drawRoundRect(
                        color = primaryColor,
                        topLeft = Offset(centerX - barGap / 2f - barWidth, topPad + chartHeight - plansH),
                        size = Size(barWidth, plansH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                if (draftsH > 0f) {
                    drawRoundRect(
                        color = secondaryColor,
                        topLeft = Offset(centerX + barGap / 2f, topPad + chartHeight - draftsH),
                        size = Size(barWidth, draftsH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        } else {
            val plansPoints = buckets.mapIndexed { index, bucket ->
                val x = leftPad + slotWidth * (index + 0.5f)
                val ratio = (bucket.plansCreatedCount.toFloat() / yAxisMax.toFloat()).coerceIn(0f, 1f)
                val y = topPad + chartHeight * (1f - ratio * animationProgress)
                Offset(x, y)
            }
            val draftsPoints = buckets.mapIndexed { index, bucket ->
                val x = leftPad + slotWidth * (index + 0.5f)
                val ratio = (bucket.draftsCount.toFloat() / yAxisMax.toFloat()).coerceIn(0f, 1f)
                val y = topPad + chartHeight * (1f - ratio * animationProgress)
                Offset(x, y)
            }

            if (plansPoints.size >= 2) {
                val areaPath = Path().apply {
                    moveTo(plansPoints.first().x, topPad + chartHeight)
                    plansPoints.forEach { lineTo(it.x, it.y) }
                    lineTo(plansPoints.last().x, topPad + chartHeight)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.28f), primaryColor.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = topPad + chartHeight
                    )
                )

                val linePath = Path().apply {
                    moveTo(plansPoints.first().x, plansPoints.first().y)
                    for (i in 1 until plansPoints.size) {
                        val prev = plansPoints[i - 1]
                        val curr = plansPoints[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val draftsPath = Path().apply {
                    moveTo(draftsPoints.first().x, draftsPoints.first().y)
                    for (i in 1 until draftsPoints.size) {
                        val prev = draftsPoints[i - 1]
                        val curr = draftsPoints[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                drawPath(
                    path = draftsPath,
                    color = secondaryColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )
                )
            }

            plansPoints.forEachIndexed { idx, pt ->
                val radius = if (idx == selectedBucketIndex) 5.5.dp.toPx() else 4.dp.toPx()
                drawCircle(color = primaryColor, radius = radius, center = pt)
                drawCircle(color = surfaceColor, radius = radius * 0.45f, center = pt)
            }
            draftsPoints.forEachIndexed { idx, pt ->
                val radius = if (idx == selectedBucketIndex) 5.dp.toPx() else 3.5.dp.toPx()
                drawCircle(color = secondaryColor, radius = radius, center = pt)
                drawCircle(color = surfaceColor, radius = radius * 0.45f, center = pt)
            }
        }

        // X-axis period labels
        buckets.forEachIndexed { index, bucket ->
            val measured = textMeasurer.measure(
                text = bucket.label,
                style = axisStyle.copy(
                    fontWeight = if (index == selectedBucketIndex) FontWeight.Bold else FontWeight.Medium,
                    color = if (index == selectedBucketIndex) primaryColor else labelColor
                )
            )
            val centerX = leftPad + slotWidth * (index + 0.5f)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = (centerX - measured.size.width / 2f).coerceIn(0f, size.width - measured.size.width),
                    y = topPad + chartHeight + 6.dp.toPx()
                )
            )
        }
    }
}

@Composable
private fun CompositionBreakdownCard(snapshot: ProgressAnalyticsSnapshot) {
    val items = snapshot.breakdownByType
    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.outline
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_breakdown_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Komposisi Perangkat Tersimpan",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (items.isEmpty()) {
                Text(
                    text = "Belum ada dokumen tersimpan pada filter ${snapshot.docFilter.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(116.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val total = items.sumOf { it.count }.coerceAtLeast(1)
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 18.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f
                            )
                            val arcSize = Size(diameter, diameter)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth)
                            )
                            var startAngle = -90f
                            items.forEachIndexed { idx, item ->
                                val sweep = (item.count.toFloat() / total.toFloat()) * 360f
                                drawArc(
                                    color = palette[idx % palette.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${items.sumOf { it.count }}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items.forEachIndexed { idx, item ->
                            BreakdownRow(
                                item = item,
                                accentColor = palette[idx % palette.size]
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    item: DocTypeBreakdownItem,
    accentColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = item.docType.shortLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${item.count} (${(item.percentage * 100).toInt()}%)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { item.percentage },
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun ActiveDraftsSectionCard(
    activeDrafts: List<DraftProgressItem>,
    onOpenDraft: (DraftProgressItem) -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID")) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_drafts_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Draf Aktif Belum Tersimpan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Draf RPP+ / LKPD yang sedang disusun di studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DocTypeBadge(text = "${activeDrafts.size} Draf")
            }

            if (activeDrafts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Tidak ada draf yang tertunda. Semua perangkat hasil studio sudah tersimpan rapi di Koleksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                activeDrafts.forEachIndexed { idx, draft ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DocTypeBadge(text = draft.docType.badgeText)
                                    Text(
                                        text = draft.sourceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = draft.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${draft.subject} • Diubah ${timeFmt.format(Date(draft.updatedAtMillis))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onOpenDraft(draft) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("continue_draft_${draft.id}")
                            ) {
                                Text("Lanjut")
                            }
                        }
                    }
                    if (idx < activeDrafts.lastIndex) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyProgressPromptCard(
    onNavigateToLessonPlan: () -> Unit,
    onNavigateToLkpdStudio: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empty_progress_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Analytics,
                contentDescription = "Belum ada progres",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(42.dp)
            )
            Text(
                text = "Belum Ada Data RPP+ atau LKPD",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Grafik akan terisi otomatis secara real-time saat Bapak/Ibu menyusun draf atau menyimpan RPP+ dan LKPD ke Koleksi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigateToLessonPlan,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buat RPP+ Baru")
                }
                OutlinedButton(
                    onClick = onNavigateToLkpdStudio,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buat LKPD Pro+")
                }
            }
        }
    }
}

@Composable
private fun RecentCreatedPlansCard(
    docs: List<TeachingDocument>,
    onNavigateToCollection: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rencana & Perangkat Terbaru",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onNavigateToCollection,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Koleksi")
                }
            }
            docs.forEachIndexed { idx, doc ->
                val docType = doc.safeDocType()
                val dateLabel = (doc.createdAt ?: doc.updatedAt)?.toDate()?.let { dateFmt.format(it) } ?: "Baru saja"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = iconForDocType(docType),
                        contentDescription = docType.shortLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doc.title.ifBlank { docType.label },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${docType.badgeText} • ${doc.subject} • $dateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (idx < docs.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                }
            }
        }
    }
}
