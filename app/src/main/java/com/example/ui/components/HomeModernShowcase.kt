package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.agenda.CalendarDateUtils
import com.example.data.model.TeacherProfile
import com.example.ui.theme.CodeMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import kotlinx.coroutines.delay

/**
 * Hero banner featuring a soft glowing radial aura in the top-right corner,
 * animated multi-color Gradient Text headline, and auto-typing feature rotation with blinking cursor.
 */
@Composable
fun TypingHeroBanner(
    schoolName: String,
    teacherName: String = "",
    modifier: Modifier = Modifier
) {
    val phrases = remember {
        listOf(
            "RPP+ Deep Learning",
            "LKPD Pro+ Bergambar Tema",
            "Ekspor PDF Kop Resmi",
            "Asesmen & Rubrik KKTP",
            "Kalender Agenda Harian"
        )
    }

    var phraseIndex by remember { mutableIntStateOf(0) }
    var visibleChars by remember { mutableIntStateOf(0) }
    var isDeleting by remember { mutableStateOf(false) }

    LaunchedEffect(phraseIndex, visibleChars, isDeleting) {
        val current = phrases[phraseIndex]
        if (!isDeleting) {
            if (visibleChars < current.length) {
                delay(72L)
                visibleChars++
            } else {
                delay(1500L)
                isDeleting = true
            }
        } else {
            if (visibleChars > 0) {
                delay(38L)
                visibleChars--
            } else {
                isDeleting = false
                phraseIndex = (phraseIndex + 1) % phrases.size
                delay(280L)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hero_fx")
    val gradientShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient_text_shift"
    )
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cursor_blink"
    )

    val heroGradientColors = remember {
        listOf(
            Color(0xFF6ED3C8),
            Color(0xFF38BDF8),
            Color(0xFFC084FC),
            Color(0xFFFBBF24),
            Color(0xFF34D399)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF071312), Color(0xFF0D2624), Color(0xFF09181D))
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFF6ED3C8).copy(alpha = 0.28f),
                shape = RoundedCornerShape(24.dp)
            )
            .drawBehind {
                // Soft glow orb in top-right corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6ED3C8).copy(alpha = 0.42f),
                            Color(0xFF38BDF8).copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = size.maxDimension * 0.55f
                )
            }
            .padding(20.dp)
            .testTag("typing_hero_banner")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = Color(0xFF6ED3C8).copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color(0xFF6ED3C8).copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4ADE80))
                    )
                    Text(
                        text = schoolName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF9FF0E7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Large animated Gradient Text Effect (dynamic per school/teacher profile)
            val heroTitle = remember(schoolName, teacherName) {
                val cleanSchool = schoolName.trim()
                val cleanTeacher = teacherName.trim()
                when {
                    cleanSchool.isNotEmpty() -> "SIM $cleanSchool"
                    cleanTeacher.isNotEmpty() -> "SIM $cleanTeacher"
                    else -> "SIM Sekolah"
                }
            }
            Text(
                text = heroTitle,
                style = TextStyle(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 31.sp,
                    letterSpacing = (-0.4).sp,
                    brush = Brush.linearGradient(
                        colors = heroGradientColors,
                        start = Offset(gradientShift - 260f, 0f),
                        end = Offset(gradientShift + 380f, 120f)
                    )
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("gradient_hero_title")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Asisten ",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFD8ECE9)
                )
                Text(
                    text = phrases[phraseIndex].take(visibleChars),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFBBF24),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("typing_hero_phrase")
                )
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .width(2.5.dp)
                        .height(18.dp)
                        .graphicsLayer { alpha = cursorAlpha }
                        .background(Color(0xFF6ED3C8))
                )
            }

            Text(
                text = "Perangkat mengajar modern Kurikulum Merdeka & Deep Learning dengan ekspor PDF berkop sekolah.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB4CEC9)
            )
        }
    }
}

/**
 * Linear Magic Border container with a continuously rotating dual-arc sweep/conic-gradient
 * light beam gliding smoothly around a sleek, thin dark card rim.
 */
