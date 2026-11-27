package com.firli.modulku.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.firli.modulku.components.AddEditAssignmentSheet
import com.firli.modulku.components.AddEditCourseSheet
import com.firli.modulku.components.AddEditNoteSheet
import com.firli.modulku.components.AddModuleSheet
import com.firli.modulku.components.DocumentViewerDialog
import com.firli.modulku.components.EditModuleSheet
import com.firli.modulku.components.LoadingStateView
import com.firli.modulku.data.local.AssignmentEntity
import com.firli.modulku.data.local.CourseEntity
import com.firli.modulku.data.local.ModuleEntity
import com.firli.modulku.data.local.NoteEntity
import com.firli.modulku.presentation.ai.AiAssistantScreen
import com.firli.modulku.presentation.auth.ForgotPasswordScreen
import com.firli.modulku.presentation.auth.LoginScreen
import com.firli.modulku.presentation.auth.RegisterScreen
import com.firli.modulku.presentation.dashboard.DashboardScreen
import com.firli.modulku.presentation.modules.ModulesScreen
import com.firli.modulku.presentation.profile.ProfileScreen
import com.firli.modulku.presentation.splash.SplashScreen
import com.firli.modulku.presentation.tasks.TasksAndNotesScreen
import com.firli.modulku.viewmodel.AiAssistantViewModel
import com.firli.modulku.viewmodel.AuthViewModel
import com.firli.modulku.viewmodel.MainViewModel
import com.firli.modulku.viewmodel.SessionState

const val ROUTE_SPLASH = "splash"
const val ROUTE_LOGIN = "login"
const val ROUTE_REGISTER = "register"
const val ROUTE_FORGOT_PASSWORD = "forgot_password"
const val ROUTE_MAIN = "main"

