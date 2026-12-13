package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AuthProfileRepository
import com.example.data.ChatAdminRepository
import com.example.data.FeedSocialRepository
import com.example.model.ThemeModePreference
import com.example.model.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatListScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileOnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsVideoScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuperOwnerDashboardScreen
import com.example.ui.screens.signOutVyro
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.util.ThemePreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val themePrefs = remember { ThemePreferences(context) }
            val themeMode by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeModePreference.DARK)
            val scope = rememberCoroutineScope()
            val darkTheme = when (themeMode) {
                ThemeModePreference.DARK -> true
                ThemeModePreference.LIGHT -> false
                ThemeModePreference.SYSTEM -> isSystemInDarkTheme()
            }

            VyroTheme(darkTheme = darkTheme) {
                VyroAppRoot(
                    currentThemeMode = themeMode,
                    onChangeThemeMode = { mode -> scope.launch { themePrefs.setThemeMode(mode) } }
                )
            }
        }
    }
}

@Composable
fun VyroAppRoot(
    currentThemeMode: ThemeModePreference,
    onChangeThemeMode: (ThemeModePreference) -> Unit
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedVyroShell(
                firebaseUser = user,
                currentThemeMode = currentThemeMode,
                onChangeThemeMode = onChangeThemeMode
            )
        }
    }
}

