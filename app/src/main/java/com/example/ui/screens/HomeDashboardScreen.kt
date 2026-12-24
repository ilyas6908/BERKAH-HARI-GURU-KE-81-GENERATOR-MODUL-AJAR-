package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.SwitchAccount
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.agenda.AgendaEntryType
import com.example.data.agenda.CalendarAgendaItem
import com.example.data.agenda.CalendarDateUtils
import com.example.data.backup.LocalBackupEntry
import com.example.data.model.AiStudioTab
import com.example.data.model.AppPortalRole
import com.example.data.model.AppWorkMode
import com.example.data.model.CloudBackupSnapshot
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.DocType
import com.example.data.model.SchoolAnnouncementItem
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingDocument
import com.example.ui.components.DarkLightModeToggleCard
import com.example.ui.components.DocTypeBadge
import com.example.ui.components.FloatingWhatsAppCta
import com.example.ui.components.InfiniteLogoSlider
import com.example.ui.components.InteractiveCalendarAgendaSection
import com.example.ui.components.LinearMagicBorderCard
import com.example.ui.components.OnboardingChecklistCard
import com.example.ui.components.PoweredByFooter
import com.example.ui.components.PoweredByHeaderBanner
import com.example.ui.components.TypingHeroBanner
import com.example.ui.viewmodel.UiState

