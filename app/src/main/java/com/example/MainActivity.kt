package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CommerceWalletRepository
import com.example.data.CricSquadRepository
import com.example.data.PlayerProfile
import com.example.data.Post
import com.example.data.PreferencesManager
import com.example.data.Product
import com.example.data.SocialRepository
import com.example.data.UiState
import com.example.data.UserSummary
import com.example.data.buildCricSquadHandle
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.OnboardingScreen
import com.example.ui.auth.signOutFromCricSquad
import com.example.ui.bookings.BookingsScreen
import com.example.ui.components.HairlineDivider
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.home.HomeScreen
import com.example.ui.players.FindPlayersScreen
import com.example.ui.players.PlayerProfileScreen
import com.example.ui.players.PlayerRegistrationScreen
import com.example.ui.profile.NotificationsScreen
import com.example.ui.profile.ProfileHubScreen
import com.example.ui.social.AuthorStoryGroup
import com.example.ui.social.CreatePostDialog
import com.example.ui.social.CreateStoryDialog
import com.example.ui.social.FullScreenStoryViewerDialog
import com.example.ui.social.MemberSocialProfileDialog
import com.example.ui.social.PostCommentsDialog
import com.example.ui.store.OrdersScreen
import com.example.ui.store.StoreScreen
import com.example.ui.theme.CricSquadMetrics
import com.example.ui.theme.CricSquadTheme
import com.example.ui.wallet.ReferralWalletScreen
import com.example.viewmodel.CricSquadViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureReferralDeepLink(intent)
        setContent {
            val prefs = remember { PreferencesManager(applicationContext) }
            val darkMode by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = true)
            CricSquadTheme(darkTheme = darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CricSquadRoot()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureReferralDeepLink(intent)
    }

    private fun captureReferralDeepLink(intent: Intent?) {
        val refCode = intent?.data?.getQueryParameter("ref")?.trim()?.uppercase()
        if (!refCode.isNullOrBlank()) {
            CoroutineScope(Dispatchers.IO).launch {
                PreferencesManager(applicationContext).setPendingRefCode(refCode)
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    FIND("Players", Icons.Filled.Search, Icons.Outlined.Search, "nav_find_players"),
    BOOKINGS("Bookings", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_bookings"),
    STORE("Store", Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_store"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private enum class OverlayRoute {
    NONE,
    PLAYER_PROFILE_VIEW,
    PLAYER_REGISTRATION,
    REFERRAL_WALLET,
    MY_ORDERS,
    NOTIFICATIONS,
    ADMIN_PANEL
}

@Composable
fun CricSquadRoot() {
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
        key(user.uid) {
            AuthenticatedCricSquadShell(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedCricSquadShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CricSquadViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = CricSquadRepository(db)
                val commerceRepo = CommerceWalletRepository(db)
                val socialRepo = SocialRepository(db)
                val prefs = PreferencesManager(app.applicationContext)
                CricSquadViewModel(repo, commerceRepo, socialRepo, prefs, currentUserId)
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val myPlayerState by viewModel.myPlayerState.collectAsStateWithLifecycle()
    val approvedPlayersState by viewModel.approvedPlayersState.collectAsStateWithLifecycle()
    val myBookingsState by viewModel.myBookingsState.collectAsStateWithLifecycle()
    val myReferralsState by viewModel.myReferralsState.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val walletTxState by viewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val myWithdrawalsState by viewModel.myWithdrawalsState.collectAsStateWithLifecycle()
    val activeProductsState by viewModel.activeProductsState.collectAsStateWithLifecycle()
    val myOrdersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val myReportsState by viewModel.myReportsState.collectAsStateWithLifecycle()

    val userSummariesState by viewModel.userSummariesState.collectAsStateWithLifecycle()
    val myFollowingIds by viewModel.myFollowingIds.collectAsStateWithLifecycle()
    val allPostsState by viewModel.allPostsState.collectAsStateWithLifecycle()
    val activeStoriesState by viewModel.activeStoriesState.collectAsStateWithLifecycle()

    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminPlayersState by viewModel.adminPlayersState.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookingsState.collectAsStateWithLifecycle()
    val adminReferralsState by viewModel.adminReferralsState.collectAsStateWithLifecycle()
    val adminWithdrawalsState by viewModel.adminWithdrawalsState.collectAsStateWithLifecycle()
    val adminProductsState by viewModel.adminProductsState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminAnnouncementsState by viewModel.adminAnnouncementsState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val adminStoriesState by viewModel.adminStoriesState.collectAsStateWithLifecycle()

    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val pendingRefCode by viewModel.pendingRefCode.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val playerSearchQuery by viewModel.playerSearchQuery.collectAsStateWithLifecycle()
    val playerLocationQuery by viewModel.playerLocationQuery.collectAsStateWithLifecycle()
    val selectedRoleFilter by viewModel.selectedRoleFilter.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val myPlayer = (myPlayerState as? UiState.Success)?.data
    val approvedPlayers = (approvedPlayersState as? UiState.Success)?.data.orEmpty()
    val myBookings = (myBookingsState as? UiState.Success)?.data.orEmpty()
    val myReferrals = (myReferralsState as? UiState.Success)?.data.orEmpty()
    val wallet = (walletState as? UiState.Success)?.data
    val walletTransactions = (walletTxState as? UiState.Success)?.data.orEmpty()
    val myWithdrawals = (myWithdrawalsState as? UiState.Success)?.data.orEmpty()
    val activeProducts = (activeProductsState as? UiState.Success)?.data.orEmpty()
    val myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val myReports = (myReportsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifs = notifications.count { !it.read }

    val userSummaries = (userSummariesState as? UiState.Success)?.data.orEmpty()
    val allPosts = (allPostsState as? UiState.Success)?.data.orEmpty()
    val activeStories = (activeStoriesState as? UiState.Success)?.data.orEmpty()

    // Loading gate while initial profile bootstraps
    if (userProfileState is UiState.Loading || userProfile == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Loading CricSquad",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // Suspended account gate
    if (userProfile.suspended && !isAdmin) {
        Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.widthIn(max = 400.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Account Suspended",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Your CricSquad account has been suspended by an administrator. Contact support for assistance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { signOutFromCricSquad(credentialManager, scope) },
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    modifier = Modifier.height(CricSquadMetrics.ButtonHeight)
                ) {
                    Text("Sign Out")
                }
            }
        }
        return
    }

    // Unique Phone & WhatsApp Onboarding Gate
    if (!userProfile.onboardingCompleted) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                OnboardingScreen(
                    userProfile = userProfile,
                    initialRefCode = pendingRefCode,
                    isBusy = busy,
                    onSubmit = { name, phone, wa, district, town, refCode ->
                        viewModel.completeOnboarding(name, phone, wa, district, town, refCode)
                    },
                    onSwitchGoogleAccount = { signOutFromCricSquad(credentialManager, scope) }
                )
            }
        }
        return
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlayRoute by remember { mutableStateOf(OverlayRoute.NONE) }
    var viewingPlayerId by remember { mutableStateOf<String?>(null) }
    var selectedProductFromHome by remember { mutableStateOf<Product?>(null) }

    var showCreatePostDialog by remember { mutableStateOf(false) }
    var showCreateStoryDialog by remember { mutableStateOf(false) }
    var viewingStoryGroup by remember { mutableStateOf<AuthorStoryGroup?>(null) }
    var commentTargetPost by remember { mutableStateOf<Post?>(null) }
    var viewingMemberSummaryId by remember { mutableStateOf<String?>(null) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    fun openFullScreenPlayerProfile(player: PlayerProfile) {
        viewingMemberSummaryId = null
        viewingPlayerId = player.userId
        overlayRoute = OverlayRoute.PLAYER_PROFILE_VIEW
    }

    fun openUserSocialOrPlayerProfile(targetUid: String) {
        val targetPlayer = approvedPlayers.find { it.userId == targetUid }
            ?: myPlayer?.takeIf { it.userId == targetUid }
        if (targetPlayer != null) {
            openFullScreenPlayerProfile(targetPlayer)
        } else {
            overlayRoute = OverlayRoute.NONE
            viewingMemberSummaryId = targetUid
        }
    }

    // Full-screen Overlay Routes (with BackHandler inside each screen)
    when (overlayRoute) {
        OverlayRoute.PLAYER_PROFILE_VIEW -> {
            val livePlayer = approvedPlayers.find { it.userId == viewingPlayerId }
                ?: myPlayer?.takeIf { it.userId == viewingPlayerId }
            if (livePlayer == null) {
                overlayRoute = OverlayRoute.NONE
            } else {
                val playerSummary = userSummaries.find { it.userId == livePlayer.userId }
                val playerPosts = remember(allPosts, livePlayer.userId) {
                    allPosts.filter { it.authorId == livePlayer.userId }
                }
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { _ ->
                    PlayerProfileScreen(
                        player = livePlayer,
                        currentUserId = currentUserId,
                        isSelf = livePlayer.userId == currentUserId,
                        isBusy = busy,
                        authorSummary = playerSummary,
                        authorPosts = playerPosts,
                        isFollowing = livePlayer.userId in myFollowingIds,
                        myFollowingIds = myFollowingIds,
                        followersFlow = remember(livePlayer.userId) { viewModel.observeFollowersFor(livePlayer.userId) },
                        followingFlow = remember(livePlayer.userId) { viewModel.observeFollowingFor(livePlayer.userId) },
                        observeIsPostLiked = { postId -> viewModel.observeIsPostLiked(postId) },
                        observePostComments = { postId -> viewModel.observePostComments(postId) },
                        onBack = {
                            overlayRoute = OverlayRoute.NONE
                            viewingPlayerId = null
                        },
                        onEditOwnProfile = {
                            overlayRoute = OverlayRoute.PLAYER_REGISTRATION
                        },
                        onToggleFollow = {
                            viewModel.toggleFollow(
                                targetUserId = livePlayer.userId,
                                targetName = livePlayer.fullName,
                                targetUsername = playerSummary?.username?.ifBlank { null }
                                    ?: buildCricSquadHandle(livePlayer.fullName, livePlayer.userId),
                                targetPhotoBase64 = livePlayer.photoBase64
                            )
                        },
                        onToggleFollowPerson = { uid, name, uname, photo ->
                            viewModel.toggleFollow(uid, name, uname, photo)
                        },
                        onOpenOtherProfile = { targetId ->
                            openUserSocialOrPlayerProfile(targetId)
                        },
                        onOpenCreatePost = { showCreatePostDialog = true },
                        onOpenCreateStory = { showCreateStoryDialog = true },
                        onTogglePostLike = { post -> viewModel.togglePostLike(post) },
                        onAddPostComment = { post, text, onDone -> viewModel.addComment(post.id, text, onDone) },
                        onDeletePostComment = { post, cid -> viewModel.deleteComment(post.id, cid) },
                        onDeletePost = { postId -> viewModel.deletePost(postId) },
                        onReportPost = { post ->
                            reportTarget = Triple("Post", post.id, "Post by ${post.authorName}")
                        },
                        onCreateBooking = { player, date, time, venue, fmt, fee, notes, onDone ->
                            viewModel.createBooking(player, date, time, venue, fmt, fee, notes, onDone)
                        },
                        onReportPlayer = { player, subject, details ->
                            viewModel.submitSupportReport("Player", player.userId, subject, details)
                        }
                    )
                }
                if (showCreatePostDialog) {
                    CreatePostDialog(
                        isBusy = busy,
                        onDismiss = { showCreatePostDialog = false },
                        onPublish = { type, cap, url, b64 ->
                            viewModel.createPost(type, cap, url, b64) { showCreatePostDialog = false }
                        }
                    )
                }
                if (showCreateStoryDialog) {
                    CreateStoryDialog(
                        isBusy = busy,
                        onDismiss = { showCreateStoryDialog = false },
                        onPublish = { type, txt, cap, url, b64, tone ->
                            viewModel.createStory(type, txt, cap, url, b64, tone) { showCreateStoryDialog = false }
                        }
                    )
                }
                reportTarget?.let { (type, id, label) ->
                    ReportSocialItemDialog(
                        label = label,
                        isBusy = busy,
                        onDismiss = { reportTarget = null },
                        onSubmit = { subj, det ->
                            viewModel.submitSupportReport(type, id, subj, det) { reportTarget = null }
                        }
                    )
                }
                return
            }
        }

        OverlayRoute.PLAYER_REGISTRATION -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    PlayerRegistrationScreen(
                        userProfile = userProfile,
                        existingPlayer = myPlayer,
                        isBusy = busy,
                        onBack = { overlayRoute = OverlayRoute.NONE },
                        onPreviewProfile = myPlayer?.let { p ->
                            { openFullScreenPlayerProfile(p) }
                        },
                        onSave = { name, photoUrl, photoB64, gallery, videos, age, dist, town, phoneIn, waIn, call, wa, role, desig, bat, bowl, exp, ach, availNotes, fmts, charge, showCharge, avail ->
                            viewModel.savePlayerProfile(
                                fullName = name,
                                photoUrl = photoUrl,
                                photoBase64 = photoB64,
                                galleryPhotos = gallery,
                                matchVideos = videos,
                                age = age,
                                district = dist,
                                townVillage = town,
                                phoneInput = phoneIn,
                                whatsappInput = waIn,
                                allowPhoneCall = call,
                                allowWhatsApp = wa,
                                playingRole = role,
                                designation = desig,
                                battingStyle = bat,
                                bowlingStyle = bowl,
                                yearsExperience = exp,
                                achievements = ach,
                                availabilityNotes = availNotes,
                                preferredFormats = fmts,
                                bookingCharge = charge,
                                showBookingCharge = showCharge,
                                availabilityStatus = avail
                            ) { overlayRoute = OverlayRoute.NONE }
                        }
                    )
                }
            }
            return
        }

        OverlayRoute.REFERRAL_WALLET -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    ReferralWalletScreen(
                        userProfile = userProfile,
                        wallet = wallet,
                        referrals = myReferrals,
                        transactions = walletTransactions,
                        withdrawals = myWithdrawals,
                        isBusy = busy,
                        onBack = { overlayRoute = OverlayRoute.NONE },
                        onCopiedMessage = { viewModel.showMessage(it) },
                        onSubmitWithdrawal = { amt, method, upi, accName, accNum, ifsc, onDone ->
                            viewModel.submitWithdrawal(amt, method, upi, accName, accNum, ifsc, onDone)
                        }
                    )
                }
            }
            return
        }

        OverlayRoute.MY_ORDERS -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    OrdersScreen(
                        orders = myOrders,
                        isBusy = busy,
                        onBack = { overlayRoute = OverlayRoute.NONE },
                        onCancelOrder = { viewModel.cancelOrder(it) },
                        onBrowseStore = {
                            overlayRoute = OverlayRoute.NONE
                            currentTab = MainTab.STORE
                        }
                    )
                }
            }
            return
        }

        OverlayRoute.NOTIFICATIONS -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    NotificationsScreen(
                        notifications = notifications,
                        onBack = { overlayRoute = OverlayRoute.NONE },
                        onMarkRead = { viewModel.markNotificationRead(it) }
                    )
                }
            }
            return
        }

        OverlayRoute.ADMIN_PANEL -> {
            if (!isAdmin) {
                overlayRoute = OverlayRoute.NONE
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        AdminPanelScreen(
                            users = (adminUsersState as? UiState.Success)?.data.orEmpty(),
                            players = (adminPlayersState as? UiState.Success)?.data.orEmpty(),
                            posts = allPosts,
                            stories = (adminStoriesState as? UiState.Success)?.data.orEmpty(),
                            bookings = (adminBookingsState as? UiState.Success)?.data.orEmpty(),
                            referrals = (adminReferralsState as? UiState.Success)?.data.orEmpty(),
                            withdrawals = (adminWithdrawalsState as? UiState.Success)?.data.orEmpty(),
                            products = (adminProductsState as? UiState.Success)?.data.orEmpty(),
                            orders = (adminOrdersState as? UiState.Success)?.data.orEmpty(),
                            announcements = (adminAnnouncementsState as? UiState.Success)?.data.orEmpty(),
                            reports = (adminReportsState as? UiState.Success)?.data.orEmpty(),
                            isBusy = busy,
                            onBack = { overlayRoute = OverlayRoute.NONE },
                            onReviewPlayer = { p, approve, reason -> viewModel.adminReviewPlayer(p, approve, reason) },
                            onDeletePlayer = { viewModel.deletePlayerListing(it) },
                            onDeletePost = { viewModel.deletePost(it) },
                            onDeleteStory = { viewModel.deleteStory(it) },
                            onUpdateUser = { uid, role, susp -> viewModel.adminUpdateUser(uid, role, susp) },
                            onDeleteUserAccount = { uid -> viewModel.adminDeleteFakeAccount(uid) },
                            onUpdateBookingStatus = { b, st -> viewModel.updateBookingStatus(b, st) },
                            onProcessWithdrawal = { w, approve, ref, note -> viewModel.adminProcessWithdrawal(w, approve, ref, note) },
                            onSaveProduct = { id, name, cat, desc, specs, reg, disc, stk, photos, active, onDone ->
                                viewModel.adminSaveProduct(id, name, cat, desc, specs, reg, disc, stk, photos, active, onDone)
                            },
                            onDeleteProduct = { viewModel.adminDeleteProduct(it) },
                            onUpdateOrderStatus = { o, st, note -> viewModel.adminUpdateOrderStatus(o, st, note) },
                            onPublishAnnouncement = { t, b, pr, onDone -> viewModel.adminPublishAnnouncement(t, b, pr, onDone) },
                            onDeleteAnnouncement = { viewModel.adminDeleteAnnouncement(it) },
                            onResolveReport = { r, st, resp -> viewModel.adminResolveReport(r, st, resp) }
                        )
                    }
                }
                return
            }
        }

        OverlayRoute.NONE -> Unit
    }

    // Adaptive Mobile-First + Tablet Shell
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HairlineDivider()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(16.dp))
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    VerticalDivider(
                        thickness = CricSquadMetrics.DividerThickness,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxSize().widthIn(max = 840.dp)) {
                        when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                userProfile = userProfile,
                                currentUserPhotoBase64 = myPlayer?.photoBase64 ?: userProfile.photoBase64,
                                hasPlayerProfile = myPlayer != null,
                                approvedPlayers = approvedPlayers,
                                activeProducts = activeProducts,
                                announcements = announcements,
                                stories = activeStories,
                                posts = allPosts,
                                myFollowingIds = myFollowingIds,
                                unreadNotificationsCount = unreadNotifs,
                                observeIsPostLiked = { postId -> viewModel.observeIsPostLiked(postId) },
                                onNavigateFindPlayers = { search, loc, role ->
                                    viewModel.setPlayerFilters(search = search, location = loc, role = role)
                                    currentTab = MainTab.FIND
                                },
                                onOpenPlayerRegister = { overlayRoute = OverlayRoute.PLAYER_REGISTRATION },
                                onSelectPlayer = { player ->
                                    openFullScreenPlayerProfile(player)
                                },
                                onOpenUserById = { targetUid ->
                                    openUserSocialOrPlayerProfile(targetUid)
                                },
                                onToggleFollowAuthor = { post ->
                                    val summary = userSummaries.find { it.userId == post.authorId }
                                    viewModel.toggleFollow(
                                        targetUserId = post.authorId,
                                        targetName = post.authorName,
                                        targetUsername = summary?.username?.ifBlank { null }
                                            ?: buildCricSquadHandle(post.authorName, post.authorId),
                                        targetPhotoBase64 = post.authorPhotoBase64
                                    )
                                },
                                onTogglePostLike = { post -> viewModel.togglePostLike(post) },
                                onOpenPostComments = { post -> commentTargetPost = post },
                                onDeletePost = { postId -> viewModel.deletePost(postId) },
                                onReportPost = { post ->
                                    reportTarget = Triple("Post", post.id, "Post by ${post.authorName}")
                                },
                                onOpenCreatePost = { showCreatePostDialog = true },
                                onOpenCreateStory = { showCreateStoryDialog = true },
                                onOpenStoryGroup = { group -> viewingStoryGroup = group },
                                onNavigateStore = { currentTab = MainTab.STORE },
                                onSelectProduct = { product ->
                                    selectedProductFromHome = product
                                    currentTab = MainTab.STORE
                                },
                                onOpenReferralHub = { overlayRoute = OverlayRoute.REFERRAL_WALLET },
                                onOpenNotifications = { overlayRoute = OverlayRoute.NOTIFICATIONS },
                                onCopiedReferral = { viewModel.showMessage(it) }
                            )

                            MainTab.FIND -> FindPlayersScreen(
                                approvedPlayers = approvedPlayers,
                                initialSearch = playerSearchQuery,
                                initialLocation = playerLocationQuery,
                                initialRole = selectedRoleFilter,
                                onSelectPlayer = { player -> openFullScreenPlayerProfile(player) },
                                onOpenPlayerRegister = { overlayRoute = OverlayRoute.PLAYER_REGISTRATION }
                            )

                            MainTab.BOOKINGS -> BookingsScreen(
                                currentUserId = currentUserId,
                                allMyBookings = myBookings,
                                isBusy = busy,
                                onUpdateBookingStatus = { booking, st -> viewModel.updateBookingStatus(booking, st) },
                                onFindPlayers = { currentTab = MainTab.FIND }
                            )

                            MainTab.STORE -> StoreScreen(
                                userProfile = userProfile,
                                products = activeProducts,
                                cartItems = cartItems,
                                externalSelectedProduct = selectedProductFromHome,
                                onClearExternalSelectedProduct = { selectedProductFromHome = null },
                                isBusy = busy,
                                onAddToCart = { viewModel.addToCart(it) },
                                onUpdateCartQty = { id, delta -> viewModel.updateCartQuantity(id, delta) },
                                onPlaceOrder = { name, phone, dist, town, pin, addr, method, upi, onDone ->
                                    viewModel.placeOrder(name, phone, dist, town, pin, addr, method, upi, onDone)
                                },
                                onOpenOrders = { overlayRoute = OverlayRoute.MY_ORDERS }
                            )

                            MainTab.PROFILE -> ProfileHubScreen(
                                userProfile = userProfile,
                                myPlayer = myPlayer,
                                wallet = wallet,
                                isAdmin = isAdmin,
                                unreadNotificationsCount = unreadNotifs,
                                ordersCount = myOrders.size,
                                bookingsCount = myBookings.size,
                                myReports = myReports,
                                darkMode = darkMode,
                                isBusy = busy,
                                onToggleDarkMode = { viewModel.toggleDarkMode(it) },
                                onEditAccount = { name, phone, wa, dist, town, onDone ->
                                    viewModel.completeOnboarding(name, phone, wa, dist, town, "", onDone)
                                },
                                onOpenPlayerProfile = { overlayRoute = OverlayRoute.PLAYER_REGISTRATION },
                                onPreviewMyPlayerProfile = {
                                    myPlayer?.let { openFullScreenPlayerProfile(it) }
                                },
                                onOpenBookingsTab = { currentTab = MainTab.BOOKINGS },
                                onOpenOrders = { overlayRoute = OverlayRoute.MY_ORDERS },
                                onOpenWallet = { overlayRoute = OverlayRoute.REFERRAL_WALLET },
                                onOpenNotifications = { overlayRoute = OverlayRoute.NOTIFICATIONS },
                                onOpenAdminPanel = { if (isAdmin) overlayRoute = OverlayRoute.ADMIN_PANEL },
                                onSubmitSupportTicket = { type, subj, det, onDone ->
                                    viewModel.submitSupportReport(type, null, subj, det, onDone)
                                },
                                onSignOut = { signOutFromCricSquad(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Shared Social Modals across Shell
    if (showCreatePostDialog) {
        CreatePostDialog(
            isBusy = busy,
            onDismiss = { showCreatePostDialog = false },
            onPublish = { type, cap, url, b64 ->
                viewModel.createPost(type, cap, url, b64) { showCreatePostDialog = false }
            }
        )
    }

    if (showCreateStoryDialog) {
        CreateStoryDialog(
            isBusy = busy,
            onDismiss = { showCreateStoryDialog = false },
            onPublish = { type, txt, cap, url, b64, tone ->
                viewModel.createStory(type, txt, cap, url, b64, tone) { showCreateStoryDialog = false }
            }
        )
    }

    viewingStoryGroup?.let { group ->
        val freshStories = activeStories.filter { it.authorId == group.authorId }
        val freshGroup = if (freshStories.isEmpty()) group else group.copy(stories = freshStories)
        FullScreenStoryViewerDialog(
            group = freshGroup,
            currentUserId = currentUserId,
            observeViews = { storyId -> viewModel.observeStoryViews(storyId) },
            onRecordView = { story -> viewModel.recordStoryView(story) },
            onDeleteStory = { storyId -> viewModel.deleteStory(storyId) },
            onReportStory = { story ->
                viewingStoryGroup = null
                reportTarget = Triple("Story", story.id, "Story by ${story.authorName}")
            },
            onOpenAuthorProfile = { uid -> openUserSocialOrPlayerProfile(uid) },
            onDismiss = { viewingStoryGroup = null }
        )
    }

    commentTargetPost?.let { target ->
        val latest = allPosts.find { it.id == target.id } ?: target
        PostCommentsDialog(
            post = latest,
            currentUserId = currentUserId,
            commentsFlow = viewModel.observePostComments(latest.id),
            isBusy = busy,
            onAddComment = { text, onDone -> viewModel.addComment(latest.id, text, onDone) },
            onDeleteComment = { cid -> viewModel.deleteComment(latest.id, cid) },
            onDismiss = { commentTargetPost = null }
        )
    }

    viewingMemberSummaryId?.let { targetUid ->
        val summary = userSummaries.find { it.userId == targetUid } ?: run {
            val fromPost = allPosts.find { it.authorId == targetUid }
            val fromStory = activeStories.find { it.authorId == targetUid }
            UserSummary(
                id = targetUid,
                userId = targetUid,
                fullName = fromPost?.authorName ?: fromStory?.authorName ?: "CricSquad Member",
                username = buildCricSquadHandle(
                    fromPost?.authorName ?: fromStory?.authorName ?: "member",
                    targetUid
                ),
                photoBase64 = fromPost?.authorPhotoBase64 ?: fromStory?.authorPhotoBase64,
                role = "customer"
            )
        }
        val memberPosts = remember(allPosts, targetUid) { allPosts.filter { it.authorId == targetUid } }
        MemberSocialProfileDialog(
            summary = summary,
            currentUserId = currentUserId,
            isFollowing = targetUid in myFollowingIds,
            myFollowingIds = myFollowingIds,
            authorPosts = memberPosts,
            followersFlow = remember(targetUid) { viewModel.observeFollowersFor(targetUid) },
            followingFlow = remember(targetUid) { viewModel.observeFollowingFor(targetUid) },
            observeIsPostLiked = { postId -> viewModel.observeIsPostLiked(postId) },
            observePostComments = { postId -> viewModel.observePostComments(postId) },
            isBusy = busy,
            onToggleFollow = {
                viewModel.toggleFollow(
                    targetUserId = summary.userId,
                    targetName = summary.fullName,
                    targetUsername = summary.username.ifBlank { buildCricSquadHandle(summary.fullName, summary.userId) },
                    targetPhotoBase64 = summary.photoBase64
                )
            },
            onToggleFollowPerson = { uid, name, uname, photo ->
                viewModel.toggleFollow(uid, name, uname, photo)
            },
            onOpenOtherProfile = { uid -> openUserSocialOrPlayerProfile(uid) },
            onTogglePostLike = { post -> viewModel.togglePostLike(post) },
            onAddPostComment = { post, text, onDone -> viewModel.addComment(post.id, text, onDone) },
            onDeletePostComment = { post, cid -> viewModel.deleteComment(post.id, cid) },
            onDeletePost = { postId -> viewModel.deletePost(postId) },
            onReportPost = { post ->
                reportTarget = Triple("Post", post.id, "Post by ${post.authorName}")
            },
            onDismiss = { viewingMemberSummaryId = null }
        )
    }

    reportTarget?.let { (type, id, label) ->
        ReportSocialItemDialog(
            label = label,
            isBusy = busy,
            onDismiss = { reportTarget = null },
            onSubmit = { subj, det ->
                viewModel.submitSupportReport(type, id, subj, det) { reportTarget = null }
            }
        )
    }
}

@Composable
private fun ReportSocialItemDialog(
    label: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, details: String) -> Unit
) {
    var subject by remember { mutableStateOf("Inappropriate content") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Report $label", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Reason *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Details *") },
                    minLines = 2,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(subject, details) },
                enabled = !isBusy && subject.trim().length >= 3 && details.trim().length >= 5,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
            ) { Text("Submit Report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