private enum class MainTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    BERANDA(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    MODUL(R.string.nav_modules, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_modules"),
    TUGAS(R.string.nav_tasks, Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_tasks"),
    AI(R.string.nav_ai, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
    PROFIL(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun ModulKuNavGraph(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val formState by authViewModel.formState.collectAsStateWithLifecycle()

    LaunchedEffect(sessionState) {
        when (sessionState) {
            is SessionState.Loading -> Unit
            is SessionState.Unauthenticated -> {
                navController.navigate(ROUTE_LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
            is SessionState.Authenticated -> {
                navController.navigate(ROUTE_MAIN) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_SPLASH
    ) {
        composable(ROUTE_SPLASH) {
            SplashScreen()
        }

        composable(ROUTE_LOGIN) {
            LoginScreen(
                formState = formState,
                isSupabaseConfigured = authViewModel.isSupabaseConfigured,
                onLogin = { email, password -> authViewModel.login(email, password) },
                onNavigateToRegister = { navController.navigate(ROUTE_REGISTER) },
                onNavigateToForgotPassword = { navController.navigate(ROUTE_FORGOT_PASSWORD) },
                onClearMessages = { authViewModel.clearMessages() }
            )
        }

        composable(ROUTE_REGISTER) {
            RegisterScreen(
                formState = formState,
                onRegister = { name, email, pass, uni, major, sem ->
                    authViewModel.register(name, email, pass, uni, major, sem)
                },
                onBack = {
                    authViewModel.clearMessages()
                    navController.popBackStack()
                },
                onClearMessages = { authViewModel.clearMessages() }
            )
        }

        composable(ROUTE_FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                formState = formState,
                onSendReset = { email -> authViewModel.sendPasswordReset(email) },
                onBack = {
                    authViewModel.clearMessages()
                    navController.popBackStack()
                },
                onClearMessages = { authViewModel.clearMessages() }
            )
        }

        composable(ROUTE_MAIN) {
            val authenticated = sessionState as? SessionState.Authenticated
            if (authenticated == null) {
                SplashScreen()
            } else {
                MainAuthenticatedShell(
                    userId = authenticated.session.userId,
                    accessToken = authenticated.session.accessToken,
                    isSupabaseConfigured = authViewModel.isSupabaseConfigured,
                    onLogout = { token -> authViewModel.logout(token) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAuthenticatedShell(
    userId: String,
    accessToken: String,
    isSupabaseConfigured: Boolean,
    onLogout: (String) -> Unit
) {
    val context = LocalContext.current
    val mainViewModel: MainViewModel = viewModel(
        key = "main_$userId",
        factory = MainViewModel.factory(userId)
    )
    val aiViewModel: AiAssistantViewModel = viewModel(
        key = "ai_$userId",
        factory = AiAssistantViewModel.factory(userId)
    )

    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val aiSelectedModule by aiViewModel.selectedModule.collectAsStateWithLifecycle()
    val aiState by aiViewModel.aiState.collectAsStateWithLifecycle()
    val chatHistory by aiViewModel.chatHistory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(MainTab.BERANDA) }

    // Sheet & Dialog states
    var showCourseSheet by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<CourseEntity?>(null) }

    var showAddModuleSheet by remember { mutableStateOf(false) }
    var preselectedCourseForModule by remember { mutableStateOf<CourseEntity?>(null) }
    var editingModule by remember { mutableStateOf<ModuleEntity?>(null) }
    var viewerModule by remember { mutableStateOf<ModuleEntity?>(null) }

    var showNoteSheet by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    var showAssignmentSheet by remember { mutableStateOf(false) }
    var editingAssignment by remember { mutableStateOf<AssignmentEntity?>(null) }

    LaunchedEffect(mainViewModel) {
        mainViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back press on secondary tabs returns smoothly to Beranda
    BackHandler(enabled = currentTab != MainTab.BERANDA && viewerModule == null) {
        currentTab = MainTab.BERANDA
    }

    val openModuleAction: (ModuleEntity) -> Unit = { mod ->
        mainViewModel.markModuleOpened(mod)
        viewerModule = mod
    }

    val askAiAction: (ModuleEntity) -> Unit = { mod ->
        aiViewModel.selectModule(mod)
        viewerModule = null
        currentTab = MainTab.AI
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentTab == MainTab.BERANDA) {
                                stringResource(id = R.string.app_name)
                            } else {
                                stringResource(id = currentTab.titleRes)
                            },
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors()
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            val label = stringResource(id = tab.titleRes)
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag)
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
                if (useNavigationRail) {
                    NavigationRail {
                        MainTab.entries.forEach { tab ->
                            val label = stringResource(id = tab.titleRes)
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (uiState.isLoading) {
                        LoadingStateView()
                    } else {
                        when (currentTab) {
                            MainTab.BERANDA -> DashboardScreen(
                                uiState = uiState,
                                onAddModuleClick = {
                                    preselectedCourseForModule = uiState.courses.firstOrNull()
                                    showAddModuleSheet = true
                                },
                                onOpenModule = openModuleAction,
                                onAskAiModule = askAiAction,
                                onNavigateToModules = { currentTab = MainTab.MODUL },
                                onNavigateToTasks = { currentTab = MainTab.TUGAS },
                                onSyncNow = { mainViewModel.syncNow() }
                            )

                            MainTab.MODUL -> ModulesScreen(
                                uiState = uiState,
                                onSelectSemester = { mainViewModel.selectSemester(it) },
                                onSearchChange = { mainViewModel.setSearchQuery(it) },
                                onToggleBookmarkedFilter = { mainViewModel.toggleBookmarkedFilter() },
                                onToggleOfflineFilter = { mainViewModel.toggleOfflineFilter() },
                                onAddCourse = {
                                    editingCourse = null
                                    showCourseSheet = true
                                },
                                onEditCourse = { course ->
                                    editingCourse = course
                                    showCourseSheet = true
                                },
                                onAddModule = { course ->
                                    preselectedCourseForModule = course ?: uiState.courses.firstOrNull()
                                    showAddModuleSheet = true
                                },
                                onOpenModule = openModuleAction,
                                onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                                onToggleOffline = { mainViewModel.toggleOfflineSaved(it) },
                                onAskAi = askAiAction,
                                onEditModule = { editingModule = it },
                                onDeleteModule = { mainViewModel.deleteModule(it) }
                            )

                            MainTab.TUGAS -> TasksAndNotesScreen(
                                uiState = uiState,
                                onAddAssignment = {
                                    editingAssignment = null
                                    showAssignmentSheet = true
                                },
                                onEditAssignment = {
                                    editingAssignment = it
                                    showAssignmentSheet = true
                                },
                                onCycleAssignmentStatus = { assignment, next ->
                                    mainViewModel.updateAssignmentStatus(assignment, next)
                                },
                                onDeleteAssignment = { mainViewModel.deleteAssignment(it) },
                                onAddNote = {
                                    editingNote = null
                                    showNoteSheet = true
                                },
                                onEditNote = {
                                    editingNote = it
                                    showNoteSheet = true
                                },
                                onDeleteNote = { mainViewModel.deleteNote(it) }
                            )

                            MainTab.AI -> AiAssistantScreen(
                                modules = uiState.modules,
                                selectedModule = aiSelectedModule ?: uiState.lastOpenedModule,
                                aiState = aiState,
                                chatHistory = chatHistory,
                                onSelectModule = { aiViewModel.selectModule(it) },
                                onRunTask = { task, question ->
                                    if (aiSelectedModule == null) {
                                        uiState.lastOpenedModule?.let { aiViewModel.selectModule(it) }
                                    }
                                    aiViewModel.runAiTask(task, question)
                                },
                                onSelectQuizOption = { qIdx, optIdx ->
                                    aiViewModel.selectQuizOption(qIdx, optIdx)
                                },
                                onSubmitQuiz = { aiViewModel.submitQuiz() },
                                onResetQuiz = { aiViewModel.resetQuiz() },
                                onGoToModules = { currentTab = MainTab.MODUL }
                            )

                            MainTab.PROFIL -> ProfileScreen(
                                uiState = uiState,
                                isSupabaseConfigured = isSupabaseConfigured,
                                onUpdateProfile = { name, uni, major, sem ->
                                    mainViewModel.updateProfile(name, uni, major, sem)
                                },
                                onSetThemeMode = { mainViewModel.setThemeMode(it) },
                                onSetNotificationsEnabled = { mainViewModel.setNotificationsEnabled(it) },
                                onClearCache = { mainViewModel.clearCache() },
                                onSyncNow = { mainViewModel.syncNow() },
                                onLogout = { onLogout(accessToken) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCourseSheet) {
        AddEditCourseSheet(
            initialCourse = editingCourse,
            defaultSemester = uiState.selectedSemester ?: (uiState.profile?.currentSemester ?: 1),
            onDismiss = {
                showCourseSheet = false
                editingCourse = null
            },
            onSave = { sem, code, name, lecturer, year ->
                mainViewModel.saveCourse(editingCourse?.id, sem, code, name, lecturer, year)
                showCourseSheet = false
                editingCourse = null
            }
        )
    }

    if (showAddModuleSheet) {
        AddModuleSheet(
            courses = uiState.courses,
            initialCourse = preselectedCourseForModule,
            onDismiss = { showAddModuleSheet = false },
            onImport = { course, title, desc, keywords, uri, saveOffline ->
                mainViewModel.importModule(course, title, desc, keywords, uri, saveOffline)
                showAddModuleSheet = false
            }
        )
    }

    editingModule?.let { target ->
        EditModuleSheet(
            module = target,
            onDismiss = { editingModule = null },
            onSave = { title, desc, keywords ->
                mainViewModel.updateModuleMetadata(target, title, desc, keywords)
                editingModule = null
            }
        )
    }

    if (showNoteSheet) {
        AddEditNoteSheet(
            initialNote = editingNote,
            modules = uiState.modules,
            onDismiss = {
                showNoteSheet = false
                editingNote = null
            },
            onSave = { title, content, linkedMod, imageUri, existingPath ->
                mainViewModel.saveNote(editingNote?.id, title, content, linkedMod, imageUri, existingPath)
                showNoteSheet = false
                editingNote = null
            }
        )
    }

    if (showAssignmentSheet) {
        val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        AddEditAssignmentSheet(
            initialAssignment = editingAssignment,
            courses = uiState.courses,
            onDismiss = {
                showAssignmentSheet = false
                editingAssignment = null
            },
            onSave = { title, courseName, courseId, desc, deadlineMillis, status, reminder ->
                mainViewModel.saveAssignment(
                    assignmentId = editingAssignment?.id,
                    title = title,
                    courseName = courseName,
                    courseId = courseId,
                    description = desc,
                    deadlineMillis = deadlineMillis,
                    status = status,
                    reminderEnabled = reminder,
                    notificationsAllowed = notificationsGranted && uiState.session.notificationsEnabled
                )
                showAssignmentSheet = false
                editingAssignment = null
            }
        )
    }

    viewerModule?.let { mod ->
        DocumentViewerDialog(
            module = mod,
            onDismiss = { viewerModule = null },
            onAskAi = askAiAction
        )
    }
}
