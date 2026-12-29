package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AddHome
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.AgeGroup
import com.example.data.model.AnnouncementCategory
import com.example.data.model.DashboardSummary
import com.example.data.model.FinanceReportHelper
import com.example.data.model.JenisKelamin
import com.example.data.model.KlasifikasiKategori
import com.example.data.model.RbacPermission
import com.example.data.model.RbacPolicy
import com.example.data.model.StatusRumah
import com.example.data.model.StatusTinggal
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.data.repository.WargaRepository
import com.example.ui.components.AgeDistributionChartCard
import com.example.ui.components.PrivacyNoticeBanner
import com.example.ui.components.ProportionBar
import com.example.ui.components.SektorLogoBadge
import com.example.ui.components.StatMetricCard
import com.example.ui.viewmodel.KeuanganSubTab
import com.example.ui.viewmodel.WargaViewModel
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Self-contained DashboardScreen connected directly to real-time Firestore counts
 * via WargaViewModel (keyed by authenticated currentUserId).
 */
@Composable
fun DashboardScreen(
    currentUserId: String,
    onAddKkClick: () -> Unit = {},
    onAddResidentClick: () -> Unit = {},
    onNewLetterRequestClick: () -> Unit = {},
    onAddTransactionClick: () -> Unit = {},
    onViewPendingApprovalsClick: () -> Unit = {},
    onOpenQrVerifyClick: () -> Unit = {},
    onOpenWargaTab: () -> Unit = {},
    onOpenKlasifikasiTab: () -> Unit = {},
    onOpenKomunikasiTab: () -> Unit = {},
    onOpenSuratTab: () -> Unit = {},
    onOpenKeuanganTab: (KeuanganSubTab) -> Unit = {},
    onOpenKkTab: () -> Unit = {},
    onOpenTransferTab: () -> Unit = {},
    onFilterWargaClick: (StatusTinggal?, JenisKelamin?) -> Unit = { _, _ -> onOpenWargaTab() },
    onFilterKlasifikasiClick: (KlasifikasiKategori?) -> Unit = { onOpenKlasifikasiTab() },
    onFilterAgeGroupClick: (AgeGroup) -> Unit = { onOpenWargaTab() },
    onFilterKkClick: (StatusRumah?) -> Unit = { onOpenKkTab() },
    activeRole: UserRole = UserRole.ADMIN,
    activeUserName: String = "Pengurus RT 02",
    onOpenRbacTab: () -> Unit = {},
    onOpenProfileDialog: () -> Unit = {}
) {
    val viewModel: WargaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY tidak ditemukan"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WargaViewModel(WargaRepository(db), currentUserId)
            }
        }
    )

    val uiState by viewModel.dashboardUiState.collectAsStateWithLifecycle()
    val maskSensitive by viewModel.maskSensitiveDigits.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    DashboardScreen(
        uiState = uiState,
        maskSensitive = maskSensitive,
        isBusy = isBusy,
        onRetry = viewModel::retryDashboardObservation,
        onToggleMask = viewModel::toggleMaskSensitiveDigits,
        onAddKkClick = onAddKkClick,
        onAddResidentClick = onAddResidentClick,
        onNewLetterRequestClick = onNewLetterRequestClick,
        onAddTransactionClick = onAddTransactionClick,
        onViewPendingApprovalsClick = onViewPendingApprovalsClick,
        onOpenQrVerifyClick = onOpenQrVerifyClick,
        onOpenWargaTab = onOpenWargaTab,
        onOpenKlasifikasiTab = onOpenKlasifikasiTab,
        onOpenKomunikasiTab = onOpenKomunikasiTab,
        onOpenSuratTab = onOpenSuratTab,
        onOpenKeuanganTab = onOpenKeuanganTab,
        onOpenKkTab = onOpenKkTab,
        onOpenTransferTab = onOpenTransferTab,
        onFilterWargaClick = onFilterWargaClick,
        onFilterKlasifikasiClick = onFilterKlasifikasiClick,
        onFilterAgeGroupClick = onFilterAgeGroupClick,
        onFilterKkClick = onFilterKkClick,
        onDeleteSampleData = viewModel::deleteAllSampleData,
        onLoadSampleData = viewModel::seedSampleData,
        activeRole = activeRole,
        activeUserName = activeUserName,
        onOpenRbacTab = onOpenRbacTab,
        onOpenProfileDialog = onOpenProfileDialog
    )
}