@Composable
fun HomeDashboardScreen(
    docsState: UiState<List<TeachingDocument>>,
    profileState: UiState<TeacherProfile>,
    cloudBackupsState: UiState<List<CloudBackupSnapshot>>,
    localBackups: List<LocalBackupEntry>,
    userEmail: String?,
    userName: String?,
    onSelectMenuForGeneration: (DocType) -> Unit,
    onNavigateToLessonPlan: () -> Unit,
    onOpenAiStudioTab: (AiStudioTab) -> Unit = {},
    onNavigateToGenerator: () -> Unit,
    onNavigateToCollection: () -> Unit,
    onNavigateToBackup: () -> Unit,
    activeDraftsCount: Int = 0,
    onNavigateToProgress: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    agendaItems: List<CalendarAgendaItem> = emptyList(),
    onAddAgendaItem: (dateIso: String, title: String, note: String, type: AgendaEntryType) -> Unit = { _, _, _, _ -> },
    onDeleteAgendaItem: (id: String) -> Unit = {},
    teacherPhoto: Bitmap? = null,
    schoolLogo: Bitmap? = null,
    hasLogoOrSignature: Boolean = false,
    showOnboarding: Boolean = true,
    onDismissOnboarding: () -> Unit = {},
    onOpenCpBank: () -> Unit = {},
    onOpenSevenHabits: () -> Unit = {},
    onOpenGradebook: () -> Unit = {},
    onOpenMgmpImport: () -> Unit = {},
    onOpenStudentRoster: () -> Unit = {},
    onOpenErapor: () -> Unit = {},
    onOpenQuestionBank: () -> Unit = {},
    onOpenScheduleAttendance: () -> Unit = {},
    onOpenSlidesPreview: () -> Unit = {},
    onOpenSupervisionBundle: () -> Unit = {},
    onOpenKkaStudio: () -> Unit = {},
    onOpenDailyAdmin: () -> Unit = {},
    onOpenCbtExam: () -> Unit = {},
    onOpenParentHomeroom: () -> Unit = {},
    onOpenAcademicLetters: () -> Unit = {},
    onOpenClassroomToolkit: () -> Unit = {},
    workMode: AppWorkMode = AppWorkMode.GURU,
    staffCount: Int = 0,
    onOpenSchoolStaffTu: (initialTab: Int) -> Unit = {},
    masterStudentsCount: Int = 0,
    financeEntriesCount: Int = 0,
    linkedSchoolCode: String = "",
    onOpenSchoolOperations: (initialTab: Int) -> Unit = {},
    onOpenLjkCorrection: () -> Unit = {},
    ljkCorrectionsCount: Int = 0,
    onOpenExamAnalytics: () -> Unit = {},
    activePortalRole: AppPortalRole = AppPortalRole.GURU,
    onOpenPortalHub: () -> Unit = {},
    onOpenGovernance: (AppPortalRole) -> Unit = {},
    onOpenQrFaceAttendance: () -> Unit = {},
    announcements: List<SchoolAnnouncementItem> = emptyList(),
    pendingLeaveCount: Int = 0,
    onOpenGlobalSearch: () -> Unit = {},
    onOpenProSuite: (initialTab: Int) -> Unit = {},
    onOpenWakaAcademic: () -> Unit = {},
    wakaEntriesCount: Int = 0,
    wakaConflictsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault()
    val docs = (docsState as? UiState.Success)?.data ?: emptyList()
    val schoolConfigured = profile.schoolName.isNotBlank() && profile.teacherName.isNotBlank()
    val cloudBackupsCount = (cloudBackupsState as? UiState.Success)?.data?.size ?: 0
    val totalBackupsCount = cloudBackupsCount + localBackups.size
    val docCountsByType = remember(docs) {
        docs.groupingBy { it.safeDocType() }.eachCount()
    }
    val rppCount = docCountsByType[DocType.MODUL_AJAR] ?: 0
    val lkpdCount = docCountsByType[DocType.LKPD] ?: 0
    var showGuideExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = if (maxWidth >= 600.dp) 3 else 2
        val secondaryModules = remember { DocType.entries.filter { it != DocType.MODUL_AJAR } }
        val moduleRows = remember(secondaryModules, gridColumns) {
            secondaryModules.chunked(gridColumns)
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PoweredByHeaderBanner(
                    subtitle = "${profile.teacherName} • ${profile.schoolHeaderLine()}",
                    customLogo = schoolLogo
                )
            }

            item {
                TypingHeroBanner(
                    schoolName = profile.schoolName,
                    teacherName = profile.teacherName
                )
            }

            item {
                OutlinedButton(
                    onClick = onOpenGlobalSearch,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("home_global_search_btn")
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Pencarian Global")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cari cepat siswa, GTK, surat, dokumen, atau menu...", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            item {
                UserProfileSummaryCard(
                    profile = profile,
                    userEmail = userEmail,
                    userName = userName,
                    totalDocs = docs.size,
                    starredDocs = docs.count { it.starred },
                    totalBackups = totalBackupsCount,
                    teacherPhoto = teacherPhoto,
                    onEditProfile = onNavigateToBackup,
                    onOpenCollection = onNavigateToCollection,
                    onOpenBackup = onNavigateToBackup
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp).size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Portal Aktif: ${activePortalRole.shortLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Akses 5 portal (Admin, Kepsek, TAS, Guru, Siswa/Ortu) ber-PIN aman.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenPortalHub,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_open_portal_hub_button")
                            ) {
                                Icon(Icons.Filled.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ganti Portal", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val target = if (activePortalRole == AppPortalRole.KEPALA_SEKOLAH) {
                                        AppPortalRole.KEPALA_SEKOLAH
                                    } else AppPortalRole.ADMIN
                                    onOpenGovernance(target)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_open_governance_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Admin/Kepsek", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                DarkLightModeToggleCard(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme
                )
            }

            if (showOnboarding && !(schoolConfigured && hasLogoOrSignature && docs.isNotEmpty())) {
                item {
                    OnboardingChecklistCard(
                        schoolConfigured = schoolConfigured,
                        logoOrSignatureConfigured = hasLogoOrSignature,
                        firstDocCreated = docs.isNotEmpty(),
                        onOpenProfile = onNavigateToBackup,
                        onStartFirstDoc = onNavigateToLessonPlan,
                        onDismiss = onDismissOnboarding
                    )
                }
            }

            item {
                Card(
                    onClick = { onOpenProSuite(0) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_pro_suite_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                DocTypeBadge(text = "BARU • SUITE PROFESIONAL v2.3")
                                Text("BK, E-Disposisi, JTM, Akreditasi & Backup AES", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onOpenProSuite(0) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("BK", maxLines = 1) }
                            OutlinedButton(onClick = { onOpenProSuite(1) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Surat", maxLines = 1) }
                            OutlinedButton(onClick = { onOpenProSuite(3) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("8 SNP", maxLines = 1) }
                            OutlinedButton(onClick = { onOpenProSuite(4) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("AES", maxLines = 1) }
                        }
                    }
                }
            }

            item {
                Card(
                    onClick = onOpenWakaAcademic,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_waka_academic_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = "Waka Akademik", tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            DocTypeBadge(text = "BARU • v2.6 WAKA AKADEMIK")
                            Text("Bel, Alarm Mengajar, Auto-Solver & Cloud", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                "Anti-Bentrok • Alarm 5/10/Custom mnt ($wakaEntriesCount sesi • $wakaConflictsCount bentrok)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // Papan Pengumuman Sekolah
            if (announcements.isNotEmpty()) {
                item {
                    val sortedAnn = remember(announcements) {
                        announcements.sortedWith(compareByDescending<SchoolAnnouncementItem> { it.pinned }.thenByDescending { it.dateIso })
                    }
                    val topAnn = sortedAnn.first()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("home_announcement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = "Pengumuman Sekolah",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${if (topAnn.pinned) "📌 " else ""}${topAnn.title}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = topAnn.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${topAnn.dateIso} • ${topAnn.audience}${if (sortedAnn.size > 1) " • +${sortedAnn.size - 1} lainnya" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }

            // Agenda & Pengumuman + Calendar Grid directly BELOW Statistics
            item {
                InteractiveCalendarAgendaSection(
                    items = agendaItems,
                    onAddItem = onAddAgendaItem,
                    onDeleteItem = onDeleteAgendaItem
                )
            }

            item {
                QuickWorkspaceRow(
                    totalDocs = docs.size,
                    totalBackups = totalBackupsCount,
                    onNavigateToGenerator = onNavigateToGenerator,
                    onNavigateToCollection = onNavigateToCollection,
                    onNavigateToBackup = onNavigateToBackup
                )
            }

            item {
                Card(
                    onClick = onNavigateToProgress,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_action_progress")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiary,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Analytics,
                                    contentDescription = "Dashboard Progres & Analitik",
                                    tint = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DocTypeBadge(text = "GRAFIK & ANALITIK • REAL-TIME")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Dashboard Progres RPP+ & LKPD",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$rppCount RPP+ • $lkpdCount LKPD dibuat • $activeDraftsCount draf aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka Dashboard Progres",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            item {
                Card(
                    onClick = { onOpenAiStudioTab(AiStudioTab.LKPD_PRO) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_action_lkpd")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Brush,
                                    contentDescription = "LKPD Pro+ Bergambar",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DocTypeBadge(text = "LKPD KEREN • GAMBAR ANIMASI AI")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Studio LKPD Pro+ Bergambar Tema",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Buat LKPD profesional dengan ilustrasi animasi sesuai materi & cetak PDF berkop sekolah",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka LKPD Pro+",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WorkspaceActionTile(
                        title = "Ilustrasi",
                        subtitle = "Gambar Materi",
                        icon = Icons.Filled.Brush,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onClick = { onOpenAiStudioTab(AiStudioTab.ILLUSTRATION) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_illustration")
                    )
                    WorkspaceActionTile(
                        title = "Chat Guru",
                        subtitle = "Asisten AI",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { onOpenAiStudioTab(AiStudioTab.TEACHER_CHAT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_chat")
                    )
                    WorkspaceActionTile(
                        title = "Dikte Suara",
                        subtitle = "Transkrip AI",
                        icon = Icons.Filled.GraphicEq,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { onOpenAiStudioTab(AiStudioTab.VOICE_DICTATION) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_voice")
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Bank CP",
                            subtitle = "BSKAP 046/25",
                            icon = Icons.Filled.AutoStories,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenCpBank,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_cp_bank")
                        )
                        WorkspaceActionTile(
                            title = "7 Kebiasaan",
                            subtitle = "Jurnal Siswa",
                            icon = Icons.Filled.SelfImprovement,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenSevenHabits,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_seven_habits")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Nilai KKTP",
                            subtitle = "Multi-Kolom & Katrol",
                            icon = Icons.AutoMirrored.Filled.FactCheck,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenGradebook,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_gradebook")
                        )
                        WorkspaceActionTile(
                            title = "MGMP/KKG",
                            subtitle = "Kode Berbagi",
                            icon = Icons.Filled.Diversity3,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenMgmpImport,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_mgmp")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Daftar Siswa",
                            subtitle = "Impor CSV/XLSX",
                            icon = Icons.Filled.Groups,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenStudentRoster,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_roster")
                        )
                        WorkspaceActionTile(
                            title = "e-Rapor AI",
                            subtitle = "Narasi & Catatan",
                            icon = Icons.Filled.AutoAwesome,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.68f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenErapor,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_erapor")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Bank Soal",
                            subtitle = "HOTS / Quizizz",
                            icon = Icons.Filled.Quiz,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenQuestionBank,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_question_bank")
                        )
                        WorkspaceActionTile(
                            title = "Jadwal & Absen",
                            subtitle = if (pendingLeaveCount > 0) "$pendingLeaveCount izin menunggu" else "Matriks 1–31",
                            icon = Icons.Filled.EventAvailable,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenScheduleAttendance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_schedule")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Absensi Wajah & QR",
                            subtitle = "Scan + WA Ortu",
                            icon = Icons.Filled.QrCodeScanner,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenQrFaceAttendance,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_qr_face_attendance")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Slide 16:9",
                            subtitle = "Proyektor",
                            icon = Icons.Filled.Slideshow,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenSlidesPreview,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_slides")
                        )
                        WorkspaceActionTile(
                            title = "Supervisi",
                            subtitle = "Bundel PDF",
                            icon = Icons.Filled.FolderZip,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenSupervisionBundle,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_supervision")
                        )
                        WorkspaceActionTile(
                            title = "Studio KKA",
                            subtitle = "127/P/2025",
                            icon = Icons.Filled.Code,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenKkaStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_kka")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Admin Harian",
                            subtitle = "Jurnal • Tugas • Piket",
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenDailyAdmin,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_daily_admin")
                        )
                        WorkspaceActionTile(
                            title = "Ujian Online",
                            subtitle = "CBT • Token",
                            icon = Icons.Filled.Quiz,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenCbtExam,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_cbt_exam")
                        )
                        WorkspaceActionTile(
                            title = "Koreksi LJK",
                            subtitle = if (ljkCorrectionsCount > 0) "$ljkCorrectionsCount LJK • AI" else "Scan • Manual",
                            icon = Icons.Filled.DocumentScanner,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenLjkCorrection,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_ljk_correction")
                        )
                    }
                    Card(
                        onClick = onOpenExamAnalytics,
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.62f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("quick_action_exam_analytics")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Analytics,
                                        contentDescription = "Analisis Hasil Ujian, Remedial & Pengayaan",
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                DocTypeBadge(text = "KEMENDIKDASMEN • EXCEL 4-SHEET")
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Analisis Butir Soal, Remedial & Pengayaan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Indeks P & D • Pengecoh • Grafik • Impor XLSX • WA Ortu",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Buka Analisis & Remedial",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WorkspaceActionTile(
                            title = "Ortu & Wali",
                            subtitle = "WA • Leger",
                            icon = Icons.Filled.SupervisorAccount,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenParentHomeroom,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_parent_homeroom")
                        )
                        WorkspaceActionTile(
                            title = "Minggu & Surat",
                            subtitle = "JP • Kop PDF",
                            icon = Icons.Filled.Description,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenAcademicLetters,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_academic_letters")
                        )
                        WorkspaceActionTile(
                            title = "Alat Kelas",
                            subtitle = "Wheel • Timer",
                            icon = Icons.Filled.Casino,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenClassroomToolkit,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_action_classroom_toolkit")
                        )
                    }
                    Card(
                        onClick = { onOpenSchoolStaffTu(0) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (workMode == AppWorkMode.TU_ADMIN)
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (workMode == AppWorkMode.TU_ADMIN) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("quick_action_school_staff_tu")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    DocTypeBadge(
                                        text = if (workMode == AppWorkMode.TU_ADMIN) "MODE TU AKTIF • UNIVERSAL"
                                        else "GTK, WALI KELAS & TATA USAHA"
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Direktori Guru, Wali Kelas & Pusat TU",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$staffCount GTK/Tendik terdata • Template Excel/CSV • Agenda Surat TU • Sarpras",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Buka Pusat GTK & TU",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (workMode == AppWorkMode.TU_ADMIN) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    WorkspaceActionTile(
                                        title = "Data GTK",
                                        subtitle = "Excel/CSV",
                                        icon = Icons.Filled.Badge,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        onClick = { onOpenSchoolStaffTu(0) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    WorkspaceActionTile(
                                        title = "Surat TU",
                                        subtitle = "Masuk/Keluar",
                                        icon = Icons.Filled.Description,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        onClick = { onOpenSchoolStaffTu(1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    WorkspaceActionTile(
                                        title = "Sarpras",
                                        subtitle = "Inventaris",
                                        icon = Icons.Filled.School,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        onClick = { onOpenSchoolStaffTu(2) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    Card(
                        onClick = { onOpenSchoolOperations(0) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.62f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_action_school_ops")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    DocTypeBadge(
                                        text = if (linkedSchoolCode.isNotBlank()) "OPERASI SEKOLAH • CLOUD $linkedSchoolCode"
                                        else "OPERASI SEKOLAH • v1.9.0"
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Pusat Operasi Sekolah & Kolaborasi",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$masterStudentsCount Buku Induk • $financeEntriesCount Transaksi Kas • Absen GTK • Kartu ID QR • Cloud",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Buka Pusat Operasi Sekolah",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WorkspaceActionTile(
                                    title = "Induk",
                                    subtitle = "PPDB/Mutasi",
                                    icon = Icons.Filled.Groups,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onOpenSchoolOperations(0) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_ops_master_students")
                                )
                                WorkspaceActionTile(
                                    title = "Kas BOS",
                                    subtitle = "BKU/Kuitansi",
                                    icon = Icons.Filled.ReceiptLong,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onOpenSchoolOperations(1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_ops_finance")
                                )
                                WorkspaceActionTile(
                                    title = "Absen GTK",
                                    subtitle = "Harian/Bln",
                                    icon = Icons.Filled.EventAvailable,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onOpenSchoolOperations(2) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_ops_staff_att")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WorkspaceActionTile(
                                    title = "Kartu ID QR",
                                    subtitle = "Cetak 2×4 A4 PDF",
                                    icon = Icons.Filled.Badge,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onOpenSchoolOperations(3) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_ops_id_cards")
                                )
                                WorkspaceActionTile(
                                    title = "Cloud Sekolah",
                                    subtitle = "Peran & Disposisi",
                                    icon = Icons.Filled.CloudDone,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    onClick = { onOpenSchoolOperations(4) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_ops_cloud")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    onClick = onNavigateToLessonPlan,
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_action_lesson_plan")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoStories,
                                    contentDescription = "Studio RPP+ Terstruktur",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DocTypeBadge(text = "MODUL BARU • TEMPLATE RPP+")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Studio RPP+ Terstruktur (Deep Learning)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Template komponen Tujuan, Kegiatan (Memahami-Mengaplikasi-Merefleksi) & Asesmen KKTP",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka Studio RPP+",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Modul Generator Perangkat Ajar",
                    subtitle = "7 modul lengkap sesuai Kurikulum Merdeka & Deep Learning Kemendikdasmen"
                )
            }

            item {
                FeaturedModuleCard(
                    docType = DocType.MODUL_AJAR,
                    docCount = docCountsByType[DocType.MODUL_AJAR] ?: 0,
                    onClick = { onSelectMenuForGeneration(DocType.MODUL_AJAR) }
                )
            }

            items(moduleRows.size) { rowIndex ->
                val rowItems = moduleRows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEachIndexed { colIndex, docType ->
                        QuickModuleGridCard(
                            docType = docType,
                            icon = iconForDocType(docType),
                            accentIndex = rowIndex * gridColumns + colIndex,
                            docCount = docCountsByType[docType] ?: 0,
                            onClick = { onSelectMenuForGeneration(docType) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(gridColumns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                RecentActivitySection(
                    docs = docs.take(3),
                    onNavigateToCollection = onNavigateToCollection,
                    onStartCreating = { onSelectMenuForGeneration(DocType.MODUL_AJAR) }
                )
            }

            item {
                LinearMagicBorderCard(
                    tag = "SOROTAN • MAGIC BORDER",
                    title = "Ekspor PDF Resmi & Studio Deep Learning",
                    description = "Buat perangkat ajar lengkap dengan kop surat ${profile.schoolName.ifBlank { "sekolah Anda" }}, tabel rubrik KKTP, dan lembar pengesahan otomatis.",
                    onClick = onNavigateToLessonPlan
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Ekosistem & Mitra Pendidikan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    InfiniteLogoSlider(schoolName = profile.schoolName)
                }
            }

            item {
                DeepLearningGuideCard(
                    expanded = showGuideExpanded,
                    onToggle = { showGuideExpanded = !showGuideExpanded }
                )
            }

            item {
                PoweredByFooter()
            }
        }

        FloatingWhatsAppCta(
            modifier = Modifier.fillMaxSize(),
            schoolName = profile.schoolName
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingActionLabel != null && onTrailingAction != null) {
            TextButton(
                onClick = onTrailingAction,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(trailingActionLabel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserProfileSummaryCard(
    profile: TeacherProfile,
    userEmail: String?,
    userName: String?,
    totalDocs: Int,
    starredDocs: Int,
    totalBackups: Int,
    teacherPhoto: Bitmap?,
    onEditProfile: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenBackup: () -> Unit
) {
    val initials = remember(profile.teacherName) {
        profile.teacherName
            .split(" ", ",")
            .mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifEmpty { "AM" }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_summary_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_kurikulum),
                    contentDescription = "Spanduk Studio Perangkat Ajar AjarMerdeka",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.62f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(
                                    2.dp,
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .size(56.dp)
                                    .clickable(onClick = onEditProfile)
                                    .testTag("dashboard_teacher_avatar")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (teacherPhoto != null) {
                                        Image(
                                            bitmap = teacherPhoto.asImageBitmap(),
                                            contentDescription = "Foto Profil ${profile.teacherName}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = profile.teacherName,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "NIP. ${profile.nip}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                                )
                                Text(
                                    text = "${profile.schoolName} • NPSN ${profile.schoolNpsn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = "Akun Google Tersinkron",
                                            tint = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (!userName.isNullOrBlank()) {
                                                "$userName ($userEmail)"
                                            } else {
                                                userEmail
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = onEditProfile,
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit Profil Guru",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Profil",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = "Satuan Pendidikan",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${profile.schoolName} (NPSN: ${profile.schoolNpsn})",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (profile.schoolAddress.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "Alamat Sekolah",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = profile.schoolAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = "Pengesahan Kepala Sekolah",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pengesahan: ${profile.principalName} • NIP. ${profile.principalNip}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileMetaPill(
                                icon = Icons.Filled.School,
                                text = "${profile.educationLevel} • ${profile.defaultPhase}"
                            )
                            ProfileMetaPill(
                                icon = Icons.Filled.Badge,
                                text = "${profile.defaultSubject} • TA ${profile.academicYear}"
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatChipCard(
                        label = "Perangkat",
                        value = "$totalDocs Dok",
                        icon = Icons.Filled.FolderCopy,
                        onClick = onOpenCollection,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_total_docs")
                    )
                    StatChipCard(
                        label = "Favorit",
                        value = "$starredDocs Bintang",
                        icon = Icons.Filled.Star,
                        onClick = onOpenCollection,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipCard(
                        label = "Cadangan",
                        value = "$totalBackups Backup",
                        icon = Icons.Filled.Backup,
                        onClick = onOpenBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stat_backup_shortcut")
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMetaPill(
    icon: ImageVector,
    text: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatChipCard(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 60.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickWorkspaceRow(
    totalDocs: Int,
    totalBackups: Int,
    onNavigateToGenerator: () -> Unit,
    onNavigateToCollection: () -> Unit,
    onNavigateToBackup: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WorkspaceActionTile(
            title = "Generator AI",
            subtitle = "Buat Cepat",
            icon = Icons.Filled.AutoAwesome,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            onClick = onNavigateToGenerator,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_generator")
        )
        WorkspaceActionTile(
            title = "Koleksi",
            subtitle = "$totalDocs Dokumen",
            icon = Icons.Filled.FolderCopy,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onNavigateToCollection,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_collection")
        )
        WorkspaceActionTile(
            title = "Backup",
            subtitle = "$totalBackups Snapshot",
            icon = Icons.Filled.Backup,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onNavigateToBackup,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_action_backup")
        )
    }
}

@Composable
private fun WorkspaceActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = modifier.heightIn(min = 72.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FeaturedModuleCard(
    docType: DocType,
    docCount: Int,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_card_${docType.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForDocType(docType),
                        contentDescription = docType.label,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DocTypeBadge(text = "UTAMA • ${docType.badgeText}")
                    if (docCount > 0) {
                        Text(
                            text = "$docCount tersimpan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = docType.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = docType.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Buat ${docType.label}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickModuleGridCard(
    docType: DocType,
    icon: ImageVector,
    accentIndex: Int,
    docCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (badgeContainer, badgeContent) = when (accentIndex % 3) {
        0 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        1 -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxHeight()
            .heightIn(min = 148.dp)
            .testTag("menu_card_${docType.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = badgeContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = docType.label,
                            tint = badgeContent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                DocTypeBadge(
                    text = if (docCount > 0) "${docType.badgeText} ($docCount)" else docType.badgeText
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = docType.shortLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = docType.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentActivitySection(
    docs: List<TeachingDocument>,
    onNavigateToCollection: () -> Unit,
    onStartCreating: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(
            title = "Perangkat Terbaru",
            subtitle = if (docs.isEmpty()) {
                "Belum ada dokumen tersimpan di koleksi Anda"
            } else {
                "Akses cepat perangkat mengajar yang baru dibuat"
            },
            trailingActionLabel = if (docs.isNotEmpty()) "Lihat Semua" else null,
            onTrailingAction = if (docs.isNotEmpty()) onNavigateToCollection else null
        )

        if (docs.isEmpty()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mulai Susun Perangkat Ajar Pertama",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pilih salah satu modul di atas untuk membuat Modul Ajar, ATP, LKPD, atau Asesmen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onStartCreating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Buat")
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    docs.forEachIndexed { index, doc ->
                        val docType = doc.safeDocType()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateToCollection)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("recent_doc_card_${doc.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = iconForDocType(docType),
                                contentDescription = docType.shortLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title.ifBlank { docType.label },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doc.subject} • ${doc.grade} • ${docType.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (doc.starred) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Favorit",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (index < docs.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeepLearningGuideCard(
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deep_learning_guide_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = "Panduan Deep Learning",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Panduan Pembelajaran Mendalam (Kemendikdasmen)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "3 Prinsip, 3 Pengalaman Belajar, 4 Kerangka & 8 Dimensi Lulusan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Tutup panduan" else "Buka panduan",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "3 Prinsip Utama: ${DeepLearningCatalog.principles.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    DeepLearningCatalog.learningExperiences.forEach { (title, desc) ->
                        Text(
                            text = "• $title: $desc",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "4 Kerangka Pembelajaran: ${DeepLearningCatalog.frameworkPillars.joinToString(" • ") { it.first }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "8 Dimensi Profil Lulusan: ${DeepLearningCatalog.graduateDimensions.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "7 Kebiasaan Anak Indonesia Hebat: ${DeepLearningCatalog.sevenHabits.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Text(
                        text = "Dasar Regulasi Terbaru Kemendikdasmen:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    DeepLearningCatalog.regulationReferences.forEach { reg ->
                        Text(
                            text = "• $reg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

fun iconForDocType(docType: DocType): ImageVector = when (docType) {
    DocType.MODUL_AJAR -> Icons.Filled.AutoStories
    DocType.CP_TP_ATP -> Icons.Filled.AccountTree
    DocType.LKPD -> Icons.AutoMirrored.Filled.Assignment
    DocType.ASESMEN -> Icons.AutoMirrored.Filled.FactCheck
    DocType.PROSEM_PROTA -> Icons.Filled.CalendarMonth
    DocType.KOKURIKULER_P5 -> Icons.Filled.Diversity3
    DocType.JURNAL_REFLEKSI -> Icons.Filled.SelfImprovement
}
