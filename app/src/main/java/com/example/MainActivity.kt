package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AgamiRepository
import com.example.data.AuthPreferences
import com.example.data.DockTabId
import com.example.data.LocalAgamiRepository
import com.example.ui.AgamiRoutes
import com.example.ui.AgamiViewModel
import com.example.ui.AgamiWorkspaceData
import com.example.ui.FocusMode
import com.example.ui.UiState
import com.example.ui.components.AgamiMeshBackground
import com.example.ui.components.Fab3dButton
import com.example.ui.components.FloatingPillDock
import com.example.ui.components.GlassCard
import com.example.ui.screens.AddNoteScreen
import com.example.ui.screens.AddOccasionScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.EditBudgetScreen
import com.example.ui.screens.EditDockScreen
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.GroceryPricesScreen
import com.example.ui.screens.HomeQuickAddScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.NewTaskScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OccasionsScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AgamiOnSurface
import com.example.ui.theme.AgamiOnSurfaceVariant
import com.example.ui.theme.AgamiPrimary
import com.example.ui.theme.AgamiPrimaryContainer
import com.example.ui.theme.AgamiTheme
import com.example.auth.firebaseAuthSafe

class MainActivity : ComponentActivity() {
    /**
     * Widget deep-link target ("wg_action") with a per-launch sequence number, so re-tapping
     * the same tile on a running app still re-navigates. Refreshed in [onNewIntent].
     */
    private val wgDeepLink = mutableStateOf<Pair<String?, Int>>(null to 0)
    private var wgSeq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        wgSeq++
        wgDeepLink.value = (intent?.getStringExtra("wg_action") to wgSeq)
        setContent {
            val appContext = applicationContext
            val authUser by authStateFlow().collectAsStateWithLifecycle(initialValue = firebaseAuthSafe()?.currentUser)
            var loginSkipped by remember { mutableStateOf(AuthPreferences.isLoginSkipped(appContext)) }
            val user = authUser
            // Deep-link target when the app is opened from a home-screen widget ("wg_action" extra).
            val (pendingWgAction, wgDeepLinkSeq) = wgDeepLink.value

            if (user != null) {
                key(user.uid) {
                    val agamiViewModel: AgamiViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                AgamiViewModel(
                                    userId = user.uid,
                                    initialDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Ayan",
                                    repository = AgamiRepository(appContext)
                                )
                            }
                        }
                    )
                    AgamiWorkspaceShell(
                        viewModel = agamiViewModel,
                        isSignedIn = true,
                        pendingWgAction = pendingWgAction,
                        wgDeepLinkSeq = wgDeepLinkSeq,
                        onSignedOut = {
                            AuthPreferences.setLoginSkipped(appContext, false)
                            loginSkipped = false
                        }
                    )
                }
            } else if (loginSkipped) {
                key("local_guest") {
                    val agamiViewModel: AgamiViewModel = viewModel(
                        key = "local_guest",
                        factory = viewModelFactory {
                            initializer {
                                AgamiViewModel(
                                    userId = "local_guest",
                                    initialDisplayName = "Ayan",
                                    repository = LocalAgamiRepository(appContext)
                                )
                            }
                        }
                    )
                    AgamiWorkspaceShell(
                        viewModel = agamiViewModel,
                        isSignedIn = false,
                        pendingWgAction = pendingWgAction,
                        wgDeepLinkSeq = wgDeepLinkSeq,
                        onSignedOut = {
                            AuthPreferences.setLoginSkipped(appContext, false)
                            loginSkipped = false
                        }
                    )
                }
            } else {
                AgamiTheme {
                    AuthScreen(
                        onSkipLogin = {
                            AuthPreferences.setLoginSkipped(appContext, true)
                            loginSkipped = true
                        },
                        onAuthSuccess = {}
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        wgSeq++
        wgDeepLink.value = (intent.getStringExtra("wg_action") to wgSeq)
    }
}

@Composable
private fun AgamiWorkspaceShell(
    viewModel: AgamiViewModel,
    isSignedIn: Boolean,
    pendingWgAction: String? = null,
    wgDeepLinkSeq: Int = 0,
    onSignedOut: () -> Unit
) {
    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()
    val selectedBudgetIdx by viewModel.selectedBudgetIndex.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val editingNoteId by viewModel.editingNoteId.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showNotesQuickModal by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val liquidGlassEnabled = (workspaceState as? UiState.Success)?.data?.profile?.liquidGlassEnabled ?: true

    AgamiTheme(liquidGlassEnabled = liquidGlassEnabled) {
        AgamiMeshBackground {
            when (val state = workspaceState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(modifier = Modifier.padding(24.dp)) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = AgamiPrimaryContainer)
                                Text(
                                    text = "Syncing your Agami workspace...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AgamiOnSurface
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val credentialManager = remember(context) { CredentialManager.create(context) }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(modifier = Modifier.padding(24.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Workspace Sync Issue",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = AgamiOnSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AgamiOnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { signOut(credentialManager, scope) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AgamiPrimary)
                                ) {
                                    Text("Switch Google Account")
                                }
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    AgamiNavHost(
                        data = state.data,
                        viewModel = viewModel,
                        isSignedIn = isSignedIn,
                        pendingWgAction = pendingWgAction,
                        wgDeepLinkSeq = wgDeepLinkSeq,
                        onSignedOut = onSignedOut,
                        focusTimer = focusTimer,
                        selectedBudgetIdx = selectedBudgetIdx,
                        editingNoteId = editingNoteId,
                        showNotesQuickModal = showNotesQuickModal,
                        onShowNotesQuickModalChange = { showNotesQuickModal = it },
                        snackbarHostState = snackbarHostState
                    )
                }
            }
        }
    }
}

@Composable
private fun AgamiNavHost(
    data: AgamiWorkspaceData,
    viewModel: AgamiViewModel,
    isSignedIn: Boolean,
    pendingWgAction: String? = null,
    wgDeepLinkSeq: Int = 0,
    onSignedOut: () -> Unit,
    focusTimer: com.example.ui.FocusTimerState,
    selectedBudgetIdx: Int,
    editingNoteId: String?,
    showNotesQuickModal: Boolean,
    onShowNotesQuickModalChange: (Boolean) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val triggerGoogleSignIn: () -> Unit = {
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { viewModel.showMessage("Signed in & syncing with Google") },
            onAuthError = { msg -> viewModel.showMessage(msg) },
            scope = scope
        )
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AgamiRoutes.HOME

    val middleTabs = remember(data.profile.dockTabs) {
        val parsed = data.profile.dockTabs.mapNotNull { DockTabId.fromCode(it) }
        if (parsed.isEmpty()) DockTabId.defaultMiddleTabs else parsed
    }

    val dockVisibleRoutes = remember {
        setOf(
            AgamiRoutes.HOME,
            AgamiRoutes.NOTES,
            AgamiRoutes.PLANNER,
            AgamiRoutes.FOCUS,
            AgamiRoutes.BUDGET,
            AgamiRoutes.MORE,
            AgamiRoutes.OCCASIONS,
            AgamiRoutes.ROUTINES,
            AgamiRoutes.GROCERIES,
            AgamiRoutes.CALENDAR
        )
    }

    val fabVisibleRoutes = remember {
        setOf(
            AgamiRoutes.HOME,
            AgamiRoutes.NOTES,
            AgamiRoutes.PLANNER,
            AgamiRoutes.OCCASIONS
        )
    }

    fun navigateTopLevel(route: String) {
        if (route == currentRoute) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Route a home-screen widget tap ("wg_action") to its screen. The seq number means
    // the same tile re-tapped on the running app still re-navigates.
    LaunchedEffect(pendingWgAction, wgDeepLinkSeq) {
        val action = pendingWgAction?.trim()?.lowercase().orEmpty()
        if (action.isEmpty()) return@LaunchedEffect
        val target = when (action) {
            "today" -> AgamiRoutes.HOME
            "tasks", "eisenhower" -> AgamiRoutes.PLANNER
            "focus", "add_focus" -> AgamiRoutes.FOCUS
            "budget" -> AgamiRoutes.BUDGET
            "add_expense" -> AgamiRoutes.EDIT_BUDGET
            "groceries" -> AgamiRoutes.GROCERIES
            "notes" -> AgamiRoutes.NOTES
            "add_note" -> AgamiRoutes.ADD_NOTE
            "add_task" -> AgamiRoutes.NEW_TASK
            "occasions" -> AgamiRoutes.OCCASIONS
            "calendar" -> AgamiRoutes.CALENDAR
            "routines", "habits" -> AgamiRoutes.ROUTINES
            else -> AgamiRoutes.HOME
        }
        if (target in fabVisibleRoutes || target in dockVisibleRoutes) navigateTopLevel(target)
        else navController.navigate(target)
    }

    Scaffold(
        containerColor = Color.Transparent,
        // Screens self-pad the status bar (windowInsetsPadding(statusBars)), so keep the
        // Scaffold content un-insetted to avoid a doubled top gap. Keyboard handling is
        // done at the shell level with Modifier.imePadding() in AgamiWorkspaceShell.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (currentRoute in dockVisibleRoutes) {
                FloatingPillDock(
                    currentRoute = currentRoute,
                    middleTabs = middleTabs,
                    onNavigate = { route -> navigateTopLevel(route) }
                )
            }
        },
        floatingActionButton = {
            if (currentRoute in fabVisibleRoutes) {
                Fab3dButton(
                    contentDescription = when (currentRoute) {
                        AgamiRoutes.NOTES -> "Add note"
                        AgamiRoutes.PLANNER -> "New task"
                        AgamiRoutes.OCCASIONS -> "Add occasion"
                        else -> "Quick add"
                    },
                    onClick = {
                        when (currentRoute) {
                            AgamiRoutes.NOTES -> {
                                viewModel.setEditingNote(null)
                                navController.navigate(AgamiRoutes.ADD_NOTE)
                            }
                            AgamiRoutes.PLANNER -> navController.navigate(AgamiRoutes.NEW_TASK)
                            AgamiRoutes.OCCASIONS -> navController.navigate(AgamiRoutes.ADD_OCCASION)
                            else -> navController.navigate(AgamiRoutes.QUICK_ADD)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(bottom = innerPadding.calculateBottomPadding().coerceAtMost(0.dp))
        ) {
            NavHost(
                navController = navController,
                startDestination = AgamiRoutes.HOME
            ) {
                composable(AgamiRoutes.HOME) {
                    HomeScreen(
                        data = data,
                        onNavigate = { route ->
                            if (route in dockVisibleRoutes) navigateTopLevel(route)
                            else navController.navigate(route)
                        },
                        onToggleTask = { viewModel.toggleTask(it) },
                        onCompleteAllToday = { viewModel.completeAllTodayTasks(data.tasks) },
                        onQuickAddTodayTask = { title ->
                            viewModel.addTask(
                                title = title,
                                quadrant = com.example.data.TaskQuadrant.Q1,
                                dueDateLabel = "Today"
                            )
                        },
                        onLaunchFocusForTask = { taskIdx ->
                            viewModel.launchFocusForTask(taskIdx, minutes = 25)
                            navigateTopLevel(AgamiRoutes.FOCUS)
                        },
                        onToggleRoutine = { viewModel.toggleRoutine(it) }
                    )
                }

                composable(AgamiRoutes.QUICK_ADD) {
                    HomeQuickAddScreen(
                        onNavigate = { route ->
                            navController.popBackStack()
                            navController.navigate(route)
                        },
                        onStart15mFocus = {
                            viewModel.selectFocusMode(FocusMode.FOCUS)
                            viewModel.setFocusPresetMinutes(15)
                            navController.popBackStack()
                            navigateTopLevel(AgamiRoutes.FOCUS)
                        },
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.NOTES) {
                    NotesScreen(
                        notes = data.notes,
                        showQuickModal = showNotesQuickModal,
                        onDismissQuickModal = { onShowNotesQuickModalChange(false) },
                        onOpenQuickModal = { onShowNotesQuickModalChange(true) },
                        onNavigateToEditor = { note ->
                            viewModel.setEditingNote(note?.id)
                            navController.navigate(AgamiRoutes.ADD_NOTE)
                        },
                        onTogglePin = { viewModel.toggleNotePinned(it) },
                        onToggleChecklistItem = { note, idx -> viewModel.toggleChecklistItem(note, idx) },
                        onToggleNotesViewMode = { viewModel.toggleNotesListView(it) },
                        notesListView = data.profile.notesListView,
                        onQuickSaveNote = { title, body, mode, color ->
                            viewModel.saveNote(
                                noteId = null,
                                title = title,
                                body = body,
                                mode = mode,
                                color = color,
                                tag = "",
                                pinned = false,
                                checklistItems = emptyList()
                            ) {
                                onShowNotesQuickModalChange(false)
                            }
                        }
                    )
                }

                composable(AgamiRoutes.ADD_NOTE) {
                    val editingNote = remember(editingNoteId, data.notes) {
                        data.notes.firstOrNull { it.id == editingNoteId }
                    }
                    AddNoteScreen(
                        existingNote = editingNote,
                        onSaveNote = { noteId, title, body, mode, color, tag, pinned, items ->
                            viewModel.saveNote(noteId, title, body, mode, color, tag, pinned, items) {
                                navController.popBackStack()
                            }
                        },
                        onDeleteNote = if (editingNote != null) { id ->
                            viewModel.deleteNote(id)
                            viewModel.setEditingNote(null)
                            navController.popBackStack()
                        } else null,
                        onClose = {
                            viewModel.setEditingNote(null)
                            navController.popBackStack()
                        }
                    )
                }

                composable(AgamiRoutes.PLANNER) {
                    PlannerScreen(
                        tasks = data.tasks,
                        onNavigate = { route ->
                            if (route in dockVisibleRoutes) navigateTopLevel(route)
                            else navController.navigate(route)
                        },
                        onToggleTask = { viewModel.toggleTask(it) },
                        onCycleKanbanStatus = { viewModel.cycleTaskStatus(it) },
                        onQuickAddDoFirst = { title ->
                            viewModel.addTask(
                                title = title,
                                quadrant = com.example.data.TaskQuadrant.Q1,
                                dueDateLabel = "Today"
                            )
                        }
                    )
                }

                composable(AgamiRoutes.NEW_TASK) {
                    NewTaskScreen(
                        onSaveTask = { title, quadrant, due, remind, repeat, noteText ->
                            viewModel.addTask(
                                title = title,
                                quadrant = quadrant,
                                dueDateLabel = due,
                                remindMe = remind,
                                repeatDaily = repeat,
                                noteText = noteText
                            ) {
                                navController.popBackStack()
                            }
                        },
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.FOCUS) {
                    FocusScreen(
                        profile = data.profile,
                        tasks = data.tasks,
                        timerState = focusTimer,
                        onNavigate = { route ->
                            if (route in dockVisibleRoutes) navigateTopLevel(route)
                            else navController.navigate(route)
                        },
                        onSelectMode = { viewModel.selectFocusMode(it) },
                        onSelectPreset = { viewModel.setFocusPresetMinutes(it) },
                        onAdjustMinutes = { viewModel.adjustFocusMinutes(it) },
                        onReset = { viewModel.resetFocusTimer() },
                        onToggleRun = { viewModel.toggleFocusRun(data.profile) },
                        onCycleTag = { viewModel.cycleActivityTag() },
                        onCycleAmbient = { viewModel.cycleAmbientSound() },
                        onCycleTask = { count -> viewModel.cycleLinkedTask(count) },
                        onMarkTaskDone = { task -> viewModel.markFocusTaskDoneAndAdvance(task, data.profile) }
                    )
                }

                composable(AgamiRoutes.BUDGET) {
                    val safeIdx = selectedBudgetIdx.coerceIn(0, (data.budgets.size - 1).coerceAtLeast(0))
                    BudgetScreen(
                        budgets = data.budgets,
                        selectedIndex = safeIdx,
                        onPrevMonth = { viewModel.selectPreviousBudgetMonth() },
                        onNextMonth = { viewModel.selectNextBudgetMonth(data.budgets.size) },
                        onQuickSpend = { budget, amount ->
                            viewModel.logQuickExpense(budget, amount)
                        },
                        onNavigate = { route ->
                            if (route in dockVisibleRoutes) navigateTopLevel(route)
                            else navController.navigate(route)
                        }
                    )
                }

                composable(AgamiRoutes.EDIT_BUDGET) {
                    val safeIdx = selectedBudgetIdx.coerceIn(0, (data.budgets.size - 1).coerceAtLeast(0))
                    val currentBudget = data.budgets.getOrNull(safeIdx)
                    EditBudgetScreen(
                        budget = currentBudget,
                        onQuickLogExpense = { budget, amount, catId ->
                            viewModel.logQuickExpense(budget, amount, catId)
                        },
                        onUpdateBudget = { budget, takeHome, spent, saved, cats ->
                            viewModel.updateBudget(budget, takeHome, spent, saved, cats) {
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.GROCERIES) {
                    GroceryPricesScreen(
                        groceries = data.groceries,
                        onAddGrocery = { name, unit, price, store ->
                            viewModel.addGrocery(name, unit, price, store)
                        },
                        onDeleteGrocery = { viewModel.deleteGrocery(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.OCCASIONS) {
                    OccasionsScreen(
                        occasions = data.occasions,
                        onTogglePrep = { occ, idx -> viewModel.toggleOccasionPrep(occ, idx) },
                        onNavigate = { navController.navigate(it) }
                    )
                }

                composable(AgamiRoutes.ADD_OCCASION) {
                    AddOccasionScreen(
                        onSaveOccasion = { title, cat, dateLabel, daysAway, reminderNote, prepLabels ->
                            viewModel.addOccasion(title, cat, dateLabel, daysAway, reminderNote, prepLabels) {
                                navController.popBackStack()
                            }
                        },
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.ROUTINES) {
                    RoutinesScreen(
                        routines = data.routines,
                        streakDays = data.profile.streakDays,
                        onToggleRoutine = { viewModel.toggleRoutine(it) },
                        onAddRoutine = { title, timeLabel, kind ->
                            viewModel.addRoutine(title, timeLabel, kind)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.CALENDAR) {
                    CalendarScreen(
                        data = data,
                        onToggleTask = { viewModel.toggleTask(it) },
                        onToggleRoutine = { viewModel.toggleRoutine(it) },
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.MORE) {
                    MoreScreen(
                        data = data,
                        isSignedIn = isSignedIn,
                        onSignInWithGoogle = triggerGoogleSignIn,
                        onNavigate = { route ->
                            if (route in dockVisibleRoutes) navigateTopLevel(route)
                            else navController.navigate(route)
                        }
                    )
                }

                composable(AgamiRoutes.EDIT_DOCK) {
                    EditDockScreen(
                        currentMiddleTabs = middleTabs,
                        onSaveDock = { tabs ->
                            viewModel.saveDockTabs(tabs) {
                                navController.popBackStack()
                            }
                        },
                        onShowMessage = { viewModel.showMessage(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AgamiRoutes.SETTINGS) {
                    SettingsScreen(
                        profile = data.profile,
                        isSignedIn = isSignedIn,
                        onSignInWithGoogle = triggerGoogleSignIn,
                        onSignedOut = onSignedOut,
                        onUpdateSettings = { glass, alerts, haptics ->
                            viewModel.updateSettings(data.profile, glass, alerts, haptics)
                        },
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