@Composable
fun LinearMagicBorderCard(
    tag: String,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.5.dp,
    animationDurationMs: Int = 4400
) {
    val infiniteTransition = rememberInfiniteTransition(label = "magic_border")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animationDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "magic_angle"
    )

    val magicColors = remember {
        listOf(
            Color(0x006ED3C8),
            Color(0x006ED3C8),
            Color(0x5538BDF8),
            Color(0xFF38BDF8),
            Color(0xFFF0FDFA), // Bright specular core
            Color(0xFFA78BFA),
            Color(0xAAFBBF24),
            Color(0x006ED3C8),
            Color(0x006ED3C8),
            Color(0x4438BDF8),
            Color(0xCC6ED3C8),
            Color(0x006ED3C8)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color(0xFF38BDF8).copy(alpha = 0.25f),
                spotColor = Color(0xFF6ED3C8).copy(alpha = 0.3f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0x18FFFFFF))
            .drawBehind {
                rotate(degrees = angle) {
                    val radius = size.maxDimension * 1.2f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = magicColors,
                            center = center
                        ),
                        radius = radius,
                        center = center
                    )
                }
            }
            .padding(borderWidth)
            .testTag("linear_magic_border_card")
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(cornerRadius - borderWidth),
            color = Color.Transparent,
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF090E12), Color(0xFF0E171D))
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF38BDF8).copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.9f, size.height * 0.1f),
                                radius = size.maxDimension * 0.6f
                            ),
                            center = Offset(size.width * 0.9f, size.height * 0.1f),
                            radius = size.maxDimension * 0.6f
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(0xFF6ED3C8).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color(0xFF6ED3C8).copy(alpha = 0.38f))
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = CodeMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFF9FF0E7),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF0F9F8)
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA6BFBB)
                )
            }
        }
    }
}

/**
 * Interactive Dark/Light Mode Toggle button and summary card with animated colors.
 */
@Composable
fun DarkLightModeToggleCard(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (isDarkTheme) Color(0xFF11211F) else Color(0xFFFFFFFF),
        animationSpec = tween(320),
        label = "theme_card_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isDarkTheme) Color(0xFFEAF4F2) else Color(0xFF16201F),
        animationSpec = tween(320),
        label = "theme_card_fg"
    )
    val mutedColor by animateColorAsState(
        targetValue = if (isDarkTheme) Color(0xFF9EB7B3) else Color(0xFF4A5B59),
        animationSpec = tween(320),
        label = "theme_card_muted"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isDarkTheme) Color(0xFF6ED3C8).copy(alpha = 0.35f) else Color(0xFF0D4F4B).copy(alpha = 0.25f),
        animationSpec = tween(320),
        label = "theme_card_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_toggle_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDarkTheme) Color(0xFF1E3A36) else Color(0xFFFEF3C7),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = if (isDarkTheme) "Mode Gelap Aktif" else "Mode Terang Aktif",
                        tint = if (isDarkTheme) Color(0xFF6ED3C8) else Color(0xFFB45309),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDarkTheme) "Mode Gelap Malam" else "Mode Terang Siang",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor
                )
                Text(
                    text = if (isDarkTheme) "Nyaman untuk kerja malam hari" else "Kontras bersih untuk siang hari",
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onToggleTheme,
                shape = RoundedCornerShape(999.dp),
                color = if (isDarkTheme) Color(0xFF6ED3C8) else Color(0xFF0D4F4B),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("theme_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = null,
                        tint = if (isDarkTheme) Color(0xFF04201E) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isDarkTheme) "Terang" else "Gelap",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDarkTheme) Color(0xFF04201E) else Color.White
                    )
                }
            }
        }
    }
}

/**
 * 2-column Editorial Font Family Mix combining Playfair Display (Serif),
 * Plus Jakarta Sans (Sans-Serif), and JetBrains Mono (Monospace colored card).
 */
@Composable
fun FontFamilyMixEditorialCard(
    profile: TeacherProfile,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("editorial_font_mix_card")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val sideBySide = maxWidth >= 320.dp
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialSerifCopyColumn(modifier = Modifier.weight(1.15f))
                    EditorialMonoSpecBlock(
                        profile = profile,
                        modifier = Modifier.weight(0.95f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorialSerifCopyColumn(modifier = Modifier.fillMaxWidth())
                    EditorialMonoSpecBlock(
                        profile = profile,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialSerifCopyColumn(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "TIPOGRAFI EDITORIAL",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = CodeMonoFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = buildAnnotatedString {
                append("Belajar ")
                withStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.primary
                    )
                ) {
                    append("Bermakna")
                }
                append(" & Menggembirakan")
            },
            style = TextStyle(
                fontFamily = EditorialSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 25.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Perpaduan Serif klasik untuk tajuk, Sans-Serif bersih untuk bacaan, dan Monospace presisi untuk metadata sekolah.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditorialMonoSpecBlock(
    profile: TeacherProfile,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1F24),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFF7DD3FC))) { append("// Identitas Resmi\n") }
                withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append("npsn: ") }
                withStyle(SpanStyle(color = Color(0xFF86EFAC))) { append("\"${profile.schoolNpsn}\"\n") }
                withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append("guru: ") }
                withStyle(SpanStyle(color = Color(0xFF86EFAC))) { append("\"${profile.teacherName}\"\n") }
                withStyle(SpanStyle(color = Color(0xFFFBBF24))) { append("ta:   ") }
                withStyle(SpanStyle(color = Color(0xFF86EFAC))) { append("\"${profile.academicYear}\"") }
            },
            style = TextStyle(
                fontFamily = CodeMonoFontFamily,
                fontSize = 11.sp,
                lineHeight = 16.sp
            ),
            modifier = Modifier.padding(12.dp)
        )
    }
}

