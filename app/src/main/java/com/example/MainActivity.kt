package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.AppBranding
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateInfo
import com.example.data.JcbReferenceData
import com.example.data.JcbRepository
import com.example.data.NewsItem
import com.example.data.NewsStatus
import com.example.data.PresidentMessage
import com.example.data.PublicStats
import com.example.data.SiteBannerConfig
import com.example.data.UiState
import com.example.data.formatFirebaseAuthError
import com.example.data.reloadAndCheckEmailVerified
import com.example.data.resendEmailVerification
import com.example.data.signOutUser
import com.example.ui.JcbViewModel
import com.example.ui.components.JcbAnnouncementSlideBar
import com.example.ui.components.JcbAppUpdateBanner
import com.example.ui.components.JcbAppUpdateDialog
import com.example.ui.components.JcbErrorBox
import com.example.ui.components.JcbLoadingBox
import com.example.ui.components.JcbNewsDetailDialog
import com.example.ui.components.LocalJcbBranding
import com.example.notifications.AnnouncementReminderWorker
import com.example.notifications.JcbNotificationHelper
import com.example.notifications.JcbSeenPrefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityHubScreen
import com.example.ui.screens.ContributionsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndCardScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PublicHomeScreen
import com.example.ui.theme.JcbTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

private enum class JcbTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    HUB("hub", R.string.nav_hub, Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    PROJECTS("projects", R.string.nav_projects, Icons.Filled.RocketLaunch, Icons.Outlined.RocketLaunch),
    DUES("dues", R.string.nav_dues, Icons.Filled.Payments, Icons.Outlined.Payments),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    private val pendingOpenNewsIdState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        JcbNotificationHelper.ensureChannel(this)
        AnnouncementReminderWorker.schedulePeriodicReminders(this)
        pendingOpenNewsIdState.value = intent?.getStringExtra(JcbNotificationHelper.EXTRA_OPEN_NEWS_ID)
        setContent {
            JcbTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    JcbAppRoot(
                        pendingOpenNewsId = pendingOpenNewsIdState.value,
                        onConsumePendingNewsId = { pendingOpenNewsIdState.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openNewsId = intent.getStringExtra(JcbNotificationHelper.EXTRA_OPEN_NEWS_ID)
        if (!openNewsId.isNullOrBlank()) {
            pendingOpenNewsIdState.value = openNewsId
        }
    }
}

@Composable
private fun JcbAppRoot(
    pendingOpenNewsId: String? = null,
    onConsumePendingNewsId: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var currentTab by remember { mutableStateOf(JcbTab.HOME) }
    var showAuthOverlay by remember { mutableStateOf(false) }
    var showAboutOverlay by remember { mutableStateOf(false) }
    var isCreatingProfile by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                showAuthOverlay = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val appContext = LocalContext.current
    val appScope = rememberCoroutineScope()
    var hasNotificationPermission by remember {
        mutableStateOf(JcbNotificationHelper.hasNotificationPermission(appContext))
    }
    var seenNewsIds by remember {
        mutableStateOf(JcbSeenPrefs.getSeenNewsIds(appContext))
    }
    var notificationsPaused by remember {
        mutableStateOf(JcbSeenPrefs.getNotificationsPaused(appContext))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || JcbNotificationHelper.hasNotificationPermission(appContext)
    }
    val requestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }
    val markNewsSeen: (String) -> Unit = { newsId ->
        seenNewsIds = JcbSeenPrefs.markNewsSeen(appContext, newsId)
        JcbNotificationHelper.cancelNewsNotification(appContext, newsId)
    }
    val markAllNewsSeen: (List<NewsItem>) -> Unit = { items ->
        val ids = items.mapNotNull { it.id.takeIf(String::isNotBlank) }
        seenNewsIds = JcbSeenPrefs.markAllNewsSeen(appContext, ids)
        ids.forEach { JcbNotificationHelper.cancelNewsNotification(appContext, it) }
    }
    val toggleNotificationsPaused: (Boolean) -> Unit = { paused ->
        JcbSeenPrefs.setNotificationsPaused(appContext, paused)
        notificationsPaused = paused
    }

    var firestoreUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var githubUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var dismissedUpdateCode by remember { mutableStateOf(0L) }
    var activeUpdateDialog by remember { mutableStateOf<AppUpdateInfo?>(null) }

    DisposableEffect(Unit) {
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        val updateReg = db.collection("public_config").document("app_update")
            .addSnapshotListener { snap, _ ->
                firestoreUpdate = if (snap != null && snap.exists()) {
                    snap.toObject(AppUpdateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
        onDispose { updateReg.remove() }
    }

    LaunchedEffect(Unit) {
        githubUpdate = AppUpdateChecker.fetchRemoteUpdate()
    }

    val availableUpdate = remember(firestoreUpdate, githubUpdate) {
        AppUpdateChecker.selectNewestUpdate(
            installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
            firestoreUpdate = firestoreUpdate,
            githubUpdate = githubUpdate
        )
    }

    val triggerManualUpdateCheck: ((String) -> Unit) -> Unit = { onResult ->
        if (!isCheckingUpdate) {
            isCheckingUpdate = true
            appScope.launch {
                val remote = AppUpdateChecker.fetchRemoteUpdate()
                githubUpdate = remote
                val newest = AppUpdateChecker.selectNewestUpdate(
                    installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                    firestoreUpdate = firestoreUpdate,
                    githubUpdate = remote
                )
                isCheckingUpdate = false
                if (newest != null) {
                    dismissedUpdateCode = 0L
                    activeUpdateDialog = newest
                } else {
                    onResult("Votre application (v${BuildConfig.VERSION_NAME}) est déjà à jour.")
                }
            }
        }
    }

    if (user == null) {
        val context = LocalContext.current
        var publicStats by remember { mutableStateOf<PublicStats?>(null) }
        var publicBranding by remember { mutableStateOf<AppBranding?>(null) }
        var publicPresidentMsg by remember { mutableStateOf<PresidentMessage?>(null) }
        var publicHeroBanner by remember { mutableStateOf<SiteBannerConfig?>(null) }
        var publicNews by remember { mutableStateOf<List<com.example.data.NewsItem>>(emptyList()) }
        DisposableEffect(Unit) {
            val databaseId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val statsReg = db.collection("public_stats").document("summary")
                .addSnapshotListener { snap, _ ->
                    publicStats = if (snap != null && snap.exists()) {
                        snap.toObject(PublicStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
            val brandReg = db.collection("public_config").document("branding")
                .addSnapshotListener { snap, _ ->
                    publicBranding = if (snap != null && snap.exists()) {
                        snap.toObject(AppBranding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
            val presReg = db.collection("public_config").document("president_message")
                .addSnapshotListener { snap, _ ->
                    publicPresidentMsg = if (snap != null && snap.exists()) {
                        snap.toObject(PresidentMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
            val heroReg = db.collection("public_config").document("hero_banner")
                .addSnapshotListener { snap, _ ->
                    publicHeroBanner = if (snap != null && snap.exists()) {
                        snap.toObject(SiteBannerConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
            val newsReg = db.collection("news").whereEqualTo("status", "PUBLISHED")
                .addSnapshotListener { snap, _ ->
                    publicNews = snap?.toObjects(com.example.data.NewsItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.sortedWith(compareByDescending<com.example.data.NewsItem> { it.pinned }.thenByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) })
                        .orEmpty()
                }
            onDispose {
                statsReg.remove()
                brandReg.remove()
                presReg.remove()
                heroReg.remove()
                newsReg.remove()
            }
        }
        LaunchedEffect(publicBranding?.logoDataUrl) {
            JcbSeenPrefs.cacheLogoDataUrl(context, publicBranding?.logoDataUrl)
        }
        LaunchedEffect(publicNews, hasNotificationPermission, notificationsPaused) {
            if (!hasNotificationPermission || notificationsPaused || publicNews.isEmpty()) return@LaunchedEffect
            while (true) {
                val now = System.currentTimeMillis()
                publicNews.filter { JcbSeenPrefs.shouldNotifyNewsNow(context, it.id, now) }
                    .take(2)
                    .forEach { item ->
                        val isReminder = JcbSeenPrefs.getLastRemindedAt(context, item.id) > 0L
                        JcbNotificationHelper.showAnnouncementNotification(context, item, isReminder)
                        JcbSeenPrefs.recordNewsReminded(context, item.id, now)
                    }
                delay(60_000L)
            }
        }
        CompositionLocalProvider(LocalJcbBranding provides publicBranding) {
            if (showAuthOverlay) {
                BackHandler { showAuthOverlay = false }
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            showAuthOverlay = false
                        },
                        onRegistrationBusyChange = { isCreatingProfile = it },
                        externalScope = appScope
                    )
                }
            } else if (showAboutOverlay) {
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                    AboutScreen(
                        executiveMembers = emptyList(),
                        canAccessFullPortal = false,
                        onOpenStatutesHub = { showAboutOverlay = false },
                        onBack = { showAboutOverlay = false }
                    )
                }
            } else {
                val publicTabs = listOf(JcbTab.HOME, JcbTab.DUES, JcbTab.PROFILE)
                val safePublicTab = if (currentTab in publicTabs) currentTab else JcbTab.HOME
                val publicSlideItems = publicNews.ifEmpty { JcbReferenceData.PUBLIC_NEWS_PREVIEW }
                var selectedSlideNews by remember { mutableStateOf<NewsItem?>(null) }
                LaunchedEffect(pendingOpenNewsId, publicNews) {
                    val targetId = pendingOpenNewsId
                    if (!targetId.isNullOrBlank()) {
                        val match = publicNews.firstOrNull { it.id == targetId }
                        if (match != null) {
                            markNewsSeen(match.id)
                            selectedSlideNews = match
                            currentTab = JcbTab.HOME
                            onConsumePendingNewsId()
                        }
                    }
                }
                JcbAdaptiveScaffold(
                    visibleTabs = publicTabs,
                    currentTab = safePublicTab,
                    onSelectTab = { currentTab = it },
                    snackbarHostState = remember { SnackbarHostState() },
                    topBar = { isWide ->
                        androidx.compose.foundation.layout.Column {
                            if (isWide) {
                                JcbAnnouncementSlideBar(
                                    items = publicSlideItems,
                                    onSelectNews = {
                                        if (it.id.isNotBlank()) markNewsSeen(it.id)
                                        selectedSlideNews = it
                                    }
                                )
                            }
                            val upd = availableUpdate
                            if (upd != null && (upd.mandatory || dismissedUpdateCode != upd.versionCode)) {
                                JcbAppUpdateBanner(
                                    updateInfo = upd,
                                    onOpenDetails = { activeUpdateDialog = upd },
                                    onDismiss = { dismissedUpdateCode = upd.versionCode }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (safePublicTab) {
                            JcbTab.HOME -> PublicHomeScreen(
                                isSignedIn = false,
                                canAccessFullPortal = false,
                                memberDisplayName = null,
                                memberStatusLabel = null,
                                unreadNotifications = publicNews.count { it.id.isNotBlank() && it.id !in seenNewsIds },
                                newsItems = publicNews,
                                seenNewsIds = seenNewsIds,
                                memberNotifications = emptyList(),
                                readNotifIds = emptySet(),
                                hasNotificationPermission = hasNotificationPermission,
                                notificationsPaused = notificationsPaused,
                                activities = emptyList(),
                                presidentMessage = publicPresidentMsg,
                                heroBanner = publicHeroBanner,
                                liveSectionCount = null,
                                liveProjectCount = null,
                                liveActivityCount = null,
                                liveNewsCount = if (publicNews.isNotEmpty()) publicNews.size else null,
                                publicStats = publicStats,
                                onRequestNotificationPermission = requestNotificationPermission,
                                onToggleNotificationsPaused = toggleNotificationsPaused,
                                onMarkNewsSeen = markNewsSeen,
                                onMarkAllNewsSeen = { markAllNewsSeen(publicNews) },
                                onJoinClick = { showAuthOverlay = true },
                                onOpenAbout = { showAboutOverlay = true },
                                onOpenHub = { currentTab = JcbTab.HOME },
                                onOpenProjects = { currentTab = JcbTab.HOME },
                                onOpenDues = { currentTab = JcbTab.DUES },
                                onOpenProfile = { showAuthOverlay = true }
                            )
                            JcbTab.HUB, JcbTab.PROJECTS -> { /* Restricted until a role is assigned */ }
                            JcbTab.DUES -> ContributionsScreen(
                                isSignedIn = false,
                                isAdmin = false,
                                currentUserId = null,
                                contributions = emptyList(),
                                onSubmitPayment = { _, _, _, _, _ -> showAuthOverlay = true },
                                onConfirmPayment = { _, _ -> },
                                onSignInPrompt = { showAuthOverlay = true }
                            )
                            JcbTab.PROFILE -> AuthScreen(
                                onAuthSuccess = {
                                    currentUser = Firebase.auth.currentUser
                                    currentTab = JcbTab.PROFILE
                                },
                                onRegistrationBusyChange = { isCreatingProfile = it },
                                externalScope = appScope
                            )
                        }
                    }
                }
                selectedSlideNews?.let { item ->
                    JcbNewsDetailDialog(
                        title = item.title,
                        categoryLabel = item.categoryEnum.label,
                        authorName = item.authorName.ifBlank { "Secrétariat Général" },
                        content = item.content.ifBlank { item.summary },
                        imageDataUrl = item.imageDataUrl,
                        isPinned = item.pinned,
                        onDismiss = { selectedSlideNews = null }
                    )
                }
            }
        }
    } else {
        // Key by UID so switching accounts tears down listeners and creates fresh ViewModel
        key(user.uid) {
            AuthenticatedJcbWorkspace(
                currentUserId = user.uid,
                authEmail = user.email,
                authDisplayName = user.displayName,
                isCreatingProfile = isCreatingProfile,
                currentTab = currentTab,
                seenNewsIds = seenNewsIds,
                hasNotificationPermission = hasNotificationPermission,
                notificationsPaused = notificationsPaused,
                pendingOpenNewsId = pendingOpenNewsId,
                onConsumePendingNewsId = onConsumePendingNewsId,
                onRequestNotificationPermission = requestNotificationPermission,
                onToggleNotificationsPaused = toggleNotificationsPaused,
                onMarkNewsSeen = markNewsSeen,
                onMarkAllNewsSeen = markAllNewsSeen,
                availableUpdate = availableUpdate,
                isCheckingUpdate = isCheckingUpdate,
                dismissedUpdateCode = dismissedUpdateCode,
                onDismissUpdateBanner = { dismissedUpdateCode = it },
                onOpenUpdateDialog = { activeUpdateDialog = it },
                onCheckForUpdate = triggerManualUpdateCheck,
                onSelectTab = { currentTab = it },
                onSignedOut = {
                    currentUser = null
                    currentTab = JcbTab.HOME
                }
            )
        }
    }

    activeUpdateDialog?.let { upd ->
        JcbAppUpdateDialog(
            updateInfo = upd,
            onDownloadClick = {
                AppUpdateChecker.openApkDownload(appContext, upd.apkUrl)
                if (!upd.mandatory) activeUpdateDialog = null
            },
            onDismiss = { activeUpdateDialog = null }
        )
    }
}

@Composable
private fun AuthenticatedJcbWorkspace(
    currentUserId: String,
    authEmail: String?,
    authDisplayName: String?,
    isCreatingProfile: Boolean,
    currentTab: JcbTab,
    seenNewsIds: Set<String>,
    hasNotificationPermission: Boolean,
    notificationsPaused: Boolean,
    pendingOpenNewsId: String?,
    onConsumePendingNewsId: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleNotificationsPaused: (Boolean) -> Unit,
    onMarkNewsSeen: (String) -> Unit,
    onMarkAllNewsSeen: (List<NewsItem>) -> Unit,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    dismissedUpdateCode: Long,
    onDismissUpdateBanner: (Long) -> Unit,
    onOpenUpdateDialog: (AppUpdateInfo) -> Unit,
    onCheckForUpdate: ((String) -> Unit) -> Unit,
    onSelectTab: (JcbTab) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isEmailVerified by remember(currentUserId) {
        mutableStateOf(Firebase.auth.currentUser?.isEmailVerified ?: false)
    }

    val vm: JcbViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JcbViewModel(JcbRepository(db), currentUserId)
            }
        }
    )

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isExecutiveBoard by vm.isExecutiveBoard.collectAsStateWithLifecycle()
    val canModerateNews by vm.canModerateNews.collectAsStateWithLifecycle()
    val canAccessConsole by vm.canAccessConsole.collectAsStateWithLifecycle()
    val isCommOfficer by vm.isCommOfficer.collectAsStateWithLifecycle()
    val hasAssignedRole by vm.hasAssignedRole.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()
    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val sectionsState by vm.sections.collectAsStateWithLifecycle()
    val boardState by vm.executiveBoard.collectAsStateWithLifecycle()
    val newsState by vm.news.collectAsStateWithLifecycle()
    val activitiesState by vm.activities.collectAsStateWithLifecycle()
    val contribsState by vm.contributions.collectAsStateWithLifecycle()
    val projectsState by vm.projects.collectAsStateWithLifecycle()
    val docsState by vm.documents.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val readNotifIds by vm.readNotificationIds.collectAsStateWithLifecycle()
    val publicStats by vm.publicStats.collectAsStateWithLifecycle()
    val branding by vm.branding.collectAsStateWithLifecycle()
    val presidentMessage by vm.presidentMessage.collectAsStateWithLifecycle()
    val heroBanner by vm.heroBanner.collectAsStateWithLifecycle()
    val identityBanner by vm.identityBanner.collectAsStateWithLifecycle()
    val projectsBanner by vm.projectsBanner.collectAsStateWithLifecycle()
    val allUsersState by vm.allUsers.collectAsStateWithLifecycle()
    val requestsState by vm.membershipRequests.collectAsStateWithLifecycle()
    val auditState by vm.auditLogs.collectAsStateWithLifecycle()

    var showAdminScreen by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        feedback?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearFeedback()
        }
    }

    val sections = (sectionsState as? UiState.Success)?.data.orEmpty()
    val board = (boardState as? UiState.Success)?.data.orEmpty()
    val news = (newsState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val contribs = (contribsState as? UiState.Success)?.data.orEmpty()
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val docs = (docsState as? UiState.Success)?.data.orEmpty()
    val notifs = (notifsState as? UiState.Success)?.data.orEmpty()
    val allUsers = (allUsersState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditState as? UiState.Success)?.data.orEmpty()

    val profile = (profileState as? UiState.Success)?.data
    val actorName = profile?.fullName?.takeIf { it.isNotBlank() } ?: authDisplayName ?: authEmail ?: "Membre JCB"
    val publishedNews = remember(news) { news.filter { it.statusEnum == NewsStatus.PUBLISHED } }
    val unreadCount = notifs.count { it.id !in readNotifIds } + publishedNews.count { it.id.isNotBlank() && it.id !in seenNewsIds }

    LaunchedEffect(branding?.logoDataUrl) {
        JcbSeenPrefs.cacheLogoDataUrl(context, branding?.logoDataUrl)
    }

    LaunchedEffect(notifs, readNotifIds, hasNotificationPermission, notificationsPaused) {
        if (!hasNotificationPermission || notificationsPaused) return@LaunchedEffect
        notifs.filter { it.id.isNotBlank() && it.id !in readNotifIds && !JcbSeenPrefs.isNotifDispatched(context, it.id) }
            .take(2)
            .forEach { item ->
                JcbNotificationHelper.showMemberNotification(context, item)
                JcbSeenPrefs.markNotifDispatched(context, item.id)
            }
    }

    LaunchedEffect(publishedNews, seenNewsIds, hasNotificationPermission, notificationsPaused) {
        if (!hasNotificationPermission || notificationsPaused || publishedNews.isEmpty()) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            publishedNews.filter { JcbSeenPrefs.shouldNotifyNewsNow(context, it.id, now) }
                .take(2)
                .forEach { item ->
                    val isReminder = JcbSeenPrefs.getLastRemindedAt(context, item.id) > 0L
                    JcbNotificationHelper.showAnnouncementNotification(context, item, isReminder)
                    JcbSeenPrefs.recordNewsReminded(context, item.id, now)
                }
            delay(60_000L)
        }
    }

    CompositionLocalProvider(LocalJcbBranding provides branding) {
        if (showAdminScreen && canAccessConsole) {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                AdminDashboardScreen(
                    actorName = actorName,
                    isSuperAdmin = isAdmin,
                    branding = branding,
                    presidentMessage = presidentMessage,
                    heroBanner = heroBanner,
                    identityBanner = identityBanner,
                    projectsBanner = projectsBanner,
                    users = allUsers,
                    requests = requests,
                    sections = sections,
                    executiveBoard = board,
                    newsItems = news,
                    contributions = contribs,
                    projects = projects,
                    auditLogs = auditLogs,
                    isBusy = isBusy,
                    onPublishNews = { t, s, c, cat, pin, img ->
                        vm.publishNews(t, s, c, cat, actorName, profile?.role ?: if (isAdmin) "SUPER_ADMIN" else "SECRETARY_GENERAL", pin, img, publishImmediately = true)
                    },
                    onUpdateNews = { id, t, s, c, cat, pin, img, removeImg ->
                        vm.updateNews(id, t, s, c, cat, pin, img, removeImg, publishImmediately = true, actorName = actorName, canAudit = canAccessConsole)
                    },
                    onModerateNews = { id, t, st, note, pin ->
                        vm.moderateNews(id, t, st, note, actorName, pin)
                    },
                    onDeleteNews = { id, t -> vm.deleteNews(id, t, actorName) },
                    onReviewRequest = { targetUid, approve, num, role, note ->
                        vm.reviewMembership(targetUid, approve, num, role, note, actorName)
                    },
                    onUpdateMember = { targetUid, status, role, fn, secId ->
                        vm.updateMemberRole(targetUid, status, role, fn, secId, actorName)
                    },
                    onSaveSection = { secId, name, code, commune, desc, leaderName, leaderRole, schedule, count ->
                        vm.saveSection(secId, name, code, commune, desc, leaderName, leaderRole, schedule, count, actorName)
                    },
                    onSaveExecutiveMember = { id, name, pos, comm, mand, bio, order ->
                        vm.saveExecutiveMember(id, name, pos, comm, mand, bio, order, actorName)
                    },
                    onSavePresidentMessage = { title, msg, sig, photo, removePhoto ->
                        vm.updatePresidentMessage(title, msg, sig, photo, removePhoto, actorName)
                    },
                    onSaveSiteBanner = { docId, eyebrow, title, subtitle, photo, removePhoto ->
                        vm.updateSiteBanner(docId, eyebrow, title, subtitle, photo, removePhoto, actorName)
                    },
                    onUpdateBrandingLogo = { logoDataUrl -> vm.updateBrandingLogo(logoDataUrl, actorName) },
                    onResetBrandingLogo = { vm.resetBrandingLogo(actorName) },
                    onUpdateWebPortalUrl = { url -> vm.updateWebPortalUrl(url, actorName) },
                    onSeedReferenceData = { vm.seedReferenceData(actorName) },
                    onBack = { showAdminScreen = false }
                )
            }
            return@CompositionLocalProvider
        }

        if (showAboutScreen) {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                AboutScreen(
                    executiveMembers = board,
                    canAccessFullPortal = hasAssignedRole,
                    onOpenStatutesHub = {
                        showAboutScreen = false
                        if (hasAssignedRole) onSelectTab(JcbTab.HUB)
                    },
                    onBack = { showAboutScreen = false }
                )
            }
            return@CompositionLocalProvider
        }

    val visibleTabs = if (hasAssignedRole) JcbTab.entries else listOf(JcbTab.HOME, JcbTab.DUES, JcbTab.PROFILE)
    val safeTab = if (currentTab in visibleTabs) currentTab else JcbTab.HOME
    val publishedSlideNews = publishedNews
    var selectedSlideNews by remember { mutableStateOf<NewsItem?>(null) }
    LaunchedEffect(pendingOpenNewsId, publishedNews) {
        val targetId = pendingOpenNewsId
        if (!targetId.isNullOrBlank()) {
            val match = publishedNews.firstOrNull { it.id == targetId }
            if (match != null) {
                onMarkNewsSeen(match.id)
                selectedSlideNews = match
                onSelectTab(JcbTab.HOME)
                onConsumePendingNewsId()
            }
        }
    }
    LaunchedEffect(hasAssignedRole, currentTab) {
        if (!hasAssignedRole && (currentTab == JcbTab.HUB || currentTab == JcbTab.PROJECTS)) {
            onSelectTab(JcbTab.HOME)
        }
    }

    JcbAdaptiveScaffold(
        visibleTabs = visibleTabs,
        currentTab = safeTab,
        onSelectTab = onSelectTab,
        snackbarHostState = snackbarHostState,
        topBar = { isWide ->
            androidx.compose.foundation.layout.Column {
                if (isWide) {
                    JcbAnnouncementSlideBar(
                        items = publishedSlideNews,
                        onSelectNews = {
                            if (it.id.isNotBlank()) onMarkNewsSeen(it.id)
                            selectedSlideNews = it
                        }
                    )
                }
                if (availableUpdate != null && (availableUpdate.mandatory || dismissedUpdateCode != availableUpdate.versionCode)) {
                    JcbAppUpdateBanner(
                        updateInfo = availableUpdate,
                        onOpenDetails = { onOpenUpdateDialog(availableUpdate) },
                        onDismiss = { onDismissUpdateBanner(availableUpdate.versionCode) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (val pState = profileState) {
                is UiState.Loading -> JcbLoadingBox("Chargement de votre espace JCB…")
                is UiState.Error -> JcbErrorBox(pState.message)
                is UiState.Success -> {
                    val needsOnboarding = pState.data == null && !isAdmin
                    if (needsOnboarding && isCreatingProfile) {
                        JcbLoadingBox("Création de votre profil membre…")
                    } else if (needsOnboarding && safeTab == JcbTab.PROFILE) {
                        OnboardingScreen(
                            sections = sections,
                            isBusy = isBusy,
                            defaultEmail = authEmail,
                            onSubmit = { nom, prenoms, tel, commune, sectionId, consent ->
                                vm.submitApplication(nom, prenoms, tel, commune, sectionId, consent)
                            }
                        )
                    } else {
                        when (safeTab) {
                            JcbTab.HOME -> PublicHomeScreen(
                                isSignedIn = true,
                                canAccessFullPortal = hasAssignedRole,
                                memberDisplayName = actorName,
                                memberStatusLabel = if (isAdmin) "Admin" else profile?.statusEnum?.label,
                                unreadNotifications = unreadCount,
                                newsItems = news,
                                seenNewsIds = seenNewsIds,
                                memberNotifications = notifs,
                                readNotifIds = readNotifIds,
                                hasNotificationPermission = hasNotificationPermission,
                                notificationsPaused = notificationsPaused,
                                activities = activities,
                                presidentMessage = presidentMessage,
                                heroBanner = heroBanner,
                                liveSectionCount = (sectionsState as? UiState.Success)?.data?.size,
                                liveProjectCount = (projectsState as? UiState.Success)?.data?.size,
                                liveActivityCount = (activitiesState as? UiState.Success)?.data?.size,
                                liveNewsCount = publishedNews.size,
                                publicStats = publicStats,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onToggleNotificationsPaused = onToggleNotificationsPaused,
                                onMarkNewsSeen = onMarkNewsSeen,
                                onMarkAllNewsSeen = { onMarkAllNewsSeen(publishedNews) },
                                onMarkNotificationRead = { vm.markNotificationRead(it) },
                                onJoinClick = { onSelectTab(JcbTab.PROFILE) },
                                onOpenAbout = { showAboutScreen = true },
                                onOpenHub = { if (hasAssignedRole) onSelectTab(JcbTab.HUB) },
                                onOpenProjects = { if (hasAssignedRole) onSelectTab(JcbTab.PROJECTS) },
                                onOpenDues = { onSelectTab(JcbTab.DUES) },
                                onOpenProfile = { onSelectTab(JcbTab.PROFILE) }
                            )
                            JcbTab.HUB -> CommunityHubScreen(
                                isSignedIn = true,
                                currentUserId = currentUserId,
                                isAdmin = isAdmin,
                                canModerateNews = canModerateNews,
                                isCommOfficer = isCommOfficer,
                                memberName = actorName,
                                memberNumber = profile?.memberNumber,
                                newsList = news,
                                activities = activities,
                                sections = sections,
                                documents = docs,
                                executiveBoard = board,
                                onRegisterAttendance = { actId -> vm.registerForActivity(actId, actorName, profile?.memberNumber) },
                                onPublishNews = { t, s, c, cat, pin, img ->
                                    vm.publishNews(
                                        t, s, c, cat, actorName,
                                        profile?.role ?: if (isAdmin) "SUPER_ADMIN" else "MEMBER",
                                        pin, img,
                                        publishImmediately = canModerateNews
                                    )
                                },
                                onUpdateNews = { id, t, s, c, cat, pin, img, removeImg ->
                                    vm.updateNews(
                                        id, t, s, c, cat, pin, img, removeImg,
                                        publishImmediately = canModerateNews,
                                        actorName = actorName,
                                        canAudit = isAdmin
                                    )
                                },
                                onModerateNews = { id, t, st, note, pin ->
                                    vm.moderateNews(id, t, st, note, actorName, pin)
                                },
                                onDeleteNews = { id, t -> vm.deleteNews(id, t, actorName) },
                                onCreateActivity = { t, d, type, date, time, loc, org ->
                                    vm.createActivity(t, d, type, date, time, loc, org, actorName)
                                },
                                onSignInPrompt = { onSelectTab(JcbTab.PROFILE) }
                            )
                            JcbTab.PROJECTS -> ProjectsScreen(
                                isSignedIn = true,
                                isExecutiveBoard = isExecutiveBoard,
                                memberName = actorName,
                                defaultPhone = profile?.telephone.orEmpty(),
                                memberSectionId = profile?.sectionId ?: "sec_bdk_centre",
                                projectsBanner = projectsBanner,
                                projects = projects,
                                observeComments = { id -> vm.observeProjectComments(id) },
                                onCreateProject = { t, phone, d, cat, loc, obj, res, needs, submit ->
                                    vm.createProject(
                                        authorName = actorName,
                                        authorPhone = phone,
                                        sectionId = profile?.sectionId ?: "sec_bdk_centre",
                                        title = t,
                                        description = d,
                                        category = cat,
                                        locality = loc,
                                        objectives = obj,
                                        expectedResults = res,
                                        needs = needs,
                                        submitImmediately = submit
                                    )
                                },
                                onUpdateLifecycle = { proj, st, prog, resp, rep, mDate, mTime, mLoc, mNote ->
                                    vm.updateProjectLifecycle(
                                        project = proj,
                                        newStatus = st,
                                        progressPercent = prog,
                                        responsibleName = resp,
                                        finalReport = rep,
                                        actorName = actorName,
                                        meetingDate = mDate,
                                        meetingTime = mTime,
                                        meetingLocation = mLoc,
                                        meetingNote = mNote
                                    )
                                },
                                onAddComment = { projId, text -> vm.addProjectComment(projId, actorName, text) },
                                onSignInPrompt = { onSelectTab(JcbTab.PROFILE) }
                            )
                            JcbTab.DUES -> ContributionsScreen(
                                isSignedIn = true,
                                isAdmin = isAdmin,
                                currentUserId = currentUserId,
                                contributions = contribs,
                                onSubmitPayment = { year, month, amt, method, ref ->
                                    vm.submitContribution(
                                        memberName = actorName,
                                        memberNumber = profile?.memberNumber,
                                        sectionId = profile?.sectionId ?: "sec_bdk_centre",
                                        year = year,
                                        month = month,
                                        amountFcfa = amt,
                                        method = method,
                                        reference = ref
                                    )
                                },
                                onConfirmPayment = { c, approve -> vm.confirmContribution(c, approve, actorName) },
                                onSignInPrompt = { onSelectTab(JcbTab.PROFILE) }
                            )
                            JcbTab.PROFILE -> ProfileAndCardScreen(
                                profile = profile,
                                authEmail = authEmail,
                                isEmailVerified = isEmailVerified,
                                isAdmin = isAdmin,
                                canAccessConsole = canAccessConsole,
                                hasNotificationPermission = hasNotificationPermission,
                                notificationsPaused = notificationsPaused,
                                sections = sections,
                                notifications = notifs,
                                readNotifIds = readNotifIds,
                                myProjects = projects.filter { it.authorId == currentUserId },
                                availableUpdate = availableUpdate,
                                isCheckingUpdate = isCheckingUpdate,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onToggleNotificationsPaused = onToggleNotificationsPaused,
                                onResendVerificationEmail = {
                                    scope.launch {
                                        val res = resendEmailVerification()
                                        snackbarHostState.showSnackbar(
                                            res.fold(
                                                onSuccess = { "E-mail de vérification renvoyé." },
                                                onFailure = { formatFirebaseAuthError(it) }
                                            )
                                        )
                                    }
                                },
                                onCheckVerificationEmail = {
                                    scope.launch {
                                        val res = reloadAndCheckEmailVerified()
                                        res.fold(
                                            onSuccess = { verified ->
                                                isEmailVerified = verified
                                                if (verified) vm.refreshAdminStatus()
                                                snackbarHostState.showSnackbar(
                                                    if (verified) "E-mail vérifié ! Accès actualisés." else "E-mail pas encore vérifié."
                                                )
                                            },
                                            onFailure = {
                                                snackbarHostState.showSnackbar(formatFirebaseAuthError(it))
                                            }
                                        )
                                    }
                                },
                                onCheckForUpdate = {
                                    onCheckForUpdate { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onDownloadUpdate = { onOpenUpdateDialog(it) },
                                onSubmitProjectRequest = { t, phone, d, cat, loc, obj, res, needs, submit ->
                                    vm.createProject(
                                        authorName = actorName,
                                        authorPhone = phone,
                                        sectionId = profile?.sectionId ?: "sec_bdk_centre",
                                        title = t,
                                        description = d,
                                        category = cat,
                                        locality = loc,
                                        objectives = obj,
                                        expectedResults = res,
                                        needs = needs,
                                        submitImmediately = submit
                                    )
                                },
                                onUpdateProfile = { nom, prenoms, tel, comm, notif ->
                                    vm.updateProfile(nom, prenoms, tel, comm, notif)
                                },
                                onMarkNotificationRead = { vm.markNotificationRead(it) },
                                onOpenAdmin = { showAdminScreen = true },
                                onSignOut = {
                                    signOutUser(scope, onSignOutComplete = onSignedOut)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    selectedSlideNews?.let { item ->
        JcbNewsDetailDialog(
            title = item.title,
            categoryLabel = item.categoryEnum.label,
            authorName = item.authorName.ifBlank { "Secrétariat Général" },
            content = item.content.ifBlank { item.summary },
            imageDataUrl = item.imageDataUrl,
            isPinned = item.pinned,
            onDismiss = { selectedSlideNews = null }
        )
    }
    }
}

@Composable
private fun JcbAdaptiveScaffold(
    visibleTabs: List<JcbTab>,
    currentTab: JcbTab,
    onSelectTab: (JcbTab) -> Unit,
    snackbarHostState: SnackbarHostState,
    topBar: @Composable (isWide: Boolean) -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    visibleTabs.forEach { tab ->
                        val selected = tab == currentTab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("nav_rail_${tab.route}")
                        )
                    }
                }
                Scaffold(
                    topBar = { topBar(true) },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f),
                    content = content
                )
            }
        } else {
            Scaffold(
                topBar = { topBar(false) },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_bar_${tab.route}")
                            )
                        }
                    }
                },
                content = content
            )
        }
    }
}
