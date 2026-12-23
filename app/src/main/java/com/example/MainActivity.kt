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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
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
import com.example.data.agenda.LocalAgendaStore
import com.example.data.ai.AiStudioRepository
import com.example.data.ai.CurriculumAiRepository
import com.example.data.ai.LessonPlanAiRepository
import com.example.data.analytics.DraftProgressItem
import com.example.data.backup.LocalBackupStore
import com.example.data.profile.TeacherPhotoStore
import com.example.data.model.AiStudioTab
import com.example.data.model.DocType
import com.example.data.repository.CurriculumRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import com.example.ui.components.AppVersionInfoDialog
import com.example.ui.components.AppVersionTracker
import com.example.ui.screens.AiStudioHubScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupAndProfileScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.GeneratorScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LessonPlanModuleScreen
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.ui.theme.AjarMerdekaTheme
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

            AjarMerdekaTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = toggleTheme
                    )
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
    onToggleTheme: () -> Unit = {}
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
                onToggleTheme = onToggleTheme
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
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val agendaStore = remember(context) { LocalAgendaStore(context.filesDir) }
    var agendaItems by remember(currentUserId) { mutableStateOf<List<CalendarAgendaItem>>(emptyList()) }
    val teacherPhotoStore = remember(context) { TeacherPhotoStore(context.filesDir) }
    var teacherPhoto by remember(currentUserId) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(currentUserId) {
        agendaItems = agendaStore.loadItems(currentUserId)
        teacherPhoto = teacherPhotoStore.loadPhoto(currentUserId)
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
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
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
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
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
                            teacherPhoto = teacherPhoto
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
                            profileState = profileState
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
                            }
                        )
                    }
                }
            }
        }
    }
}
