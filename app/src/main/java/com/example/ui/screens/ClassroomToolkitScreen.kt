package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RosterStudent
import com.example.data.model.TeacherProfile
import com.example.data.repository.GradebookSnapshot
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val wheelPalette = listOf(
    Color(0xFF0D6E66),
    Color(0xFF2563EB),
    Color(0xFFD97706),
    Color(0xFF7C3AED),
    Color(0xFFDC2626),
    Color(0xFF059669),
    Color(0xFFDB2777),
    Color(0xFF0891B2)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassroomToolkitScreen(
    rosterStudents: List<RosterStudent>,
    gradebook: GradebookSnapshot,
    profile: TeacherProfile,
    schoolLogo: Bitmap?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val defaultNames = remember(rosterStudents, gradebook.entries) {
        (rosterStudents.map { it.name } + gradebook.entries.map { it.studentName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
    var customNamesText by remember(defaultNames) {
        mutableStateOf(defaultNames.joinToString("\n"))
    }
    val allNames = remember(customNamesText) {
        customNamesText.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    // Tab 0: Spin Wheel state
    var pickedHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    val remainingPool = remember(allNames, pickedHistory) { allNames.filterNot { it in pickedHistory } }
    var targetRotation by remember { mutableFloatStateOf(0f) }
    var spinningWinner by remember { mutableStateOf<String?>(null) }
    var pendingWinner by remember { mutableStateOf<String?>(null) }
    var isSpinning by remember { mutableStateOf(false) }

    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(durationMillis = 2500, easing = FastOutSlowInEasing),
        finishedListener = {
            if (isSpinning) {
                isSpinning = false
                pendingWinner?.let { w ->
                    spinningWinner = w
                    if (w !in pickedHistory) pickedHistory = pickedHistory + w
                }
                pendingWinner = null
            }
        },
        label = "spinWheelRotation"
    )

    // Tab 1: Groups state
    var groupCount by remember { mutableIntStateOf(4) }
    var balancedByScore by remember { mutableStateOf(false) }
    var generatedGroups by remember { mutableStateOf<List<List<String>>>(emptyList()) }

    // Tab 2: Timer state
    var timerSeconds by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerPresetMinutes by remember { mutableIntStateOf(5) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSeconds > 0) {
            delay(1000L)
            timerSeconds -= 1
            if (timerSeconds == 0) timerRunning = false
        }
    }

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
                            text = "Alat Mengajar Interaktif",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Undian Spin Wheel • Bagi Kelompok • Timer Kelas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.brandedAppName()} • ${allNames.size} siswa siap dipilih",
                    customLogo = schoolLogo
                )
            }

            item {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Spin Wheel", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_spin_wheel")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Kelompok", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_group_divider")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Timer", maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("tab_class_timer")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    "Sisa peserta belum terpilih: ${remainingPool.size} / ${allNames.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Box(
                                    modifier = Modifier.size(270.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val sliceItems = if (remainingPool.isEmpty()) listOf("Selesai") else remainingPool.take(16)
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val diameter = size.minDimension - 16f
                                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                                        val sweep = 360f / sliceItems.size.coerceAtLeast(1)
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val radius = diameter / 2f

                                        sliceItems.forEachIndexed { i, label ->
                                            val startAngle = animatedRotation + i * sweep - 90f
                                            drawArc(
                                                color = wheelPalette[i % wheelPalette.size],
                                                startAngle = startAngle,
                                                sweepAngle = sweep,
                                                useCenter = true,
                                                topLeft = topLeft,
                                                size = Size(diameter, diameter)
                                            )
                                            val midRad = ((startAngle + sweep / 2f) * PI / 180.0)
                                            val tx = (cx + cos(midRad) * radius * 0.62).toFloat()
                                            val ty = (cy + sin(midRad) * radius * 0.62).toFloat()
                                            val paint = Paint().apply {
                                                color = android.graphics.Color.WHITE
                                                textSize = if (sliceItems.size > 10) 26f else 30f
                                                typeface = Typeface.DEFAULT_BOLD
                                                textAlign = Paint.Align.CENTER
                                                isAntiAlias = true
                                            }
                                            drawContext.canvas.nativeCanvas.drawText(
                                                label.substringBefore(" ").take(10),
                                                tx,
                                                ty + 10f,
                                                paint
                                            )
                                        }
                                        // Center dot
                                        drawCircle(color = Color.White, radius = 22f, center = Offset(cx, cy))
                                        // Top pointer triangle
                                        val ptr = Path().apply {
                                            moveTo(cx, 26f)
                                            lineTo(cx - 18f, 0f)
                                            lineTo(cx + 18f, 0f)
                                            close()
                                        }
                                        drawPath(ptr, color = Color(0xFF111827))
                                    }
                                }

                                spinningWinner?.let { w ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            DocTypeBadge(text = "TERPILIH")
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                w,
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            if (remainingPool.isEmpty() || isSpinning) return@Button
                                            val chosenIdx = Random.nextInt(remainingPool.size)
                                            val chosen = remainingPool[chosenIdx]
                                            pendingWinner = chosen
                                            isSpinning = true
                                            val extraTurns = 360f * (4 + Random.nextInt(3))
                                            val jitter = Random.nextFloat() * 360f
                                            targetRotation += extraTurns + jitter
                                        },
                                        enabled = remainingPool.isNotEmpty() && !isSpinning,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("spin_wheel_btn")
                                    ) {
                                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isSpinning) "Memutar..." else "Putar Roda")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pickedHistory = emptyList()
                                            spinningWinner = null
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reset")
                                    }
                                }

                                OutlinedTextField(
                                    value = customNamesText,
                                    onValueChange = { customNamesText = it },
                                    label = { Text("Daftar Nama (satu baris per siswa)") },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Jumlah Kelompok: $groupCount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Slider(
                                    value = groupCount.toFloat(),
                                    onValueChange = { groupCount = it.toInt() },
                                    valueRange = 2f..10f,
                                    steps = 7
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !balancedByScore,
                                        onClick = { balancedByScore = false },
                                        label = { Text("Acak") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                    FilterChip(
                                        selected = balancedByScore,
                                        onClick = { balancedByScore = true },
                                        label = { Text("Berimbang (Nilai)") },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (allNames.isEmpty()) return@Button
                                            val k = groupCount.coerceIn(2, allNames.size.coerceAtLeast(2))
                                            val buckets = List(k) { mutableListOf<String>() }
                                            if (balancedByScore) {
                                                val scoreMap = gradebook.entries.associate {
                                                    it.studentName.trim().lowercase(Locale.ROOT) to it.finalScore(gradebook.weights)
                                                }
                                                val sorted = allNames.sortedByDescending { scoreMap[it.lowercase(Locale.ROOT)] ?: 0.0 }
                                                sorted.forEachIndexed { i, name ->
                                                    val round = i / k
                                                    val pos = i % k
                                                    val idx = if (round % 2 == 0) pos else (k - 1 - pos)
                                                    buckets[idx].add(name)
                                                }
                                            } else {
                                                allNames.shuffled().forEachIndexed { i, name ->
                                                    buckets[i % k].add(name)
                                                }
                                            }
                                            generatedGroups = buckets
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("generate_groups_btn")
                                    ) {
                                        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Bagi Kelompok")
                                    }
                                    if (generatedGroups.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                val text = buildString {
                                                    appendLine("Pembagian Kelompok (${if (balancedByScore) "Berimbang Nilai" else "Acak"})")
                                                    generatedGroups.forEachIndexed { idx, members ->
                                                        appendLine("Kelompok ${idx + 1}: ${members.joinToString(", ")}")
                                                    }
                                                }
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Bagikan Kelompok"))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Bagikan")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (generatedGroups.isNotEmpty()) {
                        items(generatedGroups.size) { idx ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Kelompok ${idx + 1} (${generatedGroups[idx].size} siswa)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                    Text(generatedGroups[idx].joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                val mm = timerSeconds / 60
                                val ss = timerSeconds % 60
                                val timeFormatted = String.format(Locale.US, "%02d:%02d", mm, ss)
                                DocTypeBadge(text = if (timerSeconds == 0) "WAKTU HABIS" else if (timerRunning) "BERJALAN" else "SIAP")
                                Text(
                                    text = timeFormatted,
                                    fontSize = 64.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (timerSeconds <= 10) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 3, 5, 10, 15).forEach { m ->
                                        FilterChip(
                                            selected = timerPresetMinutes == m && !timerRunning,
                                            onClick = {
                                                timerRunning = false
                                                timerPresetMinutes = m
                                                timerSeconds = m * 60
                                            },
                                            label = { Text("$m mnt") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = {
                                            timerRunning = false
                                            timerSeconds = (timerSeconds - 60).coerceAtLeast(0)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Kurangi 1 menit", modifier = Modifier.size(18.dp))
                                        Text(" 1m")
                                    }
                                    Button(
                                        onClick = {
                                            if (timerSeconds == 0) timerSeconds = timerPresetMinutes * 60
                                            timerRunning = !timerRunning
                                        },
                                        modifier = Modifier.heightIn(min = 52.dp).testTag("timer_start_pause_btn")
                                    ) {
                                        Icon(if (timerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (timerRunning) "Jeda" else "Mulai")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            timerRunning = false
                                            timerSeconds += 60
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Tambah 1 menit", modifier = Modifier.size(18.dp))
                                        Text(" 1m")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        timerRunning = false
                                        timerSeconds = timerPresetMinutes * 60
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reset Timer")
                                }
                            }
                        }
                    }
                }
            }

            item { PoweredByFooter() }
        }
    }
}