@Composable
private fun AuthenticatedVyroShell(
    firebaseUser: FirebaseUser,
    currentThemeMode: ThemeModePreference,
    onChangeThemeMode: (ThemeModePreference) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uid = firebaseUser.uid

    val viewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    authRepo = AuthProfileRepository(db),
                    feedRepo = FeedSocialRepository(db),
                    chatAdminRepo = ChatAdminRepository(db),
                    currentUserId = uid
                )
            }
        }
    )

    val profileState by viewModel.currentProfileState.collectAsStateWithLifecycle()
    val ownerConfig by viewModel.ownerConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val doSignOut: () -> Unit = {
        signOutVyro(credentialManager, scope)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VyroNeonPurple)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(state.message, color = VyroCrimson)
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                    Box(modifier = Modifier.padding(padding)) {
                        ProfileOnboardingScreen(
                            email = firebaseUser.email.orEmpty(),
                            defaultDisplayName = firebaseUser.displayName.orEmpty(),
                            ownerConfig = ownerConfig,
                            isBusy = isBusy,
                            onCreateProfile = { username, displayName, bio, avatarUrl ->
                                viewModel.createProfile(username, displayName, bio, avatarUrl, firebaseUser.email.orEmpty())
                            },
                            onClaimSuperOwner = { passcode, bio, avatarUrl ->
                                viewModel.claimSuperOwner(passcode, bio, avatarUrl, firebaseUser.email.orEmpty())
                            },
                            onSignOut = doSignOut
                        )
                    }
                }
            } else {
                VyroMainNavigation(
                    viewModel = viewModel,
                    currentUser = profile,
                    currentThemeMode = currentThemeMode,
                    onChangeThemeMode = onChangeThemeMode,
                    snackbarHostState = snackbarHostState,
                    onSignOut = doSignOut
                )
            }
        }
    }
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun VyroMainNavigation(
    viewModel: MainViewModel,
    currentUser: com.example.model.UserProfile,
    currentThemeMode: ThemeModePreference,
    onChangeThemeMode: (ThemeModePreference) -> Unit,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val privateInfo by viewModel.privateInfo.collectAsStateWithLifecycle()
    val blockedIds = privateInfo?.blockedUserIds.orEmpty()

    val unreadNotifs = notifications.count { !it.read }
    val unreadMessages = notifications.count { !it.read && it.type == "MESSAGE" }

    val topLevelRoutes = setOf("home", "explore", "create", "notifications", "profile")
    val showBottomBar = topLevelRoutes.any { currentRoute == it || currentRoute.startsWith("$it?") }
    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

    val navItems = remember {
        listOf(
            NavTabItem("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
            NavTabItem("explore", "Explore", Icons.Filled.Explore, Icons.Outlined.Explore),
            NavTabItem("create", "Buat", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
            NavTabItem("notifications", "Notifikasi", Icons.Filled.Notifications, Icons.Outlined.Notifications),
            NavTabItem("profile", "Profil", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar && !isWideScreen) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route || currentRoute.startsWith("${item.route}?")
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTab(item.route) },
                            modifier = Modifier.testTag("nav_${item.route}"),
                            icon = {
                                if (item.route == "notifications" && unreadNotifs > 0) {
                                    BadgedBox(badge = { Badge { Text("$unreadNotifs") } }) {
                                        Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                                    }
                                } else {
                                    Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                                }
                            },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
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
            if (showBottomBar && isWideScreen) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route || currentRoute.startsWith("${item.route}?")
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTab(item.route) },
                            icon = {
                                if (item.route == "notifications" && unreadNotifs > 0) {
                                    BadgedBox(badge = { Badge { Text("$unreadNotifs") } }) {
                                        Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                                    }
                                } else {
                                    Icon(if (selected) item.selectedIcon else item.unselectedIcon, contentDescription = item.label)
                                }
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.weight(1f)
            ) {
                composable("home") {
                    HomeFeedScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        blockedIds = blockedIds,
                        unreadMessagesCount = unreadMessages,
                        onOpenReels = { postId -> navController.navigate("reels?postId=${postId.orEmpty()}") },
                        onOpenMessages = { navController.navigate("chats") },
                        onOpenProfile = { uid ->
                            if (uid == currentUser.userId) navigateTab("profile")
                            else navController.navigate("user_profile/$uid")
                        },
                        onOpenExploreTag = { tag -> navController.navigate("explore?tag=$tag") }
                    )
                }

                composable(
                    route = "explore?tag={tag}",
                    arguments = listOf(navArgument("tag") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    ExploreScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        blockedIds = blockedIds,
                        initialTag = entry.arguments?.getString("tag"),
                        onOpenProfile = { uid ->
                            if (uid == currentUser.userId) navigateTab("profile")
                            else navController.navigate("user_profile/$uid")
                        },
                        onOpenReels = { postId -> navController.navigate("reels?postId=${postId.orEmpty()}") }
                    )
                }

                composable(
                    route = "create?mode={mode}",
                    arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "TEXT" })
                ) { entry ->
                    CreatePostScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        initialMode = entry.arguments?.getString("mode") ?: "TEXT",
                        onPostPublished = { navigateTab("home") }
                    )
                }

                composable("notifications") {
                    NotificationsScreen(
                        viewModel = viewModel,
                        onOpenProfile = { uid ->
                            if (uid == currentUser.userId) navigateTab("profile")
                            else navController.navigate("user_profile/$uid")
                        },
                        onOpenChat = { peerUid -> navController.navigate("chat_detail/$peerUid") }
                    )
                }

                composable("profile") {
                    ProfileScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        targetUserId = currentUser.userId,
                        isSecondaryRoute = false,
                        onBack = {},
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenOwnerDashboard = { navController.navigate("owner_dashboard") },
                        onOpenChat = { peerUid -> navController.navigate("chat_detail/$peerUid") },
                        onOpenProfile = { uid -> navController.navigate("user_profile/$uid") },
                        onOpenReels = { postId -> navController.navigate("reels?postId=${postId.orEmpty()}") }
                    )
                }

                composable("user_profile/{userId}") { entry ->
                    val uid = entry.arguments?.getString("userId") ?: currentUser.userId
                    ProfileScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        targetUserId = uid,
                        isSecondaryRoute = true,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenOwnerDashboard = { navController.navigate("owner_dashboard") },
                        onOpenChat = { peerUid -> navController.navigate("chat_detail/$peerUid") },
                        onOpenProfile = { nextUid -> navController.navigate("user_profile/$nextUid") },
                        onOpenReels = { postId -> navController.navigate("reels?postId=${postId.orEmpty()}") }
                    )
                }

                composable(
                    route = "reels?postId={postId}",
                    arguments = listOf(navArgument("postId") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    ReelsVideoScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        initialPostId = entry.arguments?.getString("postId")?.takeIf { it.isNotBlank() },
                        onBack = { navController.popBackStack() },
                        onCreateVideo = { navController.navigate("create?mode=VIDEO") },
                        onOpenProfile = { uid -> navController.navigate("user_profile/$uid") }
                    )
                }

                composable("chats") {
                    ChatListScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        blockedIds = blockedIds,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { peerUid -> navController.navigate("chat_detail/$peerUid") }
                    )
                }

                composable("chat_detail/{peerId}") { entry ->
                    val peerId = entry.arguments?.getString("peerId").orEmpty()
                    ChatDetailScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        peerUserId = peerId,
                        blockedIds = blockedIds,
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { uid -> navController.navigate("user_profile/$uid") }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        currentThemeMode = currentThemeMode,
                        onChangeThemeMode = onChangeThemeMode,
                        onBack = { navController.popBackStack() },
                        onSignOut = onSignOut
                    )
                }

                composable("owner_dashboard") {
                    SuperOwnerDashboardScreen(
                        viewModel = viewModel,
                        currentUser = currentUser,
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { uid -> navController.navigate("user_profile/$uid") }
                    )
                }
            }
        }
    }
}
