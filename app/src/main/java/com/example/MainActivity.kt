package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppTranslations
import com.example.core.LanguageRegistry
import com.example.core.configureAppCheck
import com.example.data.FirestoreRepository
import com.example.data.signOut
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryHubScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.theme.EduGeniusTheme
import com.example.ui.viewmodel.EduGeniusViewModel
import com.example.ui.viewmodel.ProfileUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppDestination(val icon: ImageVector) {
    HOME(Icons.Rounded.Home),
    TUTOR(Icons.Rounded.AutoAwesome),
    LIBRARY(Icons.AutoMirrored.Rounded.MenuBook),
    PLANNER(Icons.Rounded.CalendarMonth),
    PROFILE(Icons.Rounded.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            EduGeniusAppRoot()
        }
    }
}

@Composable
private fun EduGeniusAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        EduGeniusTheme(darkTheme = false, isRtl = false) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedEduGeniusShell(uid = uid)
        }
    }
}

@Composable
private fun AuthenticatedEduGeniusShell(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vm: EduGeniusViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                EduGeniusViewModel(
                    currentUserId = uid,
                    firestoreRepo = FirestoreRepository(context.applicationContext)
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val tutorMessages by vm.tutorMessages.collectAsStateWithLifecycle()
    val tutorAiState by vm.tutorAiState.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val flashcards by vm.flashcards.collectAsStateWithLifecycle()
    val isGeneratingCards by vm.isGeneratingCards.collectAsStateWithLifecycle()
    val quizResults by vm.quizResults.collectAsStateWithLifecycle()
    val studyLogs by vm.studyLogs.collectAsStateWithLifecycle()
    val officialNotes by vm.officialNotes.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val studyGuideState by vm.studyGuideState.collectAsStateWithLifecycle()
    val quizGenState by vm.quizGenState.collectAsStateWithLifecycle()
    val reports by vm.reports.collectAsStateWithLifecycle()
    val allStudents by vm.allStudents.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()

    val darkMode = (profileState as? ProfileUiState.Ready)?.profile?.darkMode ?: false
    val appLangCode = (profileState as? ProfileUiState.Ready)?.profile?.appLanguage ?: "en"
    val isRtl = LanguageRegistry.byCode(appLangCode).isRtl
    val strings = remember(appLangCode) { AppTranslations.stringsFor(appLangCode) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg.orEmpty())
            vm.consumeSnackbar()
        }
    }

    var currentDest by remember { mutableStateOf(AppDestination.HOME) }
    var libraryTab by remember { mutableIntStateOf(0) }
    var showAnalytics by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var tutorSubjectHint by remember { mutableStateOf<String?>(null) }
    var autoStartVoice by remember { mutableStateOf(false) }

    EduGeniusTheme(darkTheme = darkMode, isRtl = isRtl) {
        when (val pState = profileState) {
            is ProfileUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is ProfileUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(pState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is ProfileUiState.Ready -> {
                val profile = pState.profile
                if (!profile.onboardingCompleted) {
                    OnboardingScreen(
                        initialProfile = profile,
                        onSaveProgress = { vm.saveProfileUpdates(it) },
                        onComplete = { vm.saveProfileUpdates(it, "Welcome to EduGenius AI, ${it["fullName"]}!") }
                    )
                } else {
                    val navLabels = mapOf(
                        AppDestination.HOME to strings.navHome,
                        AppDestination.TUTOR to strings.navTutor,
                        AppDestination.LIBRARY to strings.navLibrary,
                        AppDestination.PLANNER to strings.navPlanner,
                        AppDestination.PROFILE to strings.navProfile
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail && !showAnalytics && !showAdmin) {
                                    NavigationBar {
                                        AppDestination.entries.forEach { dest ->
                                            NavigationBarItem(
                                                selected = currentDest == dest,
                                                onClick = { currentDest = dest },
                                                icon = { Icon(dest.icon, contentDescription = navLabels[dest]) },
                                                label = { Text(navLabels[dest].orEmpty(), maxLines = 1) }
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                if (useRail && !showAnalytics && !showAdmin) {
                                    NavigationRail {
                                        AppDestination.entries.forEach { dest ->
                                            NavigationRailItem(
                                                selected = currentDest == dest,
                                                onClick = { currentDest = dest },
                                                icon = { Icon(dest.icon, contentDescription = navLabels[dest]) },
                                                label = { Text(navLabels[dest].orEmpty(), maxLines = 1) }
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 900.dp)) {
                                        when {
                                            showAdmin -> AdminDashboardScreen(
                                                isAdmin = vm.isAdmin,
                                                students = allStudents,
                                                notes = officialNotes,
                                                reports = reports,
                                                onPublishNote = vm::adminPublishNote,
                                                onDeleteNote = vm::adminDeleteNote,
                                                onUpdateReportStatus = vm::adminUpdateReportStatus,
                                                onBack = { showAdmin = false }
                                            )
                                            showAnalytics -> AnalyticsScreen(
                                                profile = profile,
                                                studyLogs = studyLogs,
                                                tasks = tasks,
                                                quizResults = quizResults,
                                                flashcards = flashcards,
                                                onLogStudy = vm::logQuickStudyMinutes,
                                                onBack = { showAnalytics = false }
                                            )
                                            currentDest == AppDestination.HOME -> DashboardScreen(
                                                profile = profile,
                                                tasks = tasks,
                                                quizResults = quizResults,
                                                studyLogs = studyLogs,
                                                notes = officialNotes,
                                                bookmarks = bookmarks,
                                                onChangeLanguage = vm::setAppLanguage,
                                                onToggleDarkMode = vm::toggleDarkMode,
                                                onOpenTutor = { subj, startVoice ->
                                                    tutorSubjectHint = subj
                                                    autoStartVoice = startVoice
                                                    currentDest = AppDestination.TUTOR
                                                },
                                                onOpenLibrary = { tab ->
                                                    libraryTab = tab
                                                    currentDest = AppDestination.LIBRARY
                                                },
                                                onOpenPlanner = { currentDest = AppDestination.PLANNER },
                                                onOpenAnalytics = { showAnalytics = true },
                                                onToggleTask = vm::toggleTaskComplete
                                            )
                                            currentDest == AppDestination.TUTOR -> AiTutorScreen(
                                                profile = profile,
                                                messages = tutorMessages,
                                                aiState = tutorAiState,
                                                initialSubject = tutorSubjectHint,
                                                autoStartVoice = autoStartVoice,
                                                onAutoStartVoiceConsumed = { autoStartVoice = false },
                                                onSendMessage = vm::askTutor,
                                                onChangeTutorLanguage = vm::setTutorLanguage,
                                                onClearHistory = vm::clearChatHistory,
                                                onDismissError = vm::dismissTutorError,
                                                onReportMessage = { id, reason -> vm.submitReport("AI Tutor", id, reason) }
                                            )
                                            currentDest == AppDestination.LIBRARY -> LibraryHubScreen(
                                                selectedTab = libraryTab,
                                                onSelectTab = { libraryTab = it },
                                                profile = profile,
                                                notes = officialNotes,
                                                bookmarks = bookmarks,
                                                studyGuideState = studyGuideState,
                                                quizGenState = quizGenState,
                                                quizResults = quizResults,
                                                flashcards = flashcards,
                                                isGeneratingCards = isGeneratingCards,
                                                onToggleBookmark = vm::toggleBookmark,
                                                onMarkNoteViewed = vm::markNoteViewed,
                                                onGenerateStudyGuide = vm::generateStudyGuide,
                                                onClearStudyGuide = vm::clearStudyGuide,
                                                onGenerateQuiz = vm::generateQuiz,
                                                onResetQuiz = vm::resetQuiz,
                                                onRecordQuizResult = vm::recordQuizResult,
                                                onAddFlashcard = vm::addFlashcard,
                                                onGenerateAiFlashcards = vm::generateAiFlashcards,
                                                onToggleCardMastered = vm::toggleFlashcardMastered,
                                                onDeleteFlashcard = vm::deleteFlashcard,
                                                onReport = vm::submitReport
                                            )
                                            currentDest == AppDestination.PLANNER -> PlannerScreen(
                                                profile = profile,
                                                tasks = tasks,
                                                onAddTask = vm::addTask,
                                                onToggleComplete = vm::toggleTaskComplete,
                                                onDeleteTask = vm::deleteTask
                                            )
                                            currentDest == AppDestination.PROFILE -> ProfileSettingsScreen(
                                                profile = profile,
                                                isAdmin = vm.isAdmin,
                                                onUpdateProfile = vm::saveProfileUpdates,
                                                onOpenAnalytics = { showAnalytics = true },
                                                onOpenAdmin = { showAdmin = true },
                                                onReportIssue = { reason -> vm.submitReport("Other", null, reason) },
                                                onLogout = {
                                                    signOut(credentialManager, scope)
                                                }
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
}
