package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.TeamMember
import com.example.service.ReminderScheduler
import com.example.ui.components.IkarusBrandBadge
import com.example.ui.components.MemberAvatar
import com.example.ui.components.clearFocusOnTap
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoogleCloudAuthScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MeetingRoomScreen
import com.example.ui.screens.ScheduleEditScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.signOutGoogle
import com.example.ui.theme.IkarusCream
import com.example.ui.theme.IkarusDanger
import com.example.ui.theme.IkarusDangerSoft
import com.example.ui.theme.IkarusInk
import com.example.ui.theme.IkarusNavy
import com.example.ui.theme.IkarusNavyBorder
import com.example.ui.theme.IkarusOrange
import com.example.ui.theme.IkarusOrangePressed
import com.example.ui.theme.IkarusOrangeSoft
import com.example.ui.theme.IkarusSlate
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun IkarusAuthRoot() {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!isFirebaseReady) {
        MissingFirebaseConfigScreen()
        return
    }

    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = firebaseUser
    if (user == null) {
        GoogleCloudAuthScreen(
            onAuthSuccess = { firebaseUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val vm: IkarusViewModel = viewModel(
                key = user.uid,
                factory = IkarusViewModel.factory(user.uid)
            )
            IkarusAppRoot(
                viewModel = vm,
                onDisconnectGoogle = {
                    vm.logoutMemberSession()
                    signOutGoogle(credentialManager, scope) {
                        firebaseUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun MissingFirebaseConfigScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = IkarusCream)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IkarusBrandBadge(darkText = true)
                Text(
                    text = "Firebase Yapılandırması Eksik",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = IkarusInk,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Bu APK dosyası oluşturulurken google-services.json dosyası pakete dahil edilmemiş. GitHub deponda Settings > Secrets and variables > Actions bölümüne GOOGLE_SERVICES_JSON ve DEBUG_KEYSTORE_BASE64 anahtarlarını ekleyip Actions derlemesini yeniden çalıştırarak güncel APK'yı kur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IkarusSlate,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun IkarusAppRoot(
    viewModel: IkarusViewModel,
    onDisconnectGoogle: () -> Unit
) {
    val isSessionReady by viewModel.isSessionReady.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val isLoggingIn by viewModel.isLoggingIn.collectAsStateWithLifecycle()

    if (!isSessionReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(IkarusNavy)
        )
        return
    }

    val user = currentUser
    if (user == null) {
        LoginScreen(
            loginError = loginError,
            isLoggingIn = isLoggingIn,
            onClearError = viewModel::clearLoginError,
            onLogin = viewModel::login,
            onDisconnectGoogle = onDisconnectGoogle
        )
    } else {
        AuthenticatedShell(
            currentUser = user,
            viewModel = viewModel
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AuthenticatedShell(
    currentUser: TeamMember,
    viewModel: IkarusViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val members by viewModel.members.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val currentWeek by viewModel.currentWeek.collectAsStateWithLifecycle()
    val taskFilter by viewModel.taskFilter.collectAsStateWithLifecycle()
    val selectedChannel by viewModel.selectedChannel.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val activeParticipants by viewModel.activeParticipants.collectAsStateWithLifecycle()
    val reminderEnabled by viewModel.reminderEnabled.collectAsStateWithLifecycle()
    val reminderInterval by viewModel.reminderIntervalMinutes.collectAsStateWithLifecycle()
    val isInMeeting by viewModel.isInMeeting.collectAsStateWithLifecycle()
    val isMicActive by viewModel.isMicActive.collectAsStateWithLifecycle()
    val micLevel by viewModel.micLevel.collectAsStateWithLifecycle()
    val isCameraOn by viewModel.isCameraOn.collectAsStateWithLifecycle()
    val isFrontCamera by viewModel.isFrontCamera.collectAsStateWithLifecycle()
    val isScreenSharing by viewModel.isScreenSharing.collectAsStateWithLifecycle()
    val screenFrame by viewModel.screenFrame.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }
    var isSystemNotificationsBlocked by remember {
        mutableStateOf(ReminderScheduler.areAppNotificationsBlocked(context))
    }
    var hasPromptedNotificationPermission by remember { mutableStateOf(false) }
    var minuteWarningCount by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        hasPromptedNotificationPermission = true
        isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
    }

    LaunchedEffect(currentUser.id) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                hasPromptedNotificationPermission = true
            }
        } else {
            hasPromptedNotificationPermission = true
        }
        isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val canDisableReminders = currentUser.adminFlag || currentUser.canDisableReminders
    val mustBlockForDisabledNotifications =
        !canDisableReminders && hasPromptedNotificationPermission && isSystemNotificationsBlocked

    // Re-check and alert every 1 minute when notifications are turned off without manager permission
    LaunchedEffect(mustBlockForDisabledNotifications) {
        if (mustBlockForDisabledNotifications) {
            minuteWarningCount = 1
            while (isActive) {
                delay(60_000L)
                isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
                if (!isSystemNotificationsBlocked) break
                minuteWarningCount++
            }
        } else {
            minuteWarningCount = 0
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (currentDestination != AppDestination.DASHBOARD && currentDestination != AppDestination.CHAT) {
        BackHandler {
            currentDestination = AppDestination.DASHBOARD
        }
    }

    val canEditSchedule = currentUser.adminFlag || currentUser.canEditSchedule
    val hasAdminOrNotifyPanel = currentUser.adminFlag || currentUser.canSendNotification
    val destinations = remember(
        currentUser.adminFlag,
        currentUser.canEditSchedule,
        currentUser.canSendNotification
    ) {
        buildList {
            add(AppDestination.DASHBOARD)
            add(AppDestination.ANNOUNCEMENTS)
            add(AppDestination.SCHEDULE)
            if (canEditSchedule) add(AppDestination.SCHEDULE_EDIT)
            add(AppDestination.CHAT)
            add(AppDestination.MEETING)
            add(AppDestination.SETTINGS)
            if (hasAdminOrNotifyPanel) add(AppDestination.ADMIN)
        }
    }

    // Reset destination safely if permission was revoked while on a gated screen
    LaunchedEffect(destinations) {
        if (currentDestination !in destinations) {
            currentDestination = AppDestination.DASHBOARD
        }
    }

    val bottomNavDestinations = remember {
        listOf(
            AppDestination.DASHBOARD,
            AppDestination.ANNOUNCEMENTS,
            AppDestination.SCHEDULE,
            AppDestination.CHAT,
            AppDestination.MEETING
        )
    }

    val screenContent: @Composable () -> Unit = {
        when (currentDestination) {
            AppDestination.DASHBOARD -> DashboardScreen(
                currentUser = currentUser,
                currentWeek = currentWeek,
                tasks = tasks,
                announcements = announcements,
                taskFilter = taskFilter,
                reminderEnabled = reminderEnabled,
                onChangeWeek = viewModel::changeWeek,
                onFilterChange = viewModel::setTaskFilter,
                onToggleTask = viewModel::toggleTaskCompleted,
                onOpenAllAnnouncements = { currentDestination = AppDestination.ANNOUNCEMENTS },
                onOpenScheduleAdd = { currentDestination = AppDestination.SCHEDULE_EDIT },
                onOpenMeetingRoom = { currentDestination = AppDestination.MEETING }
            )

            AppDestination.ANNOUNCEMENTS -> AnnouncementsScreen(
                currentUser = currentUser,
                announcements = announcements,
                onAddAnnouncement = viewModel::addAnnouncement,
                onTogglePin = viewModel::togglePinAnnouncement,
                onDeleteAnnouncement = viewModel::deleteAnnouncement
            )

            AppDestination.SCHEDULE -> ScheduleScreen(
                currentUser = currentUser,
                currentWeek = currentWeek,
                tasks = tasks,
                onSelectWeek = viewModel::setWeekNumber,
                onToggleTask = viewModel::toggleTaskCompleted
            )

            AppDestination.SCHEDULE_EDIT -> ScheduleEditScreen(
                currentUser = currentUser,
                currentWeek = currentWeek,
                tasks = tasks,
                members = members,
                onSelectWeek = viewModel::setWeekNumber,
                onToggleTask = viewModel::toggleTaskCompleted,
                onDeleteTask = viewModel::deleteTask,
                onAddTask = viewModel::addTask,
                onUpdateTask = viewModel::updateTask
            )

            AppDestination.CHAT -> ChatScreen(
                currentUser = currentUser,
                selectedChannel = selectedChannel,
                messages = chatMessages,
                onSelectChannel = viewModel::selectChannel,
                onSendMessage = viewModel::sendMessage,
                onTogglePinMessage = viewModel::togglePinChatMessage,
                onDeleteMessage = viewModel::deleteChatMessage,
                onNotifyError = viewModel::notifyMessage,
                onBack = { currentDestination = AppDestination.DASHBOARD }
            )

            AppDestination.MEETING -> MeetingRoomScreen(
                currentUser = currentUser,
                participants = activeParticipants,
                isInMeeting = isInMeeting,
                isMicActive = isMicActive,
                micLevel = micLevel,
                isCameraOn = isCameraOn,
                isFrontCamera = isFrontCamera,
                isScreenSharing = isScreenSharing,
                screenFrame = screenFrame,
                onJoinMeeting = viewModel::joinMeeting,
                onLeaveMeeting = viewModel::leaveMeeting,
                onToggleMic = viewModel::toggleMic,
                onSetCameraEnabled = viewModel::setCameraEnabled,
                onFlipCamera = viewModel::flipCamera,
                onStartScreenShare = viewModel::startScreenShare,
                onStopScreenShare = viewModel::stopScreenShare
            )

            AppDestination.SETTINGS -> SettingsScreen(
                currentUser = currentUser,
                reminderEnabled = reminderEnabled,
                reminderIntervalMinutes = reminderInterval,
                systemNotificationsBlocked = isSystemNotificationsBlocked,
                onToggleReminders = viewModel::toggleReminders,
                onSetReminderInterval = viewModel::setReminderInterval,
                onTriggerTestReminder = viewModel::triggerTestReminder,
                onRecheckNotifications = {
                    isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
                }
            )

            AppDestination.ADMIN -> AdminScreen(
                currentUser = currentUser,
                members = members,
                notifications = notifications,
                onAddMember = viewModel::addMember,
                onUpdatePermissions = viewModel::updateMemberPermissions,
                onUpdateCredentials = viewModel::updateMemberCredentials,
                onDeleteMember = viewModel::deleteMember,
                onSendDirectNotification = viewModel::sendDirectNotification
            )
        }
    }

    val imeVisible = WindowInsets.isImeVisible

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clearFocusOnTap()
        ) {
            val isWideScreen = maxWidth >= 840.dp

            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(IkarusCream)
                ) {
                    IkarusNavySidebar(
                        currentUser = currentUser,
                        destinations = destinations,
                        selected = currentDestination,
                        onSelect = { currentDestination = it },
                        onLogout = viewModel::logoutMemberSession,
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                    )
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = IkarusCream,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                        ) {
                            screenContent()
                        }
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = IkarusNavy,
                            modifier = Modifier.width(276.dp)
                        ) {
                            IkarusNavySidebar(
                                currentUser = currentUser,
                                destinations = destinations,
                                selected = currentDestination,
                                onSelect = { dest ->
                                    currentDestination = dest
                                    scope.launch { drawerState.close() }
                                },
                                onLogout = {
                                    scope.launch { drawerState.close() }
                                    viewModel.logoutMemberSession()
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                ) {
                    Scaffold(
                        containerColor = IkarusCream,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = IkarusNavy,
                                    titleContentColor = Color.White,
                                    navigationIconContentColor = Color.White,
                                    actionIconContentColor = Color.White
                                ),
                                navigationIcon = {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("open_drawer_button")
                                    ) {
                                        Icon(Icons.Default.Menu, contentDescription = "Menüyü Aç")
                                    }
                                },
                                title = {
                                    IkarusBrandBadge(darkText = false)
                                },
                                actions = {
                                    if (canEditSchedule) {
                                        IconButton(
                                            onClick = { currentDestination = AppDestination.SCHEDULE_EDIT },
                                            modifier = Modifier.testTag("topbar_schedule_edit_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EditCalendar,
                                                contentDescription = "Program Düzenle",
                                                tint = if (currentDestination == AppDestination.SCHEDULE_EDIT) IkarusOrange else Color.White
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { currentDestination = AppDestination.SETTINGS },
                                        modifier = Modifier.testTag("topbar_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Ayarlar",
                                            tint = if (currentDestination == AppDestination.SETTINGS) IkarusOrange else Color.White
                                        )
                                    }
                                    if (hasAdminOrNotifyPanel) {
                                        IconButton(
                                            onClick = { currentDestination = AppDestination.ADMIN },
                                            modifier = Modifier.testTag("topbar_admin_button")
                                        ) {
                                            Icon(
                                                imageVector = if (currentUser.adminFlag) {
                                                    Icons.Default.AdminPanelSettings
                                                } else {
                                                    Icons.Default.NotificationsActive
                                                },
                                                contentDescription = if (currentUser.adminFlag) "Ekip Yönetimi" else "Bildirim Gönder",
                                                tint = if (currentDestination == AppDestination.ADMIN) IkarusOrange else Color.White
                                            )
                                        }
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            if (currentDestination != AppDestination.CHAT && !imeVisible) {
                                NavigationBar(
                                    containerColor = Color.White,
                                    modifier = Modifier.navigationBarsPadding()
                                ) {
                                    bottomNavDestinations.forEach { dest ->
                                        val selected = currentDestination == dest
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentDestination = dest },
                                            icon = {
                                                Icon(
                                                    imageVector = iconForDestination(dest),
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = shortLabelForDestination(dest),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = IkarusOrange,
                                                selectedTextColor = IkarusOrange,
                                                indicatorColor = IkarusOrangeSoft,
                                                unselectedIconColor = Color(0xFF64748B),
                                                unselectedTextColor = Color(0xFF64748B)
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .consumeWindowInsets(innerPadding)
                        ) {
                            screenContent()
                        }
                    }
                }
            }
        }

        if (mustBlockForDisabledNotifications) {
            NotificationRequiredBlockerOverlay(
                warningTick = minuteWarningCount,
                onOpenSettings = { ReminderScheduler.openAppNotificationSettings(context) },
                onRecheck = {
                    isSystemNotificationsBlocked = ReminderScheduler.areAppNotificationsBlocked(context)
                },
                onLogout = viewModel::logoutMemberSession
            )
        }
    }
}

@Composable
private fun NotificationRequiredBlockerOverlay(
    warningTick: Int,
    onOpenSettings: () -> Unit,
    onRecheck: () -> Unit,
    onLogout: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IkarusNavy.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = IkarusCream)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = IkarusDangerSoft
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = IkarusDanger,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(34.dp)
                    )
                }

                Text(
                    text = "Bildirimleri Açın",
                    style = MaterialTheme.typography.headlineSmall,
                    color = IkarusInk,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Bildirimleri açın yoksa uygulamayı kullanamazsınız veya yöneticinizden (Muhammed) kapatma izni alın.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IkarusSlate,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IkarusOrangeSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (warningTick <= 1) {
                            "Her dakika kontrol edilir: Bildirim izni kapalı olduğu sürece uygulama kilitlidir."
                        } else {
                            "Dakikalık Uyarı #$warningTick: Lütfen telefon ayarlarından bildirimleri açın veya yöneticinizden izin alın."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = IkarusOrangePressed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.buttonColors(containerColor = IkarusOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("blocker_open_notification_settings")
                ) {
                    Text("Bildirim Ayarlarını Aç", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onRecheck,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("blocker_recheck_button")
                ) {
                    Text("Açtım, Tekrar Kontrol Et", color = IkarusNavy, fontWeight = FontWeight.SemiBold)
                }

                TextButton(onClick = onLogout) {
                    Text("Hesaptan Çıkış Yap", color = IkarusSlate)
                }
            }
        }
    }
}

@Composable
private fun IkarusNavySidebar(
    currentUser: TeamMember,
    destinations: List<AppDestination>,
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(IkarusNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            IkarusBrandBadge(darkText = false)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                destinations.forEach { dest ->
                    val isSelected = dest == selected
                    val displayLabel = if (dest == AppDestination.ADMIN && !currentUser.adminFlag) {
                        "Bildirim Gönder"
                    } else {
                        dest.label
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(dest) }
                            .testTag("sidebar_${dest.route}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) IkarusOrange else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (dest == AppDestination.ADMIN && !currentUser.adminFlag) {
                                    Icons.Default.NotificationsActive
                                } else {
                                    iconForDestination(dest)
                                },
                                contentDescription = displayLabel,
                                tint = if (isSelected) Color.White else Color(0xFF94A3B8),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HorizontalDivider(color = IkarusNavyBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MemberAvatar(
                        fullName = currentUser.fullName,
                        size = 38.dp,
                        backgroundColor = IkarusOrange
                    )
                    Column {
                        Text(
                            text = currentUser.fullName,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUser.roleTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = onLogout,
                    modifier = Modifier.testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Çıkış",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Çıkış", color = Color(0xFFCBD5E1))
                }
            }
        }
    }
}

private fun iconForDestination(dest: AppDestination): ImageVector = when (dest) {
    AppDestination.DASHBOARD -> Icons.Default.Dashboard
    AppDestination.ANNOUNCEMENTS -> Icons.Default.AutoAwesome
    AppDestination.SCHEDULE -> Icons.Default.CalendarMonth
    AppDestination.SCHEDULE_EDIT -> Icons.Default.EditCalendar
    AppDestination.CHAT -> Icons.AutoMirrored.Filled.Chat
    AppDestination.MEETING -> Icons.Default.VideoCall
    AppDestination.SETTINGS -> Icons.Default.Settings
    AppDestination.ADMIN -> Icons.Default.AdminPanelSettings
}

private fun shortLabelForDestination(dest: AppDestination): String = when (dest) {
    AppDestination.DASHBOARD -> "Panelim"
    AppDestination.ANNOUNCEMENTS -> "Duyurular"
    AppDestination.SCHEDULE -> "Program"
    AppDestination.SCHEDULE_EDIT -> "Düzenle"
    AppDestination.CHAT -> "Sohbet"
    AppDestination.MEETING -> "Oda"
    AppDestination.SETTINGS -> "Ayarlar"
    AppDestination.ADMIN -> "Yönetim"
}