/**
 * Real-time Avatar Initials Generator extracting up to 2 uppercase initials
 * into a circular gradient badge.
 */
@Composable
fun AvatarInitialsGeneratorCard(
    defaultName: String = "Raka Pratama",
    modifier: Modifier = Modifier
) {
    var nameInput by remember { mutableStateOf(defaultName) }
    val initials = remember(nameInput) { CalendarDateUtils.extractInitials(nameInput) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("avatar_initials_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Avatar Initials Generator",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0D9488), Color(0xFF2563EB), Color(0xFFA855F7))
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .testTag("avatar_initials_badge")
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 60) nameInput = it },
                    label = { Text("Nama Lengkap") },
                    placeholder = { Text("Contoh: Raka Pratama") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("avatar_name_input")
                )
            }
            Text(
                text = "Inisial real-time: $initials (maksimal 2 huruf otomatis dari nama lengkap)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Seamless horizontal marquee slider with soft left/right gradient fade masks
 * that pauses while pressed/held.
 */
@Composable
fun InfiniteLogoSlider(
    modifier: Modifier = Modifier,
    schoolName: String = "Multi-Sekolah"
) {
    val activeSchoolLabel = schoolName.trim().ifBlank { "Multi-Sekolah" }
    val partners = remember(activeSchoolLabel) {
        listOf(
            "Kemendikdasmen" to Color(0xFF0EA5E9),
            "Kurikulum Merdeka" to Color(0xFF14B8A6),
            activeSchoolLabel to Color(0xFFF59E0B),
            "Deep Learning" to Color(0xFF8B5CF6),
            "Firebase Cloud" to Color(0xFF10B981),
            "PDF Kop A4" to Color(0xFFEC4899)
        )
    }

    var isPaused by remember { mutableStateOf(false) }
    var scrollWidthPx by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    LaunchedEffect(scrollWidthPx, isPaused) {
        if (scrollWidthPx <= 0 || isPaused) return@LaunchedEffect
        val half = scrollWidthPx / 2
        if (half <= 0) return@LaunchedEffect
        while (!isPaused) {
            val next = (scrollState.value + 2)
            scrollState.scrollTo(if (next >= half) 0 else next)
            delay(18L)
        }
    }

    val fadeBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    }
                )
            }
            .testTag("infinite_logo_slider")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState, enabled = false)
                .onSizeChanged { scrollWidthPx = scrollState.maxValue },
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            (partners + partners).forEach { (label, dotColor) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Left & right soft gradient fade mask
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(28.dp)
                .height(44.dp)
                .background(Brush.horizontalGradient(listOf(fadeBg, Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(28.dp)
                .height(44.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, fadeBg)))
        )
    }
}

const val ADMIN_WHATSAPP_DISPLAY = "08315882350"
const val ADMIN_WHATSAPP_E164 = "628315882350"

fun buildAdminWhatsAppUrl(
    schoolName: String = "",
    versionLabel: String = AppVersionTracker.currentSeriesLabel(),
    message: String = run {
        val schoolPart = schoolName.trim().takeIf { it.isNotEmpty() }?.let { " • Sekolah: $it" } ?: ""
        "Halo Admin AjarMerdeka ($ADMIN_WHATSAPP_DISPLAY) [$versionLabel$schoolPart], saya ingin bertanya."
    }
): String = "https://wa.me/$ADMIN_WHATSAPP_E164?text=" + Uri.encode(message)

/**
 * Draggable Floating WhatsApp CTA attached with Admin number (08315882350).
 * Position is held strictly in-memory so closing/restarting the app resets it to bottom-right.
 */
