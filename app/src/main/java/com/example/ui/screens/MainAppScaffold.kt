package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.CashFlowType
import com.example.data.model.CoverLetter
import com.example.data.model.ExpenseApprovalStatus
import com.example.data.model.Household
import com.example.data.model.LetterApprovalStatus
import com.example.data.model.LetterSubmissionMode
import com.example.data.model.LetterTemplateConfig
import com.example.data.model.RbacPermission
import com.example.data.model.Resident
import com.example.data.model.TreasurerVerifyStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.WargaRepository
import com.example.ui.auth.signOutUser
import com.example.ui.components.CoverLetterFormDialog
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.LetterApprovalDialog
import com.example.ui.components.LetterAttachmentViewerDialog
import com.example.ui.components.LetterPreviewQrDialog
import com.example.ui.components.LetterTemplateConfigDialog
import com.example.ui.components.PendingApprovalsDialog
import com.example.ui.components.QrSignatureVerifyDialog
import com.example.ui.components.RbacLoginRegisterDialog
import com.example.ui.components.RbacProfilePasswordDialog
import com.example.ui.components.SektorLogoBadge
import com.example.ui.viewmodel.KeuanganSubTab
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.WargaViewModel
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    currentUserId: String,
    userEmail: String?,
    pendingRbacCredentials: Pair<String, String>? = null,
    onClearPendingRbacCredentials: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WargaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY tidak ditemukan"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WargaViewModel(WargaRepository(db), currentUserId, userEmail ?: "")
            }
        }
    )

    val householdsState by viewModel.householdsState.collectAsStateWithLifecycle()
    val residentsState by viewModel.residentsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val lettersState by viewModel.lettersState.collectAsStateWithLifecycle()
    val duesState by viewModel.duesState.collectAsStateWithLifecycle()
    val cashTransactionsState by viewModel.cashTransactionsState.collectAsStateWithLifecycle()
    val duesConfig by viewModel.duesConfigState.collectAsStateWithLifecycle()
    val letterConfig by viewModel.letterConfigState.collectAsStateWithLifecycle()
    val dashboardUiState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val rbacUsersState by viewModel.rbacUsersState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val agendaRsvps by viewModel.agendaRsvpsState.collectAsStateWithLifecycle()
    val activeRbacSession by viewModel.activeRbacSession.collectAsStateWithLifecycle()
    val isRbacLoginGateOpen by viewModel.isRbacLoginGateOpen.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeKeuanganSubTab by viewModel.keuanganSubTab.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val klasifikasiOnlyPriority by viewModel.klasifikasiOnlyPriority.collectAsStateWithLifecycle()
    val maskSensitive by viewModel.maskSensitiveDigits.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(pendingRbacCredentials) {
        if (pendingRbacCredentials != null) {
            viewModel.beginPendingEmailLoginGate()
        }
    }
    LaunchedEffect(pendingRbacCredentials, rbacUsersState) {
        val creds = pendingRbacCredentials
        if (creds != null && rbacUsersState is UiState.Success) {
            onClearPendingRbacCredentials()
            viewModel.loginRbac(creds.first, creds.second)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    if (activeTab != MainTab.DASHBOARD) {
        BackHandler {
            viewModel.selectTab(MainTab.DASHBOARD)
        }
    }

    // Modal state
    var showAccountMenu by remember { mutableStateOf(false) }
    var showRbacLoginDialog by remember { mutableStateOf(false) }
    var showProfilePasswordDialog by remember { mutableStateOf(false) }
    var editingHousehold by remember { mutableStateOf<Household?>(null) }
    var showHouseholdForm by remember { mutableStateOf(false) }
    var detailHousehold by remember { mutableStateOf<Household?>(null) }
    var deletingHousehold by remember { mutableStateOf<Household?>(null) }

    var editingResident by remember { mutableStateOf<Resident?>(null) }
    var preselectedKkForResident by remember { mutableStateOf<Household?>(null) }
    var showResidentForm by remember { mutableStateOf(false) }
    var detailResident by remember { mutableStateOf<Resident?>(null) }
    var deletingResident by remember { mutableStateOf<Resident?>(null) }
    var classifyingResident by remember { mutableStateOf<Resident?>(null) }

    var editingAnnouncement by remember { mutableStateOf<Announcement?>(null) }
    var showAnnouncementForm by remember { mutableStateOf(false) }
    var deletingAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    var editingLetter by remember { mutableStateOf<CoverLetter?>(null) }
    var letterSubmissionMode by remember { mutableStateOf(LetterSubmissionMode.PENGURUS) }
    var preselectedResidentForLetter by remember { mutableStateOf<Resident?>(null) }
    var showLetterForm by remember { mutableStateOf(false) }
    var previewingLetter by remember { mutableStateOf<CoverLetter?>(null) }
    var approvingLetter by remember { mutableStateOf<CoverLetter?>(null) }
    var viewingLetterAttachment by remember { mutableStateOf<CoverLetter?>(null) }
    var deletingLetter by remember { mutableStateOf<CoverLetter?>(null) }
    var showQrVerifier by remember { mutableStateOf(false) }
    var showLetterTemplateConfig by remember { mutableStateOf(false) }
    var showPendingApprovalsDialog by remember { mutableStateOf(false) }
    var openCashTxRequestNonce by remember { mutableStateOf(0) }

    var showDeleteAllSampleConfirm by remember { mutableStateOf(false) }

    val households = (householdsState as? UiState.Success)?.data ?: emptyList()
    val residents = (residentsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val letters = (lettersState as? UiState.Success)?.data ?: emptyList()
    val duesList = (duesState as? UiState.Success)?.data ?: emptyList()
    val cashTransactions = (cashTransactionsState as? UiState.Success)?.data ?: emptyList()
    val rbacUsers = (rbacUsersState as? UiState.Success)?.data ?: emptyList()
    val sampleRecordCount = (dashboardUiState as? UiState.Success)?.data?.sampleRecordCount ?: 0

    // Role-based capabilities derived from active session permissions
    val canViewCitizens = activeRbacSession.hasPermission(RbacPermission.VIEW_CITIZEN_RECORDS)
    val canCreateData = activeRbacSession.hasPermission(RbacPermission.CREATE_DATA)
    val canEditData = activeRbacSession.hasPermission(RbacPermission.EDIT_DATA)
    val canDeleteData = activeRbacSession.hasPermission(RbacPermission.DELETE_DATA)
    val canApproveWorkflow = activeRbacSession.hasPermission(RbacPermission.APPROVE_WORKFLOW)
    val canManageSettings = activeRbacSession.hasPermission(RbacPermission.MANAGE_SYSTEM_SETTINGS)
    val canBackupRestore = activeRbacSession.hasPermission(RbacPermission.BACKUP_RESTORE)
    val canManageUsers = activeRbacSession.hasPermission(RbacPermission.MANAGE_USERS)
    val canSubmitLetter = activeRbacSession.hasPermission(RbacPermission.SUBMIT_LETTER)
    val canPayDues = activeRbacSession.hasPermission(RbacPermission.PAY_DUES)

    val visibleRailTabs = remember(activeRbacSession.role) {
        when (activeRbacSession.role) {
            UserRole.ADMIN -> MainTab.entries.toList()
            UserRole.EDITOR -> listOf(
                MainTab.DASHBOARD,
                MainTab.WARGA,
                MainTab.KLASIFIKASI,
                MainTab.KOMUNIKASI,
                MainTab.SURAT,
                MainTab.KEUANGAN,
                MainTab.KK
            )
            UserRole.VIEWER -> listOf(
                MainTab.DASHBOARD,
                MainTab.KOMUNIKASI,
                MainTab.SURAT,
                MainTab.KEUANGAN
            )
        }
    }

    val visibleBottomTabs = remember(activeRbacSession.role) {
        when (activeRbacSession.role) {
            UserRole.ADMIN -> listOf(
                MainTab.DASHBOARD,
                MainTab.WARGA,
                MainTab.KOMUNIKASI,
                MainTab.SURAT,
                MainTab.RBAC
            )
            UserRole.EDITOR -> listOf(
                MainTab.DASHBOARD,
                MainTab.WARGA,
                MainTab.KLASIFIKASI,
                MainTab.KOMUNIKASI,
                MainTab.SURAT
            )
            UserRole.VIEWER -> listOf(
                MainTab.DASHBOARD,
                MainTab.KOMUNIKASI,
                MainTab.SURAT,
                MainTab.KEUANGAN
            )
        }
    }

    val userInitials = remember(activeRbacSession.fullName, userEmail) {
        val src = activeRbacSession.fullName.ifBlank { userEmail.orEmpty() }.trim()
        val parts = src.split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            src.length >= 2 -> src.take(2).uppercase()
            src.isNotEmpty() -> src.uppercase()
            else -> "RT"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { viewModel.selectTab(MainTab.DASHBOARD) },
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .size(48.dp)
                                .testTag("main_menu_logo")
                        ) {
                            SektorLogoBadge(
                                size = 40.dp,
                                cornerRadius = 11.dp,
                                innerPadding = 3.dp,
                                contentDescription = "Logo Menu Utama Sektor 2 RT"
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "DATA WARGA RT 02",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "RW 08 • ${activeRbacSession.role.badgeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.openKeuangan(KeuanganSubTab.IURAN) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("topbar_keuangan_button")
                        ) {
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = RoundedCornerShape(11.dp),
                                color = if (activeTab == MainTab.KEUANGAN) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (activeTab == MainTab.KEUANGAN) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalanceWallet,
                                        contentDescription = "Keuangan & Iuran Warga",
                                        tint = if (activeTab == MainTab.KEUANGAN) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        if (canBackupRestore) {
                            IconButton(
                                onClick = { viewModel.selectTab(MainTab.TRANSFER) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("topbar_csv_button")
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (activeTab == MainTab.TRANSFER) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (activeTab == MainTab.TRANSFER) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ImportExport,
                                            contentDescription = "Backup JSON & Ekspor/Impor CSV",
                                            tint = if (activeTab == MainTab.TRANSFER) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (canViewCitizens) {
                            IconButton(
                                onClick = viewModel::toggleMaskSensitiveDigits,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = RoundedCornerShape(11.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (maskSensitive) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (maskSensitive) "Tampilkan NIK & KK" else "Sembunyikan NIK & KK",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showAccountMenu = true },
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(48.dp)
                                    .testTag("account_menu_button")
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = userInitials,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                "${activeRbacSession.fullName} (${activeRbacSession.role.badgeLabel})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                activeRbacSession.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        showProfilePasswordDialog = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Profil & Ubah Password") },
                                    leadingIcon = { Icon(Icons.Filled.LockReset, contentDescription = null) },
                                    onClick = {
                                        showAccountMenu = false
                                        showProfilePasswordDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Ganti Akun / Login RBAC") },
                                    leadingIcon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null) },
                                    onClick = {
                                        showAccountMenu = false
                                        showRbacLoginDialog = true
                                    }
                                )
                                if (canManageUsers) {
                                    DropdownMenuItem(
                                        text = { Text("Manajemen User (Admin)") },
                                        leadingIcon = { Icon(Icons.Filled.ManageAccounts, contentDescription = null) },
                                        onClick = {
                                            showAccountMenu = false
                                            viewModel.selectTab(MainTab.RBAC)
                                        }
                                    )
                                }
                                if (!activeRbacSession.isGoogleOwnerFallback) {
                                    DropdownMenuItem(
                                        text = { Text("Masuk Pemilik Google") },
                                        leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                                        onClick = {
                                            showAccountMenu = false
                                            viewModel.switchToGoogleOwnerSession()
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Keluar Google Account") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val useRail = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                if (isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                SektorLogoBadge(
                                    size = 52.dp,
                                    cornerRadius = 14.dp,
                                    innerPadding = 4.dp,
                                    contentDescription = "Logo Sektor 2 RT",
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            visibleRailTabs.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(tabIcon(tab, selected), contentDescription = null) },
                                    label = { Text(tabLabel(tab)) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when {
                            activeTab == MainTab.DASHBOARD -> DashboardScreen(
                                uiState = dashboardUiState,
                                maskSensitive = maskSensitive,
                                isBusy = isBusy,
                                onRetry = viewModel::retryDashboardObservation,
                                onToggleMask = viewModel::toggleMaskSensitiveDigits,
                                onAddKkClick = {
                                    editingHousehold = null
                                    showHouseholdForm = true
                                },
                                onAddResidentClick = {
                                    editingResident = null
                                    preselectedKkForResident = null
                                    showResidentForm = true
                                },
                                onNewLetterRequestClick = {
                                    editingLetter = null
                                    letterSubmissionMode = LetterSubmissionMode.ONLINE_WARGA
                                    preselectedResidentForLetter = null
                                    showLetterForm = true
                                },
                                onAddTransactionClick = {
                                    openCashTxRequestNonce += 1
                                    viewModel.openKeuangan(KeuanganSubTab.BUKU_KAS)
                                },
                                onViewPendingApprovalsClick = {
                                    showPendingApprovalsDialog = true
                                },
                                onOpenQrVerifyClick = {
                                    showQrVerifier = true
                                },
                                onOpenWargaTab = { viewModel.selectTab(MainTab.WARGA) },
                                onOpenKlasifikasiTab = { viewModel.openKlasifikasiWithFilter(null) },
                                onOpenKomunikasiTab = { viewModel.openKomunikasiWithFilter(null) },
                                onOpenSuratTab = { viewModel.openSuratWithFilter(null) },
                                onOpenKeuanganTab = { sub -> viewModel.openKeuangan(sub) },
                                onOpenKkTab = { viewModel.selectTab(MainTab.KK) },
                                onOpenTransferTab = { viewModel.selectTab(MainTab.TRANSFER) },
                                onFilterWargaClick = { st, jk ->
                                    viewModel.openWargaWithFilter(st, jk)
                                },
                                onFilterKlasifikasiClick = { kat ->
                                    viewModel.openKlasifikasiWithFilter(kat)
                                },
                                onFilterAgeGroupClick = { ageGroup ->
                                    viewModel.openWargaWithAgeGroup(ageGroup)
                                },
                                onFilterKkClick = { sr ->
                                    viewModel.openKkWithFilter(sr)
                                },
                                onDeleteSampleData = { showDeleteAllSampleConfirm = true },
                                onLoadSampleData = viewModel::seedSampleData,
                                activeRole = activeRbacSession.role,
                                activeUserName = activeRbacSession.fullName,
                                onOpenRbacTab = { viewModel.selectTab(MainTab.RBAC) },
                                onOpenProfileDialog = { showProfilePasswordDialog = true }
                            )
                            activeTab == MainTab.WARGA -> CitizenListScreen(
                                residentsState = residentsState,
                                households = households,
                                filter = filterState,
                                maskSensitive = maskSensitive,
                                onRetry = viewModel::retryResidentsObservation,
                                onSearchChange = viewModel::updateSearchQuery,
                                onStatusTinggalToggle = viewModel::toggleStatusTinggalFilter,
                                onJenisKelaminToggle = viewModel::toggleJenisKelaminFilter,
                                onAgeGroupClear = { viewModel.toggleAgeGroupFilter(null) },
                                onClearFilters = viewModel::clearAllFilters,
                                onToggleMask = viewModel::toggleMaskSensitiveDigits,
                                onAddResident = {
                                    editingResident = null
                                    preselectedKkForResident = null
                                    showResidentForm = true
                                },
                                onViewResident = { detailResident = it },
                                onEditResident = {
                                    editingResident = it
                                    preselectedKkForResident = null
                                    showResidentForm = true
                                },
                                onDeleteResident = { deletingResident = it },
                                onSwitchToKk = { viewModel.selectTab(MainTab.KK) },
                                canCreate = canCreateData,
                                canEdit = canEditData,
                                canDelete = canDeleteData
                            )
                            activeTab == MainTab.KOMUNIKASI -> KomunikasiLingkunganScreen(
                                announcementsState = announcementsState,
                                filter = filterState,
                                isBusy = isBusy,
                                onRetry = viewModel::retryAnnouncementsObservation,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategoryToggle = viewModel::toggleAnnouncementCategoryFilter,
                                onClearFilters = viewModel::clearAllFilters,
                                onAddAnnouncement = {
                                    editingAnnouncement = null
                                    showAnnouncementForm = true
                                },
                                onEditAnnouncement = {
                                    editingAnnouncement = it
                                    showAnnouncementForm = true
                                },
                                onTogglePin = viewModel::toggleAnnouncementPinned,
                                onDeleteAnnouncement = { deletingAnnouncement = it },
                                onLoadSampleAnnouncements = viewModel::seedSampleAnnouncements,
                                onNotify = viewModel::showMessage,
                                complaintsState = complaintsState,
                                agendaRsvps = agendaRsvps,
                                activeSession = activeRbacSession,
                                onToggleAgendaRsvp = viewModel::toggleAgendaRsvp,
                                onSaveComplaint = viewModel::saveComplaint,
                                onDeleteComplaint = { id -> viewModel.deleteComplaint(id) }
                            )
                            activeTab == MainTab.SURAT -> AdministrasiSuratScreen(
                                lettersState = lettersState,
                                letterConfig = letterConfig,
                                residents = residents,
                                filter = filterState,
                                maskSensitive = maskSensitive,
                                isBusy = isBusy,
                                onRetry = viewModel::retryLettersObservation,
                                onSearchChange = viewModel::updateSearchQuery,
                                onLetterTypeToggle = viewModel::toggleLetterTypeFilter,
                                onApprovalFilterToggle = viewModel::toggleLetterApprovalFilter,
                                onToggleOnlineOnly = viewModel::toggleLetterOnlineOnly,
                                onClearFilters = viewModel::clearAllFilters,
                                onCreateLetter = { mode ->
                                    editingLetter = null
                                    letterSubmissionMode = mode
                                    preselectedResidentForLetter = null
                                    showLetterForm = true
                                },
                                onEditLetter = {
                                    editingLetter = it
                                    letterSubmissionMode = it.submissionModeEnum()
                                    preselectedResidentForLetter = null
                                    showLetterForm = true
                                },
                                onPreviewQrLetter = { previewingLetter = it },
                                onOpenApprovalDialog = { approvingLetter = it },
                                onViewAttachment = { viewingLetterAttachment = it },
                                onToggleDigitalSign = { letter, signed ->
                                    viewModel.setLetterDigitalSignature(letter, signed)
                                },
                                onDeleteLetter = { deletingLetter = it },
                                onOpenTemplateConfig = { showLetterTemplateConfig = true },
                                onOpenVerifier = { _ -> showQrVerifier = true },
                                onLoadSampleLetters = viewModel::seedSampleLetters,
                                onNotify = viewModel::showMessage,
                                canCreatePengurusLetter = canCreateData,
                                canSubmitOnline = canSubmitLetter,
                                canEdit = canEditData,
                                canDelete = canDeleteData,
                                canApprove = canApproveWorkflow,
                                canManageTemplates = canManageSettings
                            )
                            activeTab == MainTab.KEUANGAN -> KeuanganIuranScreen(
                                duesState = duesState,
                                cashTransactionsState = cashTransactionsState,
                                duesConfig = duesConfig,
                                households = households,
                                activeSubTab = activeKeuanganSubTab,
                                isBusy = isBusy,
                                onSelectSubTab = viewModel::selectKeuanganSubTab,
                                onRetry = viewModel::retryFinanceObservation,
                                onSaveDuesConfig = viewModel::saveDuesConfig,
                                onGenerateMonthlyDues = viewModel::generateMonthlyDues,
                                onSaveDuesRecord = viewModel::saveDuesRecord,
                                onRecordDuesPayment = viewModel::recordDuesPayment,
                                onVerifyDuesPayment = { dues, approve ->
                                    viewModel.verifyDuesPayment(dues, approve)
                                },
                                onDeleteDuesRecord = viewModel::deleteDuesRecord,
                                onSaveCashTransaction = viewModel::saveCashTransaction,
                                onApproveCashTransaction = viewModel::approveCashTransaction,
                                onDeleteCashTransaction = viewModel::deleteCashTransaction,
                                onLoadSampleFinance = viewModel::seedSampleFinanceData,
                                onNotify = viewModel::showMessage,
                                openCashTxRequestNonce = openCashTxRequestNonce,
                                canCreateOrEdit = canCreateData && canEditData,
                                canDelete = canDeleteData,
                                canApproveOrVerify = canApproveWorkflow,
                                canManageConfig = canManageSettings,
                                canPayDues = canPayDues
                            )
                            activeTab == MainTab.RBAC -> RbacAdminScreen(
                                usersState = rbacUsersState,
                                logsState = activityLogsState,
                                activeSession = activeRbacSession,
                                isBusy = isBusy,
                                onCreateUser = { name, email, pass, role, done ->
                                    viewModel.registerRbacUser(
                                        fullName = name,
                                        email = email,
                                        rawPassword = pass,
                                        requestedRole = role,
                                        createdByAdmin = true,
                                        onSuccess = done
                                    )
                                },
                                onChangeRole = viewModel::updateRbacUserRole,
                                onToggleActive = viewModel::toggleRbacUserActive,
                                onUnlockAccount = viewModel::unlockRbacAccount,
                                onDeleteUser = { target -> viewModel.deleteRbacUser(target) },
                                onOpenLoginDialog = { showRbacLoginDialog = true }
                            )
                            householdsState is UiState.Loading || residentsState is UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Memuat data RT 02 RW 08...")
                                }
                            }
                            householdsState is UiState.Error -> {
                                ErrorBannerBox((householdsState as UiState.Error).message)
                            }
                            residentsState is UiState.Error -> {
                                ErrorBannerBox((residentsState as UiState.Error).message)
                            }
                            else -> {
                                when (activeTab) {
                                    MainTab.DASHBOARD, MainTab.WARGA, MainTab.KOMUNIKASI, MainTab.SURAT, MainTab.KEUANGAN, MainTab.RBAC -> Unit
                                    MainTab.KLASIFIKASI -> KlasifikasiKhususScreen(
                                        residents = residents,
                                        households = households,
                                        filter = filterState,
                                        onlyPriority = klasifikasiOnlyPriority,
                                        maskSensitive = maskSensitive,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onCategoryToggle = viewModel::toggleKlasifikasiKategoriFilter,
                                        onOnlyPriorityChange = viewModel::setKlasifikasiOnlyPriority,
                                        onClearFilters = viewModel::clearAllFilters,
                                        onToggleMask = viewModel::toggleMaskSensitiveDigits,
                                        onManageClassification = { classifyingResident = it },
                                        onViewResident = { detailResident = it },
                                        canEdit = canEditData
                                    )
                                    MainTab.KK -> KkScreen(
                                        households = viewModel.filterHouseholds(households, filterState),
                                        allResidents = residents,
                                        filter = filterState,
                                        maskSensitive = maskSensitive,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onStatusRumahToggle = viewModel::toggleStatusRumahFilter,
                                        onClearFilters = viewModel::clearAllFilters,
                                        onAddKk = {
                                            editingHousehold = null
                                            showHouseholdForm = true
                                        },
                                        onViewKk = { detailHousehold = it },
                                        onEditKk = {
                                            editingHousehold = it
                                            showHouseholdForm = true
                                        },
                                        onDeleteKk = { deletingHousehold = it },
                                        onSwitchToWarga = { viewModel.selectTab(MainTab.WARGA) },
                                        canCreate = canCreateData,
                                        canEdit = canEditData,
                                        canDelete = canDeleteData
                                    )
                                    MainTab.TRANSFER -> CsvTransferScreen(
                                        households = households,
                                        residents = residents,
                                        announcementsCount = announcements.size,
                                        lettersCount = letters.size,
                                        duesCount = duesList.size,
                                        cashTransactionsCount = cashTransactions.size,
                                        sampleCount = sampleRecordCount,
                                        maskSensitive = maskSensitive,
                                        isBusy = isBusy,
                                        onToggleMask = viewModel::toggleMaskSensitiveDigits,
                                        onImportCsvText = viewModel::importFromCsvText,
                                        onRequestBackupExport = viewModel::exportFirestoreBackupJson,
                                        onRestoreBackupPackage = viewModel::restoreFirestoreBackup,
                                        onDeleteSampleData = { showDeleteAllSampleConfirm = true },
                                        onLoadSampleData = viewModel::seedSampleData,
                                        onNotify = viewModel::showMessage
                                    )
                                }
                            }
                        }
                    }
                }

                if (!useRail) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        visibleBottomTabs.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = null) },
                                label = { Text(tabLabel(tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showHouseholdForm) {
        HouseholdFormDialog(
            initial = editingHousehold,
            existingHouseholds = households,
            existingResidents = residents,
            isBusy = isBusy,
            onSave = { kk ->
                viewModel.saveHousehold(kk) {
                    showHouseholdForm = false
                    editingHousehold = null
                }
            },
            onSaveResident = { resident ->
                viewModel.saveResident(resident) {
                    showHouseholdForm = false
                    editingHousehold = null
                }
            },
            onDismiss = {
                showHouseholdForm = false
                editingHousehold = null
            }
        )
    }

    if (showResidentForm) {
        ResidentFormDialog(
            initial = editingResident,
            preselectedKk = preselectedKkForResident,
            households = households,
            existingResidents = residents,
            isBusy = isBusy,
            onSave = { resident ->
                viewModel.saveResident(resident) {
                    showResidentForm = false
                    editingResident = null
                    preselectedKkForResident = null
                }
            },
            onSaveHousehold = { kk ->
                viewModel.saveHousehold(kk) {
                    showResidentForm = false
                    editingResident = null
                    preselectedKkForResident = null
                }
            },
            onDismiss = {
                showResidentForm = false
                editingResident = null
                preselectedKkForResident = null
            }
        )
    }

    detailHousehold?.let { kk ->
        val members = residents.filter {
            (it.kkId.isNotBlank() && it.kkId == kk.id) || it.nomorKk == kk.nomorKk
        }
        HouseholdDetailDialog(
            household = kk,
            members = members,
            maskSensitive = maskSensitive,
            onAddMember = {
                detailHousehold = null
                editingResident = null
                preselectedKkForResident = kk
                showResidentForm = true
            },
            onEdit = {
                detailHousehold = null
                editingHousehold = kk
                showHouseholdForm = true
            },
            onDelete = {
                detailHousehold = null
                deletingHousehold = kk
            },
            onMemberClick = { member ->
                detailHousehold = null
                detailResident = member
            },
            onDismiss = { detailHousehold = null },
            canAddMember = canCreateData,
            canEdit = canEditData,
            canDelete = canDeleteData
        )
    }

    detailResident?.let { res ->
        val linkedKk = households.firstOrNull {
            (res.kkId.isNotBlank() && it.id == res.kkId) || it.nomorKk == res.nomorKk
        }
        ResidentDetailDialog(
            resident = res,
            linkedHousehold = linkedKk,
            maskSensitive = maskSensitive,
            onEdit = {
                detailResident = null
                editingResident = res
                preselectedKkForResident = null
                showResidentForm = true
            },
            onDelete = {
                detailResident = null
                deletingResident = res
            },
            onCreateLetter = {
                detailResident = null
                editingLetter = null
                letterSubmissionMode = LetterSubmissionMode.PENGURUS
                preselectedResidentForLetter = res
                showLetterForm = true
            },
            onDismiss = { detailResident = null },
            canEdit = canEditData,
            canDelete = canDeleteData
        )
    }

    deletingResident?.let { res ->
        DeleteConfirmDialog(
            title = "Hapus Data Warga",
            message = "Yakin ingin menghapus data warga atas nama ${res.namaLengkap}?",
            onConfirm = {
                val id = res.id
                deletingResident = null
                viewModel.deleteResident(id)
            },
            onDismiss = { deletingResident = null }
        )
    }

    classifyingResident?.let { res ->
        KlasifikasiKhususDialog(
            resident = res,
            isBusy = isBusy,
            onSave = { lansia, balitaPosyandu, disabilitas, penerimaBansos, jenisBansos, catatanKhusus ->
                val targetId = res.id
                viewModel.saveResidentSpecialClassification(
                    residentId = targetId,
                    lansia = lansia,
                    balitaPosyandu = balitaPosyandu,
                    disabilitas = disabilitas,
                    penerimaBansos = penerimaBansos,
                    jenisBansos = jenisBansos,
                    catatanKhusus = catatanKhusus
                ) {
                    classifyingResident = null
                }
            },
            onDismiss = { classifyingResident = null }
        )
    }

    deletingHousehold?.let { kk ->
        val linkedCount = residents.count {
            (it.kkId.isNotBlank() && it.kkId == kk.id) || it.nomorKk == kk.nomorKk
        }
        AlertDialog(
            onDismissRequest = { deletingHousehold = null },
            title = { Text("Hapus Kartu Keluarga") },
            text = {
                Text(
                    if (linkedCount > 0) {
                        "KK atas nama ${kk.kepalaKeluarga} memiliki $linkedCount anggota keluarga terdaftar. Pilih cara penghapusan:"
                    } else {
                        "Yakin ingin menghapus data KK atas nama ${kk.kepalaKeluarga}?"
                    }
                )
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (linkedCount > 0) {
                        Button(
                            onClick = {
                                val id = kk.id
                                deletingHousehold = null
                                viewModel.deleteHousehold(id, deleteLinkedResidents = true)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hapus KK & $linkedCount Anggota")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val id = kk.id
                            deletingHousehold = null
                            viewModel.deleteHousehold(id, deleteLinkedResidents = false)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (linkedCount > 0) "Hapus KK Saja" else "Hapus KK")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingHousehold = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showAnnouncementForm) {
        AnnouncementFormDialog(
            initial = editingAnnouncement,
            isBusy = isBusy,
            onSave = { announcement ->
                viewModel.saveAnnouncement(announcement) {
                    showAnnouncementForm = false
                    editingAnnouncement = null
                }
            },
            onDismiss = {
                showAnnouncementForm = false
                editingAnnouncement = null
            }
        )
    }

    deletingAnnouncement?.let { item ->
        DeleteConfirmDialog(
            title = "Hapus Pengumuman RT",
            message = "Yakin ingin menghapus pengumuman \"${item.judul}\" dari papan informasi digital?",
            onConfirm = {
                val id = item.id
                deletingAnnouncement = null
                viewModel.deleteAnnouncement(id)
            },
            onDismiss = { deletingAnnouncement = null }
        )
    }

    if (showLetterForm) {
        CoverLetterFormDialog(
            initial = editingLetter,
            initialSubmissionMode = letterSubmissionMode,
            preselectedResident = preselectedResidentForLetter,
            existingLetters = letters,
            letterConfig = letterConfig,
            residents = residents,
            households = households,
            isBusy = isBusy,
            onSave = { letter ->
                viewModel.saveLetter(letter) {
                    showLetterForm = false
                    editingLetter = null
                    preselectedResidentForLetter = null
                }
            },
            onDismiss = {
                showLetterForm = false
                editingLetter = null
                preselectedResidentForLetter = null
            }
        )
    }

    previewingLetter?.let { initialPreview ->
        val livePreview = letters.firstOrNull { it.id == initialPreview.id } ?: initialPreview
        LetterPreviewQrDialog(
            letter = livePreview,
            letterConfig = letterConfig,
            onToggleSign = { signed ->
                viewModel.setLetterDigitalSignature(livePreview, signed)
            },
            onRequestApproval = {
                approvingLetter = livePreview
            },
            onViewAttachment = {
                viewingLetterAttachment = livePreview
            },
            onNotify = viewModel::showMessage,
            onDismiss = { previewingLetter = null },
            canApprove = canApproveWorkflow
        )
    }

    approvingLetter?.let { target ->
        val liveTarget = letters.firstOrNull { it.id == target.id } ?: target
        LetterApprovalDialog(
            letter = liveTarget,
            ketuaRtName = letterConfig.namaKetuaRt,
            isBusy = isBusy,
            onApprove = { catatan, autoSignQr ->
                viewModel.approveLetter(
                    letter = liveTarget,
                    approve = true,
                    catatan = catatan,
                    autoSignQr = autoSignQr
                ) {
                    approvingLetter = null
                }
            },
            onReject = { catatan ->
                viewModel.approveLetter(
                    letter = liveTarget,
                    approve = false,
                    catatan = catatan,
                    autoSignQr = false
                ) {
                    approvingLetter = null
                }
            },
            onViewAttachment = {
                viewingLetterAttachment = liveTarget
            },
            onDismiss = { approvingLetter = null }
        )
    }

    viewingLetterAttachment?.let { target ->
        LetterAttachmentViewerDialog(
            letter = target,
            onDismiss = { viewingLetterAttachment = null }
        )
    }

    if (showLetterTemplateConfig) {
        LetterTemplateConfigDialog(
            initial = letterConfig,
            isBusy = isBusy,
            onSave = { updated ->
                viewModel.saveLetterConfig(updated) {
                    showLetterTemplateConfig = false
                }
            },
            onDismiss = { showLetterTemplateConfig = false }
        )
    }

    if (showQrVerifier) {
        QrSignatureVerifyDialog(
            letters = letters,
            letterConfig = letterConfig,
            onInspectLetter = { matched ->
                showQrVerifier = false
                previewingLetter = matched
            },
            onDismiss = { showQrVerifier = false }
        )
    }

    if (showPendingApprovalsDialog && canApproveWorkflow) {
        val pendingLetters = letters.filter { it.approvalStatusEnum() == LetterApprovalStatus.MENUNGGU }
        val pendingExpenses = cashTransactions.filter {
            it.tipeEnum() == CashFlowType.PENGELUARAN &&
                it.persetujuanEnum() == ExpenseApprovalStatus.MENUNGGU
        }
        val pendingDues = duesList.filter { it.verifikasiEnum() == TreasurerVerifyStatus.MENUNGGU }

        PendingApprovalsDialog(
            pendingLetters = pendingLetters,
            pendingExpenses = pendingExpenses,
            pendingDues = pendingDues,
            isBusy = isBusy,
            onReviewLetter = { targetLetter ->
                showPendingApprovalsDialog = false
                approvingLetter = targetLetter
            },
            onApproveExpense = { tx, approve ->
                viewModel.approveCashTransaction(tx, approve)
            },
            onVerifyDues = { dues, approve ->
                viewModel.verifyDuesPayment(dues, approve)
            },
            onOpenSuratPending = {
                showPendingApprovalsDialog = false
                viewModel.openSuratWithPendingApproval()
            },
            onOpenBukuKas = {
                showPendingApprovalsDialog = false
                viewModel.openKeuangan(KeuanganSubTab.BUKU_KAS)
            },
            onOpenIuran = {
                showPendingApprovalsDialog = false
                viewModel.openKeuangan(KeuanganSubTab.IURAN)
            },
            onDismiss = { showPendingApprovalsDialog = false }
        )
    }

    deletingLetter?.let { item ->
        DeleteConfirmDialog(
            title = "Hapus Surat Pengantar",
            message = "Yakin ingin menghapus surat nomor ${item.nomorSurat} atas nama ${item.namaWarga}?",
            onConfirm = {
                val id = item.id
                deletingLetter = null
                viewModel.deleteLetter(id)
            },
            onDismiss = { deletingLetter = null }
        )
    }

    if (showDeleteAllSampleConfirm) {
        DeleteConfirmDialog(
            title = "Hapus Semua Data Contoh",
            message = "Seluruh data contoh awal (KK, Warga, Pengumuman & Surat bertanda Data Contoh) akan dihapus permanen. Data asli yang Anda tambahkan tidak akan terhapus.",
            confirmLabel = "Hapus Data Contoh",
            onConfirm = {
                showDeleteAllSampleConfirm = false
                viewModel.deleteAllSampleData()
            },
            onDismiss = { showDeleteAllSampleConfirm = false }
        )
    }

    if (showProfilePasswordDialog) {
        val currentRbacAccount = rbacUsers.firstOrNull {
            (activeRbacSession.accountId.isNotBlank() && it.id == activeRbacSession.accountId) ||
                it.email.equals(activeRbacSession.email, ignoreCase = true)
        }
        RbacProfilePasswordDialog(
            session = activeRbacSession,
            account = currentRbacAccount,
            isBusy = isBusy,
            onChangePassword = { oldPw, newPw, done ->
                viewModel.changeOwnPassword(oldPw, newPw, onSuccess = done)
            },
            onSwitchAccount = {
                showProfilePasswordDialog = false
                showRbacLoginDialog = true
            },
            onLogoutJwt = {
                showProfilePasswordDialog = false
                viewModel.logoutRbacSession()
            },
            onDismiss = { showProfilePasswordDialog = false }
        )
    }

    if (isRbacLoginGateOpen || showRbacLoginDialog) {
        RbacLoginRegisterDialog(
            users = rbacUsers,
            activeSession = activeRbacSession,
            isBusy = isBusy,
            mustAuthenticate = isRbacLoginGateOpen,
            onLogin = { email, pw, done ->
                viewModel.loginRbac(email, pw) {
                    done()
                    showRbacLoginDialog = false
                }
            },
            onRegister = { name, email, pw, done ->
                viewModel.registerRbacUser(
                    fullName = name,
                    email = email,
                    rawPassword = pw,
                    requestedRole = UserRole.VIEWER,
                    createdByAdmin = false,
                    onSuccess = done
                )
            },
            onRequestResetToken = { email, onTokenIssued ->
                viewModel.requestPasswordReset(email, onTokenIssued)
            },
            onCompleteReset = { email, token, newPw, done ->
                viewModel.completePasswordReset(email, token, newPw, onSuccess = done)
            },
            onContinueAsGoogleOwner = {
                showRbacLoginDialog = false
                viewModel.switchToGoogleOwnerSession()
            },
            onDismiss = {
                if (!isRbacLoginGateOpen) {
                    showRbacLoginDialog = false
                }
            }
        )
    }
}

@Composable
private fun ErrorBannerBox(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Terjadi Kesalahan Memuat Data",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val BottomBarTabs = listOf(
    MainTab.DASHBOARD,
    MainTab.WARGA,
    MainTab.KLASIFIKASI,
    MainTab.KOMUNIKASI,
    MainTab.SURAT
)

private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.DASHBOARD -> "Beranda"
    MainTab.WARGA -> "Warga"
    MainTab.KLASIFIKASI -> "Prioritas"
    MainTab.KOMUNIKASI -> "Info RT"
    MainTab.SURAT -> "Surat"
    MainTab.KEUANGAN -> "Keuangan"
    MainTab.KK -> "Data KK"
    MainTab.TRANSFER -> "Backup"
    MainTab.RBAC -> "Akses"
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.DASHBOARD -> if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
    MainTab.WARGA -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
    MainTab.KLASIFIKASI -> if (selected) Icons.Filled.HealthAndSafety else Icons.Outlined.HealthAndSafety
    MainTab.KOMUNIKASI -> if (selected) Icons.Filled.Campaign else Icons.Outlined.Campaign
    MainTab.SURAT -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
    MainTab.KEUANGAN -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    MainTab.KK -> if (selected) Icons.Filled.HomeWork else Icons.Outlined.HomeWork
    MainTab.TRANSFER -> if (selected) Icons.Filled.ImportExport else Icons.Outlined.ImportExport
    MainTab.RBAC -> if (selected) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings
}