@Composable
fun DashboardScreen(
    uiState: UiState<DashboardSummary>,
    maskSensitive: Boolean,
    isBusy: Boolean,
    onRetry: () -> Unit,
    onToggleMask: () -> Unit,
    onAddKkClick: () -> Unit,
    onAddResidentClick: () -> Unit,
    onNewLetterRequestClick: () -> Unit = {},
    onAddTransactionClick: () -> Unit = {},
    onViewPendingApprovalsClick: () -> Unit = {},
    onOpenQrVerifyClick: () -> Unit = {},
    onOpenWargaTab: () -> Unit,
    onOpenKlasifikasiTab: () -> Unit = {},
    onOpenKomunikasiTab: () -> Unit = {},
    onOpenSuratTab: () -> Unit = {},
    onOpenKeuanganTab: (KeuanganSubTab) -> Unit = {},
    onOpenKkTab: () -> Unit,
    onOpenTransferTab: () -> Unit,
    onFilterWargaClick: (StatusTinggal?, JenisKelamin?) -> Unit,
    onFilterKlasifikasiClick: (KlasifikasiKategori?) -> Unit = { onOpenKlasifikasiTab() },
    onFilterAgeGroupClick: (AgeGroup) -> Unit = { onOpenWargaTab() },
    onFilterKkClick: (StatusRumah?) -> Unit,
    onDeleteSampleData: () -> Unit,
    onLoadSampleData: () -> Unit,
    activeRole: UserRole = UserRole.ADMIN,
    activeUserName: String = "Pengurus RT 02",
    onOpenRbacTab: () -> Unit = {},
    onOpenProfileDialog: () -> Unit = {}
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 700.dp
        when (uiState) {
            is UiState.Loading -> DashboardLoadingState()
            is UiState.Error -> DashboardErrorState(
                message = stateMessage(uiState),
                onRetry = onRetry
            )
            is UiState.Success -> DashboardContent(
                summary = uiState.data,
                isWideLayout = isWideLayout,
                maskSensitive = maskSensitive,
                isBusy = isBusy,
                activeRole = activeRole,
                activeUserName = activeUserName,
                onOpenRbacTab = onOpenRbacTab,
                onOpenProfileDialog = onOpenProfileDialog,
                onToggleMask = onToggleMask,
                onAddKkClick = onAddKkClick,
                onAddResidentClick = onAddResidentClick,
                onNewLetterRequestClick = onNewLetterRequestClick,
                onAddTransactionClick = onAddTransactionClick,
                onViewPendingApprovalsClick = onViewPendingApprovalsClick,
                onOpenQrVerifyClick = onOpenQrVerifyClick,
                onOpenWargaTab = onOpenWargaTab,
                onOpenKlasifikasiTab = onOpenKlasifikasiTab,
                onOpenKomunikasiTab = onOpenKomunikasiTab,
                onOpenSuratTab = onOpenSuratTab,
                onOpenKeuanganTab = onOpenKeuanganTab,
                onOpenKkTab = onOpenKkTab,
                onOpenTransferTab = onOpenTransferTab,
                onFilterWargaClick = onFilterWargaClick,
                onFilterKlasifikasiClick = onFilterKlasifikasiClick,
                onFilterAgeGroupClick = onFilterAgeGroupClick,
                onFilterKkClick = onFilterKkClick,
                onDeleteSampleData = onDeleteSampleData,
                onLoadSampleData = onLoadSampleData
            )
        }
    }
}

private fun stateMessage(errorState: UiState.Error): String = errorState.message

