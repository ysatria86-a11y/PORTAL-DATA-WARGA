package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ActiveRbacSession
import com.example.data.model.ActivityLogEntry
import com.example.data.model.RbacPermission
import com.example.data.model.RbacPolicy
import com.example.data.model.RbacUserAccount
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.security.RbacSecurityManager
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.EmptyDataState
import com.example.ui.components.PasswordComplexityChecklist
import com.example.ui.theme.MonoNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class RbacAdminSubTab(val label: String) {
    USERS("Kelola User"),
    MATRIX("Role & Hak Akses"),
    LOGS("Log Aktivitas")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RbacAdminScreen(
    usersState: UiState<List<RbacUserAccount>>,
    logsState: UiState<List<ActivityLogEntry>>,
    activeSession: ActiveRbacSession,
    isBusy: Boolean,
    onCreateUser: (fullName: String, email: String, password: String, role: UserRole, onDone: () -> Unit) -> Unit,
    onChangeRole: (RbacUserAccount, UserRole) -> Unit,
    onToggleActive: (RbacUserAccount) -> Unit,
    onUnlockAccount: (RbacUserAccount) -> Unit,
    onDeleteUser: (RbacUserAccount) -> Unit,
    onOpenLoginDialog: () -> Unit
) {
    if (!activeSession.hasPermission(RbacPermission.MANAGE_USERS)) {
        EmptyDataState(
            icon = Icons.Filled.Security,
            title = "Akses Dibatasi (Khusus Admin)",
            description = "Role ${activeSession.role.badgeLabel} tidak memiliki izin untuk mengelola user atau melihat log aktivitas keamanan."
        )
        return
    }

    var activeSubTab by remember { mutableStateOf(RbacAdminSubTab.USERS) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var deletingUser by remember { mutableStateOf<RbacUserAccount?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = RbacAdminSubTab.entries.indexOf(activeSubTab),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RbacAdminSubTab.entries.forEach { tab ->
                Tab(
                    selected = activeSubTab == tab,
                    onClick = { activeSubTab = tab },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when (tab) {
                                    RbacAdminSubTab.USERS -> Icons.Filled.AdminPanelSettings
                                    RbacAdminSubTab.MATRIX -> Icons.Filled.Shield
                                    RbacAdminSubTab.LOGS -> Icons.Filled.History
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    modifier = Modifier.testTag("rbac_admin_tab_${tab.name.lowercase()}")
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (activeSubTab) {
            RbacAdminSubTab.USERS -> {
                when (usersState) {
                    is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> EmptyDataState(
                        icon = Icons.Filled.Security,
                        title = "Gagal Memuat Daftar User",
                        description = usersState.message
                    )
                    is UiState.Success -> {
                        val users = usersState.data
                        RbacUsersTabContent(
                            users = users,
                            activeSession = activeSession,
                            isBusy = isBusy,
                            onAddUser = { showCreateUserDialog = true },
                            onOpenLoginDialog = onOpenLoginDialog,
                            onChangeRole = onChangeRole,
                            onToggleActive = onToggleActive,
                            onUnlockAccount = onUnlockAccount,
                            onDeleteUser = { deletingUser = it }
                        )
                    }
                }
            }

            RbacAdminSubTab.MATRIX -> RbacPermissionMatrixContent()

            RbacAdminSubTab.LOGS -> {
                when (logsState) {
                    is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> EmptyDataState(
                        icon = Icons.Filled.History,
                        title = "Gagal Memuat Log Aktivitas",
                        description = logsState.message
                    )
                    is UiState.Success -> RbacActivityLogsContent(logs = logsState.data)
                }
            }
        }
    }

    if (showCreateUserDialog) {
        AdminCreateUserDialog(
            isBusy = isBusy,
            onCreate = { fullName, email, password, role ->
                onCreateUser(fullName, email, password, role) {
                    showCreateUserDialog = false
                }
            },
            onDismiss = { showCreateUserDialog = false }
        )
    }

    deletingUser?.let { target ->
        DeleteConfirmDialog(
            title = "Hapus Akun Pengguna",
            message = "Yakin ingin menghapus akun ${target.fullName} (${target.email}) beserta sesi aksesnya?",
            onConfirm = {
                deletingUser = null
                onDeleteUser(target)
            },
            onDismiss = { deletingUser = null }
        )
    }
}

@Composable
private fun RbacUsersTabContent(
    users: List<RbacUserAccount>,
    activeSession: ActiveRbacSession,
    isBusy: Boolean,
    onAddUser: () -> Unit,
    onOpenLoginDialog: () -> Unit,
    onChangeRole: (RbacUserAccount, UserRole) -> Unit,
    onToggleActive: (RbacUserAccount) -> Unit,
    onUnlockAccount: (RbacUserAccount) -> Unit,
    onDeleteUser: (RbacUserAccount) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(users, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) users else users.filter {
            it.fullName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.role.lowercase().contains(q)
        }
    }
    val now = System.currentTimeMillis()
    val adminCount = users.count { it.roleEnum() == UserRole.ADMIN }
    val editorCount = users.count { it.roleEnum() == UserRole.EDITOR }
    val viewerCount = users.count { it.roleEnum() == UserRole.VIEWER }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rbac_users_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Manajemen Akun & Role Pengguna (RBAC)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Admin: $adminCount • Editor/Staff: $editorCount • Viewer/Warga: $viewerCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAddUser,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rbac_add_user_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah User")
                        }
                        OutlinedButton(
                            onClick = onOpenLoginDialog,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("rbac_open_login_gate_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Uji Login Role")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Cari nama, email, atau role...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rbac_user_search_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }

        items(filtered, key = { it.id.ifBlank { it.email } }) { user ->
            val role = user.roleEnum()
            val isLocked = RbacSecurityManager.isAccountLocked(user, now)
            val isSelf = user.id == activeSession.accountId || user.email.equals(activeSession.email, ignoreCase = true)

            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (isSelf) 1.5.dp else 1.dp,
                    color = if (isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.testTag("rbac_user_card_${user.id}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (user.isPrimaryOwner) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Pemilik",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (isSelf) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "Aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = buildString {
                                    append(if (user.isActive) "Status: Aktif" else "Status: Dinonaktifkan")
                                    if (isLocked) {
                                        append(" • Terkunci (${RbacSecurityManager.remainingLockSeconds(user, now)} dtk)")
                                    } else if (user.failedLoginAttempts > 0) {
                                        append(" • Gagal login ${user.failedLoginAttempts}/5")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLocked || !user.isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!user.isPrimaryOwner) {
                            Switch(
                                checked = user.isActive,
                                onCheckedChange = { onToggleActive(user) },
                                enabled = !isBusy
                            )
                        }
                    }

                    Text(
                        text = "Ubah Role Pengguna:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserRole.entries.forEach { candidateRole ->
                            FilterChip(
                                selected = role == candidateRole,
                                onClick = {
                                    if (role != candidateRole) {
                                        onChangeRole(user, candidateRole)
                                    }
                                },
                                enabled = !isBusy && (!user.isPrimaryOwner || candidateRole == UserRole.ADMIN),
                                label = { Text(candidateRole.badgeLabel) },
                                modifier = Modifier.testTag("role_chip_${user.id}_${candidateRole.code.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLocked || user.failedLoginAttempts > 0) {
                            OutlinedButton(
                                onClick = { onUnlockAccount(user) },
                                enabled = !isBusy,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buka Kunci")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        if (!user.isPrimaryOwner && !isSelf) {
                            IconButton(
                                onClick = { onDeleteUser(user) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("delete_rbac_user_${user.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Hapus akun ${user.email}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RbacPermissionMatrixContent() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rbac_matrix_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(UserRole.entries) { role ->
            val perms = RbacPolicy.permissionsFor(role)
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = role.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${perms.size} Izin",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = role.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RbacPermission.entries.forEach { perm ->
                            val granted = perm in perms
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (granted) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = if (granted) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = perm.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (granted) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        }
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

@Composable
private fun RbacActivityLogsContent(logs: List<ActivityLogEntry>) {
    var query by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("id", "ID")) }
    val filtered = remember(logs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) logs else logs.filter {
            it.actorEmail.lowercase().contains(q) ||
                it.actorName.lowercase().contains(q) ||
                it.action.lowercase().contains(q) ||
                it.target.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("rbac_logs_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Filter log (aksi, user, DENIED, LOCKED)...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyDataState(
                    icon = Icons.Filled.History,
                    title = "Belum Ada Catatan Aktivitas",
                    description = "Aktivitas login, pembuatan/perubahan akun, persetujuan, serta upaya akses ditolak akan tercatat otomatis di sini."
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { "${it.timestampMillis}_${it.action}" } }) { log ->
                val (badgeBg, badgeFg) = when (log.status.uppercase()) {
                    "SUCCESS" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                    "DENIED", "LOCKED" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.action,
                                style = MonoNumberStyle,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = log.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (log.target.isNotBlank()) {
                            Text(
                                text = log.target,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${log.actorName.ifBlank { log.actorEmail }} (${log.actorRole}) • ${fmt.format(Date(log.timestampMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCreateUserDialog(
    isBusy: Boolean,
    onCreate: (fullName: String, email: String, password: String, role: UserRole) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(enabled = !isBusy, onBack = onDismiss)

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.EDITOR) }
    var showPassword by remember { mutableStateOf(false) }

    val validation = remember(password) {
        RbacSecurityManager.validatePasswordComplexity(password)
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tambah Akun Pengguna Baru",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it.take(120) },
                        label = { Text("Nama Lengkap *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(120) },
                        label = { Text("Email *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(100) },
                        label = { Text("Password Awal *") },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Tampilkan password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PasswordComplexityChecklist(validation = validation)

                    Text(
                        text = "Pilih Role Hak Akses:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                label = { Text(role.badgeLabel) }
                            )
                        }
                    }
                    Text(
                        text = selectedRole.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = { onCreate(fullName, email, password, selectedRole) },
                        enabled = !isBusy && fullName.isNotBlank() && email.contains("@") && validation.isValid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rbac_admin_create_submit"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buat Akun")
                    }
                }
            }
        }
    }
}
