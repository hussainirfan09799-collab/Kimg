package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.ScreenRoute
import com.example.ui.GmbViewModel
import com.example.ui.components.UltronBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuildScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.DeployScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JarvisScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VisionScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.GmbUltronTheme
import com.example.ui.theme.LocalUltronPalette

private data class NavTabItem(
    val route: ScreenRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val isWide = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
            val vm: GmbViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()

            GmbUltronTheme(appTheme = state.settings.appTheme) {
                GmbUltronApp(
                    vm = vm,
                    isWideLayout = isWide
                )
            }
        }
    }
}

@Composable
private fun GmbUltronApp(
    vm: GmbViewModel,
    isWideLayout: Boolean
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val palette = LocalUltronPalette.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                vm.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun navigateTo(route: ScreenRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(vm) {
        vm.navigationEvents.collect { targetRoute ->
            navigateTo(targetRoute)
        }
    }

    val navTabs = listOf(
        NavTabItem(ScreenRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        NavTabItem(ScreenRoute.Chat, "Chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
        NavTabItem(ScreenRoute.Tasks, "Tasks", Icons.Filled.Checklist, Icons.Outlined.Checklist, "nav_tasks"),
        NavTabItem(ScreenRoute.Memory, "Memory", Icons.Filled.Memory, Icons.Outlined.Memory, "nav_memory"),
        NavTabItem(ScreenRoute.Auth, "Account", Icons.Filled.Person, Icons.Outlined.Person, "nav_account")
    )

    UltronBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isWideLayout) {
                    NavigationBar(
                        containerColor = Color(0xF2080E1D),
                        contentColor = palette.text
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.cyan,
                                    selectedTextColor = palette.cyan,
                                    indicatorColor = palette.cyan.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.muted,
                                    unselectedTextColor = palette.muted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (isWideLayout) {
                    NavigationRail(
                        containerColor = Color(0xF2080E1D),
                        contentColor = palette.text
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.cyan,
                                    selectedTextColor = palette.cyan,
                                    indicatorColor = palette.cyan.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.muted,
                                    unselectedTextColor = palette.muted
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ScreenRoute.Home,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<ScreenRoute.Home> {
                        HomeScreen(
                            state = state,
                            isWideLayout = isWideLayout,
                            onNavigate = ::navigateTo
                        )
                    }
                    composable<ScreenRoute.Auth> {
                        AuthScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onSetAuthMode = vm::setAuthMode,
                            onSubmit = vm::submitAuth,
                            onSignOut = vm::signOut
                        )
                    }
                    composable<ScreenRoute.Chat> {
                        ChatScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onInputChanged = vm::updateChatInput,
                            onSend = { vm.askGmb(it) },
                            onClearChat = vm::clearChat,
                            onToggleReadReplies = vm::toggleReadReplies,
                            onStartMicCapture = { vm.startOneTimeVoice("chat") }
                        )
                    }
                    composable<ScreenRoute.Tasks> {
                        TasksScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onAddTask = vm::addTask,
                            onToggleTask = vm::toggleTask,
                            onDeleteTask = vm::deleteTask
                        )
                    }
                    composable<ScreenRoute.Memory> {
                        MemoryScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onSelectCategory = vm::selectMemoryCategory,
                            onAddMemory = vm::addMemory,
                            onDeleteMemory = vm::deleteMemory
                        )
                    }
                    composable<ScreenRoute.Voice> {
                        VoiceScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onToggleWakeWord = vm::toggleWakeWord,
                            onOneTimeSpeak = { vm.startOneTimeVoice("voice") },
                            onTestSonex = vm::testSonexVoice,
                            onSendLastTranscript = { vm.runVoiceCommand(state.lastVoiceTranscript) },
                            onStopMic = vm::stopVoice,
                            onVoiceRateChanged = { rate ->
                                vm.updateSettings({ it.copy(voiceRate = rate) }, null)
                            },
                            onVoicePitchChanged = { pitch ->
                                vm.updateSettings({ it.copy(voicePitch = pitch) }, null)
                            },
                            onDismissExternalLink = vm::clearPendingExternalLink
                        )
                    }
                    composable<ScreenRoute.Vision> {
                        VisionScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onSetVisionActive = vm::setVisionActive,
                            onSendVisionFrame = vm::sendVisionFrame
                        )
                    }
                    composable<ScreenRoute.Build> {
                        BuildScreen(
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onCreateBuildPlan = vm::submitBuildPlan
                        )
                    }
                    composable<ScreenRoute.Connect> {
                        ConnectScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) }
                        )
                    }
                    composable<ScreenRoute.Jarvis> {
                        JarvisScreen(
                            state = state,
                            isWideLayout = isWideLayout,
                            onBackHome = { navigateTo(ScreenRoute.Home) },
                            onSelectTab = vm::selectJarvisTab,
                            onUpdateSettings = vm::updateSettings,
                            onAddSkill = vm::addCustomSkill,
                            onDeleteSkill = vm::deleteCustomSkill,
                            onAddRoutine = vm::addRoutine,
                            onDeleteRoutine = vm::deleteRoutine,
                            onRunShortcut = vm::runShortcutAction,
                            onSelectBrainFolder = vm::selectBrainFolder,
                            onOpenBrainFolder = vm::openSelectedBrainFolder,
                            onSetPermissionStatus = vm::setPermissionCheckStatus,
                            onSetFilesSummary = vm::setSelectedFilesSummary,
                            onRefreshNativePermissions = { vm.refreshNativePermissionStatus(context) }
                        )
                    }
                    composable<ScreenRoute.Deploy> {
                        DeployScreen(
                            state = state,
                            onBackHome = { navigateTo(ScreenRoute.Home) }
                        )
                    }
                }
            }
        }
    }
}
