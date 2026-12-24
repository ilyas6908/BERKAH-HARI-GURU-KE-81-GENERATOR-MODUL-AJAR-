package com.example

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import android.content.Context
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.agenda.AgendaEntryType
import com.example.data.agenda.CalendarAgendaItem
import com.example.data.agenda.CalendarDateUtils
import com.example.data.agenda.LocalAgendaStore
import com.example.data.ai.AiStudioRepository
import com.example.data.ai.CurriculumAiRepository
import com.example.data.ai.LessonPlanAiRepository
import com.example.data.ai.LjkAiScannerRepository
import com.example.data.analytics.DraftProgressItem
import com.example.data.backup.LocalBackupStore
import com.example.data.profile.SchoolAssetStore
import com.example.data.profile.SchoolPrintAssets
import com.example.data.profile.TeacherPhotoStore
import com.example.data.model.AiStudioTab
import com.example.data.model.AppPortalRole
import com.example.data.model.AttendanceEntryItem
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyAdminSnapshot
import com.example.data.model.DailyFormativeHelper
import com.example.data.model.DailyFormativeRecord
import com.example.data.model.DeepLearningCatalog
import com.example.data.model.DocType
import com.example.data.model.EffectiveWeeksSnapshot
import com.example.data.model.FormativeCategory
import com.example.data.model.GradeColumnKey
import com.example.data.model.GradebookEntry
import com.example.data.model.HabitKey
import com.example.data.model.LeaveRequestStatus
import com.example.data.model.LjkSnapshot
import com.example.data.model.PortalAccessSnapshot
import com.example.data.model.ProSuiteSnapshot
import com.example.data.model.RosterStudent
import com.example.data.model.SchoolAnnouncementItem
import com.example.data.model.SchoolOpsSnapshot
import com.example.data.model.SchoolStaffSnapshot
import com.example.data.model.StaffRole
import com.example.data.model.StudentHabitEntry
import com.example.data.model.StudentMasterRecord
import com.example.data.model.StudentPointEntry
import com.example.data.model.StudentPointType
import com.example.data.model.TeacherProfile
import com.example.data.model.TeachingJournalItem
import com.example.data.model.WakaAcademicEngine
import com.example.data.model.WakaAcademicSnapshot
import com.example.data.repository.AcademicToolsStore
import com.example.data.repository.CbtExamSnapshot
import com.example.data.repository.CbtExamStore
import com.example.data.repository.CurriculumRepository
import com.example.data.repository.DailyAdminStore
import com.example.data.repository.GradebookSnapshot
import com.example.data.repository.GradebookStore
import com.example.data.repository.LjkStore
import com.example.data.repository.MgmpShareRepository
import com.example.data.repository.PortalAccessStore
import com.example.data.repository.ProSuiteStore
import com.example.data.repository.ScheduleAttendanceSnapshot
import com.example.data.repository.ScheduleAttendanceStore
import com.example.data.repository.SchoolCloudSyncRepository
import com.example.data.repository.SchoolOpsStore
import com.example.data.repository.SchoolStaffStore
import com.example.data.repository.SemesterArchiveEntry
import com.example.data.repository.SemesterArchiveStore
import com.example.data.repository.SevenHabitsStore
import com.example.data.repository.StudentRosterStore
import com.example.data.repository.WakaAcademicStore
import com.example.data.repository.WorkspaceSyncRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import com.example.ui.components.AppVersionInfoDialog
import com.example.ui.components.AppVersionTracker
import com.example.ui.components.CpBankPickerDialog
import com.example.ui.components.GlobalSearchDialog
import com.example.ui.components.GlobalSearchItem
import com.example.ui.components.ImportFromMgmpDialog
import com.example.ui.components.SlideDeckPreviewDialog
import com.example.ui.components.SupervisionBundleDialog
import com.example.ui.components.YearEndZipExporter
import com.example.ui.screens.AcademicCalendarLettersScreen
import com.example.ui.screens.AiStudioHubScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupAndProfileScreen
import com.example.ui.screens.CbtExamScreen
import com.example.ui.screens.ClassroomToolkitScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.DailyAdminScreen
import com.example.ui.screens.EraporNarrativeScreen
import com.example.ui.screens.ExamAnalyticsRemedialScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.GradebookKktpScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InstitutionalGovernanceScreen
import com.example.ui.screens.KkaStudioScreen
import com.example.ui.screens.LessonPlanModuleScreen
import com.example.ui.screens.LjkCorrectionScreen
import com.example.ui.screens.ParentAndHomeroomScreen
import com.example.ui.screens.ParentStudentPortalScreen
import com.example.ui.screens.PortalAccessHubScreen
import com.example.ui.screens.ProSuiteScreen
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.notifications.SchoolReminderHelper
import com.example.notifications.WakaTeachingAlarmHelper
import com.example.widget.SimSchoolWidgetProvider
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.ScheduleAttendanceScreen
import com.example.ui.screens.SchoolOperationsScreen
import com.example.ui.screens.SchoolStaffAndTuScreen
import com.example.ui.screens.SevenHabitsJournalScreen
import com.example.ui.screens.StudentQrFaceAttendanceScreen
import com.example.ui.screens.StudentRosterScreen
import com.example.ui.screens.WakaAcademicScreen
import com.example.ui.theme.ActiveBrandPalette
import com.example.ui.theme.AjarMerdekaTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppStrings
import com.example.ui.theme.SchoolAccentTheme
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.viewmodel.AiGenState
import com.example.ui.viewmodel.AiStudioViewModel
import com.example.ui.viewmodel.LessonPlanViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences("ajarmerdeka_ui_prefs", Context.MODE_PRIVATE) }
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember {
                mutableStateOf(
                    if (prefs.contains("dark_theme")) prefs.getBoolean("dark_theme", systemDark)
                    else systemDark
                )
            }
            val toggleTheme: () -> Unit = {
                val next = !isDarkTheme
                isDarkTheme = next
                prefs.edit().putBoolean("dark_theme", next).apply()
            }

            var accentTheme by remember {
                SchoolAccentTheme.fromKey(prefs.getString("school_accent_theme", null)).also {
                    ActiveBrandPalette.apply(it)
                }.let { mutableStateOf(it) }
            }
            val selectAccentTheme: (SchoolAccentTheme) -> Unit = { next ->
                accentTheme = next
                ActiveBrandPalette.apply(next)
                prefs.edit().putString("school_accent_theme", next.key).apply()
            }

            var appLanguage by remember {
                mutableStateOf(AppLanguage.fromCode(prefs.getString("app_language", null)))
            }
            val selectAppLanguage: (AppLanguage) -> Unit = { next ->
                appLanguage = next
                prefs.edit().putString("app_language", next.code).apply()
            }

            val launchRoute = intent?.getStringExtra(SimSchoolWidgetProvider.EXTRA_LAUNCH_ROUTE)
            val layoutDir = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                AjarMerdekaTheme(darkTheme = isDarkTheme, accentTheme = accentTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppNavigation(
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = toggleTheme,
                            accentTheme = accentTheme,
                            onSelectAccentTheme = selectAccentTheme,
                            appLanguage = appLanguage,
                            onSelectAppLanguage = selectAppLanguage,
                            initialLaunchRoute = launchRoute
                        )
                    }
                }
            }
        }
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navTabs = listOf(
    NavTabItem("beranda", "Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem("studio_ai", "Studio AI", Icons.Filled.Brush, Icons.Outlined.Brush),
    NavTabItem("lesson_plan", "RPP+", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NavTabItem("koleksi", "Koleksi", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy),
    NavTabItem("backup", "Backup", Icons.Filled.Backup, Icons.Outlined.Backup)
)

@Composable
fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onToggleTheme: () -> Unit = {},
    accentTheme: SchoolAccentTheme = SchoolAccentTheme.EMERALD,
    onSelectAccentTheme: (SchoolAccentTheme) -> Unit = {},
    appLanguage: AppLanguage = AppLanguage.ID,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    initialLaunchRoute: String? = null
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = auth.currentUser
    )
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                currentUserId = user.uid,
                userEmail = user.email,
                userName = user.displayName,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                accentTheme = accentTheme,
                onSelectAccentTheme = onSelectAccentTheme,
                appLanguage = appLanguage,
                onSelectAppLanguage = onSelectAppLanguage,
                initialLaunchRoute = initialLaunchRoute
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    userEmail: String?,
    userName: String?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    accentTheme: SchoolAccentTheme = SchoolAccentTheme.EMERALD,
    onSelectAccentTheme: (SchoolAccentTheme) -> Unit = {},
    appLanguage: AppLanguage = AppLanguage.ID,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    initialLaunchRoute: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val agendaStore = remember(context) { LocalAgendaStore(context.filesDir) }
    var agendaItems by remember(currentUserId) { mutableStateOf<List<CalendarAgendaItem>>(emptyList()) }
    val teacherPhotoStore = remember(context) { TeacherPhotoStore(context.filesDir) }
    var teacherPhoto by remember(currentUserId) { mutableStateOf<Bitmap?>(null) }
    val schoolAssetStore = remember(context) { SchoolAssetStore(context.filesDir) }
    var schoolAssets by remember(currentUserId) { mutableStateOf(SchoolPrintAssets()) }
    var onboardingDismissed by remember(currentUserId) {
        mutableStateOf(SchoolAssetStore.isOnboardingDismissed(context, currentUserId))
    }
    val habitsStore = remember(context) { SevenHabitsStore(context.filesDir) }
    var habitEntries by remember(currentUserId) { mutableStateOf<List<StudentHabitEntry>>(emptyList()) }
    val gradebookStore = remember(context) { GradebookStore(context.filesDir) }
    var gradebookSnapshot by remember(currentUserId) { mutableStateOf(GradebookSnapshot()) }
    val rosterStore = remember(context) { StudentRosterStore(context.filesDir) }
    var rosterStudents by remember(currentUserId) { mutableStateOf<List<RosterStudent>>(emptyList()) }
    val scheduleStore = remember(context) { ScheduleAttendanceStore(context.filesDir) }
    var scheduleSnapshot by remember(currentUserId) { mutableStateOf(ScheduleAttendanceSnapshot()) }
    val dailyAdminStore = remember(context) { DailyAdminStore(context.filesDir) }
    var dailyAdminSnapshot by remember(currentUserId) { mutableStateOf(DailyAdminSnapshot()) }
    val cbtExamStore = remember(context) { CbtExamStore(context.filesDir) }
    var cbtExamSnapshot by remember(currentUserId) { mutableStateOf(CbtExamSnapshot()) }
    val academicToolsStore = remember(context) { AcademicToolsStore(context.filesDir) }
    var effectiveWeeksSnapshot by remember(currentUserId) { mutableStateOf(EffectiveWeeksSnapshot()) }
    val semesterArchiveStore = remember(context) { SemesterArchiveStore(context.filesDir) }
    var semesterArchives by remember(currentUserId) { mutableStateOf<List<SemesterArchiveEntry>>(emptyList()) }
    val schoolStaffStore = remember(context) { SchoolStaffStore(context.filesDir) }
    var schoolStaffSnapshot by remember(currentUserId) { mutableStateOf(SchoolStaffSnapshot()) }
    var schoolStaffInitialTab by remember { mutableStateOf(0) }
    val schoolOpsStore = remember(context) { SchoolOpsStore(context.filesDir) }
    var schoolOpsSnapshot by remember(currentUserId) { mutableStateOf(SchoolOpsSnapshot()) }
    var schoolOpsInitialTab by remember { mutableStateOf(0) }
    val ljkStore = remember(context) { LjkStore(context.filesDir) }
    var ljkSnapshot by remember(currentUserId) { mutableStateOf(LjkSnapshot()) }
    val portalAccessStore = remember(context) { PortalAccessStore(context.filesDir) }
    var portalSnapshot by remember(currentUserId) { mutableStateOf(PortalAccessSnapshot()) }
    val proSuiteStore = remember(context) { ProSuiteStore(context.filesDir) }
    var proSuiteSnapshot by remember(currentUserId) { mutableStateOf(ProSuiteSnapshot()) }
    var proSuiteInitialTab by remember { mutableStateOf(0) }
    val wakaStore = remember(context) { WakaAcademicStore(context.filesDir) }
    var wakaSnapshot by remember(currentUserId) { mutableStateOf(WakaAcademicSnapshot()) }
    var showGlobalSearchDialog by remember { mutableStateOf(false) }
    var selectedParentStudent by remember(currentUserId) { mutableStateOf<StudentMasterRecord?>(null) }
    var examAnalyticsInitialSource by remember { mutableStateOf("LJK") }
    val ljkScannerRepo = remember { LjkAiScannerRepository() }
    val firestoreDb = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val workspaceSyncRepo = remember(firestoreDb) { WorkspaceSyncRepository(firestoreDb) }
    val mgmpShareRepo = remember(firestoreDb) { MgmpShareRepository(firestoreDb) }
    val schoolCloudRepo = remember(firestoreDb) { SchoolCloudSyncRepository(firestoreDb) }
    var isSyncingWorkspace by remember(currentUserId) { mutableStateOf(false) }
    var lastWorkspaceSyncLabel by remember(currentUserId) { mutableStateOf("") }
    var showHomeCpBankDialog by remember { mutableStateOf(false) }
    var showHomeMgmpDialog by remember { mutableStateOf(false) }
    var showHomeSlidesDialog by remember { mutableStateOf(false) }
    var showHomeSupervisionDialog by remember { mutableStateOf(false) }

    var handledLaunchPortal by remember(currentUserId) { mutableStateOf(false) }
    var pendingLaunchPortal by remember(currentUserId) { mutableStateOf(false) }

    LaunchedEffect(currentUserId) {
        agendaItems = agendaStore.loadItems(currentUserId)
        teacherPhoto = teacherPhotoStore.loadPhoto(currentUserId)
        schoolAssets = schoolAssetStore.loadAll(context, currentUserId)
        habitEntries = habitsStore.loadEntries(currentUserId)
        gradebookSnapshot = gradebookStore.load(currentUserId)
        rosterStudents = rosterStore.loadStudents(currentUserId)
        scheduleSnapshot = scheduleStore.load(currentUserId)
        dailyAdminSnapshot = dailyAdminStore.load(currentUserId)
        cbtExamSnapshot = cbtExamStore.load(currentUserId)
        effectiveWeeksSnapshot = academicToolsStore.loadEffectiveWeeks(currentUserId)
        semesterArchives = semesterArchiveStore.listArchives(currentUserId)
        schoolStaffSnapshot = schoolStaffStore.load(currentUserId)
        schoolOpsSnapshot = schoolOpsStore.load(currentUserId)
        ljkSnapshot = ljkStore.load(currentUserId)
        proSuiteSnapshot = proSuiteStore.load(currentUserId)
        wakaSnapshot = wakaStore.load(currentUserId)
        val loadedPortal = portalAccessStore.load(currentUserId)
        portalSnapshot = loadedPortal
        if (loadedPortal.showPortalOnLaunch && !handledLaunchPortal) {
            handledLaunchPortal = true
            pendingLaunchPortal = true
        }
    }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = CurriculumRepository(db),
                    aiRepository = CurriculumAiRepository(),
                    localBackupStore = LocalBackupStore(app.filesDir),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val lessonPlanViewModel: LessonPlanViewModel = viewModel(
        key = "lesson_plan_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LessonPlanViewModel(
                    repository = CurriculumRepository(db),
                    aiRepository = LessonPlanAiRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val aiStudioViewModel: AiStudioViewModel = viewModel(
        key = "ai_studio_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AiStudioViewModel(
                    curriculumRepository = CurriculumRepository(db),
                    aiStudioRepository = AiStudioRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val docsState by viewModel.docsState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val backupLogsState by viewModel.backupLogsState.collectAsStateWithLifecycle()
    val cloudBackupsState by viewModel.cloudBackupsState.collectAsStateWithLifecycle()
    val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterDocType by viewModel.filterDocType.collectAsStateWithLifecycle()
    val filterStarredOnly by viewModel.filterStarredOnly.collectAsStateWithLifecycle()
    val pendingRestoreBundle by viewModel.pendingRestoreBundle.collectAsStateWithLifecycle()
    val isBusyBackup by viewModel.isBusyBackup.collectAsStateWithLifecycle()

    val lessonFormState by lessonPlanViewModel.formState.collectAsStateWithLifecycle()
    val lessonGenState by lessonPlanViewModel.genState.collectAsStateWithLifecycle()
    val activeLessonPlan by lessonPlanViewModel.activePlan.collectAsStateWithLifecycle()
    val lessonSavedDocId by lessonPlanViewModel.savedDocId.collectAsStateWithLifecycle()
    val isSavingLesson by lessonPlanViewModel.isSaving.collectAsStateWithLifecycle()
    val lessonDraftUpdatedAt by lessonPlanViewModel.draftUpdatedAtMillis.collectAsStateWithLifecycle()

    val studioTab by aiStudioViewModel.selectedTab.collectAsStateWithLifecycle()
    val lkpdForm by aiStudioViewModel.lkpdForm.collectAsStateWithLifecycle()
    val lkpdGenState by aiStudioViewModel.lkpdGenState.collectAsStateWithLifecycle()
    val activeLkpd by aiStudioViewModel.activeLkpd.collectAsStateWithLifecycle()
    val lkpdIllustrationState by aiStudioViewModel.lkpdIllustrationState.collectAsStateWithLifecycle()
    val lkpdSavedDocId by aiStudioViewModel.lkpdSavedDocId.collectAsStateWithLifecycle()
    val isSavingLkpd by aiStudioViewModel.isSavingLkpd.collectAsStateWithLifecycle()
    val lkpdDraftUpdatedAt by aiStudioViewModel.lkpdDraftUpdatedAtMillis.collectAsStateWithLifecycle()
    val generatorDraftUpdatedAt by viewModel.generatorDraftUpdatedAtMillis.collectAsStateWithLifecycle()

    val activeDrafts = remember(
        lessonSavedDocId,
        lessonDraftUpdatedAt,
        activeLessonPlan,
        lkpdSavedDocId,
        lkpdDraftUpdatedAt,
        activeLkpd,
        aiState,
        generatorDraftUpdatedAt,
        formState
    ) {
        buildList {
            if (lessonSavedDocId == null && lessonDraftUpdatedAt != null) {
                add(
                    DraftProgressItem(
                        id = "draft_rpp",
                        docType = DocType.MODUL_AJAR,
                        title = activeLessonPlan.title.ifBlank { "Draf RPP+ ${activeLessonPlan.topic}" },
                        subject = activeLessonPlan.subject.ifBlank { "Umum" },
                        updatedAtMillis = lessonDraftUpdatedAt!!,
                        sourceLabel = "Studio RPP+"
                    )
                )
            }
            if (lkpdSavedDocId == null && lkpdDraftUpdatedAt != null) {
                add(
                    DraftProgressItem(
                        id = "draft_lkpd",
                        docType = DocType.LKPD,
                        title = activeLkpd.title.ifBlank { "Draf LKPD ${activeLkpd.topic}" },
                        subject = activeLkpd.subject.ifBlank { "Umum" },
                        updatedAtMillis = lkpdDraftUpdatedAt!!,
                        sourceLabel = "LKPD Pro+"
                    )
                )
            }
            val genSuccess = aiState as? AiGenState.Success
            if (genSuccess != null && genSuccess.savedDocId == null && generatorDraftUpdatedAt != null) {
                add(
                    DraftProgressItem(
                        id = "draft_generator",
                        docType = formState.docType,
                        title = "${formState.docType.shortLabel}: ${formState.topic.ifBlank { "Draf Baru" }}",
                        subject = formState.subject.ifBlank { "Umum" },
                        updatedAtMillis = generatorDraftUpdatedAt!!,
                        sourceLabel = "Generator AI"
                    )
                )
            }
        }
    }
    val illustrationForm by aiStudioViewModel.illustrationForm.collectAsStateWithLifecycle()
    val illustrationState by aiStudioViewModel.illustrationState.collectAsStateWithLifecycle()
    val chatRole by aiStudioViewModel.chatRole.collectAsStateWithLifecycle()
    val chatMessages by aiStudioViewModel.chatMessages.collectAsStateWithLifecycle()
    val chatInput by aiStudioViewModel.chatInput.collectAsStateWithLifecycle()
    val isChatStreaming by aiStudioViewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by aiStudioViewModel.chatError.collectAsStateWithLifecycle()
    val isRecordingAudio by aiStudioViewModel.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingAmplitude by aiStudioViewModel.recordingAmplitude.collectAsStateWithLifecycle()
    val recordingSeconds by aiStudioViewModel.recordingSeconds.collectAsStateWithLifecycle()
    val voiceMode by aiStudioViewModel.voiceMode.collectAsStateWithLifecycle()
    val voiceState by aiStudioViewModel.voiceState.collectAsStateWithLifecycle()
    val isDictatingInline by aiStudioViewModel.isDictatingInline.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showVersionHistoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val updateMessage = AppVersionTracker.consumeUpdateToastMessage(context)
        if (updateMessage != null) {
            val result = snackbarHostState.showSnackbar(
                message = updateMessage,
                actionLabel = "Riwayat",
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                showVersionHistoryDialog = true
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    LaunchedEffect(lessonPlanViewModel) {
        lessonPlanViewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }
    LaunchedEffect(aiStudioViewModel) {
        aiStudioViewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (showVersionHistoryDialog) {
        AppVersionInfoDialog(onDismiss = { showVersionHistoryDialog = false })
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "beranda"

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingLaunchPortal) {
        if (pendingLaunchPortal) {
            pendingLaunchPortal = false
            navController.navigate("portal_hub") {
                launchSingleTop = true
            }
        }
    }

    var handledWidgetRoute by remember(initialLaunchRoute) { mutableStateOf(false) }
    LaunchedEffect(initialLaunchRoute) {
        if (!initialLaunchRoute.isNullOrBlank() && !handledWidgetRoute) {
            handledWidgetRoute = true
            navController.navigate(initialLaunchRoute) {
                launchSingleTop = true
            }
        }
    }

    val uiPrefs = remember(context) { context.getSharedPreferences("ajarmerdeka_ui_prefs", Context.MODE_PRIVATE) }
    var realtimeTimetableSync by remember {
        mutableStateOf(uiPrefs.getBoolean("realtime_timetable_sync", false))
    }
    DisposableEffect(schoolCloudRepo, schoolOpsSnapshot.linkedSchoolCode, realtimeTimetableSync) {
        val code = schoolOpsSnapshot.linkedSchoolCode
        val active = realtimeTimetableSync && schoolCloudRepo != null && code.length >= 8
        val regTimetable = if (active) {
            schoolCloudRepo.observeMasterTimetable(
                rawCode = code,
                onUpdate = { rec ->
                    val parsed = WakaAcademicStore.fromJsonString(rec.payloadJson)
                    val merged = parsed.copy(
                        teachingAlarmEnabled = wakaSnapshot.teachingAlarmEnabled,
                        teachingAlarmMinutesBefore = wakaSnapshot.teachingAlarmMinutesBefore,
                        teachingAlarmTeacherName = wakaSnapshot.teachingAlarmTeacherName,
                        bellChangeAlarmEnabled = wakaSnapshot.bellChangeAlarmEnabled,
                        lastCloudSyncAtMillis = System.currentTimeMillis()
                    )
                    wakaSnapshot = merged
                    scope.launch { wakaStore.save(currentUserId, merged) }
                }
            )
        } else null

        var seenLeaveIds: Set<String>? = null
        val regLeaves = if (active) {
            schoolCloudRepo.observeLeaveRequests(
                rawCode = code,
                onUpdate = { list ->
                    val pendingIds = list.filter { it.status == "PENDING" }.map { it.id }.toSet()
                    val prev = seenLeaveIds
                    if (prev != null) {
                        val newest = list.firstOrNull { it.status == "PENDING" && it.id !in prev }
                        if (newest != null) {
                            SchoolReminderHelper.showNotificationNow(
                                context,
                                "Izin / Sakit Baru (${newest.requestType})",
                                "${newest.studentName} (${newest.className}) — ${newest.dateIso}: ${newest.reason}",
                                notifId = 5101
                            )
                        }
                    }
                    seenLeaveIds = pendingIds
                }
            )
        } else null

        var lastAnnouncementText: String? = null
        val regWorkspace = if (active) {
            schoolCloudRepo.observeWorkspace(
                rawCode = code,
                onUpdate = { rec ->
                    val ann = rec.announcement.trim()
                    if (lastAnnouncementText != null && ann.isNotBlank() && ann != lastAnnouncementText) {
                        val newItem = SchoolAnnouncementItem(
                            id = "cloud_ann_${System.currentTimeMillis()}",
                            title = "Pengumuman ${rec.schoolName.ifBlank { "Sekolah" }}",
                            body = ann,
                            dateIso = CalendarDateUtils.todayIso(),
                            authorRole = rec.lastActorRole.ifBlank { "Admin" },
                            pinned = true
                        )
                        val updated = portalSnapshot.copy(
                            announcements = (listOf(newItem) + portalSnapshot.announcements.filterNot { it.body == ann }).take(40)
                        )
                        portalSnapshot = updated
                        scope.launch { portalAccessStore.save(currentUserId, updated) }
                        SchoolReminderHelper.showNotificationNow(
                            context,
                            "Pengumuman Baru — ${rec.schoolName.ifBlank { "SIM Sekolah" }}",
                            ann.take(140),
                            notifId = 5102
                        )
                    }
                    lastAnnouncementText = ann
                }
            )
        } else null

        val regBkPoints = if (active) {
            schoolCloudRepo.observeBkPoints(
                rawCode = code,
                onUpdate = { cloudList ->
                    val existingIds = proSuiteSnapshot.bkPoints.map { it.id }.toSet()
                    val incoming = cloudList
                        .filter { it.id !in existingIds && it.studentName.isNotBlank() }
                        .map { rec ->
                            StudentPointEntry(
                                id = rec.id,
                                studentName = rec.studentName,
                                className = rec.className,
                                dateIso = rec.dateIso.ifBlank { CalendarDateUtils.todayIso() },
                                type = StudentPointType.fromRaw(rec.type),
                                category = rec.category,
                                points = rec.points.toInt(),
                                description = rec.description
                            )
                        }
                    if (incoming.isNotEmpty()) {
                        val merged = proSuiteSnapshot.copy(bkPoints = incoming + proSuiteSnapshot.bkPoints)
                        proSuiteSnapshot = merged
                        scope.launch { proSuiteStore.save(currentUserId, merged) }
                    }
                }
            )
        } else null

        val regJournals = if (active) {
            schoolCloudRepo.observeTeachingJournals(
                rawCode = code,
                onUpdate = { cloudList ->
                    val existingIds = dailyAdminSnapshot.journals.map { it.id }.toSet()
                    val incoming = cloudList
                        .filter { it.id !in existingIds && it.topic.isNotBlank() }
                        .map { rec ->
                            TeachingJournalItem(
                                id = rec.id,
                                dateIso = rec.dateIso.ifBlank { CalendarDateUtils.todayIso() },
                                periodLabel = rec.periodLabel,
                                className = rec.className,
                                subject = rec.subject,
                                topic = rec.topic,
                                reflectionNote = rec.reflectionNote
                            )
                        }
                    if (incoming.isNotEmpty()) {
                        val merged = dailyAdminSnapshot.copy(journals = incoming + dailyAdminSnapshot.journals)
                        dailyAdminSnapshot = merged
                        scope.launch { dailyAdminStore.save(currentUserId, merged) }
                    }
                }
            )
        } else null

        onDispose {
            regTimetable?.remove()
            regLeaves?.remove()
            regWorkspace?.remove()
            regBkPoints?.remove()
            regJournals?.remove()
        }
    }

    var lastBackgroundAtMillis by remember { mutableStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, portalSnapshot.autoLockMinutes, portalSnapshot.activeRole, portalSnapshot.pinConfigs) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> lastBackgroundAtMillis = System.currentTimeMillis()
                Lifecycle.Event.ON_RESUME -> {
                    val mins = portalSnapshot.autoLockMinutes
                    val privileged = portalSnapshot.activeRole in listOf(
                        AppPortalRole.ADMIN,
                        AppPortalRole.KEPALA_SEKOLAH,
                        AppPortalRole.TAS
                    )
                    val cfg = portalSnapshot.pinConfigFor(portalSnapshot.activeRole)
                    if (mins > 0 && lastBackgroundAtMillis > 0L && privileged && cfg.isEnabled && cfg.isConfigured) {
                        val elapsedMs = System.currentTimeMillis() - lastBackgroundAtMillis
                        if (elapsedMs >= mins * 60_000L) {
                            lastBackgroundAtMillis = 0L
                            navController.navigate("portal_hub") { launchSingleTop = true }
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(profileState, scheduleSnapshot.attendance, portalSnapshot.announcements, wakaSnapshot) {
        val prof = (profileState as? UiState.Success)?.data
        val today = CalendarDateUtils.todayIso()
        val todayLogs = scheduleSnapshot.attendance.filter { it.dateIso == today }
        val hadir = todayLogs.count { it.status == AttendanceStatus.HADIR }
        val attLabel = if (todayLogs.isEmpty()) "Presensi hari ini belum terisi" else "Hadir hari ini: $hadir / ${todayLogs.size} siswa"
        val topAnn = portalSnapshot.announcements.firstOrNull()?.title ?: "Belum ada pengumuman baru"
        val nextClass = WakaTeachingAlarmHelper.nextClassLabel(wakaSnapshot, prof?.teacherName.orEmpty())
        SimSchoolWidgetProvider.updateWidgetData(
            context = context,
            schoolName = prof?.schoolName?.ifBlank { "SIM Sekolah" } ?: "SIM Sekolah",
            todayAttendanceLabel = attLabel,
            latestAnnouncement = topAnn,
            nextClassLabel = nextClass
        )
    }

    if (showGlobalSearchDialog) {
        val docsList = (docsState as? UiState.Success)?.data ?: emptyList()
        val searchItems = remember(docsList, schoolOpsSnapshot.masterStudents, schoolStaffSnapshot.staffList, portalSnapshot.announcements, proSuiteSnapshot.dispositions, proSuiteSnapshot.bkPoints) {
            buildList {
                add(GlobalSearchItem("rt_qr", "Menu", "Absensi Wajah & QR + Mode Kiosk", "Scan QR/Wajah + TTS + WA", "student_qr_face_attendance"))
                add(GlobalSearchItem("rt_sch", "Menu", "Jadwal & Absen (Matriks 1–31)", "Rekap Excel/PDF & Izin Online", "schedule_attendance"))
                add(GlobalSearchItem("rt_pro", "Menu", "Suite Profesional v2.3", "BK, E-Disposisi, JTM, 8 SNP, AES", "pro_suite"))
                add(GlobalSearchItem("rt_waka", "Menu", "Waka Akademik (Bel & Jadwal Anti-Bentrok)", "Sinkron JTM Guru & PDF", "waka_academic"))
                add(GlobalSearchItem("rt_gov", "Menu", "Dasbor Admin / Kepsek", "Analitik, PIN, Pengumuman", "governance"))
                add(GlobalSearchItem("rt_ljk", "Menu", "Koreksi LJK Pintar", "Scan AI & Template Kustom", "ljk_correction"))
                add(GlobalSearchItem("rt_ana", "Menu", "Analisis Butir & Remedial", "Excel 4-Sheet Kemendikdasmen", "exam_analytics"))
                add(GlobalSearchItem("rt_cbt", "Menu", "Ujian Online CBT", "Paket soal & token", "cbt_exam"))
                add(GlobalSearchItem("rt_ops", "Menu", "Operasi Sekolah & Kas BOS", "Buku Induk, Keuangan, Kartu QR", "school_operations"))
                schoolOpsSnapshot.masterStudents.forEach { st ->
                    add(GlobalSearchItem("st_${st.id}", "Siswa", st.name, "${st.className} • NIS ${st.nis.ifBlank { st.nisn }}", "school_operations"))
                }
                schoolStaffSnapshot.staffList.forEach { sf ->
                    add(GlobalSearchItem("sf_${sf.id}", "GTK", sf.name, sf.role.label, "school_staff_tu"))
                }
                docsList.forEach { d ->
                    add(GlobalSearchItem("dc_${d.id}", "Dokumen", d.title, d.subject, "koleksi"))
                }
                proSuiteSnapshot.dispositions.forEach { dp ->
                    add(GlobalSearchItem("dp_${dp.id}", "Disposisi", dp.subject, "${dp.mailNumber} • ${dp.status.label}", "pro_suite"))
                }
                proSuiteSnapshot.bkPoints.forEach { bk ->
                    add(GlobalSearchItem("bk_${bk.id}", "E-Poin BK", bk.studentName, "${bk.type.label} (${bk.points})", "pro_suite"))
                }
                portalSnapshot.announcements.forEach { ann ->
                    add(GlobalSearchItem("an_${ann.id}", "Pengumuman", ann.title, ann.dateIso, "governance"))
                }
            }
        }
        GlobalSearchDialog(
            items = searchItems,
            onSelect = { item -> navigateToTab(item.targetRoute) },
            onDismiss = { showGlobalSearchDialog = false }
        )
    }

    if (showHomeCpBankDialog) {
        CpBankPickerDialog(
            onSelectCp = { entry ->
                val targetPreset = DeepLearningCatalog.phasePresets.getOrElse(entry.presetIndex) {
                    DeepLearningCatalog.phasePresets[4]
                }
                viewModel.updateForm {
                    it.copy(
                        selectedPresetIndex = entry.presetIndex,
                        grade = targetPreset.sampleGrades.first(),
                        subject = entry.subject,
                        topic = entry.sampleTopic,
                        localContextNotes = "Acuan CP (${entry.sourceRef} — ${entry.element}): ${entry.cpText}"
                    )
                }
                showHomeCpBankDialog = false
                navigateToTab("generator")
            },
            onDismiss = { showHomeCpBankDialog = false }
        )
    }

    if (showHomeMgmpDialog) {
        ImportFromMgmpDialog(
            shareRepository = mgmpShareRepo,
            onImportTemplate = { record ->
                viewModel.importSharedDocument(
                    doc = record.toTeachingDocument(currentUserId),
                    sourceLabel = record.groupName.ifBlank { record.ownerName }
                )
                showHomeMgmpDialog = false
                navigateToTab("koleksi")
            },
            onDismiss = { showHomeMgmpDialog = false }
        )
    }

    if (showHomeSlidesDialog) {
        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
        val docsList = (docsState as? UiState.Success)?.data ?: emptyList()
        SlideDeckPreviewDialog(
            docs = docsList,
            profile = activeProfile,
            schoolLogo = schoolAssets.logo,
            onDismiss = { showHomeSlidesDialog = false }
        )
    }

    if (showHomeSupervisionDialog) {
        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
        val docsList = (docsState as? UiState.Success)?.data ?: emptyList()
        SupervisionBundleDialog(
            docs = docsList,
            gradebook = gradebookSnapshot,
            habitEntries = habitEntries,
            attendanceEntries = scheduleSnapshot.attendance,
            profile = activeProfile,
            schoolLogo = schoolAssets.logo,
            onDismiss = { showHomeSupervisionDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = when (tab.route) {
                                "beranda" -> AppStrings.navHome(appLanguage)
                                "studio_ai" -> AppStrings.navStudioAi(appLanguage)
                                "lesson_plan" -> AppStrings.navLessonPlan(appLanguage)
                                "koleksi" -> AppStrings.navCollection(appLanguage)
                                "backup" -> AppStrings.navBackup(appLanguage)
                                else -> tab.label
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = when (tab.route) {
                                "beranda" -> AppStrings.navHome(appLanguage)
                                "studio_ai" -> AppStrings.navStudioAi(appLanguage)
                                "lesson_plan" -> AppStrings.navLessonPlan(appLanguage)
                                "koleksi" -> AppStrings.navCollection(appLanguage)
                                "backup" -> AppStrings.navBackup(appLanguage)
                                else -> tab.label
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = "beranda",
                    modifier = Modifier.weight(1f)
                ) {
                    composable("beranda") {
                        HomeDashboardScreen(
                            docsState = docsState,
                            profileState = profileState,
                            cloudBackupsState = cloudBackupsState,
                            localBackups = localBackups,
                            userEmail = userEmail,
                            userName = userName,
                            onSelectMenuForGeneration = { docType ->
                                viewModel.selectDocTypeForGeneration(docType)
                                navigateToTab("generator")
                            },
                            onNavigateToLessonPlan = { navigateToTab("lesson_plan") },
                            onOpenAiStudioTab = { tab ->
                                aiStudioViewModel.selectTab(tab)
                                navigateToTab("studio_ai")
                            },
                            onNavigateToGenerator = { navigateToTab("generator") },
                            onNavigateToCollection = { navigateToTab("koleksi") },
                            onNavigateToBackup = { navigateToTab("backup") },
                            activeDraftsCount = activeDrafts.size,
                            onNavigateToProgress = { navigateToTab("progress_analytics") },
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            agendaItems = agendaItems,
                            onAddAgendaItem = { dateIso, title, note, type ->
                                val newItem = CalendarAgendaItem(
                                    id = "evt_${System.currentTimeMillis()}_${agendaItems.size}",
                                    dateIso = dateIso,
                                    title = title,
                                    note = note,
                                    type = type
                                )
                                val updated = agendaItems + newItem
                                agendaItems = updated
                                scope.launch { agendaStore.saveItems(currentUserId, updated) }
                            },
                            onDeleteAgendaItem = { id ->
                                val updated = agendaItems.filterNot { it.id == id }
                                agendaItems = updated
                                scope.launch { agendaStore.saveItems(currentUserId, updated) }
                            },
                            teacherPhoto = teacherPhoto,
                            schoolLogo = schoolAssets.logo,
                            hasLogoOrSignature = schoolAssets.logo != null ||
                                schoolAssets.teacherSignature != null ||
                                schoolAssets.principalSignature != null,
                            showOnboarding = !onboardingDismissed,
                            onDismissOnboarding = {
                                onboardingDismissed = true
                                SchoolAssetStore.setOnboardingDismissed(context, currentUserId, true)
                            },
                            onOpenCpBank = { showHomeCpBankDialog = true },
                            onOpenSevenHabits = { navigateToTab("seven_habits") },
                            onOpenGradebook = { navigateToTab("gradebook_kktp") },
                            onOpenMgmpImport = { showHomeMgmpDialog = true },
                            onOpenStudentRoster = { navigateToTab("student_roster") },
                            onOpenErapor = { navigateToTab("erapor_narrative") },
                            onOpenQuestionBank = { navigateToTab("question_bank") },
                            onOpenScheduleAttendance = { navigateToTab("schedule_attendance") },
                            onOpenSlidesPreview = { showHomeSlidesDialog = true },
                            onOpenSupervisionBundle = { showHomeSupervisionDialog = true },
                            onOpenKkaStudio = { navigateToTab("kka_studio") },
                            onOpenDailyAdmin = { navigateToTab("daily_admin") },
                            onOpenCbtExam = { navigateToTab("cbt_exam") },
                            onOpenParentHomeroom = { navigateToTab("parent_homeroom") },
                            onOpenAcademicLetters = { navigateToTab("academic_letters") },
                            onOpenClassroomToolkit = { navigateToTab("classroom_toolkit") },
                            workMode = schoolStaffSnapshot.workMode,
                            staffCount = schoolStaffSnapshot.staffList.size,
                            onOpenSchoolStaffTu = { tab ->
                                schoolStaffInitialTab = tab
                                navigateToTab("school_staff_tu")
                            },
                            masterStudentsCount = schoolOpsSnapshot.masterStudents.size,
                            financeEntriesCount = schoolOpsSnapshot.financeEntries.size,
                            linkedSchoolCode = schoolOpsSnapshot.linkedSchoolCode,
                            onOpenSchoolOperations = { tab ->
                                schoolOpsInitialTab = tab
                                navigateToTab("school_operations")
                            },
                            onOpenLjkCorrection = { navigateToTab("ljk_correction") },
                            ljkCorrectionsCount = ljkSnapshot.activeSession().corrections.size,
                            onOpenExamAnalytics = {
                                examAnalyticsInitialSource = "LJK"
                                navigateToTab("exam_analytics")
                            },
                            activePortalRole = portalSnapshot.activeRole,
                            onOpenPortalHub = { navigateToTab("portal_hub") },
                            onOpenGovernance = { targetRole ->
                                val pinCfg = portalSnapshot.pinConfigFor(targetRole)
                                if (pinCfg.isEnabled && pinCfg.isConfigured) {
                                    navigateToTab("portal_hub")
                                } else {
                                    val next = portalSnapshot.copy(activeRole = targetRole)
                                    portalSnapshot = next
                                    scope.launch { portalAccessStore.save(currentUserId, next) }
                                    navigateToTab("governance")
                                }
                            },
                            onOpenQrFaceAttendance = { navigateToTab("student_qr_face_attendance") },
                            announcements = portalSnapshot.announcements,
                            pendingLeaveCount = scheduleSnapshot.leaveRequests.count { it.status == LeaveRequestStatus.PENDING },
                            onOpenGlobalSearch = { showGlobalSearchDialog = true },
                            onOpenProSuite = { tab ->
                                proSuiteInitialTab = tab
                                navigateToTab("pro_suite")
                            },
                            onOpenWakaAcademic = { navigateToTab("waka_academic") },
                            wakaEntriesCount = wakaSnapshot.entries.size,
                            wakaConflictsCount = WakaAcademicEngine.detectConflicts(wakaSnapshot.entries).size
                        )
                    }

                    composable("student_roster") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        StudentRosterScreen(
                            students = rosterStudents,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onSaveStudents = { next ->
                                rosterStudents = next
                                scope.launch { rosterStore.saveStudents(currentUserId, next) }
                            },
                            onApplyToSevenHabits = { list ->
                                val today = CalendarDateUtils.todayIso()
                                val existingKeys = habitEntries
                                    .filter { it.dateIso == today }
                                    .map { "${it.studentName.lowercase()}|${it.className.lowercase()}" }
                                    .toSet()
                                val added = list
                                    .filter { "${it.name.lowercase()}|${it.className.lowercase()}" !in existingKeys }
                                    .mapIndexed { idx, s ->
                                        StudentHabitEntry(
                                            id = "hbt_${System.currentTimeMillis()}_$idx",
                                            studentName = s.name,
                                            nisn = s.nisn,
                                            className = s.className,
                                            dateIso = today
                                        )
                                    }
                                val updated = habitEntries + added
                                habitEntries = updated
                                scope.launch {
                                    habitsStore.saveEntries(currentUserId, updated)
                                    snackbarHostState.showSnackbar("${added.size} siswa disalin ke Jurnal 7 Kebiasaan.")
                                }
                                navigateToTab("seven_habits")
                            },
                            onApplyToGradebook = { list ->
                                val existingKeys = gradebookSnapshot.entries
                                    .map { "${it.studentName.lowercase()}|${it.className.lowercase()}" }
                                    .toSet()
                                val added = list
                                    .filter { "${it.name.lowercase()}|${it.className.lowercase()}" !in existingKeys }
                                    .mapIndexed { idx, s ->
                                        GradebookEntry(
                                            id = "grd_${System.currentTimeMillis()}_$idx",
                                            studentName = s.name,
                                            nisn = s.nisn,
                                            className = s.className,
                                            subject = gradebookSnapshot.subject
                                        )
                                    }
                                val nextSnap = gradebookSnapshot.copy(entries = gradebookSnapshot.entries + added)
                                gradebookSnapshot = nextSnap
                                scope.launch {
                                    gradebookStore.save(currentUserId, nextSnap)
                                    snackbarHostState.showSnackbar("${added.size} siswa disalin ke Rekap Nilai KKTP.")
                                }
                                navigateToTab("gradebook_kktp")
                            },
                            onApplyToAttendance = { list ->
                                val today = CalendarDateUtils.todayIso()
                                val existingKeys = scheduleSnapshot.attendance
                                    .filter { it.dateIso == today }
                                    .map { "${it.studentName.lowercase()}|${it.className.lowercase()}" }
                                    .toSet()
                                val added = list
                                    .filter { "${it.name.lowercase()}|${it.className.lowercase()}" !in existingKeys }
                                    .mapIndexed { idx, s ->
                                        AttendanceEntryItem(
                                            id = "att_${System.currentTimeMillis()}_$idx",
                                            dateIso = today,
                                            studentName = s.name,
                                            nisn = s.nisn,
                                            className = s.className,
                                            status = AttendanceStatus.HADIR
                                        )
                                    }
                                val nextSnap = scheduleSnapshot.copy(attendance = scheduleSnapshot.attendance + added)
                                scheduleSnapshot = nextSnap
                                scope.launch {
                                    scheduleStore.save(currentUserId, nextSnap)
                                    snackbarHostState.showSnackbar("${added.size} siswa disalin ke Presensi Harian.")
                                }
                                navigateToTab("schedule_attendance")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("erapor_narrative") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        EraporNarrativeScreen(
                            gradebook = gradebookSnapshot,
                            habitEntries = habitEntries,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("question_bank") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        QuestionBankScreen(
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onSaveToCollection = { doc ->
                                viewModel.importSharedDocument(doc = doc, sourceLabel = "Bank Soal")
                                navigateToTab("koleksi")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("schedule_attendance") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        ScheduleAttendanceScreen(
                            snapshot = scheduleSnapshot,
                            rosterStudents = rosterStudents,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onUpdateSnapshot = { next ->
                                scheduleSnapshot = next
                                scope.launch { scheduleStore.save(currentUserId, next) }
                            },
                            onAddScheduleToAgenda = { dateIso, title, note, type ->
                                val newItem = CalendarAgendaItem(
                                    id = "evt_${System.currentTimeMillis()}_${agendaItems.size}",
                                    dateIso = dateIso,
                                    title = title,
                                    note = note,
                                    type = type
                                )
                                val updated = agendaItems + newItem
                                agendaItems = updated
                                scope.launch { agendaStore.saveItems(currentUserId, updated) }
                            },
                            masterStudents = schoolOpsSnapshot.masterStudents,
                            onOpenQrFaceAttendance = { navigateToTab("student_qr_face_attendance") },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("student_qr_face_attendance") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        StudentQrFaceAttendanceScreen(
                            schoolOps = schoolOpsSnapshot,
                            scheduleSnapshot = scheduleSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            portalSnapshot = portalSnapshot,
                            onUpdateSchoolOps = { next ->
                                schoolOpsSnapshot = next
                                scope.launch { schoolOpsStore.save(currentUserId, next) }
                            },
                            onUpdateScheduleSnapshot = { next ->
                                scheduleSnapshot = next
                                scope.launch { scheduleStore.save(currentUserId, next) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("pro_suite") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        val activeDocs = (docsState as? UiState.Success)?.data ?: emptyList()
                        ProSuiteScreen(
                            snapshot = proSuiteSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            docsCount = activeDocs.size,
                            gradeEntries = gradebookSnapshot.entries,
                            attendanceEntries = scheduleSnapshot.attendance,
                            scheduleSlots = scheduleSnapshot.slots,
                            staffCount = schoolStaffSnapshot.staffList.size,
                            studentCount = schoolOpsSnapshot.masterStudents.size,
                            financeCount = schoolOpsSnapshot.financeEntries.size,
                            archiveCount = portalSnapshot.yearArchives.size,
                            announcementCount = portalSnapshot.announcements.size,
                            latestAnnouncement = portalSnapshot.announcements.firstOrNull()?.let { "${it.title}: ${it.body}" }.orEmpty(),
                            initialTab = proSuiteInitialTab,
                            buildFullBackupJson = { viewModel.buildBackupJson().first },
                            onUpdateSnapshot = { next ->
                                val prevIds = proSuiteSnapshot.bkPoints.map { it.id }.toSet()
                                proSuiteSnapshot = next
                                scope.launch {
                                    proSuiteStore.save(currentUserId, next)
                                    val code = schoolOpsSnapshot.linkedSchoolCode
                                    if (code.length >= 8) {
                                        next.bkPoints.filter { it.id !in prevIds }.forEach { bk ->
                                            schoolCloudRepo.publishBkPoint(
                                                rawCode = code,
                                                entryId = bk.id,
                                                studentName = bk.studentName,
                                                className = bk.className,
                                                type = bk.type.name,
                                                category = bk.category,
                                                points = bk.points,
                                                description = bk.description,
                                                dateIso = bk.dateIso
                                            )
                                        }
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("waka_academic") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        WakaAcademicScreen(
                            snapshot = wakaSnapshot,
                            staffList = schoolStaffSnapshot.staffList,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onUpdateSnapshot = { next ->
                                wakaSnapshot = next
                                scope.launch { wakaStore.save(currentUserId, next) }
                            },
                            onSyncToTeacherSchedule = { teacherName, slots, totalJp ->
                                val kept = scheduleSnapshot.slots.filterNot { it.id.startsWith("waka_sync_") }
                                val nextSchedule = scheduleSnapshot.copy(slots = kept + slots)
                                scheduleSnapshot = nextSchedule
                                scope.launch {
                                    scheduleStore.save(currentUserId, nextSchedule)
                                    snackbarHostState.showSnackbar("Jadwal $teacherName ($totalJp JP / ${slots.size} sesi) disinkronkan ke Jadwal & Absen.")
                                }
                            },
                            onAddSubstitute = { rec ->
                                val nextPro = proSuiteSnapshot.copy(substitutes = listOf(rec) + proSuiteSnapshot.substitutes)
                                proSuiteSnapshot = nextPro
                                scope.launch {
                                    proSuiteStore.save(currentUserId, nextPro)
                                }
                            },
                            journals = dailyAdminSnapshot.journals,
                            linkedSchoolCode = schoolOpsSnapshot.linkedSchoolCode,
                            schoolCloudRepo = schoolCloudRepo,
                            userId = currentUserId,
                            activePortalRole = portalSnapshot.activeRole,
                            realtimeSyncEnabled = realtimeTimetableSync,
                            onToggleRealtimeSync = { enabled ->
                                realtimeTimetableSync = enabled
                                uiPrefs.edit().putBoolean("realtime_timetable_sync", enabled).apply()
                            },
                            onAuditLog = { action, detail ->
                                val nextPortal = portalSnapshot.withAudit(portalSnapshot.activeRole, action, detail)
                                portalSnapshot = nextPortal
                                scope.launch { portalAccessStore.save(currentUserId, nextPortal) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("kka_studio") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        KkaStudioScreen(
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onSaveToCollection = { doc ->
                                viewModel.importSharedDocument(doc = doc, sourceLabel = "Studio KKA")
                                navigateToTab("koleksi")
                            },
                            onCustomizeInGenerator = { subj, topicStr, phaseStr, notes ->
                                val presetIdx = DeepLearningCatalog.phasePresets.indexOfFirst {
                                    phaseStr.contains(it.phase.substringAfter("Fase ").take(1), ignoreCase = true)
                                }.takeIf { it >= 0 } ?: 4
                                viewModel.updateForm {
                                    it.copy(
                                        selectedPresetIndex = presetIdx,
                                        subject = subj,
                                        topic = topicStr,
                                        localContextNotes = notes
                                    )
                                }
                                navigateToTab("generator")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("seven_habits") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        SevenHabitsJournalScreen(
                            entries = habitEntries,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onAddStudent = { name, nisn, className, dateIso, note ->
                                val newItem = StudentHabitEntry(
                                    id = "hbt_${System.currentTimeMillis()}_${habitEntries.size}",
                                    studentName = name,
                                    nisn = nisn,
                                    className = className,
                                    dateIso = dateIso,
                                    reflectionNote = note
                                )
                                val updated = habitEntries + newItem
                                habitEntries = updated
                                scope.launch { habitsStore.saveEntries(currentUserId, updated) }
                            },
                            onToggleHabit = { entryId, habit ->
                                val updated = habitEntries.map { entry ->
                                    if (entry.id == entryId) {
                                        val nextSet = if (habit in entry.completedHabits) entry.completedHabits - habit
                                        else entry.completedHabits + habit
                                        entry.copy(completedHabits = nextSet)
                                    } else entry
                                }
                                habitEntries = updated
                                scope.launch { habitsStore.saveEntries(currentUserId, updated) }
                            },
                            onDeleteEntry = { entryId ->
                                val updated = habitEntries.filterNot { it.id == entryId }
                                habitEntries = updated
                                scope.launch { habitsStore.saveEntries(currentUserId, updated) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("daily_admin") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        DailyAdminScreen(
                            snapshot = dailyAdminSnapshot,
                            rosterStudents = rosterStudents,
                            attendanceEntries = scheduleSnapshot.attendance,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            currentUserId = currentUserId,
                            dailyAdminStore = dailyAdminStore,
                            onUpdateSnapshot = { next ->
                                val prevIds = dailyAdminSnapshot.journals.map { it.id }.toSet()
                                dailyAdminSnapshot = next
                                scope.launch {
                                    dailyAdminStore.save(currentUserId, next)
                                    val code = schoolOpsSnapshot.linkedSchoolCode
                                    if (code.length >= 8) {
                                        next.journals.filter { it.id !in prevIds }.forEach { jr ->
                                            schoolCloudRepo.publishTeachingJournal(
                                                rawCode = code,
                                                entryId = jr.id,
                                                authorName = activeProfile.teacherName,
                                                dateIso = jr.dateIso,
                                                periodLabel = jr.periodLabel,
                                                className = jr.className,
                                                subject = jr.subject,
                                                topic = jr.topic,
                                                reflectionNote = jr.reflectionNote
                                            )
                                        }
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("cbt_exam") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        CbtExamScreen(
                            snapshot = cbtExamSnapshot,
                            rosterStudents = rosterStudents,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onUpdateSnapshot = { next ->
                                cbtExamSnapshot = next
                                scope.launch { cbtExamStore.save(currentUserId, next) }
                            },
                            onSendScoresToGradebook = { col, subj, cls, scores ->
                                val mutable = gradebookSnapshot.entries.toMutableList()
                                scores.forEach { (name, pair) ->
                                    val (nisn, scoreVal) = pair
                                    val idx = mutable.indexOfFirst { it.studentName.equals(name, ignoreCase = true) }
                                    val base = if (idx >= 0) mutable[idx] else GradebookEntry(
                                        id = "grd_${System.currentTimeMillis()}_${mutable.size}",
                                        studentName = name,
                                        nisn = nisn,
                                        className = cls,
                                        subject = subj
                                    )
                                    val updatedEntry = when (col) {
                                        GradeColumnKey.TP1 -> base.copy(tp1Score = scoreVal)
                                        GradeColumnKey.TP2 -> base.copy(tp2Score = scoreVal)
                                        GradeColumnKey.STS -> base.copy(stsScore = scoreVal)
                                        GradeColumnKey.SAS -> base.copy(sasScore = scoreVal)
                                        GradeColumnKey.TUGAS -> base.copy(tugasScore = scoreVal)
                                        GradeColumnKey.PRAKTIK -> base.copy(praktikScore = scoreVal)
                                        GradeColumnKey.PROYEK -> base.copy(projectScore = scoreVal)
                                        GradeColumnKey.FORMATIF -> base.copy(formativeScore = scoreVal)
                                    }
                                    if (idx >= 0) mutable[idx] = updatedEntry else mutable.add(updatedEntry)
                                }
                                val nextSnap = gradebookSnapshot.copy(subject = subj, className = cls, entries = mutable)
                                gradebookSnapshot = nextSnap
                                scope.launch {
                                    gradebookStore.save(currentUserId, nextSnap)
                                    snackbarHostState.showSnackbar("${scores.size} skor CBT dikirim ke kolom ${col.shortLabel} Buku Nilai Pro.")
                                }
                                navigateToTab("gradebook_kktp")
                            },
                            onOpenExamAnalytics = {
                                examAnalyticsInitialSource = "CBT"
                                navigateToTab("exam_analytics")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("gradebook_kktp") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        val attPct = remember(scheduleSnapshot.attendance) {
                            scheduleSnapshot.attendance
                                .groupBy { it.studentName.trim().lowercase(Locale.ROOT) }
                                .mapValues { (_, list) ->
                                    if (list.isEmpty()) 0.0
                                    else (list.count { it.status == AttendanceStatus.HADIR } * 100.0) / list.size
                                }
                        }
                        val habPct = remember(habitEntries) {
                            habitEntries
                                .groupBy { it.studentName.trim().lowercase(Locale.ROOT) }
                                .mapValues { (_, list) ->
                                    if (list.isEmpty()) 0.0 else list.map { it.completionPercent() }.average()
                                }
                        }
                        GradebookKktpScreen(
                            snapshot = gradebookSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            rosterStudents = rosterStudents,
                            attendancePercentByStudent = attPct,
                            habitsPercentByStudent = habPct,
                            semesterArchives = semesterArchives,
                            onSaveSemesterArchive = { label ->
                                scope.launch {
                                    semesterArchiveStore.saveArchive(currentUserId, label, gradebookSnapshot)
                                    semesterArchives = semesterArchiveStore.listArchives(currentUserId)
                                }
                            },
                            onRestoreSemesterArchive = { restored ->
                                gradebookSnapshot = restored
                                scope.launch { gradebookStore.save(currentUserId, restored) }
                            },
                            onDeleteSemesterArchive = { arcId ->
                                scope.launch {
                                    semesterArchiveStore.deleteArchive(currentUserId, arcId)
                                    semesterArchives = semesterArchiveStore.listArchives(currentUserId)
                                }
                            },
                            onUpdateSnapshot = { next ->
                                gradebookSnapshot = next
                                scope.launch { gradebookStore.save(currentUserId, next) }
                            },
                            onOpenLjkCorrection = { navigateToTab("ljk_correction") },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("ljk_correction") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        LjkCorrectionScreen(
                            snapshot = ljkSnapshot,
                            rosterStudents = rosterStudents,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            kktpThreshold = gradebookSnapshot.kktpThreshold,
                            scannerRepo = ljkScannerRepo,
                            cbtSessions = cbtExamSnapshot.sessions,
                            onOpenExamAnalytics = {
                                examAnalyticsInitialSource = "LJK"
                                navigateToTab("exam_analytics")
                            },
                            onUpdateSnapshot = { next ->
                                ljkSnapshot = next
                                scope.launch { ljkStore.save(currentUserId, next) }
                            },
                            onSyncScoresToGradebook = { col, examTitle, subj, cls, scores ->
                                val mutable = gradebookSnapshot.entries.toMutableList()
                                scores.forEach { (name, pair) ->
                                    val (nisn, scoreVal) = pair
                                    val idx = mutable.indexOfFirst { it.studentName.equals(name, ignoreCase = true) }
                                    val base = if (idx >= 0) mutable[idx] else GradebookEntry(
                                        id = "grd_${System.currentTimeMillis()}_${mutable.size}",
                                        studentName = name,
                                        nisn = nisn,
                                        className = cls,
                                        subject = subj
                                    )
                                    val updatedEntry = when (col) {
                                        GradeColumnKey.TP1 -> base.copy(tp1Score = scoreVal)
                                        GradeColumnKey.TP2 -> base.copy(tp2Score = scoreVal)
                                        GradeColumnKey.STS -> base.copy(stsScore = scoreVal)
                                        GradeColumnKey.SAS -> base.copy(sasScore = scoreVal)
                                        GradeColumnKey.TUGAS -> base.copy(tugasScore = scoreVal)
                                        GradeColumnKey.PRAKTIK -> base.copy(praktikScore = scoreVal)
                                        GradeColumnKey.PROYEK -> base.copy(projectScore = scoreVal)
                                        GradeColumnKey.FORMATIF -> base.copy(formativeScore = scoreVal)
                                    }
                                    if (idx >= 0) mutable[idx] = updatedEntry else mutable.add(updatedEntry)
                                }
                                val nextFormatives = if (col == GradeColumnKey.FORMATIF) {
                                    val newSession = DailyFormativeRecord(
                                        id = "fmt_ljk_${System.currentTimeMillis()}",
                                        title = "LJK: ${examTitle.take(36)}",
                                        dateIso = CalendarDateUtils.todayIso(),
                                        className = cls,
                                        category = FormativeCategory.UH,
                                        note = "Disinkronkan dari Koreksi LJK",
                                        scores = scores.mapValues { it.value.second }
                                    )
                                    listOf(newSession) + gradebookSnapshot.dailyFormatives
                                } else {
                                    gradebookSnapshot.dailyFormatives
                                }
                                val nextSnap = gradebookSnapshot.copy(
                                    subject = subj,
                                    className = cls,
                                    entries = mutable,
                                    dailyFormatives = nextFormatives
                                )
                                gradebookSnapshot = nextSnap
                                scope.launch {
                                    gradebookStore.save(currentUserId, nextSnap)
                                    snackbarHostState.showSnackbar("${scores.size} skor LJK disinkronkan ke ${col.label} Buku Nilai Pro.")
                                }
                                navigateToTab("gradebook_kktp")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("exam_analytics") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        ExamAnalyticsRemedialScreen(
                            ljkSnapshot = ljkSnapshot,
                            cbtSnapshot = cbtExamSnapshot,
                            kktpThreshold = gradebookSnapshot.kktpThreshold,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            initialSource = examAnalyticsInitialSource,
                            onUpdateLjkSnapshot = { next ->
                                ljkSnapshot = next
                                scope.launch { ljkStore.save(currentUserId, next) }
                            },
                            onSyncFinalScoresToGradebook = { col, examTitle, subj, cls, scores ->
                                val mutable = gradebookSnapshot.entries.toMutableList()
                                scores.forEach { (name, pair) ->
                                    val (nisn, scoreVal) = pair
                                    val idx = mutable.indexOfFirst { it.studentName.equals(name, ignoreCase = true) }
                                    val base = if (idx >= 0) mutable[idx] else GradebookEntry(
                                        id = "grd_${System.currentTimeMillis()}_${mutable.size}",
                                        studentName = name,
                                        nisn = nisn,
                                        className = cls,
                                        subject = subj
                                    )
                                    val updatedEntry = when (col) {
                                        GradeColumnKey.TP1 -> base.copy(tp1Score = scoreVal)
                                        GradeColumnKey.TP2 -> base.copy(tp2Score = scoreVal)
                                        GradeColumnKey.STS -> base.copy(stsScore = scoreVal)
                                        GradeColumnKey.SAS -> base.copy(sasScore = scoreVal)
                                        GradeColumnKey.TUGAS -> base.copy(tugasScore = scoreVal)
                                        GradeColumnKey.PRAKTIK -> base.copy(praktikScore = scoreVal)
                                        GradeColumnKey.PROYEK -> base.copy(projectScore = scoreVal)
                                        GradeColumnKey.FORMATIF -> base.copy(formativeScore = scoreVal)
                                    }
                                    if (idx >= 0) mutable[idx] = updatedEntry else mutable.add(updatedEntry)
                                }
                                val nextFormatives = if (col == GradeColumnKey.FORMATIF) {
                                    val newSession = DailyFormativeRecord(
                                        id = "fmt_rem_${System.currentTimeMillis()}",
                                        title = "Akhir Remedial: ${examTitle.take(28)}",
                                        dateIso = CalendarDateUtils.todayIso(),
                                        className = cls,
                                        category = FormativeCategory.UH,
                                        note = "Nilai Akhir Terbaik (MAX) dari Analisis & Remedial",
                                        scores = scores.mapValues { it.value.second }
                                    )
                                    listOf(newSession) + gradebookSnapshot.dailyFormatives
                                } else {
                                    gradebookSnapshot.dailyFormatives
                                }
                                val nextSnap = gradebookSnapshot.copy(
                                    subject = subj,
                                    className = cls,
                                    entries = mutable,
                                    dailyFormatives = nextFormatives
                                )
                                gradebookSnapshot = nextSnap
                                scope.launch {
                                    gradebookStore.save(currentUserId, nextSnap)
                                    snackbarHostState.showSnackbar("${scores.size} nilai akhir terbaik (MAX) disinkronkan ke ${col.label}.")
                                }
                                navigateToTab("gradebook_kktp")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("parent_homeroom") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        ParentAndHomeroomScreen(
                            gradebook = gradebookSnapshot,
                            rosterStudents = rosterStudents,
                            attendanceEntries = scheduleSnapshot.attendance,
                            habitEntries = habitEntries,
                            anecdotes = dailyAdminSnapshot.anecdotes,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("academic_letters") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        AcademicCalendarLettersScreen(
                            effectiveWeeks = effectiveWeeksSnapshot,
                            rosterStudents = rosterStudents,
                            staffList = schoolStaffSnapshot.staffList,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onUpdateEffectiveWeeks = { next ->
                                effectiveWeeksSnapshot = next
                                scope.launch { academicToolsStore.saveEffectiveWeeks(currentUserId, next) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("school_staff_tu") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        SchoolStaffAndTuScreen(
                            snapshot = schoolStaffSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            initialTab = schoolStaffInitialTab,
                            onUpdateSnapshot = { next ->
                                schoolStaffSnapshot = next
                                scope.launch { schoolStaffStore.save(currentUserId, next) }
                            },
                            onApplyMemberToProfile = { member ->
                                val updatedProfile = if (member.role == StaffRole.KEPALA_SEKOLAH) {
                                    activeProfile.copy(
                                        principalName = member.name,
                                        principalNip = member.nipOrNuptk.ifBlank { activeProfile.principalNip }
                                    )
                                } else {
                                    activeProfile.copy(
                                        teacherName = member.name,
                                        nip = member.nipOrNuptk.ifBlank { activeProfile.nip },
                                        defaultSubject = member.subjectOrUnit.ifBlank { activeProfile.defaultSubject }
                                    )
                                }
                                viewModel.saveTeacherProfile(updatedProfile)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (member.role == StaffRole.KEPALA_SEKOLAH)
                                            "Kepala sekolah aktif diperbarui ke ${member.name}."
                                        else "Profil aktif diperbarui ke ${member.name}."
                                    )
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("school_operations") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        SchoolOperationsScreen(
                            snapshot = schoolOpsSnapshot,
                            rosterStudents = rosterStudents,
                            staffList = schoolStaffSnapshot.staffList,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            cloudRepo = schoolCloudRepo,
                            initialTab = schoolOpsInitialTab,
                            onUpdateSnapshot = { next ->
                                schoolOpsSnapshot = next
                                scope.launch { schoolOpsStore.save(currentUserId, next) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("portal_hub") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        PortalAccessHubScreen(
                            snapshot = portalSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            masterStudents = schoolOpsSnapshot.masterStudents,
                            canNavigateBack = true,
                            onEnterRolePortal = { role ->
                                when (role) {
                                    AppPortalRole.ADMIN, AppPortalRole.KEPALA_SEKOLAH -> navigateToTab("governance")
                                    AppPortalRole.TAS -> {
                                        schoolOpsInitialTab = 0
                                        navigateToTab("school_operations")
                                    }
                                    AppPortalRole.GURU -> navigateToTab("beranda")
                                    AppPortalRole.SISWA_ORTU -> navigateToTab("parent_student_portal")
                                }
                            },
                            onEnterParentStudentPortal = { student ->
                                selectedParentStudent = student
                                navigateToTab("parent_student_portal")
                            },
                            onUpdateSnapshot = { next ->
                                portalSnapshot = next
                                scope.launch { portalAccessStore.save(currentUserId, next) }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("governance") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        val activeDocs = (docsState as? UiState.Success)?.data ?: emptyList()
                        val effectiveRole = if (portalSnapshot.activeRole == AppPortalRole.KEPALA_SEKOLAH) {
                            AppPortalRole.KEPALA_SEKOLAH
                        } else AppPortalRole.ADMIN
                        InstitutionalGovernanceScreen(
                            role = effectiveRole,
                            portalSnapshot = portalSnapshot,
                            schoolOps = schoolOpsSnapshot,
                            staffCount = schoolStaffSnapshot.staffList.size,
                            docsCount = activeDocs.size,
                            gradeEntries = gradebookSnapshot.entries,
                            kktpThreshold = gradebookSnapshot.kktpThreshold,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onUpdatePortalSnapshot = { next ->
                                portalSnapshot = next
                                scope.launch { portalAccessStore.save(currentUserId, next) }
                            },
                            onUpdateSchoolOps = { next ->
                                schoolOpsSnapshot = next
                                scope.launch { schoolOpsStore.save(currentUserId, next) }
                            },
                            onOpenSchoolStaffTu = { tab ->
                                schoolStaffInitialTab = tab
                                navigateToTab("school_staff_tu")
                            },
                            onOpenSchoolOperations = { tab ->
                                schoolOpsInitialTab = tab
                                navigateToTab("school_operations")
                            },
                            onOpenSupervision = { showHomeSupervisionDialog = true },
                            onOpenWakaAcademic = { navigateToTab("waka_academic") },
                            onSwitchPortal = { navigateToTab("portal_hub") },
                            attendanceEntries = scheduleSnapshot.attendance,
                            schoolCloudRepo = schoolCloudRepo,
                            wakaEntriesCount = wakaSnapshot.entries.size,
                            wakaJtmTotal = wakaSnapshot.entries.sumOf { it.jpCount },
                            bkCount = proSuiteSnapshot.bkPoints.size,
                            accentTheme = accentTheme,
                            onSelectAccentTheme = onSelectAccentTheme,
                            appLanguage = appLanguage,
                            onSelectAppLanguage = onSelectAppLanguage,
                            staffList = schoolStaffSnapshot.staffList,
                            wakaEntries = wakaSnapshot.entries,
                            onExportYearEndZip = {
                                YearEndZipExporter.exportAndShare(
                                    context = context,
                                    profile = activeProfile,
                                    portalSnapshot = portalSnapshot,
                                    students = schoolOpsSnapshot.masterStudents,
                                    staffList = schoolStaffSnapshot.staffList,
                                    gradeEntries = gradebookSnapshot.entries,
                                    gradeWeights = gradebookSnapshot.weights,
                                    kktpThreshold = gradebookSnapshot.kktpThreshold,
                                    attendanceEntries = scheduleSnapshot.attendance,
                                    financeEntries = schoolOpsSnapshot.financeEntries,
                                    docsCount = activeDocs.size,
                                    fullBackupJson = viewModel.buildBackupJson().first
                                ).onSuccess {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Paket Arsip Akhir Tahun (.zip) berhasil dibuat!")
                                    }
                                }.onFailure { err ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Gagal membuat arsip ZIP: ${err.localizedMessage ?: "error"}")
                                    }
                                }
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("parent_student_portal") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        val student = selectedParentStudent
                        if (student == null) {
                            PortalAccessHubScreen(
                                snapshot = portalSnapshot,
                                profile = activeProfile,
                                schoolLogo = schoolAssets.logo,
                                masterStudents = schoolOpsSnapshot.masterStudents,
                                canNavigateBack = true,
                                onEnterRolePortal = { role ->
                                    when (role) {
                                        AppPortalRole.ADMIN, AppPortalRole.KEPALA_SEKOLAH -> navigateToTab("governance")
                                        AppPortalRole.TAS -> navigateToTab("school_operations")
                                        AppPortalRole.GURU -> navigateToTab("beranda")
                                        AppPortalRole.SISWA_ORTU -> Unit
                                    }
                                },
                                onEnterParentStudentPortal = { picked ->
                                    selectedParentStudent = picked
                                },
                                onUpdateSnapshot = { next ->
                                    portalSnapshot = next
                                    scope.launch { portalAccessStore.save(currentUserId, next) }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        } else {
                            ParentStudentPortalScreen(
                                student = student,
                                gradeEntries = gradebookSnapshot.entries,
                                kktpThreshold = gradebookSnapshot.kktpThreshold,
                                attendanceEntries = scheduleSnapshot.attendance,
                                habitEntries = habitEntries,
                                anecdotes = dailyAdminSnapshot.anecdotes,
                                profile = activeProfile,
                                schoolLogo = schoolAssets.logo,
                                leaveRequests = scheduleSnapshot.leaveRequests,
                                announcements = portalSnapshot.announcements,
                                onSubmitLeaveRequest = { req ->
                                    val next = scheduleSnapshot.copy(
                                        leaveRequests = listOf(req) + scheduleSnapshot.leaveRequests
                                    )
                                    scheduleSnapshot = next
                                    scope.launch {
                                        scheduleStore.save(currentUserId, next)
                                        if (schoolOpsSnapshot.linkedSchoolCode.isNotBlank()) {
                                            schoolCloudRepo.submitLeaveRequest(
                                                rawCode = schoolOpsSnapshot.linkedSchoolCode,
                                                reqId = req.id,
                                                studentName = req.studentName,
                                                nis = req.nis.ifBlank { req.nisn },
                                                className = req.className,
                                                dateIso = req.dateIso,
                                                requestType = req.type.name,
                                                reason = req.reason
                                            )
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable("classroom_toolkit") {
                        val activeProfile = (profileState as? UiState.Success)?.data ?: TeacherProfile.sampleDefault(currentUserId)
                        ClassroomToolkitScreen(
                            rosterStudents = rosterStudents,
                            gradebook = gradebookSnapshot,
                            profile = activeProfile,
                            schoolLogo = schoolAssets.logo,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable("progress_analytics") {
                        ProgressAnalyticsScreen(
                            docsState = docsState,
                            profileState = profileState,
                            activeDrafts = activeDrafts,
                            onBack = { navController.popBackStack() },
                            onNavigateToLessonPlan = { navigateToTab("lesson_plan") },
                            onNavigateToLkpdStudio = {
                                aiStudioViewModel.selectTab(AiStudioTab.LKPD_PRO)
                                navigateToTab("studio_ai")
                            },
                            onNavigateToGenerator = { navigateToTab("generator") },
                            onNavigateToCollection = { navigateToTab("koleksi") }
                        )
                    }

                    composable("studio_ai") {
                        AiStudioHubScreen(
                            selectedTab = studioTab,
                            profileState = profileState,
                            lkpdForm = lkpdForm,
                            lkpdGenState = lkpdGenState,
                            activeLkpd = activeLkpd,
                            lkpdIllustrationState = lkpdIllustrationState,
                            lkpdSavedDocId = lkpdSavedDocId,
                            isSavingLkpd = isSavingLkpd,
                            illustrationForm = illustrationForm,
                            illustrationState = illustrationState,
                            chatRole = chatRole,
                            chatMessages = chatMessages,
                            chatInput = chatInput,
                            isChatStreaming = isChatStreaming,
                            chatError = chatError,
                            isRecordingAudio = isRecordingAudio,
                            recordingAmplitude = recordingAmplitude,
                            recordingSeconds = recordingSeconds,
                            voiceMode = voiceMode,
                            voiceState = voiceState,
                            isDictatingInline = isDictatingInline,
                            onSelectTab = aiStudioViewModel::selectTab,
                            onUpdateLkpdForm = aiStudioViewModel::updateLkpdForm,
                            onSelectLkpdTemplate = aiStudioViewModel::selectLkpdTemplate,
                            onToggleLkpdDimension = aiStudioViewModel::toggleLkpdDimension,
                            onLoadLkpdSkeleton = aiStudioViewModel::loadLkpdSkeleton,
                            onGenerateLkpdComplete = aiStudioViewModel::generateLkpdComplete,
                            onRegenerateLkpdIllustration = aiStudioViewModel::regenerateLkpdIllustrationOnly,
                            onUpdateActiveLkpd = aiStudioViewModel::updateActiveLkpd,
                            onSaveLkpdToCollection = aiStudioViewModel::saveLkpdToCollection,
                            onUpdateIllustrationForm = aiStudioViewModel::updateIllustrationForm,
                            onSetReferenceImageUri = aiStudioViewModel::setReferenceImageFromUri,
                            onClearReferenceImage = aiStudioViewModel::clearReferenceImage,
                            onGenerateIllustration = aiStudioViewModel::generateIllustration,
                            onEditIllustration = aiStudioViewModel::editIllustration,
                            onSendIllustrationToLkpd = aiStudioViewModel::sendGeneratedIllustrationToLkpd,
                            onSelectChatRole = aiStudioViewModel::selectChatRole,
                            onUpdateChatInput = aiStudioViewModel::updateChatInput,
                            onClearChat = aiStudioViewModel::clearChatHistory,
                            onSendChatMessage = aiStudioViewModel::sendChatMessage,
                            onSetVoiceMode = aiStudioViewModel::setVoiceMode,
                            onStartRecording = aiStudioViewModel::startVoiceRecording,
                            onStopAndTranscribe = aiStudioViewModel::stopAndTranscribeVoice,
                            onTranscribePickedAudio = aiStudioViewModel::transcribePickedAudioUri,
                            onApplyTranscriptToChat = aiStudioViewModel::applyTranscriptToChat,
                            onApplyTranscriptToLkpdTopic = aiStudioViewModel::applyTranscriptToLkpdTopic,
                            onApplyTranscriptToIllustration = aiStudioViewModel::applyTranscriptToIllustration
                        )
                    }

                    composable("lesson_plan") {
                        LessonPlanModuleScreen(
                            formState = lessonFormState,
                            genState = lessonGenState,
                            activePlan = activeLessonPlan,
                            profileState = profileState,
                            savedDocId = lessonSavedDocId,
                            isSaving = isSavingLesson,
                            onSelectTemplate = lessonPlanViewModel::selectTemplate,
                            onUpdateForm = lessonPlanViewModel::updateForm,
                            onTogglePrinciple = lessonPlanViewModel::togglePrinciple,
                            onToggleDimension = lessonPlanViewModel::toggleDimension,
                            onResetSkeleton = lessonPlanViewModel::resetToTemplateSkeleton,
                            onGenerateAi = lessonPlanViewModel::generateWithAi,
                            onUpdateTitle = lessonPlanViewModel::updatePlanTitle,
                            onUpdateObjectives = lessonPlanViewModel::updateObjectives,
                            onUpdateActivityPhase = lessonPlanViewModel::updateActivityPhase,
                            onUpdateAssessments = lessonPlanViewModel::updateAssessments,
                            onSaveToCollection = lessonPlanViewModel::savePlanToCollection
                        )
                    }

                    composable("generator") {
                        GeneratorScreen(
                            formState = formState,
                            aiState = aiState,
                            profileState = profileState,
                            onUpdateForm = viewModel::updateForm,
                            onTogglePrinciple = viewModel::togglePrinciple,
                            onToggleDimension = viewModel::toggleDimension,
                            onGenerate = viewModel::generateDocument,
                            onCancel = viewModel::cancelGeneration,
                            onSaveDoc = { viewModel.saveGeneratedDocument() }
                        )
                    }

                    composable("koleksi") {
                        CollectionScreen(
                            docsState = docsState,
                            searchQuery = searchQuery,
                            filterDocType = filterDocType,
                            filterStarredOnly = filterStarredOnly,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onFilterDocTypeChange = viewModel::updateFilterDocType,
                            onToggleStarredFilter = viewModel::toggleFilterStarredOnly,
                            onToggleStarred = viewModel::toggleStarred,
                            onUpdateDoc = viewModel::updateDocument,
                            onDeleteDoc = viewModel::deleteDocument,
                            onNavigateToGenerator = { navigateToTab("generator") },
                            profileState = profileState,
                            onDuplicateDoc = viewModel::duplicateDocument,
                            schoolLogo = schoolAssets.logo,
                            mgmpShareRepository = mgmpShareRepo,
                            onImportMgmpRecord = { record ->
                                viewModel.importSharedDocument(
                                    doc = record.toTeachingDocument(currentUserId),
                                    sourceLabel = record.groupName.ifBlank { record.ownerName }
                                )
                            }
                        )
                    }

                    composable("backup") {
                        BackupAndProfileScreen(
                            userEmail = userEmail,
                            userName = userName,
                            profileState = profileState,
                            docsState = docsState,
                            backupLogsState = backupLogsState,
                            cloudBackupsState = cloudBackupsState,
                            localBackups = localBackups,
                            pendingRestoreBundle = pendingRestoreBundle,
                            isBusyBackup = isBusyBackup,
                            onSaveProfile = viewModel::saveTeacherProfile,
                            onBuildBackupJson = viewModel::buildBackupJson,
                            onLogExportSuccess = viewModel::logExportSuccess,
                            onCreateLocalBackup = viewModel::createLocalBackup,
                            onPreviewLocalRestore = viewModel::previewLocalBackupRestore,
                            onDeleteLocalBackup = viewModel::deleteLocalBackup,
                            onCreateCloudBackup = viewModel::createCloudBackup,
                            onPreviewCloudRestore = viewModel::previewCloudBackupRestore,
                            onDeleteCloudBackup = viewModel::deleteCloudBackup,
                            onParseRestoreJson = viewModel::parseRestoreJson,
                            onConfirmRestore = viewModel::confirmRestore,
                            onDismissRestore = viewModel::dismissRestorePreview,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            },
                            teacherPhoto = teacherPhoto,
                            onPickTeacherPhoto = { uri ->
                                scope.launch {
                                    teacherPhotoStore.savePhotoFromUri(context, currentUserId, uri)
                                        .onSuccess { bmp ->
                                            teacherPhoto = bmp
                                            snackbarHostState.showSnackbar("Foto profil guru diperbarui.")
                                        }
                                        .onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                "Gagal memuat foto: ${err.localizedMessage ?: "format tidak didukung"}"
                                            )
                                        }
                                }
                            },
                            onRemoveTeacherPhoto = {
                                scope.launch {
                                    teacherPhotoStore.deletePhoto(currentUserId)
                                    teacherPhoto = null
                                    snackbarHostState.showSnackbar("Foto profil guru dihapus.")
                                }
                            },
                            schoolAssets = schoolAssets,
                            onPickSchoolLogo = { uri ->
                                scope.launch {
                                    schoolAssetStore.saveFromUri(
                                        context, currentUserId, SchoolAssetStore.AssetKind.SCHOOL_LOGO, uri
                                    ).onSuccess { bmp ->
                                        schoolAssets = schoolAssets.copy(logo = bmp)
                                        snackbarHostState.showSnackbar("Logo sekolah diperbarui.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Gagal memuat logo: ${err.localizedMessage ?: "format tidak didukung"}")
                                    }
                                }
                            },
                            onRemoveSchoolLogo = {
                                scope.launch {
                                    schoolAssetStore.deleteAsset(currentUserId, SchoolAssetStore.AssetKind.SCHOOL_LOGO)
                                    schoolAssets = schoolAssets.copy(logo = null)
                                    snackbarHostState.showSnackbar("Logo sekolah dihapus.")
                                }
                            },
                            onPickTeacherSignature = { uri ->
                                scope.launch {
                                    schoolAssetStore.saveFromUri(
                                        context, currentUserId, SchoolAssetStore.AssetKind.TEACHER_SIGNATURE, uri
                                    ).onSuccess { bmp ->
                                        schoolAssets = schoolAssets.copy(teacherSignature = bmp)
                                        snackbarHostState.showSnackbar("Tanda tangan guru disimpan.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Gagal memuat TTD guru: ${err.localizedMessage ?: "format tidak didukung"}")
                                    }
                                }
                            },
                            onRemoveTeacherSignature = {
                                scope.launch {
                                    schoolAssetStore.deleteAsset(currentUserId, SchoolAssetStore.AssetKind.TEACHER_SIGNATURE)
                                    schoolAssets = schoolAssets.copy(teacherSignature = null)
                                    snackbarHostState.showSnackbar("Tanda tangan guru dihapus.")
                                }
                            },
                            onPickPrincipalSignature = { uri ->
                                scope.launch {
                                    schoolAssetStore.saveFromUri(
                                        context, currentUserId, SchoolAssetStore.AssetKind.PRINCIPAL_SIGNATURE, uri
                                    ).onSuccess { bmp ->
                                        schoolAssets = schoolAssets.copy(principalSignature = bmp)
                                        snackbarHostState.showSnackbar("Tanda tangan kepala sekolah disimpan.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Gagal memuat TTD kepsek: ${err.localizedMessage ?: "format tidak didukung"}")
                                    }
                                }
                            },
                            onRemovePrincipalSignature = {
                                scope.launch {
                                    schoolAssetStore.deleteAsset(currentUserId, SchoolAssetStore.AssetKind.PRINCIPAL_SIGNATURE)
                                    schoolAssets = schoolAssets.copy(principalSignature = null)
                                    snackbarHostState.showSnackbar("Tanda tangan kepala sekolah dihapus.")
                                }
                            },
                            onSelectHeaderTemplate = { tpl ->
                                SchoolAssetStore.saveHeaderTemplate(context, currentUserId, tpl)
                                schoolAssets = schoolAssets.copy(headerTemplate = tpl)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Template kop surat: ${tpl.label}")
                                }
                            },
                            isSyncingWorkspace = isSyncingWorkspace,
                            lastWorkspaceSyncLabel = lastWorkspaceSyncLabel,
                            onPushWorkspaceSync = {
                                scope.launch {
                                    isSyncingWorkspace = true
                                    workspaceSyncRepo.pushWorkspace(
                                        userId = currentUserId,
                                        schoolAssets = schoolAssets,
                                        agendaItems = agendaItems,
                                        habitEntries = habitEntries,
                                        gradebook = gradebookSnapshot
                                    ).onSuccess {
                                        val stamp = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID")).format(Date())
                                        lastWorkspaceSyncLabel = stamp
                                        snackbarHostState.showSnackbar("Aset sekolah, agenda, jurnal 7 kebiasaan & nilai berhasil diunggah ke Cloud.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Gagal unggah cloud: ${err.localizedMessage ?: "jaringan tidak tersedia"}")
                                    }
                                    isSyncingWorkspace = false
                                }
                            },
                            onPullWorkspaceSync = {
                                scope.launch {
                                    isSyncingWorkspace = true
                                    workspaceSyncRepo.pullWorkspace(context, currentUserId)
                                        .onSuccess { synced ->
                                            if (synced == null) {
                                                snackbarHostState.showSnackbar("Belum ada data sinkronisasi cloud pada akun ini.")
                                            } else {
                                                schoolAssets = SchoolPrintAssets(
                                                    logo = synced.logo,
                                                    teacherSignature = synced.teacherSignature,
                                                    principalSignature = synced.principalSignature,
                                                    headerTemplate = synced.headerTemplate
                                                )
                                                agendaItems = synced.agendaItems
                                                habitEntries = synced.habitEntries
                                                gradebookSnapshot = synced.gradebook
                                                agendaStore.saveItems(currentUserId, synced.agendaItems)
                                                habitsStore.saveEntries(currentUserId, synced.habitEntries)
                                                gradebookStore.save(currentUserId, synced.gradebook)
                                                val stamp = synced.updatedAtMillis?.let {
                                                    SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID")).format(Date(it))
                                                } ?: "Baru saja"
                                                lastWorkspaceSyncLabel = stamp
                                                snackbarHostState.showSnackbar("Data multi-perangkat berhasil ditarik dari Cloud.")
                                            }
                                        }
                                        .onFailure { err ->
                                            snackbarHostState.showSnackbar("Gagal tarik cloud: ${err.localizedMessage ?: "jaringan tidak tersedia"}")
                                        }
                                    isSyncingWorkspace = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
