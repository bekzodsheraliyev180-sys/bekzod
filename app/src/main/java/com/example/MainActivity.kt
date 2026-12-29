package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ProjectRepository
import com.example.data.performSignOut
import com.example.export.HtmlExportEngine
import com.example.model.ShareCodeGenerator
import com.example.ui.components.ShareProjectSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.OyinMakerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val ROUTE_HOME = "home"
private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_PROJECTS = "projects"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_PLAYER = "player"

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopDestination(
        route = ROUTE_HOME,
        label = "Yaratish",
        selectedIcon = Icons.Filled.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline
    ),
    TopDestination(
        route = ROUTE_EXPLORE,
        label = "Kashf etish",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    TopDestination(
        route = ROUTE_PROJECTS,
        label = "Loyihalarim",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.FolderOpen
    )
)

class MainActivity : ComponentActivity() {
    private var incomingShareCode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingShareCode.value = extractShareCode(intent)

        setContent {
            OyinMakerTheme {
                AppRoot(
                    deepLinkCode = incomingShareCode.value,
                    onConsumeDeepLink = { incomingShareCode.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractShareCode(intent)?.let { incomingShareCode.value = it }
    }

    private fun extractShareCode(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme == "oyinmaker" && uri.host == "open") {
            val raw = uri.getQueryParameter("code") ?: return null
            val normalized = ShareCodeGenerator.normalize(raw)
            return normalized.takeIf { ShareCodeGenerator.isValid(it) }
        }
        return null
    }
}

@Composable
private fun AppRoot(
    deepLinkCode: String?,
    onConsumeDeepLink: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedShell(
                userId = uid,
                userName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty(),
                deepLinkCode = deepLinkCode,
                onConsumeDeepLink = onConsumeDeepLink
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    userId: String,
    userName: String,
    userEmail: String,
    deepLinkCode: String?,
    onConsumeDeepLink: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(context) { ProjectRepository(context) }

    val vm: MainViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = repository,
                    currentUserId = userId,
                    currentUserName = userName
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val showChrome = currentRoute in TOP_DESTINATIONS.map { it.route }

    val myProjectsState by vm.myProjectsState.collectAsStateWithLifecycle()
    val publicProjectsState by vm.publicProjectsState.collectAsStateWithLifecycle()
    val editorDraft by vm.editorDraft.collectAsStateWithLifecycle()
    val activePlayerProject by vm.activePlayerProject.collectAsStateWithLifecycle()
    val isSaving by vm.isSaving.collectAsStateWithLifecycle()
    val isLookingUpCode by vm.isLookingUpCode.collectAsStateWithLifecycle()
    val shareSheetProject by vm.shareSheetProject.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.consumeSnackbar()
    }

    LaunchedEffect(deepLinkCode) {
        val code = deepLinkCode ?: return@LaunchedEffect
        onConsumeDeepLink()
        vm.openProjectByCode(code) {
            navController.navigate(ROUTE_PLAYER)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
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
                if (showChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TOP_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_HOME) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            HomeScreen(
                                userName = userName,
                                myProjectsState = myProjectsState,
                                isLookingUpCode = isLookingUpCode,
                                onCreateQuiz = {
                                    vm.startNewQuiz()
                                    navController.navigate(ROUTE_STUDIO)
                                },
                                onCreateShop = {
                                    vm.startNewShop()
                                    navController.navigate(ROUTE_STUDIO)
                                },
                                onLookupCode = { code ->
                                    vm.openProjectByCode(code) {
                                        navController.navigate(ROUTE_PLAYER)
                                    }
                                },
                                onOpenProject = { project ->
                                    vm.openPlayer(project)
                                    navController.navigate(ROUTE_PLAYER)
                                },
                                onEditProject = { project ->
                                    vm.openEditorForProject(project)
                                    navController.navigate(ROUTE_STUDIO)
                                },
                                onShareProject = { vm.openShareSheet(it) },
                                onSeeAllMyProjects = {
                                    navController.navigate(ROUTE_PROJECTS) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }

                    composable(ROUTE_EXPLORE) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            ExploreScreen(
                                publicProjectsState = publicProjectsState,
                                onOpenProject = { project ->
                                    vm.openPlayer(project)
                                    navController.navigate(ROUTE_PLAYER)
                                },
                                onShareProject = { vm.openShareSheet(it) }
                            )
                        }
                    }

                    composable(ROUTE_PROJECTS) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            MyProjectsScreen(
                                userName = userName,
                                userEmail = userEmail,
                                myProjectsState = myProjectsState,
                                onCreateQuiz = {
                                    vm.startNewQuiz()
                                    navController.navigate(ROUTE_STUDIO)
                                },
                                onOpenProject = { project ->
                                    vm.openPlayer(project)
                                    navController.navigate(ROUTE_PLAYER)
                                },
                                onEditProject = { project ->
                                    vm.openEditorForProject(project)
                                    navController.navigate(ROUTE_STUDIO)
                                },
                                onShareProject = { vm.openShareSheet(it) },
                                onDeleteProject = { vm.deleteProject(it) },
                                onSignOut = {
                                    performSignOut(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }

                    composable(ROUTE_STUDIO) {
                        val draft = editorDraft
                        if (draft != null) {
                            StudioEditorScreen(
                                draft = draft,
                                isSaving = isSaving,
                                onBack = { navController.popBackStack() },
                                onPublish = { vm.publishCurrentDraft { } },
                                onTitleChange = vm::setDraftTitle,
                                onDescriptionChange = vm::setDraftDescription,
                                onThemeChange = vm::setDraftTheme,
                                onEmojiChange = vm::setDraftEmoji,
                                onCoverImageChange = vm::setDraftCoverImage,
                                onPublicChange = vm::setDraftPublic,
                                onQuizTimerChange = vm::setQuizTimer,
                                onQuizShuffleChange = vm::setQuizShuffle,
                                onQuizPointsChange = vm::setQuizPoints,
                                onAddQuizQuestion = vm::addQuizQuestion,
                                onUpdateQuizQuestion = vm::updateQuizQuestion,
                                onRemoveQuizQuestion = vm::removeQuizQuestion,
                                onShopCurrencyChange = vm::setShopCurrency,
                                onShopContactChange = vm::setShopContact,
                                onShopButtonLabelChange = vm::setShopButtonLabel,
                                onAddShopProduct = vm::addShopProduct,
                                onUpdateShopProduct = vm::updateShopProduct,
                                onRemoveShopProduct = vm::removeShopProduct,
                                onShowMessage = vm::showMessage
                            )
                        }
                    }

                    composable(ROUTE_PLAYER) {
                        val project = activePlayerProject
                        if (project != null) {
                            PlayerScreen(
                                project = project,
                                onBack = { navController.popBackStack() },
                                onShare = { vm.openShareSheet(project) },
                                onShowMessage = vm::showMessage
                            )
                        }
                    }
                }
            }
        }
    }

    shareSheetProject?.let { project ->
        ShareProjectSheet(
            project = project,
            onDismiss = { vm.closeShareSheet() },
            onCopyCode = {
                HtmlExportEngine.copyShareCode(context, project.shareCode)
                vm.showMessage("Kod nusxalandi: ${project.shareCode}")
            },
            onShareLink = {
                HtmlExportEngine.shareLinkText(context, project)
            },
            onExportHtml = {
                HtmlExportEngine.exportAndShareHtml(context, project).onFailure {
                    vm.showMessage("HTML faylni yaratishda xatolik yuz berdi.")
                }
            }
        )
    }
}