@Composable
fun FloatingWhatsAppCta(
    modifier: Modifier = Modifier,
    adminPhoneDisplay: String = ADMIN_WHATSAPP_DISPLAY,
    schoolName: String = ""
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Strictly in-memory state (not saved to SharedPreferences/DataStore/rememberSaveable)
    // so the bubble always returns to bottom-right when the app is closed and reopened.
    var isOpen by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var bubbleHeightPx by remember { mutableIntStateOf(with(density) { 210.dp.roundToPx() }) }

    val openWhatsAppChat: () -> Unit = {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(buildAdminWhatsAppUrl(schoolName = schoolName)))
        runCatching { context.startActivity(intent) }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val marginPx = with(density) { 16.dp.toPx() }
        val fabWidthPx = with(density) { 60.dp.toPx() }
        val fabHeightPx = with(density) { 68.dp.toPx() } // Includes Admin pill attached at bottom
        val bubbleWidthDp = 272.dp
        val bubbleWidthPx = with(density) { bubbleWidthDp.toPx() }
        val bubbleGapPx = with(density) { 10.dp.toPx() }

        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }

        val maxLeftDragPx = (containerWidthPx - fabWidthPx - marginPx * 2f).coerceAtLeast(0f)
        val maxUpDragPx = (containerHeightPx - fabHeightPx - marginPx * 2f).coerceAtLeast(0f)

        val clampedOffsetX = offsetX.coerceIn(-maxLeftDragPx, 0f)
        val clampedOffsetY = offsetY.coerceIn(-maxUpDragPx, 0f)

        // Compute FAB bounds relative to container top-left for smart greeting bubble placement
        val fabRightPx = containerWidthPx - marginPx + clampedOffsetX
        val fabLeftPx = fabRightPx - fabWidthPx
        val fabBottomPx = containerHeightPx - marginPx + clampedOffsetY
        val fabTopPx = fabBottomPx - fabHeightPx

        // Keep bubble inside container horizontally & flip below FAB if near top edge
        val desiredBubbleLeftPx = if (fabRightPx < bubbleWidthPx + marginPx) {
            fabLeftPx
        } else {
            fabRightPx - bubbleWidthPx
        }
        val maxBubbleLeftPx = (containerWidthPx - bubbleWidthPx - marginPx).coerceAtLeast(marginPx)
        val bubbleLeftPx = desiredBubbleLeftPx.coerceIn(marginPx, maxBubbleLeftPx)

        val hasRoomAbove = fabTopPx - bubbleGapPx - bubbleHeightPx >= marginPx
        val desiredBubbleTopPx = if (hasRoomAbove) {
            fabTopPx - bubbleGapPx - bubbleHeightPx
        } else {
            fabBottomPx + bubbleGapPx
        }
        val maxBubbleTopPx = (containerHeightPx - bubbleHeightPx - marginPx).coerceAtLeast(marginPx)
        val bubbleTopPx = desiredBubbleTopPx.coerceIn(marginPx, maxBubbleTopPx)

        val bubbleOffsetFromEndX = bubbleLeftPx - (containerWidthPx - bubbleWidthPx)
        val bubbleOffsetFromBottomY = bubbleTopPx - (containerHeightPx - bubbleHeightPx)

        // Interactive greeting bubble with Admin phone number
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.92f),
            exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset {
                    IntOffset(
                        x = bubbleOffsetFromEndX.roundToInt(),
                        y = bubbleOffsetFromBottomY.roundToInt()
                    )
                }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.5f)),
                modifier = Modifier
                    .width(bubbleWidthDp)
                    .heightIn(max = (maxHeight - 96.dp).coerceAtLeast(160.dp))
                    .onSizeChanged { bubbleHeightPx = it.height }
                    .testTag("whatsapp_greeting_bubble")
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin AjarMerdeka",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Online • Siap membantu guru",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF16A34A)
                            )
                        }
                        IconButton(
                            onClick = { isOpen = false },
                            modifier = Modifier.testTag("whatsapp_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Tutup sapaan WhatsApp",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Attached Admin WhatsApp number chip
                    Surface(
                        onClick = openWhatsAppChat,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF25D366).copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_admin_number_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "WhatsApp Admin",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = adminPhoneDisplay,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = CodeMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Text(
                        text = "Butuh bantuan membuat RPP+, LKPD Pro+, atau ekspor PDF sekolah? Hubungi Admin via WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenWith,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Geser gelembung WA untuk memindahkan posisi.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }

                    Button(
                        onClick = openWhatsAppChat,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366),
                            contentColor = Color(0xFF052E16)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whatsapp_open_chat_button")
                    ) {
                        Text(
                            text = "Chat Admin WhatsApp",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Draggable Floating WhatsApp FAB with attached "Admin" badge
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .offset {
                    IntOffset(
                        x = clampedOffsetX.roundToInt(),
                        y = clampedOffsetY.roundToInt()
                    )
                }
                .pointerInput(maxLeftDragPx, maxUpDragPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(-maxLeftDragPx, 0f)
                        offsetY = (offsetY + dragAmount.y).coerceIn(-maxUpDragPx, 0f)
                    }
                }
                .testTag("whatsapp_drag_handle"),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    onClick = { isOpen = !isOpen },
                    shape = CircleShape,
                    color = Color(0xFF25D366),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("whatsapp_fab_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Buka sapaan WhatsApp Admin $adminPhoneDisplay",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Attached compact single-line Admin badge pill hugging the bottom edge of the WA bubble
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF064E3B),
                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset(y = (-8).dp)
                        .testTag("whatsapp_admin_badge")
                ) {
                    Text(
                        text = "Admin",
                        maxLines = 1,
                        softWrap = false,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color(0xFFECFDF5),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

