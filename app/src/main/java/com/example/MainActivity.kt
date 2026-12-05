package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CastForEducation
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.attemptAutoSignIn
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.model.CatalogSeedData
import com.example.data.model.Course
import com.example.data.model.Lesson
import com.example.data.model.UserRole
import com.example.data.repository.AiArtMentorRepository
import com.example.data.repository.CourseRepository
import com.example.data.repository.LearningEngagementRepository
import com.example.data.repository.UserAndAdminRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiArtMentorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CourseDetailsScreen
import com.example.ui.screens.ExploreCoursesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstructorDashboardScreen
import com.example.ui.screens.PlatformInfoPageScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.SubscriptionsAndCheckoutScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.AtelierTheme
import com.example.ui.viewmodel.PlatformViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val label: String,
    val icon: ImageVector,
    val tag: String
)

private sealed interface ActiveOverlay {
    data class CourseDetail(val course: Course) : ActiveOverlay
    data class LessonPlayer(val course: Course, val lesson: Lesson) : ActiveOverlay
    data class Checkout(val course: Course?) : ActiveOverlay
    data class InfoPage(val key: String) : ActiveOverlay
    data object InstructorWorkspace : ActiveOverlay
    data object AdminWorkspace : ActiveOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            AtelierTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                LaunchedEffect(Unit) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {},
                        onUnauthenticated = {},
                        scope = scope
                    )
                }

                val currentUser by Firebase.auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                if (currentUser == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    val uid = currentUser!!.uid
                    key(uid) {
                        AtelierPlatformRoot(
                            currentUserId = uid,
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AtelierPlatformRoot(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: PlatformViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                PlatformViewModel(
                    currentUserId = currentUserId,
                    userAdminRepo = UserAndAdminRepository(db),
                    courseRepo = CourseRepository(db),
                    engagementRepo = LearningEngagementRepository(db),
                    aiMentorRepo = AiArtMentorRepository()
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val config by viewModel.platformConfig.collectAsStateWithLifecycle()
    val plans by viewModel.subscriptionPlans.collectAsStateWithLifecycle()
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val courses = (coursesState as? UiState.Success)?.data ?: CatalogSeedData.starterCourses
    val enrollments by viewModel.enrollments.collectAsStateWithLifecycle()
    val recentCourseIds by viewModel.recentCourseIds.collectAsStateWithLifecycle()
    val selectedCourseLessons by viewModel.selectedCourseLessons.collectAsStateWithLifecycle()
    val selectedCourseReviews by viewModel.selectedCourseReviews.collectAsStateWithLifecycle()

    val aiAnalyses by viewModel.aiAnalyses.collectAsStateWithLifecycle()
    val aiMentorState by viewModel.aiMentorState.collectAsStateWithLifecycle()
    val aiCoachState by viewModel.aiCoachState.collectAsStateWithLifecycle()
    val coachHistory by viewModel.coachHistory.collectAsStateWithLifecycle()

    val liveClasses by viewModel.liveClasses.collectAsStateWithLifecycle()
    val liveChat by viewModel.selectedLiveChat.collectAsStateWithLifecycle()
    val practiceLogs by viewModel.practiceLogs.collectAsStateWithLifecycle()
    val myGallery by viewModel.myGallery.collectAsStateWithLifecycle()
    val publicGallery by viewModel.publicGallery.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val myTransactions by viewModel.myTransactions.collectAsStateWithLifecycle()

    val instructorCourses by viewModel.instructorCourses.collectAsStateWithLifecycle()
    val instructorTransactions by viewModel.instructorTransactions.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawals.collectAsStateWithLifecycle()

    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminAllCourses by viewModel.adminAllCourses.collectAsStateWithLifecycle()
    val adminAllLiveClasses by viewModel.adminAllLiveClasses.collectAsStateWithLifecycle()
    val adminAllTransactions by viewModel.adminAllTransactions.collectAsStateWithLifecycle()

    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val navItems = remember {
        listOf(
            NavDestination("Home", Icons.Filled.Home, "nav_home"),
            NavDestination("Explore", Icons.Filled.Explore, "nav_explore"),
            NavDestination("AI Mentor", Icons.Filled.AutoAwesome, "nav_ai_mentor"),
            NavDestination("Studio", Icons.Filled.Brush, "nav_studio"),
            NavDestination("Dashboard", Icons.Filled.Person, "nav_dashboard")
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay?>(null) }
    var hasAutoRouted by remember(currentUserId) { mutableStateOf(false) }

    val canUseInstructorWorkspace = profile?.isAdminRole == true ||
        (profile?.parsedRole == UserRole.INSTRUCTOR &&
            profile.instructorStatus == "VERIFIED" &&
            !profile.suspendedFlag)
    val canUseAdminWorkspace = profile?.isAdminRole == true && !profile.suspendedFlag

    // Automatic role detection & dashboard routing from verified backend profile
    LaunchedEffect(profile?.userId, profile?.role, profile?.instructorStatus, profile?.suspendedFlag) {
        val loaded = profile ?: return@LaunchedEffect
        if (!hasAutoRouted) {
            hasAutoRouted = true
            if (!loaded.suspendedFlag) {
                when {
                    loaded.isAdminRole -> {
                        activeOverlay = ActiveOverlay.AdminWorkspace
                    }
                    loaded.parsedRole == UserRole.INSTRUCTOR && loaded.instructorStatus == "VERIFIED" -> {
                        activeOverlay = ActiveOverlay.InstructorWorkspace
                    }
                    else -> {
                        activeOverlay = null
                        selectedTab = 4
                    }
                }
            }
        } else {
            if (activeOverlay is ActiveOverlay.AdminWorkspace && !canUseAdminWorkspace) {
                activeOverlay = null
            } else if (activeOverlay is ActiveOverlay.InstructorWorkspace && !canUseInstructorWorkspace) {
                activeOverlay = null
            }
        }
    }

    if (activeOverlay is ActiveOverlay.InstructorWorkspace || activeOverlay is ActiveOverlay.AdminWorkspace) {
        BackHandler { activeOverlay = null }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && activeOverlay == null) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.weight(0.15f))
                    navItems.forEachIndexed { idx, item ->
                        NavigationRailItem(
                            selected = selectedTab == idx,
                            onClick = {
                                selectedTab = idx
                                activeOverlay = null
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag(item.tag)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = "Artverse",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        actions = {
                            if (canUseInstructorWorkspace) {
                                FilterChip(
                                    selected = activeOverlay is ActiveOverlay.InstructorWorkspace,
                                    onClick = {
                                        activeOverlay = if (activeOverlay is ActiveOverlay.InstructorWorkspace) null
                                        else ActiveOverlay.InstructorWorkspace
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.CastForEducation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Teach") },
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("switch_instructor_workspace")
                                )
                            }
                            if (canUseAdminWorkspace) {
                                FilterChip(
                                    selected = activeOverlay is ActiveOverlay.AdminWorkspace,
                                    onClick = {
                                        activeOverlay = if (activeOverlay is ActiveOverlay.AdminWorkspace) null
                                        else ActiveOverlay.AdminWorkspace
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Admin") },
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("switch_admin_workspace")
                                )
                            }
                            IconButton(
                                onClick = { activeOverlay = ActiveOverlay.Checkout(null) },
                                modifier = Modifier.testTag("topbar_subscriptions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = "Subscription Plans",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!useNavigationRail && activeOverlay == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            navItems.forEachIndexed { idx, item ->
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = {
                                        selectedTab = idx
                                        activeOverlay = null
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (profile?.suspendedFlag == true) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Your account has been suspended by an Administrator. Learning features and AI generation are restricted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (profile?.instructorStatus == "PENDING" && profile.suspendedFlag != true) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Artist Account Pending Approval: You currently have Student access. Once an Admin approves your account, you will be automatically routed to the Instructor Dashboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (profileState is UiState.Loading && coursesState is UiState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator()
                                Text("Verifying your Artverse role...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        when (val overlay = activeOverlay) {
                            is ActiveOverlay.CourseDetail -> {
                                val c = courses.firstOrNull { it.id == overlay.course.id } ?: overlay.course
                                val enr = enrollments.firstOrNull { it.courseId == c.id }
                                val activeAccess = viewModel.hasActiveCourseAccess(c, profile, enr)
                                val lessons = if (selectedCourseLessons.isNotEmpty()) selectedCourseLessons
                                else CatalogSeedData.starterLessonsFor(c.id, c.instructorId)

                                CourseDetailsScreen(
                                    course = c,
                                    lessons = lessons,
                                    reviews = selectedCourseReviews,
                                    enrollment = enr,
                                    hasActiveAccess = activeAccess,
                                    onBack = { activeOverlay = null },
                                    onEnrollFreeOrRenew = { viewModel.enrollOrRenewFreeCourse(c) },
                                    onStartPaidCheckout = { paidCourse -> activeOverlay = ActiveOverlay.Checkout(paidCourse) },
                                    onOpenLesson = { lesson -> activeOverlay = ActiveOverlay.LessonPlayer(c, lesson) },
                                    onSubmitReview = { rating, comment -> viewModel.submitCourseReview(c.id, rating, comment) },
                                    onOpenCertificates = {
                                        activeOverlay = null
                                        selectedTab = 4
                                    }
                                )
                            }

                            is ActiveOverlay.LessonPlayer -> {
                                val c = overlay.course
                                val enr = enrollments.firstOrNull { it.courseId == c.id }
                                val lessons = if (selectedCourseLessons.isNotEmpty()) selectedCourseLessons
                                else CatalogSeedData.starterLessonsFor(c.id, c.instructorId)

                                VideoPlayerScreen(
                                    course = c,
                                    lessons = lessons,
                                    initialLesson = overlay.lesson,
                                    enrollment = enr,
                                    onBack = { activeOverlay = ActiveOverlay.CourseDetail(c) },
                                    onUpdateProgress = { lessonId, markDone, toggleSave, posSec ->
                                        viewModel.completeOrSaveLesson(
                                            course = c,
                                            lessonId = lessonId,
                                            totalLessons = lessons.size,
                                            markCompleted = markDone,
                                            toggleSave = toggleSave,
                                            positionSeconds = posSec
                                        )
                                    }
                                )
                            }

                            is ActiveOverlay.Checkout -> {
                                SubscriptionsAndCheckoutScreen(
                                    profile = profile,
                                    config = config,
                                    plans = plans,
                                    checkoutCourse = overlay.course,
                                    onClearCheckoutCourse = { activeOverlay = ActiveOverlay.Checkout(null) },
                                    onCreateCourseOrder = { course, method, refNote ->
                                        viewModel.createCourseCheckoutOrder(course, method, refNote)
                                    },
                                    onCreateSubscriptionOrder = { plan, cycle, method, refNote ->
                                        viewModel.createSubscriptionCheckoutOrder(plan, cycle, method, refNote)
                                    },
                                    onBack = {
                                        activeOverlay = if (overlay.course != null) ActiveOverlay.CourseDetail(overlay.course) else null
                                    }
                                )
                            }

                            is ActiveOverlay.InfoPage -> {
                                PlatformInfoPageScreen(
                                    pageKey = overlay.key,
                                    onBack = { activeOverlay = null }
                                )
                            }

                            is ActiveOverlay.InstructorWorkspace -> {
                                if (canUseInstructorWorkspace) {
                                    InstructorDashboardScreen(
                                        profile = profile,
                                        config = config,
                                        instructorCourses = instructorCourses,
                                        instructorTransactions = instructorTransactions,
                                        withdrawals = withdrawals,
                                        onCreateCourse = { title, sub, desc, cat, lvl, acc, price, dur, master, lTitle, lNotes ->
                                            viewModel.createCourseAsInstructor(
                                                title, sub, desc, cat, lvl, acc, price, dur, master, lTitle, lNotes
                                            )
                                        },
                                        onScheduleLiveClass = { title, desc, cat, durMin, rec ->
                                            viewModel.scheduleLiveClass(title, desc, cat, durMin, rec)
                                        },
                                        onRequestWithdrawal = { amt, dest ->
                                            viewModel.requestWithdrawal(amt, dest)
                                        }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { activeOverlay = null }
                                }
                            }

                            is ActiveOverlay.AdminWorkspace -> {
                                if (canUseAdminWorkspace) {
                                    AdminDashboardScreen(
                                        currentProfile = profile,
                                        config = config,
                                        plans = plans,
                                        users = adminUsers,
                                        allCourses = adminAllCourses,
                                        allLiveClasses = adminAllLiveClasses,
                                        allTransactions = adminAllTransactions,
                                        withdrawals = withdrawals,
                                        onUpdateUser = { u, role, susp, instStat ->
                                            viewModel.adminUpdateUser(u, role, susp, instStat)
                                        },
                                        onUpdateCourse = { c, status, feat, price, dur, incPlans ->
                                            viewModel.adminUpdateCourse(c, status, feat, price, dur, incPlans)
                                        },
                                        onSaveConfig = { cfg -> viewModel.adminSaveConfig(cfg) },
                                        onSavePlan = { plan -> viewModel.adminSavePlan(plan) },
                                        onVerifyTransaction = { tx -> viewModel.adminVerifyTransaction(tx) },
                                        onRefundTransaction = { txId -> viewModel.adminRefundTransaction(txId) },
                                        onUpdateWithdrawal = { reqId, st -> viewModel.adminUpdateWithdrawal(reqId, st) },
                                        onUpdateLiveClass = { lc, st, appSt -> viewModel.adminUpdateLiveClass(lc, st, appSt) },
                                        onPublishStarterCatalog = { viewModel.adminPublishStarterCatalog() }
                                    )
                                } else {
                                    LaunchedEffect(Unit) { activeOverlay = null }
                                }
                            }

                            null -> {
                                when (selectedTab) {
                                    0 -> HomeScreen(
                                        profile = profile,
                                        config = config,
                                        courses = courses,
                                        liveClasses = liveClasses,
                                        publicGallery = publicGallery,
                                        plans = plans,
                                        onStartLearning = { selectedTab = 1 },
                                        onExploreCourses = { selectedTab = 1 },
                                        onOpenAiMentor = { selectedTab = 2 },
                                        onCourseClick = { course ->
                                            viewModel.selectCourse(course.id)
                                            activeOverlay = ActiveOverlay.CourseDetail(course)
                                        },
                                        onOpenLiveClasses = { selectedTab = 3 },
                                        onOpenSubscriptions = { activeOverlay = ActiveOverlay.Checkout(null) },
                                        onOpenInfoPage = { key -> activeOverlay = ActiveOverlay.InfoPage(key) }
                                    )

                                    1 -> ExploreCoursesScreen(
                                        courses = courses,
                                        enrollments = enrollments,
                                        onCourseClick = { course ->
                                            viewModel.selectCourse(course.id)
                                            activeOverlay = ActiveOverlay.CourseDetail(course)
                                        }
                                    )

                                    2 -> AiArtMentorScreen(
                                        profile = profile,
                                        config = config,
                                        remainingFreeQuota = viewModel.remainingFreeAiQuota(profile, config),
                                        mentorState = aiMentorState,
                                        coachState = aiCoachState,
                                        coachHistory = coachHistory,
                                        analysisHistory = aiAnalyses,
                                        onAnalyzeDrawings = { title, refUri, stuUri, notes ->
                                            viewModel.runAiDrawingAnalysis(context, title, refUri, stuUri, notes)
                                        },
                                        onResetAnalysis = { viewModel.resetAiMentorState() },
                                        onAskCoach = { q -> viewModel.askAiArtCoach(q) },
                                        onOpenSubscriptions = { activeOverlay = ActiveOverlay.Checkout(null) }
                                    )

                                    3 -> StudioHubScreen(
                                        profile = profile,
                                        liveClasses = liveClasses,
                                        liveChat = liveChat,
                                        practiceLogs = practiceLogs,
                                        myGallery = myGallery,
                                        publicGallery = publicGallery,
                                        onSelectLiveClass = { id -> viewModel.selectLiveClass(id) },
                                        onRegisterLiveClass = { lc -> viewModel.registerForLiveClass(lc) },
                                        onSendLiveChat = { id, msg, isQ -> viewModel.sendLiveChat(id, msg, isQ) },
                                        onSubmitPractice = { ch, notes -> viewModel.submitDailyPractice(ch, notes) },
                                        onSaveArtwork = { title, desc, cat, vis, stage, uri ->
                                            viewModel.saveGalleryArtwork(title, desc, cat, vis, stage, uri)
                                        },
                                        onToggleArtworkVisibility = { art -> viewModel.toggleArtworkVisibility(art) }
                                    )

                                    else -> StudentDashboardScreen(
                                        profile = profile,
                                        courses = courses,
                                        recentCourseIds = recentCourseIds,
                                        enrollments = enrollments,
                                        liveClasses = liveClasses,
                                        aiHistory = aiAnalyses,
                                        certificates = certificates,
                                        notifications = notifications,
                                        transactions = myTransactions,
                                        onCourseClick = { course ->
                                            viewModel.selectCourse(course.id)
                                            activeOverlay = ActiveOverlay.CourseDetail(course)
                                        },
                                        onRenewFreeCourse = { course -> viewModel.enrollOrRenewFreeCourse(course) },
                                        onRenewPaidCheckout = { course -> activeOverlay = ActiveOverlay.Checkout(course) },
                                        onOpenSubscriptions = { activeOverlay = ActiveOverlay.Checkout(null) },
                                        onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) },
                                        onRequestRefund = { txId -> viewModel.requestRefund(txId) },
                                        onSaveProfile = { name, phone, bio, nExp, nLive, nAi, nAnn ->
                                            viewModel.updateProfile(name, phone, bio, nExp, nLive, nAi, nAnn)
                                        },
                                        onApplyInstructor = { spec, bio ->
                                            viewModel.submitInstructorApplication(spec, bio)
                                        },
                                        onSignOut = onSignOut,
                                        onShowMessage = { msg -> viewModel.postMessage(msg) }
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
