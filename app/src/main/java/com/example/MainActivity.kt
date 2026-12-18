package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiAutoResponder
import com.example.data.ChatRepository
import com.example.data.authStateFlow
import com.example.data.signOut
import com.example.firebase.configureAppCheck
import com.example.model.UiState
import com.example.ui.MainViewModel
import com.example.ui.components.TelegramNeonDrawerContent
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ProfileOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOutline
import com.example.ui.theme.NeonSurface
import com.example.ui.theme.NeonSurfaceElevated
import com.example.ui.theme.UzbGramTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_CHATS = "chats"
const val ROUTE_CONTACTS = "contacts"
const val ROUTE_SETTINGS = "settings"

private enum class MainTab(val route: String) {
    CHATS(ROUTE_CHATS),
    CONTACTS(ROUTE_CONTACTS),
    SETTINGS(ROUTE_SETTINGS)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            UzbGramTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            UzbGramMainShell(currentUser = user)
        }
    }
}

@Composable
private fun UzbGramMainShell(currentUser: FirebaseUser) {
    val uid = currentUser.uid
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = ChatRepository(db),
                    aiResponder = AiAutoResponder(),
                    currentUserId = uid,
                    firebaseUser = currentUser
                )
            }
        }
    )

    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val blocks by viewModel.activeBlocksState.collectAsStateWithLifecycle()
    val streamingAiMap by viewModel.streamingAiText.collectAsStateWithLifecycle()
    val aiBusyIds by viewModel.aiBusyChatIds.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val prefs = remember(context) {
        context.getSharedPreferences("uzbgram_prefs", Context.MODE_PRIVATE)
    }
    var onboardingDone by remember(uid) {
        mutableStateOf(prefs.getBoolean("onboarding_done_$uid", false))
    }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CHATS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val directory = (directoryState as? UiState.Success)?.data.orEmpty()
    val myProfile = (myProfileState as? UiState.Success)?.data
    val activeChat = chats.firstOrNull { it.id == selectedChatId }
    val activePeer = activeChat?.let { c -> directory.firstOrNull { it.userId == c.peerUid } }

    // Telegram-style post-sign-in profile customization step
    if (!onboardingDone && myProfile != null) {
        ProfileOnboardingScreen(
            profile = myProfile,
            onCompleteSetup = { name, username, bio, badge ->
                viewModel.saveProfileSettings(
                    displayName = name,
                    username = username,
                    bio = bio,
                    badgeType = badge,
                    ghostModeEnabled = myProfile.ghostModeEnabled,
                    aiAutoReplyEnabled = myProfile.aiAutoReplyEnabled,
                    awayModeEnabled = myProfile.awayModeEnabled,
                    aiTone = myProfile.resolvedTone(),
                    aiPersonaPrompt = myProfile.aiPersonaPrompt,
                    discoverable = myProfile.discoverable
                ) {
                    prefs.edit().putBoolean("onboarding_done_$uid", true).apply()
                    onboardingDone = true
                }
            },
            onSkip = {
                prefs.edit().putBoolean("onboarding_done_$uid", true).apply()
                onboardingDone = true
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        if (!isWideScreen && selectedChatId != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                ChatDetailScreen(
                    myUid = uid,
                    chat = activeChat,
                    myProfile = myProfile,
                    peerProfile = activePeer,
                    messagesUiState = messagesState,
                    blocks = blocks,
                    streamingAiText = streamingAiMap[selectedChatId],
                    isAiBusy = selectedChatId in aiBusyIds,
                    onBack = { viewModel.selectChat(null) },
                    onSendMessage = { text -> activeChat?.let { viewModel.sendMessage(it, text) } },
                    onSimulateIncoming = { activeChat?.let { viewModel.simulateDemoIncomingMessage(it) } },
                    onBlockPeer = { activeChat?.let { viewModel.blockChatPeer(it) } },
                    onUnblockPeer = { activeChat?.let { viewModel.unblockChatPeer(it) } },
                    onToggleGhostMode = { enabled -> viewModel.toggleGhostMode(enabled) }
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
            return@BoxWithConstraints
        }

        if (!isWideScreen && currentTab != MainTab.CHATS) {
            BackHandler { currentTab = MainTab.CHATS }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !isWideScreen,
            drawerContent = {
                TelegramNeonDrawerContent(
                    profile = myProfile,
                    selectedRoute = currentTab.route,
                    onNavigateRoute = { route ->
                        currentTab = MainTab.entries.firstOrNull { it.route == route } ?: MainTab.CHATS
                        scope.launch { drawerState.close() }
                    },
                    onOpenAiChat = {
                        scope.launch { drawerState.close() }
                        currentTab = MainTab.CHATS
                        viewModel.selectChat("ai_$uid")
                    },
                    onToggleGhostMode = { viewModel.toggleGhostMode(it) },
                    onToggleAwayAi = { ai, away -> viewModel.toggleAwayAndAi(ai, away) },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isWideScreen) {
                        HorizontalDivider(color = NeonOutline.copy(alpha = 0.35f))
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = NeonSurface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val (labelRes, activeIcon, inactiveIcon) = when (tab) {
                                    MainTab.CHATS -> Triple(
                                        R.string.nav_chats,
                                        Icons.Rounded.ChatBubble,
                                        Icons.Outlined.ChatBubbleOutline
                                    )
                                    MainTab.CONTACTS -> Triple(
                                        R.string.nav_contacts,
                                        Icons.Rounded.Group,
                                        Icons.Outlined.Group
                                    )
                                    MainTab.SETTINGS -> Triple(
                                        R.string.nav_settings,
                                        Icons.Rounded.Settings,
                                        Icons.Outlined.Settings
                                    )
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) activeIcon else inactiveIcon,
                                            contentDescription = stringResource(labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonSurfaceElevated,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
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
                    if (isWideScreen) {
                        NavigationRail(containerColor = NeonSurface) {
                            Spacer(modifier = Modifier.height(12.dp))
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val (labelRes, activeIcon, inactiveIcon) = when (tab) {
                                    MainTab.CHATS -> Triple(
                                        R.string.nav_chats,
                                        Icons.Rounded.ChatBubble,
                                        Icons.Outlined.ChatBubbleOutline
                                    )
                                    MainTab.CONTACTS -> Triple(
                                        R.string.nav_contacts,
                                        Icons.Rounded.Group,
                                        Icons.Outlined.Group
                                    )
                                    MainTab.SETTINGS -> Triple(
                                        R.string.nav_settings,
                                        Icons.Rounded.Settings,
                                        Icons.Outlined.Settings
                                    )
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) activeIcon else inactiveIcon,
                                            contentDescription = stringResource(labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                        VerticalDivider(color = NeonOutline.copy(alpha = 0.35f))
                    }

                    val leftModifier = if (isWideScreen) {
                        Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    } else {
                        Modifier.fillMaxSize()
                    }

                    Box(modifier = leftModifier) {
                        when (currentTab) {
                            MainTab.CHATS -> ChatsListScreen(
                                myUid = uid,
                                profileUiState = myProfileState,
                                chatsUiState = chatsState,
                                directoryUiState = directoryState,
                                aiBusyChatIds = aiBusyIds,
                                showDrawerButton = !isWideScreen,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleGhostMode = { viewModel.toggleGhostMode(it) },
                                onToggleAwayAi = { ai, away -> viewModel.toggleAwayAndAi(ai, away) },
                                onChatClick = { chatId -> viewModel.selectChat(chatId) },
                                onUserSelected = { peer ->
                                    viewModel.startDirectChat(peer) { chatId ->
                                        viewModel.selectChat(chatId)
                                    }
                                },
                                onNewChatClick = { currentTab = MainTab.CONTACTS }
                            )
                            MainTab.CONTACTS -> DiscoverScreen(
                                myUid = uid,
                                directoryUiState = directoryState,
                                showDrawerButton = !isWideScreen,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onUserSelected = { peer ->
                                    viewModel.startDirectChat(peer) { chatId ->
                                        currentTab = MainTab.CHATS
                                        viewModel.selectChat(chatId)
                                    }
                                }
                            )
                            MainTab.SETTINGS -> SettingsScreen(
                                profileUiState = myProfileState,
                                showDrawerButton = !isWideScreen,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onSaveProfile = { name, uname, bio, badge, ghost, aiAuto, away, tone, prompt, disc, onSaved ->
                                    viewModel.saveProfileSettings(
                                        displayName = name,
                                        username = uname,
                                        bio = bio,
                                        badgeType = badge,
                                        ghostModeEnabled = ghost,
                                        aiAutoReplyEnabled = aiAuto,
                                        awayModeEnabled = away,
                                        aiTone = tone,
                                        aiPersonaPrompt = prompt,
                                        discoverable = disc,
                                        onSaved = onSaved
                                    )
                                }
                            )
                        }
                    }

                    if (isWideScreen) {
                        VerticalDivider(color = NeonOutline.copy(alpha = 0.35f))
                        Box(
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                        ) {
                            if (selectedChatId != null) {
                                ChatDetailScreen(
                                    myUid = uid,
                                    chat = activeChat,
                                    myProfile = myProfile,
                                    peerProfile = activePeer,
                                    messagesUiState = messagesState,
                                    blocks = blocks,
                                    streamingAiText = streamingAiMap[selectedChatId],
                                    isAiBusy = selectedChatId in aiBusyIds,
                                    onBack = { viewModel.selectChat(null) },
                                    onSendMessage = { text -> activeChat?.let { viewModel.sendMessage(it, text) } },
                                    onSimulateIncoming = { activeChat?.let { viewModel.simulateDemoIncomingMessage(it) } },
                                    onBlockPeer = { activeChat?.let { viewModel.blockChatPeer(it) } },
                                    onUnblockPeer = { activeChat?.let { viewModel.unblockChatPeer(it) } },
                                    onToggleGhostMode = { enabled -> viewModel.toggleGhostMode(enabled) }
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ai_assistant),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(100.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, NeonCyan.copy(alpha = 0.6f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "Suhbatni tanlang",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Xabar almashish uchun chap ro'yxatdan chatni oching",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