@Composable
private fun DashboardLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(modifier = Modifier.testTag("dashboard_loading_indicator"))
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Menghitung data real-time dari Firestore...",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Total KK, warga, komposisi gender & status tinggal",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DashboardErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Gagal Memuat Ringkasan Firestore",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .height(48.dp)
                .testTag("dashboard_retry_button")
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Muat Ulang")
        }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    isWideLayout: Boolean,
    maskSensitive: Boolean,
    isBusy: Boolean,
    activeRole: UserRole,
    activeUserName: String,
    onOpenRbacTab: () -> Unit,
    onOpenProfileDialog: () -> Unit,
    onToggleMask: () -> Unit,
    onAddKkClick: () -> Unit,
    onAddResidentClick: () -> Unit,
    onNewLetterRequestClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onViewPendingApprovalsClick: () -> Unit,
    onOpenQrVerifyClick: () -> Unit,
    onOpenWargaTab: () -> Unit,
    onOpenKlasifikasiTab: () -> Unit,
    onOpenKomunikasiTab: () -> Unit,
    onOpenSuratTab: () -> Unit,
    onOpenKeuanganTab: (KeuanganSubTab) -> Unit,
    onOpenKkTab: () -> Unit,
    onOpenTransferTab: () -> Unit,
    onFilterWargaClick: (StatusTinggal?, JenisKelamin?) -> Unit,
    onFilterKlasifikasiClick: (KlasifikasiKategori?) -> Unit,
    onFilterAgeGroupClick: (AgeGroup) -> Unit,
    onFilterKkClick: (StatusRumah?) -> Unit,
    onDeleteSampleData: () -> Unit,
    onLoadSampleData: () -> Unit
) {
    val permissions = remember(activeRole) { RbacPolicy.permissionsFor(activeRole) }
    val canViewCitizens = RbacPermission.VIEW_CITIZEN_RECORDS in permissions
    val canCreateData = RbacPermission.CREATE_DATA in permissions
    val canDeleteData = RbacPermission.DELETE_DATA in permissions
    val canApprove = RbacPermission.APPROVE_WORKFLOW in permissions
    val canBackup = RbacPermission.BACKUP_RESTORE in permissions
    val canManageUsers = RbacPermission.MANAGE_USERS in permissions

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale("id", "ID")) }
    val syncTimeText = remember(summary.lastUpdatedMillis) {
        if (summary.lastUpdatedMillis > 0L) {
            "Sinkronisasi real-time • ${timeFormatter.format(Date(summary.lastUpdatedMillis))}"
        } else {
            "Sinkronisasi real-time Firestore"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_content_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Operational Command Card (Navy theme style)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        SektorLogoBadge(
                            size = 64.dp,
                            cornerRadius = 16.dp,
                            innerPadding = 5.dp,
                            contentDescription = "Logo Sektor 2 RT 2026/2031 BPM",
                            modifier = Modifier.testTag("dashboard_hero_logo")
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Kel. Pasir Kuda, Kec. Bogor Barat • RT 02 RW 08",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Administrasi Warga RT 02",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Data aktual: ${summary.totalKk} Kartu Keluarga • ${summary.totalWarga} Warga • ${summary.totalPendatangKontrak} Pendatang",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenProfileDialog,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("hero_role_chip")
                        ) {
                            Text(
                                text = "${activeRole.badgeLabel} • ${activeUserName.take(18)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Text(
                                    text = syncTimeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = if (canViewCitizens) onOpenWargaTab else onOpenProfileDialog,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (canViewCitizens) Icons.Filled.Groups else Icons.Filled.ManageAccounts,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (canViewCitizens) {
                                    "Data Warga & Pencarian Cepat"
                                } else {
                                    "Profil Akun & Ubah Password"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Privacy Notice Banner
        if (canViewCitizens) {
            item {
                PrivacyNoticeBanner(
                    maskEnabled = maskSensitive,
                    onToggleMask = onToggleMask
                )
            }
        }

        // Quick Action Grid for high-frequency tasks
        item {
            QuickActionGridCard(
                summary = summary,
                isWideLayout = isWideLayout,
                canCreateTransaction = canCreateData,
                canViewPendingApprovals = canApprove,
                onNewLetterRequestClick = onNewLetterRequestClick,
                onAddTransactionClick = onAddTransactionClick,
                onViewPendingApprovalsClick = onViewPendingApprovalsClick,
                onOpenQrVerifyClick = onOpenQrVerifyClick
            )
        }

        // Primary Stat Cards Grid (Total KK, Total Citizens, Gender, Pendatang/Kontrak)
        item {
            if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = "Total KK",
                            value = summary.totalKk.toString(),
                            subtitle = "Milik ${summary.kkMilikSendiri} • Kontrak ${summary.kkKontrak} • Kost ${summary.kkKost}",
                            icon = Icons.Filled.HomeWork,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            badgeText = "KK Terdaftar",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total_kk")
                        )
                        StatMetricCard(
                            title = "Total Warga",
                            value = summary.totalWarga.toString(),
                            subtitle = "Tetap ${summary.wargaTetap} • Pindah ${summary.wargaPindah}",
                            icon = Icons.Filled.Groups,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            badgeText = "Data Cloud Aktif",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total_warga")
                        )
                        StatMetricCard(
                            title = "Laki-laki / Perempuan",
                            value = "${summary.totalLakiLaki} / ${summary.totalPerempuan}",
                            subtitle = "${summary.malePercentage}% Laki-laki • ${summary.femalePercentage}% Perempuan",
                            icon = Icons.Filled.Male,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            badgeText = "Komposisi Gender",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_gender_split")
                        )
                        StatMetricCard(
                            title = "Pendatang / Kontrak",
                            value = summary.totalPendatangKontrak.toString(),
                            subtitle = "Status Sementara & penghuni Kontrak/Kost",
                            icon = Icons.Filled.Luggage,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            badgeText = "Sementara & Kost",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_pendatang")
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatMetricCard(
                                title = "Total KK",
                                value = summary.totalKk.toString(),
                                subtitle = "Milik ${summary.kkMilikSendiri} • Kontrak/Kost ${summary.kkKontrak + summary.kkKost}",
                                icon = Icons.Filled.HomeWork,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                badgeText = "KK Terdaftar",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_total_kk")
                            )
                            StatMetricCard(
                                title = "Total Warga",
                                value = summary.totalWarga.toString(),
                                subtitle = "Tetap ${summary.wargaTetap} • Pindah ${summary.wargaPindah}",
                                icon = Icons.Filled.Groups,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                badgeText = "Warga Aktif",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_total_warga")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatMetricCard(
                                title = "Laki-laki",
                                value = summary.totalLakiLaki.toString(),
                                subtitle = "Dari total ${summary.totalWarga} warga",
                                icon = Icons.Filled.Male,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                badgeText = "${summary.malePercentage}% Warga",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_male")
                            )
                            StatMetricCard(
                                title = "Perempuan",
                                value = summary.totalPerempuan.toString(),
                                subtitle = "Dari total ${summary.totalWarga} warga",
                                icon = Icons.Filled.Female,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                badgeText = "${summary.femalePercentage}% Warga",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_female")
                            )
                        }
                        StatMetricCard(
                            title = "Pendatang / Kontrak & Kost",
                            value = summary.totalPendatangKontrak.toString(),
                            subtitle = "Warga berstatus tinggal Sementara atau menempati rumah Kontrak/Kost",
                            icon = Icons.Filled.Luggage,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            badgeText = "Domisili Sementara",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stat_pendatang")
                        )
                    }
                }
        }

        // Gender & Residence Status Breakdown Cards
        item {
            if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GenderBreakdownCard(
                            summary = summary,
                            onSelectGender = { jk -> onFilterWargaClick(null, jk) },
                            modifier = Modifier.weight(1f)
                        )
                        ResidencyBreakdownCard(
                            summary = summary,
                            onSelectStatusTinggal = { st -> onFilterWargaClick(st, null) },
                            onSelectStatusRumah = { sr -> onFilterKkClick(sr) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GenderBreakdownCard(
                            summary = summary,
                            onSelectGender = { jk -> onFilterWargaClick(null, jk) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ResidencyBreakdownCard(
                            summary = summary,
                            onSelectStatusTinggal = { st -> onFilterWargaClick(st, null) },
                            onSelectStatusRumah = { sr -> onFilterKkClick(sr) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
            }
        }

        // Visual Bar Chart: Age Distribution
        item {
            AgeDistributionChartCard(
                ageDistribution = summary.ageDistribution,
                unknownAgeCount = summary.unknownAgeCount,
                onSelectAgeGroup = onFilterAgeGroupClick
            )
        }

        // Special Classifications & Posyandu Summary Card
        if (canViewCitizens) {
            item {
                SpecialClassificationSummaryCard(
                    summary = summary,
                    onSelectKategori = onFilterKlasifikasiClick,
                    onOpenKlasifikasiTab = onOpenKlasifikasiTab
                )
            }
        }

        // Announcements & Activity Agenda Preview Card
        item {
            AnnouncementBoardPreviewCard(
                summary = summary,
                onOpenKomunikasiTab = onOpenKomunikasiTab
            )
        }

        // Digital Cover Letters & QR Verification Summary Card
        item {
            LetterAdminSummaryCard(
                summary = summary,
                onOpenSuratTab = onOpenSuratTab
            )
        }

        // Keuangan & Iuran Warga Summary Card
        item {
            KeuanganIuranSummaryCard(
                summary = summary,
                onOpenKeuangan = onOpenKeuanganTab
            )
        }

        // Icon Widget Menu Grid (Layanan RT & Aksi Cepat)
        item {
            DashboardIconWidgetMenuCard(
                summary = summary,
                isWideLayout = isWideLayout,
                canViewCitizens = canViewCitizens,
                canCreateData = canCreateData,
                canBackup = canBackup,
                canManageUsers = canManageUsers,
                onAddKkClick = onAddKkClick,
                onAddResidentClick = onAddResidentClick,
                onOpenKeuanganTab = onOpenKeuanganTab,
                onOpenWargaTab = onOpenWargaTab,
                onOpenKkTab = onOpenKkTab,
                onOpenKlasifikasiTab = onOpenKlasifikasiTab,
                onOpenKomunikasiTab = onOpenKomunikasiTab,
                onOpenSuratTab = onOpenSuratTab,
                onOpenTransferTab = onOpenTransferTab,
                onOpenRbacTab = onOpenRbacTab
            )
        }

        // Dummy Data Management Card (Admin only because permanent deletion is required)
        if (canCreateData && canDeleteData) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (summary.sampleRecordCount > 0) {
                                "Data Contoh Awal Aktif (${summary.sampleRecordCount} entri)"
                            } else {
                                "Data Contoh Awal"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (summary.sampleRecordCount > 0) {
                                "Data contoh RT 02 RW 08 memudahkan simulasi awal. Hapus seluruh data contoh kapan saja sebelum memasukkan data resmi warga."
                            } else {
                                "Saat ini tidak ada data contoh. Anda dapat memuat ulang data contoh untuk keperluan demo atau pelatihan pengurus."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (summary.sampleRecordCount > 0) {
                                OutlinedButton(
                                    onClick = onDeleteSampleData,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("delete_sample_data_button")
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Hapus Semua Data Contoh")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onLoadSampleData,
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("load_sample_data_button")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Muat Data Contoh")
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
private fun GenderBreakdownCard(
    summary: DashboardSummary,
    onSelectGender: (JenisKelamin) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Distribusi Jenis Kelamin",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ProportionBar(
                segments = listOf(
                    Triple("Laki-laki", summary.totalLakiLaki, MaterialTheme.colorScheme.tertiary),
                    Triple("Perempuan", summary.totalPerempuan, MaterialTheme.colorScheme.secondary)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistributionPill(
                    label = "Laki-laki",
                    count = summary.totalLakiLaki,
                    detail = "${summary.malePercentage}%",
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { onSelectGender(JenisKelamin.LAKI_LAKI) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Perempuan",
                    count = summary.totalPerempuan,
                    detail = "${summary.femalePercentage}%",
                    dotColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onSelectGender(JenisKelamin.PEREMPUAN) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResidencyBreakdownCard(
    summary: DashboardSummary,
    onSelectStatusTinggal: (StatusTinggal) -> Unit,
    onSelectStatusRumah: (StatusRumah) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Status Tinggal Warga & Hunian KK",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ProportionBar(
                segments = listOf(
                    Triple("Tetap", summary.wargaTetap, MaterialTheme.colorScheme.primary),
                    Triple("Sementara", summary.wargaSementara, MaterialTheme.colorScheme.secondary),
                    Triple("Pindah", summary.wargaPindah, MaterialTheme.colorScheme.outline)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistributionPill(
                    label = "Tetap",
                    count = summary.wargaTetap,
                    detail = "Warga",
                    dotColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectStatusTinggal(StatusTinggal.TETAP) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Sementara",
                    count = summary.wargaSementara,
                    detail = "Warga",
                    dotColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onSelectStatusTinggal(StatusTinggal.SEMENTARA) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Pindah",
                    count = summary.wargaPindah,
                    detail = "Warga",
                    dotColor = MaterialTheme.colorScheme.outline,
                    onClick = { onSelectStatusTinggal(StatusTinggal.PINDAH) },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Status Rumah KK (ketuk untuk filter):",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistributionPill(
                    label = "Milik Sendiri",
                    count = summary.kkMilikSendiri,
                    detail = "KK",
                    dotColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectStatusRumah(StatusRumah.MILIK_SENDIRI) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Kontrak",
                    count = summary.kkKontrak,
                    detail = "KK",
                    dotColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onSelectStatusRumah(StatusRumah.KONTRAK) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Kost",
                    count = summary.kkKost,
                    detail = "KK",
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { onSelectStatusRumah(StatusRumah.KOST) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DistributionPill(
    label: String,
    count: Int,
    detail: String,
    dotColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SpecialClassificationSummaryCard(
    summary: DashboardSummary,
    onSelectKategori: (KlasifikasiKategori) -> Unit,
    onOpenKlasifikasiTab: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Klasifikasi Khusus, Posyandu & Bansos",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${summary.totalWargaPrioritas} warga ditandai dalam kategori prioritas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Filled.HealthAndSafety,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistributionPill(
                    label = "Lansia",
                    count = summary.totalLansia,
                    detail = "Warga",
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    onClick = { onSelectKategori(KlasifikasiKategori.LANSIA) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Balita Posyandu",
                    count = summary.totalBalitaPosyandu,
                    detail = "Anak",
                    dotColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onSelectKategori(KlasifikasiKategori.BALITA_POSYANDU) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DistributionPill(
                    label = "Disabilitas",
                    count = summary.totalDisabilitas,
                    detail = "Warga",
                    dotColor = MaterialTheme.colorScheme.primary,
                    onClick = { onSelectKategori(KlasifikasiKategori.DISABILITAS) },
                    modifier = Modifier.weight(1f)
                )
                DistributionPill(
                    label = "Penerima Bansos",
                    count = summary.totalPenerimaBansos,
                    detail = "KPM/Warga",
                    dotColor = MaterialTheme.colorScheme.error,
                    onClick = { onSelectKategori(KlasifikasiKategori.PENERIMA_BANSOS) },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedButton(
                onClick = onOpenKlasifikasiTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_klasifikasi_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kelola Penandaan Klasifikasi Khusus")
            }
        }
    }
}

@Composable
private fun AnnouncementBoardPreviewCard(
    summary: DashboardSummary,
    onOpenKomunikasiTab: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengumuman & Agenda Terbaru",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (summary.totalDarurat > 0) {
                            "${summary.totalPengumuman} informasi aktif • ${summary.totalDarurat} Info Darurat"
                        } else {
                            "${summary.totalPengumuman} informasi & agenda kegiatan RT 02"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.totalDarurat > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (summary.latestAnnouncements.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada pengumuman atau agenda RT. Ketuk tombol di bawah untuk mempublikasikan jadwal kerja bakti, rapat RT, atau posyandu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.latestAnnouncements.forEach { announcement ->
                        val cat = announcement.kategoriEnum()
                        val (badgeBg, badgeFg) = announcementCategoryColors(cat)
                        Surface(
                            onClick = onOpenKomunikasiTab,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (cat == AnnouncementCategory.DARURAT) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = badgeBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = cat.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (announcement.pinned) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = "Disematkan",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = announcement.judul,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = listOf(
                                    announcement.tanggalAgenda,
                                    announcement.waktuAgenda,
                                    announcement.lokasi
                                ).filter { it.isNotBlank() }.joinToString(" • ")
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenKomunikasiTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_komunikasi_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka Papan Info & Agenda RT")
            }
        }
    }
}

@Composable
private fun LetterAdminSummaryCard(
    summary: DashboardSummary,
    onOpenSuratTab: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Administrasi & Persuratan Digital",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val pendingPart = if (summary.totalSuratMenungguAcc > 0) {
                        " • ${summary.totalSuratMenungguAcc} menunggu ACC"
                    } else {
                        ""
                    }
                    Text(
                        text = "${summary.totalSurat} surat • ${summary.totalSuratDisahkan} QR Sah$pendingPart",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.totalSuratMenungguAcc > 0) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }

            if (summary.latestLetters.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Buat surat pengantar KTP, KK, SKCK, Domisili, atau SKTM otomatis dari data warga dengan pengesahan Tanda Tangan Digital QR Code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    summary.latestLetters.forEach { letter ->
                        Surface(
                            onClick = onOpenSuratTab,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (letter.signedDigital) Icons.Filled.Verified else Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = if (letter.signedDigital) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${letter.letterTypeEnum().shortLabel} • ${letter.namaWarga}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val statusText = when {
                                        letter.approvalStatusEnum() == com.example.data.model.LetterApprovalStatus.DITOLAK ->
                                            "Ditolak Ketua RT"
                                        letter.approvalStatusEnum() == com.example.data.model.LetterApprovalStatus.MENUNGGU ->
                                            "Menunggu ACC Ketua RT"
                                        letter.signedDigital ->
                                            "QR Sah (${letter.signatureCode})"
                                        else -> "Disetujui (Draf)"
                                    }
                                    Text(
                                        text = "${letter.nomorSurat} • $statusText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenSuratTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_surat_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka Administrasi & Buat Surat")
            }
        }
    }
}

@Composable
private fun KeuanganIuranSummaryCard(
    summary: DashboardSummary,
    onOpenKeuangan: (KeuanganSubTab) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Keuangan & Iuran Warga",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Saldo Kas RT: ${FinanceReportHelper.formatRupiah(summary.saldoKasRt)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onOpenKeuangan(KeuanganSubTab.BUKU_KAS) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Masuk Bulan Ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            FinanceReportHelper.formatRupiah(summary.pemasukanBulanIni),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Surface(
                    onClick = { onOpenKeuangan(KeuanganSubTab.BUKU_KAS) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Keluar Sah Bulan Ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            FinanceReportHelper.formatRupiah(summary.pengeluaranBulanIni),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { onOpenKeuangan(KeuanganSubTab.IURAN) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Iuran Lunas", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${summary.iuranLunasCount}/${summary.iuranTotalCount} Tagihan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    onClick = { onOpenKeuangan(KeuanganSubTab.IURAN) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Tunggakan Iuran", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            FinanceReportHelper.formatRupiah(summary.totalTunggakanIuran),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.totalTunggakanIuran > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onOpenKeuangan(KeuanganSubTab.IURAN) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_keuangan_iuran_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Iuran KK", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onOpenKeuangan(KeuanganSubTab.LAPORAN) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_keuangan_laporan_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Laporan & Grafik", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private data class WidgetMenuTile(
    val title: String,
    val badge: String?,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val containerColor: Color,
    val iconTint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun DashboardIconWidgetMenuCard(
    summary: DashboardSummary,
    isWideLayout: Boolean,
    canViewCitizens: Boolean = true,
    canCreateData: Boolean = true,
    canBackup: Boolean = true,
    canManageUsers: Boolean = false,
    onAddKkClick: () -> Unit,
    onAddResidentClick: () -> Unit,
    onOpenKeuanganTab: (KeuanganSubTab) -> Unit,
    onOpenWargaTab: () -> Unit,
    onOpenKkTab: () -> Unit,
    onOpenKlasifikasiTab: () -> Unit,
    onOpenKomunikasiTab: () -> Unit,
    onOpenSuratTab: () -> Unit,
    onOpenTransferTab: () -> Unit,
    onOpenRbacTab: () -> Unit = {}
) {
    val pendingFinanceBadge = summary.pendingExpenseApprovalCount + summary.pendingDuesVerifyCount
    val tiles = buildList {
        add(
            WidgetMenuTile(
                title = "Iuran Warga",
                badge = if (summary.iuranTotalCount > 0) "${summary.iuranLunasCount}/${summary.iuranTotalCount}" else null,
                icon = Icons.Filled.Payments,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                testTag = "widget_menu_iuran",
                onClick = { onOpenKeuanganTab(KeuanganSubTab.IURAN) }
            )
        )
        add(
            WidgetMenuTile(
                title = "Buku Kas",
                badge = if (pendingFinanceBadge > 0) "$pendingFinanceBadge ACC" else null,
                icon = Icons.Filled.AccountBalanceWallet,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                testTag = "widget_menu_buku_kas",
                onClick = { onOpenKeuanganTab(KeuanganSubTab.BUKU_KAS) }
            )
        )
        add(
            WidgetMenuTile(
                title = "Laporan Kas",
                badge = "PDF/XLS",
                icon = Icons.Filled.BarChart,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                testTag = "widget_menu_laporan_kas",
                onClick = { onOpenKeuanganTab(KeuanganSubTab.LAPORAN) }
            )
        )
        if (canViewCitizens) {
            add(
                WidgetMenuTile(
                    title = "Data Warga",
                    badge = "${summary.totalWarga}",
                    icon = Icons.Filled.Groups,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "widget_menu_warga",
                    onClick = onOpenWargaTab
                )
            )
            add(
                WidgetMenuTile(
                    title = "Kartu KK",
                    badge = "${summary.totalKk}",
                    icon = Icons.Filled.HomeWork,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    testTag = "widget_menu_kk",
                    onClick = onOpenKkTab
                )
            )
            add(
                WidgetMenuTile(
                    title = "Prioritas",
                    badge = if (summary.totalWargaPrioritas > 0) "${summary.totalWargaPrioritas}" else null,
                    icon = Icons.Filled.HealthAndSafety,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    testTag = "quick_open_klasifikasi_button",
                    onClick = onOpenKlasifikasiTab
                )
            )
        }
        add(
            WidgetMenuTile(
                title = "Info RT",
                badge = if (summary.totalPengumuman > 0) "${summary.totalPengumuman}" else null,
                icon = Icons.Filled.Campaign,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                testTag = "quick_open_komunikasi_button",
                onClick = onOpenKomunikasiTab
            )
        )
        add(
            WidgetMenuTile(
                title = "Surat QR",
                badge = if (summary.totalSurat > 0) "${summary.totalSurat}" else null,
                icon = Icons.Filled.QrCode2,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                testTag = "quick_open_surat_button",
                onClick = onOpenSuratTab
            )
        )
        if (canBackup) {
            add(
                WidgetMenuTile(
                    title = "Backup / CSV",
                    badge = "JSON",
                    icon = Icons.Filled.Download,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    testTag = "quick_open_csv_button",
                    onClick = onOpenTransferTab
                )
            )
        }
        if (canManageUsers) {
            add(
                WidgetMenuTile(
                    title = "User & RBAC",
                    badge = "Admin",
                    icon = Icons.Filled.AdminPanelSettings,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    testTag = "widget_menu_rbac",
                    onClick = onOpenRbacTab
                )
            )
        }
    }

    val columns = if (isWideLayout) 5 else 3
    val rows = tiles.chunked(columns)

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Widget Menu Layanan RT",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ketuk ikon layanan untuk akses cepat modul RT 02",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { tile ->
                        Surface(
                            onClick = tile.onClick,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tile.testTag)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Surface(
                                        modifier = Modifier.size(44.dp),
                                        shape = RoundedCornerShape(13.dp),
                                        color = tile.containerColor
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.title,
                                                tint = tile.iconTint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = tile.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (tile.badge != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = tile.containerColor.copy(alpha = 0.75f)
                                    ) {
                                        Text(
                                            text = tile.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tile.iconTint,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (canCreateData) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddKkClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_add_kk_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AddHome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah KK", maxLines = 1)
                    }
                    Button(
                        onClick = onAddResidentClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_add_warga_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        )
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tambah Warga", maxLines = 1)
                    }
                }
            }
        }
    }
}

private data class QuickActionItem(
    val title: String,
    val subtitle: String,
    val statusBadge: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val highlightBorder: Boolean,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun QuickActionGridCard(
    summary: DashboardSummary,
    isWideLayout: Boolean,
    canCreateTransaction: Boolean = true,
    canViewPendingApprovals: Boolean = true,
    onNewLetterRequestClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onViewPendingApprovalsClick: () -> Unit,
    onOpenQrVerifyClick: () -> Unit
) {
    val totalPending = summary.totalSuratMenungguAcc +
        summary.pendingExpenseApprovalCount +
        summary.pendingDuesVerifyCount

    val actions = buildList {
        add(
            QuickActionItem(
                title = "Ajukan Surat Baru",
                subtitle = "Buat & ajukan surat online",
                statusBadge = "11 Template",
                icon = Icons.Filled.PostAdd,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                highlightBorder = false,
                testTag = "quick_action_new_letter",
                onClick = onNewLetterRequestClick
            )
        )
        if (canCreateTransaction) {
            add(
                QuickActionItem(
                    title = "Catat Transaksi",
                    subtitle = "Pemasukan / pengeluaran kas",
                    statusBadge = "Buku Kas",
                    icon = Icons.Filled.AddCard,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    highlightBorder = false,
                    testTag = "quick_action_add_transaction",
                    onClick = onAddTransactionClick
                )
            )
        }
        if (canViewPendingApprovals) {
            add(
                QuickActionItem(
                    title = "Persetujuan Tertunda",
                    subtitle = "Surat, kas & verifikasi iuran",
                    statusBadge = if (totalPending > 0) "$totalPending Tertunda" else "Semua Selesai",
                    icon = Icons.Filled.PendingActions,
                    containerColor = if (totalPending > 0) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = if (totalPending > 0) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    highlightBorder = totalPending > 0,
                    testTag = "quick_action_pending_approvals",
                    onClick = onViewPendingApprovalsClick
                )
            )
        }
        add(
            QuickActionItem(
                title = "Verifikasi QR Surat",
                subtitle = "Cek keaslian kode dokumen",
                statusBadge = "QR SHA-256",
                icon = Icons.Filled.QrCode2,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                highlightBorder = false,
                testTag = "quick_action_verify_qr",
                onClick = onOpenQrVerifyClick
            )
        )
    }

    val columns = if (isWideLayout) 4 else 2
    val rows = actions.chunked(columns)

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.testTag("dashboard_quick_action_grid")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Quick Action",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pintasan cepat layanan surat, kas & persetujuan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (totalPending > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "$totalPending ACC",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { action ->
                        Surface(
                            onClick = action.onClick,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (action.highlightBorder) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(action.testTag)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = action.containerColor
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = action.icon,
                                                contentDescription = action.title,
                                                tint = action.contentColor,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = action.containerColor.copy(alpha = 0.8f)
                                    ) {
                                        Text(
                                            text = action.statusBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = action.contentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = action.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = action.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
